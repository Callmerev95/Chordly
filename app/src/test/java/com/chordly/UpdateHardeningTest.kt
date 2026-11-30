package com.chordly

import com.chordly.data.DownloadPollStatus
import com.chordly.data.DownloadPollVerdict
import com.chordly.data.UpdateDownloadGuard
import com.chordly.data.UPDATE_RECHECK_INTERVAL_MS
import com.chordly.data.downloadFailureMessage
import com.chordly.data.shouldRecheckUpdate
import com.chordly.data.updateCheckRetryDelay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateHardeningTest {

    @Test
    fun runningStallsAfterSixtySecondsWithoutProgress() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Running, 100L, 0L),
        )
        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Running, 100L, 59_999L),
        )
        assertEquals(
            DownloadPollVerdict.Stalled,
            guard.onActiveStatus(DownloadPollStatus.Running, 100L, 60_000L),
        )
    }

    @Test
    fun pausedLongerThanStallWindowIsNotAStall() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Paused, 0L, 0L),
        )
        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Paused, 0L, 600_000L),
        )
    }

    @Test
    fun pendingDoesNotStall() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Pending, 0L, 0L),
        )
        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Pending, 0L, 120_000L),
        )
    }

    @Test
    fun changingStatusResetsTheStallWindow() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Running, 0L, 0L),
        )
        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Paused, 0L, 50_000L),
        )
        assertEquals(
            DownloadPollVerdict.Continue,
            guard.onActiveStatus(DownloadPollStatus.Running, 0L, 100_000L),
        )
    }

    @Test
    fun thirdMissingRowPollWins() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertEquals(DownloadPollVerdict.Continue, guard.onMissingRow(0L))
        assertEquals(DownloadPollVerdict.Continue, guard.onMissingRow(500L))
        assertEquals(DownloadPollVerdict.RowMissing, guard.onMissingRow(1_000L))
    }

    @Test
    fun totalTimeoutWinsAfterFifteenMinutes() {
        val guard = UpdateDownloadGuard(startedAtMillis = 0L)

        assertNull(guard.timeout(899_999L))
        assertEquals(DownloadPollVerdict.TimedOut, guard.timeout(900_000L))
        assertEquals(
            DownloadPollVerdict.TimedOut,
            guard.onActiveStatus(DownloadPollStatus.Running, 100L, 900_000L),
        )
    }

    @Test
    fun transientFailuresRetryOnlyTwice() {
        assertEquals(1_000L, updateCheckRetryDelay(0, 403))
        assertEquals(3_000L, updateCheckRetryDelay(1, 403))
        assertNull(updateCheckRetryDelay(2, 403))
        assertEquals(1_000L, updateCheckRetryDelay(0, 500))
        assertEquals(1_000L, updateCheckRetryDelay(0, null))
        assertEquals(3_000L, updateCheckRetryDelay(1, 503))
    }

    @Test
    fun permanentFailuresNeverRetry() {
        assertNull(updateCheckRetryDelay(0, 404))
        assertNull(updateCheckRetryDelay(0, 200))
        assertNull(updateCheckRetryDelay(0, 401))
    }

    @Test
    fun recheckWaitsSixHours() {
        val now = 10_000_000_000L

        assertFalse(shouldRecheckUpdate(now - UPDATE_RECHECK_INTERVAL_MS + 1, now))
        assertTrue(shouldRecheckUpdate(now - UPDATE_RECHECK_INTERVAL_MS, now))
        assertTrue(shouldRecheckUpdate(0L, now))
    }

    @Test
    fun downloadReasonsAreHumanReadable() {
        assertTrue(downloadFailureMessage(1006).contains("Penyimpanan"))
        assertTrue(downloadFailureMessage(403).contains("HTTP 403"))
        assertTrue(downloadFailureMessage(500).contains("HTTP 500"))
        assertEquals("Unduhan gagal. Coba lagi.", downloadFailureMessage(0))
    }
}
