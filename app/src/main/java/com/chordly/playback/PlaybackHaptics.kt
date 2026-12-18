package com.chordly.playback

import com.chordly.ui.haptics.Haptic

internal enum class PlaybackHapticEvent { PLAY, PAUSE, TRACK_CHANGE }

internal enum class PlaybackHapticCause { MANUAL, AUTO, REMOTE, QUALITY_SWAP }

internal object PlaybackHapticsPolicy {
    fun hapticFor(
        event: PlaybackHapticEvent,
        cause: PlaybackHapticCause,
        enabled: Boolean,
    ): Haptic? {
        if (!enabled || cause != PlaybackHapticCause.MANUAL) return null
        return when (event) {
            PlaybackHapticEvent.PLAY -> Haptic.Resume
            PlaybackHapticEvent.PAUSE -> Haptic.Pause
            PlaybackHapticEvent.TRACK_CHANGE -> Haptic.TrackChange
        }
    }
}
