package com.chordly.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitCoverLayoutTest {
    @Test
    fun `4_3 applies to still covers and portrait clips but not landscape clips`() {
        assertTrue(shouldUsePortraitCover(true, true, false, clipMounted = false, clipPortrait = false))
        assertTrue(shouldUsePortraitCover(true, true, false, clipMounted = true, clipPortrait = true))
        assertFalse(shouldUsePortraitCover(true, true, false, clipMounted = true, clipPortrait = false))
    }

    @Test
    fun `4_3 is ignored when off, outside the hero, or in video mode`() {
        assertFalse(shouldUsePortraitCover(false, true, false, clipMounted = false, clipPortrait = false))
        assertFalse(shouldUsePortraitCover(true, false, false, clipMounted = false, clipPortrait = false))
        assertFalse(shouldUsePortraitCover(true, true, true, clipMounted = false, clipPortrait = false))
    }

    @Test
    fun `portrait cover eases from the banner to the 4_3 height`() {
        assertEquals(0f, portraitCoverBottomPxFor(0f, 300f, 1000f, 300f), 0f)
        assertEquals(350f, portraitCoverBottomPxFor(0.5f, 300f, 1000f, 300f), 0f)
        assertEquals(400f, portraitCoverBottomPxFor(1f, 300f, 1000f, 300f), 0f)
    }

    @Test
    fun `portrait cover clamps to the player height and never falls below the banner`() {
        assertEquals(1000f, portraitCoverBottomPxFor(1f, 900f, 1000f, 300f), 0f)
        assertEquals(500f, portraitCoverBottomPxFor(0.5f, 300f, 1000f, 500f), 0f)
        assertEquals(0f, portraitCoverBottomPxFor(1f, 0f, 1000f, 300f), 0f)
    }
}
