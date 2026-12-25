package com.chordly.ui.components

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SantaCapSeasonTest {

    @Test
    fun santaCapIsWornFromDecemberThroughSixthJanuary() {
        assertTrue(isHolidaySeason(LocalDate.of(2026, 12, 1)))
        assertTrue(isHolidaySeason(LocalDate.of(2026, 12, 31)))
        assertTrue(isHolidaySeason(LocalDate.of(2027, 1, 1)))
        assertTrue(isHolidaySeason(LocalDate.of(2027, 1, 6)))
    }

    @Test
    fun santaCapIsOffOutsideTheSeason() {
        assertFalse(isHolidaySeason(LocalDate.of(2026, 11, 30)))
        assertFalse(isHolidaySeason(LocalDate.of(2027, 1, 7)))
        assertFalse(isHolidaySeason(LocalDate.of(2026, 6, 15)))
    }
}
