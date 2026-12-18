package com.chordly.data.scrobbling

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chordly.data.DebugLog as Log
import com.chordly.data.model.Song
import com.chordly.data.settings.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.TimeUnit

internal sealed interface DeliveryResult {
    data object Delivered : DeliveryResult

    data class Transient(val reason: String) : DeliveryResult

    data class Permanent(val reason: String) : DeliveryResult
}

internal fun interface ScrobbleTransport {
    suspend fun send(entry: ScrobbleEntry): DeliveryResult
}

internal data class FlushReport(
    val delivered: Int = 0,
    val transient: Int = 0,
    val permanent: Int = 0,
)

/**
 * One flush at a time. Both playback and the worker call this same engine, so
 * a listen cannot be sent twice within a run just because two triggers overlap.
 */
internal class ScrobbleRetryEngine(
    private val outbox: ScrobbleOutbox,
    private val transport: ScrobbleTransport,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()

    suspend fun flush(): FlushReport = mutex.withLock {
        var delivered = 0
        var transient = 0
        var permanent = 0
        for (entry in outbox.due(clock())) {
            val result = try {
                transport.send(entry)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                DeliveryResult.Transient(failure.message ?: failure.javaClass.simpleName)
            }
            when (result) {
                DeliveryResult.Delivered -> {
                    // Removed after the server accepted it, before the next send.
                    outbox.markDelivered(entry.id, clock())
                    delivered++
                }
                is DeliveryResult.Transient -> {
                    outbox.markTransient(entry.id, clock())
                    transient++
                    Log.w(TAG, "Scrobble retry later (${entry.provider}): ${result.reason}")
                }
                is DeliveryResult.Permanent -> {
                    outbox.markPermanent(entry.id, clock())
                    permanent++
                    Log.w(TAG, "Scrobble dropped (${entry.provider}): ${result.reason}")
                }
            }
        }
        FlushReport(delivered, transient, permanent)
    }

    private companion object {
        const val TAG = "ScrobbleRetry"
    }
}

object ScrobbleRetry {
    private const val PERIODIC_WORK = "scrobble_flush_periodic"
    private const val ONE_OFF_WORK = "scrobble_flush_now"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var engine: ScrobbleRetryEngine? = null

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    @Synchronized
    internal fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        engine = ScrobbleRetryEngine(ScrobbleOutbox.shared, LiveScrobbleTransport)
        registerNetworkCallback(app)
        if (!ScrobbleOutbox.shared.isEmpty()) {
            scheduleOneOff(app)
            ensurePeriodic(app)
            scope.launch { flushInternal() }
        }
    }

    internal fun isReady(): Boolean = appContext != null && engine != null

    internal fun kick() {
        val context = appContext ?: return
        if (!ScrobbleOutbox.isInstalled()) return
        if (ScrobbleOutbox.shared.isEmpty()) {
            cancelPeriodic(context)
            return
        }
        scheduleOneOff(context)
        ensurePeriodic(context)
        scope.launch { flushInternal() }
    }

    internal fun outboxChanged() {
        val context = appContext ?: return
        if (!ScrobbleOutbox.isInstalled()) return
        if (ScrobbleOutbox.shared.isEmpty()) cancelPeriodic(context) else kick()
    }

    /**
     * Queues one finished Resonance listen synchronously, then asks the retry
     * engine to deliver it. The queue write must finish before a service scope
     * can be cancelled.
     */
    internal fun submitResonance(
        song: Song,
        startMs: Long,
        endMs: Long,
        durationMs: Long?,
        primaryArtistOnly: Boolean,
    ): Boolean {
        if (!AppSettings.scrobblingAvailable || !AppSettings.resonanceEnabled.value) return false
        val queued = ResonanceManager.queueFinished(
            server = AppSettings.resonanceServer.value,
            username = AppSettings.resonanceUsername.value,
            apiKey = AppSettings.resonanceApiKey.value,
            song = song,
            startMs = startMs,
            endMs = endMs,
            durationMsOverride = durationMs,
            primaryArtistOnly = primaryArtistOnly,
        )
        if (queued) kick()
        return queued
    }

    internal fun classifyResonance(code: Int): DeliveryResult =
        when {
            code in 200..299 -> DeliveryResult.Delivered
            code == ResonanceManager.HTTP_TRANSPORT_FAILURE -> DeliveryResult.Transient("no response")
            code == 429 -> DeliveryResult.Transient("rate limited")
            code == 401 || code == 403 || code == 404 -> DeliveryResult.Permanent("credential rejected")
            code == 408 || code in 500..599 -> DeliveryResult.Transient("HTTP $code")
            code in 400..499 -> DeliveryResult.Permanent("HTTP $code")
            else -> DeliveryResult.Transient("HTTP $code")
        }

    internal suspend fun flush(): FlushReport {
        val report = engine?.flush() ?: return FlushReport()
        afterFlush()
        return report
    }

    private suspend fun flushInternal() {
        val report = engine?.flush() ?: return
        afterFlush()
        if (report.delivered + report.permanent > 0) {
            Log.d(TAG, "Flushed scrobbles: ${report.delivered} delivered, ${report.permanent} dropped")
        }
    }

    private fun afterFlush() {
        val context = appContext ?: return
        if (ScrobbleOutbox.shared.isEmpty()) {
            cancelPeriodic(context)
        } else {
            ensurePeriodic(context)
        }
    }

    private fun scheduleOneOff(context: Context) {
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_OFF_WORK,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ScrobbleFlushWorker>()
                    .setConstraints(networkConstraints())
                    .build(),
            )
        }.onFailure { Log.w(TAG, "Could not schedule scrobble flush", it) }
    }

    private fun ensurePeriodic(context: Context) {
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<ScrobbleFlushWorker>(15, TimeUnit.MINUTES)
                    .setConstraints(networkConstraints())
                    .build(),
            )
        }.onFailure { Log.w(TAG, "Could not schedule periodic scrobble flush", it) }
    }

    private fun networkConstraints(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

    private fun cancelPeriodic(context: Context) {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK) }
    }

    @Synchronized
    private fun registerNetworkCallback(context: Context) {
        if (networkCallback != null) return
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                kick()
            }
        }
        runCatching { manager.registerDefaultNetworkCallback(callback) }
            .onSuccess {
                connectivityManager = manager
                networkCallback = callback
            }
            .onFailure { Log.w(TAG, "Could not watch network for scrobble retry", it) }
    }

    /** Present for tests and any future teardown; the application owns this for the process. */
    @Synchronized
    internal fun shutdown() {
        val manager = connectivityManager
        val callback = networkCallback
        if (manager != null && callback != null) {
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
        connectivityManager = null
        networkCallback = null
        appContext = null
        engine = null
    }

    private const val TAG = "ScrobbleRetry"
}

private object LiveScrobbleTransport : ScrobbleTransport {
    override suspend fun send(entry: ScrobbleEntry): DeliveryResult = when (entry.provider) {
        ScrobbleProvider.LASTFM -> sendLastFm(entry)
        ScrobbleProvider.LISTENBRAINZ -> sendListenBrainz(entry)
        ScrobbleProvider.RESONANCE -> sendResonance(entry)
    }

    private suspend fun sendLastFm(entry: ScrobbleEntry): DeliveryResult {
        val config = LastFM.currentConfig()
        if (!AppSettings.scrobblingAvailable ||
            !AppSettings.lastfmEnabled.value ||
            !AppSettings.lastfmScrobbleEnabled.value
        ) {
            return DeliveryResult.Transient("Last.fm is disabled")
        }
        if (!LastFM.isInitialized() || config.sessionKey.isNullOrBlank()) {
            return DeliveryResult.Permanent("Last.fm session is missing")
        }
        if (ScrobbleOutbox.fingerprint(config.sessionKey) != entry.fingerprint) {
            return DeliveryResult.Permanent("Last.fm account changed")
        }
        return LastFM.scrobble(
            artist = entry.artist,
            track = entry.track,
            timestamp = entry.timestamp,
            album = entry.album,
            duration = entry.durationSeconds,
        ).fold(
            onSuccess = { DeliveryResult.Delivered },
            onFailure = ::classifyLastFm,
        )
    }

    private suspend fun sendListenBrainz(entry: ScrobbleEntry): DeliveryResult {
        if (!AppSettings.scrobblingAvailable || !AppSettings.listenBrainzEnabled.value) {
            return DeliveryResult.Transient("ListenBrainz is disabled")
        }
        val token = AppSettings.listenBrainzToken.value
        if (token.isBlank()) return DeliveryResult.Permanent("ListenBrainz token is missing")
        if (ScrobbleOutbox.fingerprint(token) != entry.fingerprint) {
            return DeliveryResult.Permanent("ListenBrainz account changed")
        }
        return ListenBrainzManager.deliverFinished(token, entry)
    }

    private suspend fun sendResonance(entry: ScrobbleEntry): DeliveryResult {
        if (!AppSettings.scrobblingAvailable || !AppSettings.resonanceEnabled.value) {
            return DeliveryResult.Transient("Resonance is disabled")
        }
        val server = AppSettings.resonanceServer.value
        val username = AppSettings.resonanceUsername.value
        val apiKey = AppSettings.resonanceApiKey.value
        if (!ResonanceManager.isConfigured(server, username, apiKey)) {
            return DeliveryResult.Permanent("Resonance is not configured")
        }
        if (ResonanceManager.accountFingerprint(server, username, apiKey) != entry.fingerprint) {
            return DeliveryResult.Permanent("Resonance account changed")
        }
        val durationMs = entry.durationMs ?: entry.durationSeconds?.times(1000L) ?: 0L
        val code = ResonanceManager.submitListen(
            server = server,
            username = username,
            apiKey = apiKey,
            artist = entry.artist,
            track = entry.track,
            album = entry.album,
            durationMs = durationMs,
            listenedAtSeconds = entry.timestamp,
        )
        return ScrobbleRetry.classifyResonance(code)
    }

    private fun classifyLastFm(failure: Throwable): DeliveryResult {
        if (failure is CancellationException) throw failure
        if (failure is IOException) return DeliveryResult.Transient(failure.message ?: "network")
        if (failure !is LastFM.LastFmException) {
            return DeliveryResult.Transient(failure.message ?: failure.javaClass.simpleName)
        }
        return when (failure.code) {
            4, 6, 9, 10, 13, 26 -> DeliveryResult.Permanent(failure.message)
            11, 16, 29 -> DeliveryResult.Transient(failure.message)
            in 500..599 -> DeliveryResult.Transient(failure.message)
            408, 429 -> DeliveryResult.Transient(failure.message)
            else -> DeliveryResult.Permanent(failure.message)
        }
    }
}

class ScrobbleFlushWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!ScrobbleOutbox.isInstalled() || !ScrobbleRetry.isReady()) return Result.success()
        return try {
            ScrobbleRetry.flush()
            if (!ScrobbleOutbox.shared.isEmpty()) Result.retry() else Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("ScrobbleRetry", "Scrobble worker failed", failure)
            Result.retry()
        }
    }
}
