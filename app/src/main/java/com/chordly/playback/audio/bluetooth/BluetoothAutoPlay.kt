package com.chordly.playback.audio.bluetooth

/**
 * Decides whether connecting a Bluetooth audio sink should resume playback.
 *
 * The gate remembers every sink already connected when the service started,
 * because the platform reports those as "added" when the callback registers.
 * It also remembers sinks seen through the callback, so a repeat broadcast for
 * the same device never starts playback twice.
 */
internal class BluetoothAutoPlayGate {

    data class Device(
        val id: Int,
        val isSink: Boolean,
        val isBluetooth: Boolean,
    )

    enum class Decision { NONE, PLAY }

    private val known = HashSet<Int>()

    fun seed(devices: Collection<Device>) {
        devices.filter(::isBluetoothAudioSink).mapTo(known) { it.id }
    }

    fun onRemoved(devices: Collection<Device>) {
        devices.forEach { known.remove(it.id) }
    }

    fun onAdded(
        devices: Collection<Device>,
        settingEnabled: Boolean,
        manuallyPaused: Boolean,
        controlsLocked: Boolean,
        inParty: Boolean,
        hasCurrentItem: Boolean,
        isPlaying: Boolean,
        playbackEnded: Boolean,
    ): Decision {
        val fresh = devices.filter(::isBluetoothAudioSink).filter { known.add(it.id) }
        if (fresh.isEmpty()) return Decision.NONE
        if (!settingEnabled || manuallyPaused || controlsLocked || inParty) return Decision.NONE
        if (!hasCurrentItem || isPlaying || playbackEnded) return Decision.NONE
        return Decision.PLAY
    }

    private fun isBluetoothAudioSink(device: Device): Boolean =
        device.isSink && device.isBluetooth
}
