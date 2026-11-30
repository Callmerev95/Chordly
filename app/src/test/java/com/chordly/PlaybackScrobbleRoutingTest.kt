package com.chordly

import com.chordly.data.model.Song
import com.chordly.data.scrobbling.InMemoryScrobbleStorage
import com.chordly.data.scrobbling.LastFM
import com.chordly.data.scrobbling.ScrobbleManager
import com.chordly.data.scrobbling.ScrobbleOutbox
import com.chordly.data.settings.AppSettings
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlaybackScrobbleRoutingTest {

    private lateinit var previous: LastFM.RuntimeConfig

    private fun song(id: String) = Song(
        videoId = id,
        title = "track $id",
        artist = "artist",
        thumbnailUrl = null,
        durationText = "3:00",
        albumName = "album",
    )

    @Before
    fun setUp() {
        previous = LastFM.currentConfig()
        LastFM.configure(
            endpoint = LastFM.DEFAULT_API_ENDPOINT,
            apiKey = "key",
            secret = "secret",
            sessionKey = "session",
        )
        AppSettings.lastfmEnabled.value = true
        AppSettings.lastfmScrobbleEnabled.value = true
        AppSettings.lastfmNowPlaying.value = false
    }

    @After
    fun tearDown() {
        LastFM.configure(
            endpoint = previous.endpoint,
            apiKey = previous.apiKey,
            secret = previous.secret,
            sessionKey = previous.sessionKey,
        )
        AppSettings.lastfmEnabled.value = false
        AppSettings.lastfmScrobbleEnabled.value = false
        AppSettings.lastfmNowPlaying.value = false
    }

    @Test
    fun `a due listen is queued without a network call from playback`() = runTest {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val manager = ScrobbleManager(
            scope = this,
            minSongDuration = 0,
            scrobbleDelayPercent = 0f,
            scrobbleDelaySeconds = 0,
            outbox = outbox,
            clock = { 1_700_000_000_000L },
        )
        manager.useNowPlaying = false

        manager.onSongStart(song("a"), durationMs = 180_000)

        assertEquals(listOf("lastfm|1700000000|${ScrobbleOutbox.fingerprint("session")}"), outbox.ids())
    }

    @Test
    fun `a disabled provider is never asked to queue`() = runTest {
        AppSettings.lastfmEnabled.value = false
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val manager = ScrobbleManager(
            scope = this,
            minSongDuration = 0,
            scrobbleDelayPercent = 0f,
            scrobbleDelaySeconds = 0,
            outbox = outbox,
        )
        manager.useNowPlaying = false

        manager.onSongStart(song("a"), durationMs = 180_000)

        assertTrue(outbox.isEmpty())
    }

    @Test
    fun `a missing session never queues`() = runTest {
        LastFM.configure(
            endpoint = LastFM.DEFAULT_API_ENDPOINT,
            apiKey = "key",
            secret = "secret",
            sessionKey = "",
        )
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val manager = ScrobbleManager(
            scope = this,
            minSongDuration = 0,
            scrobbleDelayPercent = 0f,
            scrobbleDelaySeconds = 0,
            outbox = outbox,
        )
        manager.useNowPlaying = false

        manager.onSongStart(song("a"), durationMs = 180_000)

        assertTrue(outbox.isEmpty())
    }
}
