package com.chordly.playback

import com.chordly.data.model.Song
import com.chordly.data.settings.AppSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MusicOnlyPlaybackTest {

    private fun song(id: String, video: Boolean = false) =
        Song(videoId = id, title = id, artist = "Artist", thumbnailUrl = null, isVideo = video)

    @Before
    fun setUp() {
        AppSettings.preferMusicOnly.value = false
        MusicOnlyPlayback.reset()
    }

    @After
    fun tearDown() {
        AppSettings.preferMusicOnly.value = false
        MusicOnlyPlayback.reset()
    }

    @Test
    fun `fastest addon answer wins when it resolves first`() = runBlocking {
        val addonGate = CompletableDeferred<Song?>()
        val youtubeGate = CompletableDeferred<Song?>()
        val pending = async {
            MusicOnlyPlayback.fastestAudio(
                videoId = "video",
                youtube = { youtubeGate.await() },
                addon = { addonGate.await() },
            )
        }
        addonGate.complete(song("addon"))
        val result = pending.await()

        assertEquals("addon", result?.videoId)
        youtubeGate.cancel()
    }

    @Test
    fun `youtube answer wins when the addon misses the preference window`() = runBlocking {
        val result = MusicOnlyPlayback.fastestAudio(
            videoId = "video",
            youtube = { song("youtube") },
            addon = {
                delay(250)
                song("addon")
            },
            preferenceWindowMs = 25,
        )

        assertEquals("youtube", result?.videoId)
    }

    @Test
    fun `addon answer inside the preference window still wins`() = runBlocking {
        val result = MusicOnlyPlayback.fastestAudio(
            videoId = "video",
            youtube = { song("youtube") },
            addon = {
                delay(10)
                song("addon")
            },
            preferenceWindowMs = 500,
        )

        assertEquals("addon", result?.videoId)
    }

    @Test
    fun `empty addon answer falls through to youtube`() = runBlocking {
        val result = MusicOnlyPlayback.fastestAudio(
            videoId = "video",
            youtube = { song("youtube") },
            addon = { null },
        )

        assertEquals("youtube", result?.videoId)
    }

    @Test
    fun `youtube video row falls through to the only audio answer left`() = runBlocking {
        val result = MusicOnlyPlayback.fastestAudio(
            videoId = "video",
            youtube = { song("video", video = true) },
            addon = {
                delay(10)
                song("addon")
            },
        )

        assertEquals("addon", result?.videoId)
    }

    @Test
    fun `no audio answer settles on the original video picture`() = runBlocking {
        val result = MusicOnlyPlayback.fastestAudio(
            videoId = "video",
            youtube = { null },
            addon = { null },
        )
        assertNull(result)

        AppSettings.preferMusicOnly.value = true
        MusicOnlyPlayback.reset()
        assertFalse(MusicOnlyPlayback.showsPicture("video"))
        MusicOnlyPlayback.settle("video")
        assertTrue(MusicOnlyPlayback.showsPicture("video"))
    }
}
