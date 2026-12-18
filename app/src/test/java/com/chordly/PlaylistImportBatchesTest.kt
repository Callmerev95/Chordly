package com.chordly

import com.chordly.ui.playlistImportBatches
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistImportBatchesTest {
    @Test
    fun aVideoMatchedTwiceIsSentOnce() {
        // Two Spotify tracks matched to "v7": sent as-is, the second batch
        // repeats a video the first already put in the playlist.
        val ids = (1..50).map { "v$it" } + "v7" + listOf("x", "y")
        val batches = playlistImportBatches(ids)
        val expected = (1..50).map { "v$it" } + listOf("x", "y")
        assertEquals(listOf(50, 2), batches.map { it.size })
        assertEquals(expected, batches.flatten())
        assertEquals(52, batches.sumOf { it.size })
    }

    @Test
    fun batchesHoldFiftyAtMost() {
        val ids = (1..120).map { "v$it" }
        val batches = playlistImportBatches(ids)
        assertEquals(listOf(50, 50, 20), batches.map { it.size })
        assertEquals(3, batches.size)
        assertEquals(120, batches.sumOf { it.size })
        assertEquals(ids, batches.flatten())
    }
}
