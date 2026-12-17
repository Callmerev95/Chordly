package com.chordly.ui.screens

import com.chordly.data.model.TopPickMood
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class HomeBehaviorTest {

    @Test
    fun speedDialMatchesTheShelvesItCanDrawFrom() {
        assertTrue(isSpeedDialSource("Speed dial"))
        assertTrue(isSpeedDialSource("  Listen again  "))
        assertTrue(isSpeedDialSource("Panggilan cepat"))
        assertFalse(isSpeedDialSource("Quick picks"))
        assertFalse(isSpeedDialSource("Listen again later"))
    }

    @Test
    fun moodOrderIsDeterministicAndAContainsEveryCoreMood() {
        val first = shuffledCoreMoods(42)
        assertEquals(first, shuffledCoreMoods(42))
        assertEquals(TopPickMood.entries.filter { it.isCoreMood }.toSet(), first.toSet())
        assertNotEquals(first, shuffledCoreMoods(7))
    }
}
