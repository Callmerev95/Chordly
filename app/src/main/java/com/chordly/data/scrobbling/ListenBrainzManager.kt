package com.chordly.data.scrobbling

import com.chordly.data.DebugLog as Log
import com.chordly.data.Http
import com.chordly.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object ListenBrainzManager {
    private const val TAG = "ListenBrainzManager"
    private const val API_URL = "https://api.listenbrainz.org/1/submit-listens"

    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
    }

    @Serializable
    private data class AdditionalInfo(
        val duration_ms: Long? = null,
        val position_ms: Long? = null,
        val start_ms: Long? = null,
        val end_ms: Long? = null,
        val submission_client: String = "Chordly",
    )

    @Serializable
    private data class TrackMetadata(
        val artist_name: String,
        val track_name: String,
        val release_name: String? = null,
        val additional_info: AdditionalInfo,
    )

    @Serializable
    private data class Listen(
        val listened_at: Long? = null,
        val track_metadata: TrackMetadata,
    )

    @Serializable
    private data class Submit(
        val listen_type: String,
        val payload: List<Listen>,
    )

    suspend fun submitPlayingNow(
        token: String,
        song: Song?,
        positionMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
        val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
        val bodyJson = buildPlayingNowBody(artist, song.title, song.albumName, durationMs, positionMs)
        Log.d(TAG, "submitPlayingNow: $bodyJson")
        return post(token, bodyJson, "playing_now") == DeliveryResult.Delivered
    }

    /**
     * Queues a finished listen, then asks the retry engine to deliver it. The
     * queue write happens before the network call so a process death cannot
     * lose the listen.
     */
    suspend fun submitFinished(
        token: String,
        song: Song?,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        val queued = queueFinished(
            token, song, startMs, endMs, durationMsOverride, primaryArtistOnly,
        )
        if (queued) ScrobbleRetry.kick()
        return queued
    }

    internal fun queueFinished(
        token: String,
        song: Song?,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long? = null,
        primaryArtistOnly: Boolean = false,
        outbox: ScrobbleOutbox = ScrobbleOutbox.shared,
    ): Boolean {
        if (token.isBlank() || song == null) return false
        val entry = finishedEntry(
            token, song, startMs, endMs, durationMsOverride, primaryArtistOnly,
        ) ?: return false
        return outbox.enqueue(entry)
    }

    internal suspend fun deliverFinished(token: String, entry: ScrobbleEntry): DeliveryResult {
        val bodyJson = buildFinishedBody(entry)
        Log.d(TAG, "submitFinished: $bodyJson")
        return post(token, bodyJson, "finished listen")
    }

    internal fun buildPlayingNowBody(
        artist: String,
        track: String,
        album: String?,
        durationMs: Long,
        positionMs: Long,
    ): String {
        val metadata = TrackMetadata(
            artist_name = artist,
            track_name = track,
            release_name = album?.takeIf { it.isNotBlank() },
            additional_info = AdditionalInfo(
                duration_ms = durationMs.takeIf { it > 0 },
                position_ms = positionMs,
            ),
        )
        return json.encodeToString(
            Submit.serializer(),
            Submit("playing_now", listOf(Listen(track_metadata = metadata))),
        )
    }

    internal fun buildFinishedBody(entry: ScrobbleEntry): String {
        val metadata = TrackMetadata(
            artist_name = entry.artist,
            track_name = entry.track,
            release_name = entry.album?.takeIf { it.isNotBlank() },
            additional_info = AdditionalInfo(
                duration_ms = entry.durationMs?.takeIf { it > 0 },
                start_ms = entry.startMs,
                end_ms = entry.endMs,
            ),
        )
        return json.encodeToString(
            Submit.serializer(),
            Submit("single", listOf(Listen(entry.timestamp, metadata))),
        )
    }

    /** Kept for tests and older callers; bodies themselves are encoder-built. */
    internal fun escapeJson(value: String): String =
        json.encodeToString(String.serializer(), value).removeSurrounding("\"")

    private fun finishedEntry(
        token: String,
        song: Song,
        startMs: Long,
        endMs: Long,
        durationMsOverride: Long?,
        primaryArtistOnly: Boolean,
    ): ScrobbleEntry? {
        val durationMs = durationMsOverride ?: parseDurationMs(song.durationText)
        val artist = if (primaryArtistOnly) song.artist.primaryArtist() else song.artist
        return ScrobbleEntry.listenBrainz(
            fingerprint = ScrobbleOutbox.fingerprint(token),
            startMs = startMs,
            endMs = endMs,
            artist = artist,
            track = song.title,
            album = song.albumName,
            durationMs = durationMs.takeIf { it > 0 },
        )
    }

    private suspend fun post(token: String, bodyJson: String, label: String): DeliveryResult =
        withContext(Dispatchers.IO) {
            try {
                val body = bodyJson.toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url(API_URL)
                    .post(body)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Authorization", "Token $token")
                    .build()

                Http.client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        Log.d(TAG, "$label submitted")
                        DeliveryResult.Delivered
                    } else {
                        val bodyText = try { resp.body.string() } catch (_: Exception) { "" }
                        Log.w(TAG, "$label submit failed: ${resp.code} - $bodyText")
                        classify(resp.code, bodyText)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (ex: IOException) {
                Log.e(TAG, "$label submit failed", ex)
                DeliveryResult.Transient(ex.message ?: "network")
            } catch (ex: Exception) {
                Log.e(TAG, "$label submit failed", ex)
                DeliveryResult.Permanent(ex.message ?: ex.javaClass.simpleName)
            }
        }

    private fun classify(code: Int, body: String): DeliveryResult = when {
        code == 408 || code == 429 || code in 500..599 ->
            DeliveryResult.Transient("HTTP $code: $body")
        else -> DeliveryResult.Permanent("HTTP $code: $body")
    }

    private fun parseDurationMs(text: String?): Long {
        if (text == null) return 0L
        val parts = text.split(":")
        if (parts.size != 2) return 0L
        val minutes = parts[0].toLongOrNull() ?: return 0L
        val seconds = parts[1].toLongOrNull() ?: return 0L
        return (minutes * 60 + seconds) * 1000
    }
}
