package com.chordly.playback.audio.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothAutoPlayTest {

    private fun bt(id: Int) = BluetoothAutoPlayGate.Device(id = id, isSink = true, isBluetooth = true)
    private fun wired(id: Int) = BluetoothAutoPlayGate.Device(id = id, isSink = true, isBluetooth = false)
    private fun source(id: Int) = BluetoothAutoPlayGate.Device(id = id, isSink = false, isBluetooth = true)

    private fun decide(
        gate: BluetoothAutoPlayGate = BluetoothAutoPlayGate(),
        devices: List<BluetoothAutoPlayGate.Device> = listOf(bt(1)),
        settingEnabled: Boolean = true,
        manuallyPaused: Boolean = false,
        controlsLocked: Boolean = false,
        inParty: Boolean = false,
        hasCurrentItem: Boolean = true,
        isPlaying: Boolean = false,
        playbackEnded: Boolean = false,
    ) = gate.onAdded(
        devices = devices,
        settingEnabled = settingEnabled,
        manuallyPaused = manuallyPaused,
        controlsLocked = controlsLocked,
        inParty = inParty,
        hasCurrentItem = hasCurrentItem,
        isPlaying = isPlaying,
        playbackEnded = playbackEnded,
    )

    @Test
    fun `a fresh Bluetooth sink plays when the setting is on`() {
        assertEquals(BluetoothAutoPlayGate.Decision.PLAY, decide())
    }

    @Test
    fun `setting off does not play`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(settingEnabled = false))
    }

    @Test
    fun `a sink already connected before the callback is not treated as new`() {
        val gate = BluetoothAutoPlayGate()
        gate.seed(listOf(bt(1)))
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(gate, listOf(bt(1))))
    }

    @Test
    fun `repeated add for the same sink fires once`() {
        val gate = BluetoothAutoPlayGate()
        assertEquals(BluetoothAutoPlayGate.Decision.PLAY, decide(gate, listOf(bt(1))))
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(gate, listOf(bt(1))))
    }

    @Test
    fun `disconnect then reconnect fires again`() {
        val gate = BluetoothAutoPlayGate()
        assertEquals(BluetoothAutoPlayGate.Decision.PLAY, decide(gate, listOf(bt(1))))
        gate.onRemoved(listOf(bt(1)))
        assertEquals(BluetoothAutoPlayGate.Decision.PLAY, decide(gate, listOf(bt(1))))
    }

    @Test
    fun `manual pause blocks auto-play`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(manuallyPaused = true))
    }

    @Test
    fun `party controls locked blocks auto-play`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(controlsLocked = true))
    }

    @Test
    fun `being in a party blocks local auto-play without touching party guards`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(inParty = true))
    }

    @Test
    fun `wired or non-sink devices never trigger`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(devices = listOf(wired(1), source(2))))
    }

    @Test
    fun `no item, already playing, or ended queue does not trigger`() {
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(hasCurrentItem = false))
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(isPlaying = true))
        assertEquals(BluetoothAutoPlayGate.Decision.NONE, decide(playbackEnded = true))
    }
}
