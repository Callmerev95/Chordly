package com.chordly.playback.audio.bitperfect.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class UsbVolumeIdentityTest {
    @Test
    fun serialIdentityIsStableAndNamespaced() {
        assertEquals("serial:DAC-123", UsbVolumeIdentity.stableKey("DAC-123"))
        assertEquals("serial:DAC-123", UsbVolumeIdentity.stableKey(" DAC-123 "))
    }

    @Test
    fun missingSerialNeverFallsBackToModelIdentity() {
        assertNull(UsbVolumeIdentity.stableKey(null))
        assertNull(UsbVolumeIdentity.stableKey("  "))
    }

    @Test
    fun aStoredDacLevelSurvivesThePreferenceRename() {
        val legacy = mapOf("db:serial:DAC-123" to 12.5f, "unrelated" to "keep")
        val current = mutableMapOf<String, Float>()

        val copied = UsbVolumeIdentity.migrate(legacy, current.keys) { key, db -> current[key] = db }

        assertEquals(1, copied)
        assertEquals(12.5f, current["db:serial:DAC-123"])
        assertFalse(current.containsKey("unrelated"))
    }

    @Test
    fun anAlreadyMigratedLevelWinsOverTheLegacyOne() {
        val legacy = mapOf("db:serial:DAC-123" to 1f)
        val current = mutableMapOf("db:serial:DAC-123" to 9f)

        val copied = UsbVolumeIdentity.migrate(legacy, current.keys) { key, db -> current[key] = db }

        assertEquals(0, copied)
        assertEquals(9f, current["db:serial:DAC-123"])
    }
}
