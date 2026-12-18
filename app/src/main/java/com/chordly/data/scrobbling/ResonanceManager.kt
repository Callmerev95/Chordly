package com.chordly.data.scrobbling

import com.chordly.data.DebugLog as Log
import com.chordly.data.Http
import com.chordly.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant

/**
 * A Resonance server's scrobble endpoints.
 *
 * Resonance is self-hostable, so there is no fixed base URL: the listener
 * types their own server address, username and per-account API key into
 * settings, and everything here takes all three per call rather than caching
 * them. A credential rotation or a server move must never keep scrobbling to
 * the old place.
 */
object ResonanceManager {
    private const val TAG = "ResonanceManager"

    /** No HTTP answer at all: connection refused, timeout, DNS failure. */
    const val HTTP_TRANSPORT_FAILURE = -1

    private const val MIN_LISTEN_TIMESTAMP = 1_033_430_400L
    private const val MAX_SERVER_LENGTH = 500

    /**
     * Normalises a user-typed server address to a bare `scheme://host[:port]`
     * base URL. Blank when there is nothing usable.
     */
    fun normalizeServer(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        var candidate = trimmed.trimEnd('/')
        if (!candidate.contains("://")) candidate = "https://$candidate"
        val schemeEnd = candidate.indexOf("://")
        val scheme = candidate.substring(0, schemeEnd).lowercase()
        if (scheme != "http" && scheme != "https") return ""
        val rest = candidate.substring(schemeEnd + 3)
        if (rest.isEmpty() || rest.contains(' ') || rest.contains('/')) return ""
        return "$scheme://$rest".take(MAX_SERVER_LENGTH)
    }

    fun isPlainHttp(raw: String?): Boolean = normalizeServer(raw).startsWith("http://")

    fun isConfigured(server: String, username: String, apiKey: String): Boolean =
        normalizeServer(server).isNotEmpty() && username.trim().isNotEmpty() && apiKey.isNotEmpty()

    /**
     * The account a queued Resonance listen belongs to, or "" when unconfigured.
     *
     * The server, username and API key all identify the destination: a listen
     * queued for one server must never be delivered to another.
     */
    fun accountFingerprint(server: String, username: String, apiKey: String): String {
        val normalizedServer = normalizeServer(server)
        val normalizedUsername = username.trim()
        if (normalizedServer.isEmpty() || normalizedUsername.isEmpty() || apiKey.isEmpty()) return ""
        return ScrobbleOutbox.fingerprint("$normalizedServer\u0000$normalizedUsername\u0000$apiKey")
    }

    internal fun listensUrl(server: String, username: String): String =
        "${normalizeServer(server)}/api/v1/users/${encode(username.trim())}/listens"

    internal fun nowPlayingUrl(server: String, username: String): String =
        "${normalizeServer(server)}/api/v1/users/${encode(username.trim())}/nowplaying"

    internal fun profileUrl(server: String, username: String): String =
        "${normalizeServer(server)}/api/v1/users/${encode(username.trim())}/profile"

    private fun encode(segment: String): String = URLEncoder.encode(segment, Charsets.UTF_8.name())

    fun listenedAtIso(seconds: Long): String {
        val clamped = if (seconds < MIN_LISTEN_TIMESTAMP) System.currentTimeMillis() / 1000L else seconds
        return Instant.ofEpochSecond(clamped).toString()
    }

    /**
     * How far into a track the scrobble fires: [percent] of [durationMs].
     * Returns -1 when the duration is unknown.
     */
    fun thresholdMs(durationMs: Long, percent: Int): Long {
        if (durationMs <= 0) return -1
        return durationMs * percent.coerceIn(1, 100) / 100
    }

    suspend fun submitPlayingNow(
        server: String,
        username: String,
        apiKey: String,
        song: Song?,
        positionMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (!isConfigured(server, username, apiKey) || song == null) return false
        val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
        val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
        val remainingSeconds = ((durationMs - positionMs.coerceAtLeast(0L)) / 1000L).coerceIn(1L, 86400L)
        val expiresIn = if (durationMs > 0) remainingSeconds else 60L
        val bodyJson = buildString {
            append("{\"artist\":\"${escapeJson(artist)}\",")
            append("\"track\":\"${escapeJson(song.title)}\",")
            song.albumName?.takeIf { it.isNotBlank() }?.let { append("\"album\":\"${escapeJson(it)}\",") }
            append("\"expires_in\":$expiresIn}")
        }
        return post(apiKey, nowPlayingUrl(server, username), bodyJson, "nowplaying") in 200..299
    }

    /** Submits one finished listen and reports the HTTP status. */
    suspend fun submitListen(
        server: String,
        username: String,
        apiKey: String,
        artist: String,
        track: String,
        album: String?,
        durationMs: Long?,
        listenedAtSeconds: Long,
    ): Int {
        if (!isConfigured(server, username, apiKey)) return 401
        val bodyJson = buildString {
            append("{\"artist\":\"${escapeJson(artist)}\",")
            append("\"track\":\"${escapeJson(track)}\",")
            album?.takeIf { it.isNotBlank() }?.let { append("\"album\":\"${escapeJson(it)}\",") }
            val ms = (durationMs ?: 0L).coerceAtLeast(0L)
            if (ms > 0) append("\"duration_ms\":$ms,")
            append("\"listened_at\":\"${listenedAtIso(listenedAtSeconds)}\"}")
        }
        return post(apiKey, listensUrl(server, username), bodyJson, "listen")
    }

    /** Checks a server/username/API-key triple against the profile endpoint. */
    suspend fun checkCredentials(server: String, username: String, apiKey: String): Boolean {
        if (!isConfigured(server, username, apiKey)) return false
        return get(apiKey, profileUrl(server, username)) in 200..299
    }

    internal fun queueFinished(
        server: String,
        username: String,
        apiKey: String,
        song: Song?,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
        outbox: ScrobbleOutbox = ScrobbleOutbox.shared,
    ): Boolean {
        if (song == null) return false
        val fingerprint = accountFingerprint(server, username, apiKey)
        if (fingerprint.isBlank()) return false
        val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
        val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
        val entry = ScrobbleEntry.resonance(
            fingerprint = fingerprint,
            startMs = startMs,
            endMs = endMs,
            artist = artist,
            track = song.title,
            album = song.albumName,
            durationMs = durationMs.takeIf { it > 0 },
        )
        return outbox.enqueue(entry)
    }

    private suspend fun post(apiKey: String, url: String, bodyJson: String, label: String): Int =
        withContext(Dispatchers.IO) {
            try {
                val body = bodyJson.toRequestBody("application/json".toMediaType())
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Authorization", "Bearer $apiKey")
                        .build()

                Http.transportClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "resonance $label failed: ${resp.code}")
                    } else {
                        Log.d(TAG, "resonance $label submitted")
                    }
                    resp.code
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (ex: Exception) {
                Log.e(TAG, "resonance $label failed", ex)
                HTTP_TRANSPORT_FAILURE
            }
        }

    private suspend fun get(apiKey: String, url: String): Int =
        withContext(Dispatchers.IO) {
            try {
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .get()
                        .addHeader("Authorization", "Bearer $apiKey")
                        .build()

                Http.transportClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "resonance credential check failed: ${resp.code}")
                    }
                    resp.code
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (ex: Exception) {
                Log.e(TAG, "resonance credential check failed", ex)
                HTTP_TRANSPORT_FAILURE
            }
        }

    internal fun parseDurationMs(text: String?): Long {
        if (text == null) return 0L
        val parts = text.split(":")
        if (parts.size != 2) return 0L
        val minutes = parts[0].toLongOrNull() ?: return 0L
        val seconds = parts[1].toLongOrNull() ?: return 0L
        return (minutes * 60 + seconds) * 1000
    }

    internal fun escapeJson(s: String): String =
        buildString {
            for (c in s) {
                when (c) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    '\b' -> append("\\b")
                    '\u000C' -> append("\\f")
                    else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
                }
            }
        }
}

/**
 * Per-play Resonance state. A play is identified by its start time so repeat-one
 * counts as a new play, while threshold, end-of-track, queue-end and shutdown
 * for the same play cannot submit twice.
 */
internal class ResonancePlayTracker {
    private var countedStartMs: Long = 0L
    private var nowPlayingStartMs: Long = 0L

    fun shouldSendNowPlaying(startMs: Long): Boolean {
        if (startMs <= 0L || startMs == nowPlayingStartMs) return false
        nowPlayingStartMs = startMs
        return true
    }

    fun alreadyCounted(startMs: Long): Boolean = startMs > 0L && countedStartMs == startMs

    fun fireThreshold(startMs: Long): Boolean {
        if (startMs <= 0L || alreadyCounted(startMs)) return false
        countedStartMs = startMs
        return true
    }

    fun shouldSubmitOnFinished(startMs: Long): Boolean =
        startMs > 0L && !alreadyCounted(startMs)

    fun shouldSubmitOnShutdown(
        startMs: Long,
        positionMs: Long,
        durationMs: Long,
        percent: Int,
    ): Boolean {
        if (startMs <= 0L || alreadyCounted(startMs)) return false
        val thresholdMs = ResonanceManager.thresholdMs(durationMs, percent)
        return thresholdMs >= 0L && positionMs.coerceAtLeast(0L) >= thresholdMs
    }
}
