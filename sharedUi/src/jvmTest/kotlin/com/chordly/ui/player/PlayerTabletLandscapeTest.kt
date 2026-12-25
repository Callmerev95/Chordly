package com.chordly.ui.player

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.chordly.data.settings.PlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTabletLandscapeTest {
    @Test
    fun `full bleed is available on phones and tablets but not mid-size windows`() {
        assertTrue(fullBleedArtworkAvailable(400.dp))
        assertTrue(fullBleedArtworkAvailable(700.dp))
        assertTrue(fullBleedArtworkAvailable(900.dp))
        assertFalse(fullBleedArtworkAvailable(650.dp))
    }

    @Test
    fun `tablet hero applies to upright full bleed only and never video`() {
        assertTrue(shouldUseTabletHeroBackdrop(true, false, sideways = false, windowWidth = 800.dp))
        assertFalse(shouldUseTabletHeroBackdrop(true, false, sideways = true, windowWidth = 800.dp))
        assertFalse(shouldUseTabletHeroBackdrop(true, true, sideways = false, windowWidth = 800.dp))
        assertFalse(shouldUseTabletHeroBackdrop(false, false, sideways = false, windowWidth = 800.dp))
        assertFalse(shouldUseTabletHeroBackdrop(true, false, sideways = false, windowWidth = 600.dp))
    }

    @Test
    fun `landscape full bleed follows the switch and skips video`() {
        assertTrue(shouldUseLandscapeFullBleed(fullBleedArt = true, videoMode = false))
        assertFalse(shouldUseLandscapeFullBleed(fullBleedArt = true, videoMode = true))
        assertFalse(shouldUseLandscapeFullBleed(fullBleedArt = false, videoMode = false))
    }

    @Test
    fun `legacy mesh owns every landscape and tablet pane`() {
        assertTrue(shouldUseLandscapeLegacyBackdrop(PlayerTheme.LEGACY))
        assertFalse(shouldUseLandscapeLegacyBackdrop(PlayerTheme.DEFAULT))
        assertFalse(shouldUseTabletArtworkBackdrop(800.dp, heroMode = false, playerTheme = PlayerTheme.LEGACY))
        assertTrue(shouldUseTabletArtworkBackdrop(800.dp, heroMode = false, playerTheme = PlayerTheme.DEFAULT))
        assertFalse(shouldUseTabletArtworkBackdrop(800.dp, heroMode = true, playerTheme = PlayerTheme.DEFAULT))
        assertFalse(shouldUseTabletArtworkBackdrop(500.dp, heroMode = false, playerTheme = PlayerTheme.DEFAULT))
    }

    @Test
    fun `live mesh cadence falls back for legacy and reduce animation`() {
        assertEquals(100L, meshRefreshMsFor(PlayerTheme.DEFAULT, reduceAnimation = false))
        assertEquals(3_000L, meshRefreshMsFor(PlayerTheme.DEFAULT, reduceAnimation = true))
        assertEquals(3_000L, meshRefreshMsFor(PlayerTheme.LEGACY, reduceAnimation = false))
        assertNull(meshRefreshMsFor(PlayerTheme.SIMPLE, reduceAnimation = false))
    }

    @Test
    fun `full bleed dock takes the largest centre square`() {
        assertEquals(
            Rect(200f, 0f, 800f, 600f),
            landscapeDockCrop(width = 1000f, height = 600f, fullBleed = true),
        )
        assertEquals(
            Rect(0f, 200f, 600f, 800f),
            landscapeDockCrop(width = 600f, height = 1000f, fullBleed = true),
        )
        assertEquals(
            Rect(0f, 0f, 400f, 300f),
            landscapeDockCrop(width = 400f, height = 300f, fullBleed = false),
        )
    }

    @Test
    fun `mesh pixels blend mid fade and clamp amounts`() {
        assertEquals(0xFF808080.toInt(), blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.5f))
        assertEquals(0xFF000000.toInt(), blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), -1f))
        assertEquals(0xFFFFFFFF.toInt(), blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 2f))
    }
}
