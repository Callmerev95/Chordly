package com.chordly.playback

import com.chordly.ui.haptics.Haptic
import com.chordly.ui.haptics.HapticsSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackHapticsTest {

    @After
    fun tearDown() {
        HapticsSettings.enabled = true
    }

    @Test
    fun `manual play pause and track change have haptics`() {
        assertEquals(
            Haptic.Resume,
            PlaybackHapticsPolicy.hapticFor(PlaybackHapticEvent.PLAY, PlaybackHapticCause.MANUAL, true),
        )
        assertEquals(
            Haptic.Pause,
            PlaybackHapticsPolicy.hapticFor(PlaybackHapticEvent.PAUSE, PlaybackHapticCause.MANUAL, true),
        )
        assertEquals(
            Haptic.TrackChange,
            PlaybackHapticsPolicy.hapticFor(PlaybackHapticEvent.TRACK_CHANGE, PlaybackHapticCause.MANUAL, true),
        )
    }

    @Test
    fun `switch off makes every playback haptic null`() {
        HapticsSettings.enabled = false
        for (event in PlaybackHapticEvent.entries) {
            assertNull(PlaybackHapticsPolicy.hapticFor(event, PlaybackHapticCause.MANUAL, false))
        }
    }

    @Test
    fun `automatic remote and quality swap changes never buzz`() {
        for (cause in listOf(
            PlaybackHapticCause.AUTO,
            PlaybackHapticCause.REMOTE,
            PlaybackHapticCause.QUALITY_SWAP,
        )) {
            for (event in PlaybackHapticEvent.entries) {
                assertNull(PlaybackHapticsPolicy.hapticFor(event, cause, true))
            }
        }
    }
}
