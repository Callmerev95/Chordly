package com.chordly.ui.lockscreen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockScreenPolicyTest {

    @Test
    fun `overlay permission is required from Android 10`() {
        assertFalse(LockScreenAccessPolicy.overlayRequired(28))
        assertTrue(LockScreenAccessPolicy.overlayRequired(29))
        assertTrue(LockScreenAccessPolicy.overlayRequired(36))
    }

    @Test
    fun `MIUI family is detected by maker and system property`() {
        assertTrue(LockScreenAccessPolicy.isMiui("Xiaomi", null))
        assertTrue(LockScreenAccessPolicy.isMiui("Redmi", null))
        assertTrue(LockScreenAccessPolicy.isMiui("POCO", null))
        assertTrue(LockScreenAccessPolicy.isMiui("Samsung", "V816"))
        assertFalse(LockScreenAccessPolicy.isMiui("Samsung", null))
    }

    @Test
    fun `MIUI gates require both private app ops and do not apply elsewhere`() {
        assertTrue(LockScreenAccessPolicy.miuiGatesAllowed(false, false, false))
        assertTrue(LockScreenAccessPolicy.miuiGatesAllowed(true, true, true))
        assertFalse(LockScreenAccessPolicy.miuiGatesAllowed(true, true, false))
        assertFalse(LockScreenAccessPolicy.miuiGatesAllowed(true, false, true))
    }

    @Test
    fun `access is granted only with overlay and MIUI gates`() {
        assertTrue(LockScreenAccessPolicy.granted(true, true))
        assertFalse(LockScreenAccessPolicy.granted(false, true))
        assertFalse(LockScreenAccessPolicy.granted(true, false))
    }

    @Test
    fun `next missing access opens overlay first then MIUI then stops`() {
        assertEquals(LockScreenAccessStep.OVERLAY, LockScreenAccessPolicy.nextMissing(false, false))
        assertEquals(LockScreenAccessStep.OVERLAY, LockScreenAccessPolicy.nextMissing(false, true))
        assertEquals(LockScreenAccessStep.MIUI, LockScreenAccessPolicy.nextMissing(true, false))
        assertEquals(LockScreenAccessStep.NONE, LockScreenAccessPolicy.nextMissing(true, true))
    }

    @Test
    fun `controller only wants the player while playing enabled and permitted`() {
        assertTrue(LockScreenControllerPolicy.wanted(true, true, true))
        assertFalse(LockScreenControllerPolicy.wanted(false, true, true))
        assertFalse(LockScreenControllerPolicy.wanted(true, false, true))
        assertFalse(LockScreenControllerPolicy.wanted(true, true, false))
    }

    @Test
    fun `screen off shows only while playing and wanted`() {
        assertTrue(LockScreenControllerPolicy.showOnScreenOff(true, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOff(false, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOff(true, false))
    }

    @Test
    fun `screen on requires a locked keyguard and respects dismissal`() {
        assertTrue(LockScreenControllerPolicy.showOnScreenOn(true, false, false, true, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOn(true, true, false, true, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOn(true, false, true, true, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOn(true, false, false, true, false))
        assertFalse(LockScreenControllerPolicy.showOnScreenOn(false, false, false, true, true))
        assertFalse(LockScreenControllerPolicy.showOnScreenOn(true, false, false, false, true))
    }
}
