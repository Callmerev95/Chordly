package com.chordly.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicVideoCapTest {
    @Test
    fun `mini player is always capped at 144p`() {
        assertEquals(144, musicVideoCap(held = null, metered = false, stepDown = false, miniOnly = true))
        assertEquals(144, musicVideoCap(held = 1080, metered = false, stepDown = false, miniOnly = true))
        assertEquals(144, musicVideoCap(held = null, metered = true, stepDown = true, miniOnly = true))
    }

    @Test
    fun `full player keeps automatic, metered and held caps`() {
        assertEquals(1080, musicVideoCap(held = null, metered = false, stepDown = false, miniOnly = false))
        assertEquals(480, musicVideoCap(held = null, metered = true, stepDown = false, miniOnly = false))
        assertEquals(720, musicVideoCap(held = 720, metered = false, stepDown = false, miniOnly = false))
        assertEquals(1080, musicVideoCap(held = 1440, metered = false, stepDown = true, miniOnly = false))
    }

    @Test
    fun `reload happens on video change or mini to full tier change`() {
        assertFalse(musicVideoNeedsReload("v1", true, "v1", true))
        assertTrue(musicVideoNeedsReload("v1", true, "v1", false))
        assertTrue(musicVideoNeedsReload("v1", false, "v2", false))
        assertTrue(musicVideoNeedsReload(null, null, "v1", true))
    }
}
