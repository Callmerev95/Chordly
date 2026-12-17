package com.chordly.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueBadgeTest {
    @Test
    fun `repeat one wins over shuffle and repeat all`() {
        assertEquals(QueueBadgeKind.REPEAT_ONE, queueBadgeKind(RepeatModes.ONE, shuffleEnabled = true))
        assertEquals(QueueBadgeKind.REPEAT_ONE, queueBadgeKind(RepeatModes.ONE, shuffleEnabled = false))
    }

    @Test
    fun `shuffle wins over repeat all, and repeat all shows alone`() {
        assertEquals(QueueBadgeKind.SHUFFLE, queueBadgeKind(RepeatModes.ALL, shuffleEnabled = true))
        assertEquals(QueueBadgeKind.REPEAT_ALL, queueBadgeKind(RepeatModes.ALL, shuffleEnabled = false))
        assertEquals(QueueBadgeKind.SHUFFLE, queueBadgeKind(RepeatModes.OFF, shuffleEnabled = true))
    }

    @Test
    fun `no badge is shown when both modes are off or the queue is open`() {
        assertNull(queueBadgeKind(RepeatModes.OFF, shuffleEnabled = false))
        assertFalse(queueBadgeVisible(queueOpen = true, RepeatModes.ONE, shuffleEnabled = true))
        assertFalse(queueBadgeVisible(queueOpen = true, RepeatModes.ALL, shuffleEnabled = false))
        assertTrue(queueBadgeVisible(queueOpen = false, RepeatModes.ALL, shuffleEnabled = false))
    }
}
