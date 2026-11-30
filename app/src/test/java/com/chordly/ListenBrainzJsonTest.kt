package com.chordly

import com.chordly.data.model.Song
import com.chordly.data.scrobbling.InMemoryScrobbleStorage
import com.chordly.data.scrobbling.ListenBrainzManager
import com.chordly.data.scrobbling.ScrobbleEntry
import com.chordly.data.scrobbling.ScrobbleOutbox
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenBrainzJsonTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `control characters and a surrogate pair round-trip through the encoder`() {
        val text = "quote\" slash\\ tab\t back\u0008 form\u000C nul\u0000 ctrl\u001F emoji\uD83D\uDE00"
        val decoded = json.decodeFromString<String>("\"${ListenBrainzManager.escapeJson(text)}\"")
        assertEquals(text, decoded)
    }

    @Test
    fun `a finished listen keeps the original text after decoding`() {
        val artist = "A\u0000B\u001F\u0008\u000C\uD83D\uDE00"
        val track = "T\u0001\\\""
        val entry = ScrobbleEntry.listenBrainz(
            fingerprint = "fp",
            startMs = 1_700_000_000_000,
            endMs = 1_700_000_060_000,
            artist = artist,
            track = track,
            album = "Album",
            durationMs = 60_000,
        )

        val parsed = json.decodeFromString<kotlinx.serialization.json.JsonObject>(
            ListenBrainzManager.buildFinishedBody(entry),
        )
        val listen = parsed.getValue("payload").jsonArray[0].jsonObject
        val metadata = listen.getValue("track_metadata").jsonObject
        assertEquals("single", parsed.getValue("listen_type").jsonPrimitive.content)
        assertEquals(artist, metadata.getValue("artist_name").jsonPrimitive.content)
        assertEquals(track, metadata.getValue("track_name").jsonPrimitive.content)
        assertEquals(1_700_000_000L, listen.getValue("listened_at").jsonPrimitive.long)
    }

    @Test
    fun `finished listens are queued and invented timestamps are clamped`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val song = Song(
            videoId = "id",
            title = "track",
            artist = "artist",
            thumbnailUrl = null,
            durationText = "3:00",
            albumName = "album",
        )

        val queued = ListenBrainzManager.queueFinished(
            token = "token",
            song = song,
            startMs = 1_000L,
            endMs = 2_000L,
            durationMsOverride = 180_000,
            outbox = outbox,
        )

        assertTrue(queued)
        val entry = outbox.due(Long.MAX_VALUE).single()
        assertTrue(entry.timestamp >= ScrobbleEntry.MIN_LISTEN_TIMESTAMP)
        assertEquals(1_000L, entry.startMs)
        assertEquals(2_000L, entry.endMs)
        assertEquals(180_000L, entry.durationMs)
    }
}
