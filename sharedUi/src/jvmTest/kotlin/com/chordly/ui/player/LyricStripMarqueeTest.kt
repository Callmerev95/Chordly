package com.chordly.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricStripMarqueeTest {
    @Test
    fun amountHoldsAtBothEnds() {
        assertEquals(0f, stripScrollAmount(0L, 0L, 10_000L))
        assertEquals(0f, stripScrollAmount(1_200L, 0L, 10_000L))
        assertEquals(1f, stripScrollAmount(8_200L, 0L, 10_000L))
        assertEquals(1f, stripScrollAmount(10_000L, 0L, 10_000L))
    }

    @Test
    fun amountIsMonotonicAcrossWindow() {
        var previous = -1f
        for (position in 0L..10_000L step 100L) {
            val amount = stripScrollAmount(position, 0L, 10_000L)
            assertTrue(amount >= previous, "amount went backwards at $position")
            assertTrue(amount in 0f..1f)
            previous = amount
        }
    }

    @Test
    fun invalidWindowStaysAtZero() {
        assertEquals(0f, stripScrollAmount(5_000L, 10_000L, 10_000L))
        assertEquals(0f, stripScrollAmount(5_000L, 10_000L, 5_000L))
    }
}
