package com.chordly.playback

import com.chordly.data.model.QueueTier
import com.chordly.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChristmasProgressTest {

    private fun song(id: String) = Song(
        videoId = id,
        title = id,
        artist = "artist",
        thumbnailUrl = null,
    )

    @Test
    fun onlyContextItemsFromTheOrderedPlaylistAdvanceProgress() {
        val ordered = ChristmasProgress.PLAYLISTS.first { !it.shuffle }.browseId
        val shuffled = ChristmasProgress.PLAYLISTS.first { it.shuffle }.browseId

        assertEquals(ordered, ChristmasProgress.progressPlaylistId(QueueTier.CONTEXT, ordered, "track"))
        assertNull(ChristmasProgress.progressPlaylistId(QueueTier.USER_QUEUE, ordered, "track"))
        assertNull(ChristmasProgress.progressPlaylistId(QueueTier.AUTOPLAY, ordered, "track"))
        assertNull(ChristmasProgress.progressPlaylistId(QueueTier.CONTEXT, shuffled, "track"))
        assertNull(ChristmasProgress.progressPlaylistId(QueueTier.CONTEXT, null, "track"))
        assertNull(ChristmasProgress.progressPlaylistId(QueueTier.CONTEXT, ordered, " "))
    }

    @Test
    fun resumeStartsAfterTheLastPlayedTrackAndWrapsToTheFront() {
        val songs = listOf(song("one"), song("two"), song("three"))

        assertEquals(
            listOf("two", "three", "one"),
            ChristmasProgress.resumeOrder(songs, "one").map { it.videoId },
        )
        assertEquals(
            listOf("one", "two", "three"),
            ChristmasProgress.resumeOrder(songs, null).map { it.videoId },
        )
        assertEquals(
            listOf("one", "two", "three"),
            ChristmasProgress.resumeOrder(songs, "three").map { it.videoId },
        )
        assertEquals(
            listOf("one", "two", "three"),
            ChristmasProgress.resumeOrder(songs, "missing").map { it.videoId },
        )
    }

    @Test
    fun orderedPlaylistsComeBeforeTheShuffledFallback() {
        assertEquals(2, ChristmasProgress.PLAYLISTS.size)
        assertEquals(false, ChristmasProgress.PLAYLISTS.first().shuffle)
        assertEquals(true, ChristmasProgress.PLAYLISTS.last().shuffle)
        assertEquals(
            setOf(ChristmasProgress.PLAYLISTS.first().browseId),
            ChristmasProgress.orderedPlaylistIds(),
        )
    }
}
