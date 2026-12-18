package com.chordly.data.scrobbling

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.util.Locale

/** A scrobble provider whose listens are kept until the server accepts them. */
@Serializable
internal enum class ScrobbleProvider {
    LASTFM,
    LISTENBRAINZ,
    RESONANCE,
}

/**
 * One listen waiting to be delivered.
 *
 * [fingerprint] is a truncated hash of the provider credential that was active
 * when the listen was queued. The credential itself is never written here.
 */
@Serializable
internal data class ScrobbleEntry(
    val id: String = "",
    val provider: ScrobbleProvider,
    val fingerprint: String,
    val timestamp: Long,
    val artist: String,
    val track: String,
    val album: String? = null,
    val durationSeconds: Int? = null,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val durationMs: Long? = null,
    val attempts: Int = 0,
    val nextAttemptAt: Long = 0L,
) {
    fun normalized(): ScrobbleEntry = copy(id = id.ifBlank { buildId(provider, timestamp, fingerprint) })

    companion object {
        fun lastFm(
            fingerprint: String,
            timestamp: Long,
            artist: String,
            track: String,
            album: String?,
            durationSeconds: Int?,
        ): ScrobbleEntry = ScrobbleEntry(
            id = buildId(ScrobbleProvider.LASTFM, timestamp, fingerprint),
            provider = ScrobbleProvider.LASTFM,
            fingerprint = fingerprint,
            timestamp = timestamp,
            artist = artist,
            track = track,
            album = album,
            durationSeconds = durationSeconds,
        )

        fun listenBrainz(
            fingerprint: String,
            startMs: Long,
            endMs: Long,
            artist: String,
            track: String,
            album: String?,
            durationMs: Long?,
        ): ScrobbleEntry {
            val timestamp = (startMs / 1000L).takeIf { it >= MIN_LISTEN_TIMESTAMP }
                ?: System.currentTimeMillis() / 1000L
            return ScrobbleEntry(
                id = buildId(ScrobbleProvider.LISTENBRAINZ, timestamp, fingerprint),
                provider = ScrobbleProvider.LISTENBRAINZ,
                fingerprint = fingerprint,
                timestamp = timestamp,
                artist = artist,
                track = track,
                album = album,
                startMs = startMs,
                endMs = endMs,
                durationMs = durationMs,
            )
        }

        fun resonance(
            fingerprint: String,
            startMs: Long,
            endMs: Long,
            artist: String,
            track: String,
            album: String?,
            durationMs: Long?,
        ): ScrobbleEntry {
            val timestamp = (startMs / 1000L).takeIf { it >= MIN_LISTEN_TIMESTAMP }
                ?: System.currentTimeMillis() / 1000L
            return ScrobbleEntry(
                id = buildId(ScrobbleProvider.RESONANCE, timestamp, fingerprint),
                provider = ScrobbleProvider.RESONANCE,
                fingerprint = fingerprint,
                timestamp = timestamp,
                artist = artist,
                track = track,
                album = album,
                durationMs = durationMs,
                startMs = startMs,
                endMs = endMs,
            )
        }

        internal const val MIN_LISTEN_TIMESTAMP = 1_033_430_400L

        internal fun buildId(provider: ScrobbleProvider, timestamp: Long, fingerprint: String): String =
            "${provider.name.lowercase(Locale.ROOT)}|$timestamp|$fingerprint"
    }
}

/** The on-disk form. [settled] keeps a bounded replay window for playback/handoff. */
@Serializable
private data class ScrobbleOutboxState(
    val entries: List<ScrobbleEntry> = emptyList(),
    val settled: Map<String, Long> = emptyMap(),
)

internal interface ScrobbleStorage {
    fun read(): String?

    fun write(value: String)
}

private class PreferencesScrobbleStorage(
    private val prefs: SharedPreferences,
) : ScrobbleStorage {
    override fun read(): String? = prefs.getString(KEY_STATE, null)

    override fun write(value: String) {
        prefs.edit().putString(KEY_STATE, value).commit()
    }

    private companion object {
        const val KEY_STATE = "scrobble_outbox_v1"
    }
}

internal class InMemoryScrobbleStorage(
    initial: String? = null,
) : ScrobbleStorage {
    var value: String? = initial
        private set

    override fun read(): String? = value

    override fun write(value: String) {
        this.value = value
    }
}

/**
 * Durable queue for scrobbles that have not been accepted by their server yet.
 *
 * Writes are synchronous and serialized. A listen is removed only after the
 * server accepts it (or after a permanent rejection). A process death between
 * the server accepting and the removal is at-least-once by design; there is no
 * idempotency key in either provider API.
 */
internal class ScrobbleOutbox(
    private val storage: ScrobbleStorage,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val lock = Any()
    private var entries = mutableListOf<ScrobbleEntry>()
    private var settled = mutableMapOf<String, Long>()

    init {
        load()
    }

    internal fun enqueue(entry: ScrobbleEntry): Boolean {
        val normalized = entry.normalized()
        if (normalized.fingerprint.isBlank() || normalized.track.isBlank()) return false
        synchronized(lock) {
            if (normalized.id in settled || entries.any { it.id == normalized.id }) return false
            entries += normalized
            persistLocked()
            return true
        }
    }

    internal fun due(now: Long = clock()): List<ScrobbleEntry> = synchronized(lock) {
        entries.filter { it.nextAttemptAt <= now }
    }

    internal fun markDelivered(id: String, now: Long = clock()) = settle(id, now)

    internal fun markPermanent(id: String, now: Long = clock()) = settle(id, now)

    internal fun markTransient(id: String, now: Long = clock()) {
        synchronized(lock) {
            val index = entries.indexOfFirst { it.id == id }
            if (index < 0) return
            val current = entries[index]
            val attempts = current.attempts + 1
            entries[index] = current.copy(
                attempts = attempts,
                nextAttemptAt = now + backoffMillis(attempts),
            )
            persistLocked()
        }
    }

    internal fun clear(provider: ScrobbleProvider) {
        synchronized(lock) {
            entries.removeAll { it.provider == provider }
            settled.keys.removeAll { id -> id.startsWith("${provider.name.lowercase(Locale.ROOT)}|") }
            persistLocked()
        }
    }

    internal fun isEmpty(): Boolean = synchronized(lock) { entries.isEmpty() }

    internal fun entryCount(): Int = synchronized(lock) { entries.size }

    internal fun settledCount(): Int = synchronized(lock) { settled.size }

    internal fun isSettled(id: String): Boolean = synchronized(lock) { id in settled }

    internal fun ids(): List<String> = synchronized(lock) { entries.map { it.id } }

    private fun settle(id: String, now: Long) {
        synchronized(lock) {
            entries.removeAll { it.id == id }
            settled[id] = now
            trimSettledLocked(now)
            persistLocked()
        }
    }

    private fun load() {
        val state = decode(storage.read())
        val seen = HashSet<String>()
        entries = state.entries
            .map { it.normalized() }
            .filter { it.fingerprint.isNotBlank() && it.track.isNotBlank() && seen.add(it.id) }
            .toMutableList()
        settled = state.settled
            .filterKeys { it.isNotBlank() }
            .toMutableMap()
        trimSettledLocked(clock())
    }

    private fun trimSettledLocked(now: Long) {
        settled.entries.removeAll { now - it.value > SETTLED_TTL_MS }
        val overflow = settled.size - MAX_SETTLED
        if (overflow <= 0) return
        settled.entries
            .sortedWith(compareBy<Map.Entry<String, Long>> { it.value }.thenBy { it.key })
            .take(overflow)
            .forEach { settled.remove(it.key) }
    }

    private fun persistLocked() {
        val state = ScrobbleOutboxState(entries.toList(), settled.toMap())
        storage.write(json.encodeToString(ScrobbleOutboxState.serializer(), state))
    }

    private fun decode(raw: String?): ScrobbleOutboxState {
        if (raw.isNullOrBlank()) return ScrobbleOutboxState()
        runCatching {
            return json.decodeFromString(ScrobbleOutboxState.serializer(), raw)
        }
        runCatching {
            val legacy = json.decodeFromString(ListSerializer(ScrobbleEntry.serializer()), raw)
            return ScrobbleOutboxState(entries = legacy)
        }
        return ScrobbleOutboxState()
    }

    companion object {
        internal const val MAX_SETTLED = 500
        internal const val SETTLED_TTL_MS = 7L * 24 * 60 * 60 * 1000
        private const val BACKOFF_BASE_MS = 30_000L
        private const val BACKOFF_MAX_MS = 15L * 60 * 1000

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

        @Volatile
        private var installed: ScrobbleOutbox? = null

        internal val shared: ScrobbleOutbox
            get() = installed ?: error("ScrobbleOutbox.init was not called")

        internal fun init(context: Context) {
            if (installed != null) return
            val prefs = context.getSharedPreferences("chordly_scrobble_outbox", Context.MODE_PRIVATE)
            installed = ScrobbleOutbox(PreferencesScrobbleStorage(prefs))
        }

        internal fun isInstalled(): Boolean = installed != null

        internal fun clearIfInstalled(provider: ScrobbleProvider) {
            installed?.clear(provider)
        }

        internal fun credentialChanged(previous: String?, next: String?): Boolean {
            val nextFingerprint = fingerprint(next)
            return nextFingerprint.isBlank() || fingerprint(previous) != nextFingerprint
        }

        internal fun fingerprint(credential: String?): String {
            val value = credential.orEmpty()
            if (value.isBlank()) return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(Locale.ROOT, it) }.take(16)
        }

        internal fun backoffMillis(attempts: Int): Long {
            val shift = (attempts - 1).coerceIn(0, 5)
            return (BACKOFF_BASE_MS shl shift).coerceAtMost(BACKOFF_MAX_MS)
        }
    }
}
