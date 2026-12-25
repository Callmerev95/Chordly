package com.chordly.playback.karaoke

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KaraokeDeviceTest {
    @Test
    fun `a low memory device falls back to vocals only`() {
        val shortfalls = KaraokeDevice.hardwareShortfalls(
            managerAvailable = true,
            lowRam = true,
            totalMemBytes = 8_000_000_000L,
            cores = 8,
            supports64Bit = true,
        )
        assertEquals(listOf(KaraokeDevice.Shortfall.LowRamDevice), shortfalls)
        assertEquals(
            KaraokeDevice.Engine.Vocals,
            KaraokeDevice.engineFor(mayRun = shortfalls.isEmpty(), verdict = KaraokeDevice.Verdict.Unknown),
        )
    }

    @Test
    fun `a device short of memory or cores gets vocals only`() {
        val shortfalls = KaraokeDevice.hardwareShortfalls(
            managerAvailable = true,
            lowRam = false,
            totalMemBytes = 6_000_000_000L,
            cores = 6,
            supports64Bit = true,
        )
        assertTrue(KaraokeDevice.Shortfall.Memory(6_000_000_000L) in shortfalls)
        assertTrue(KaraokeDevice.Shortfall.Cores(6) in shortfalls)
        assertEquals(
            KaraokeDevice.Engine.Vocals,
            KaraokeDevice.engineFor(mayRun = shortfalls.isEmpty(), verdict = KaraokeDevice.Verdict.Unknown),
        )
    }

    @Test
    fun `enough hardware keeps stems unless timed too slow`() {
        val shortfalls = KaraokeDevice.hardwareShortfalls(
            managerAvailable = true,
            lowRam = false,
            totalMemBytes = 8_000_000_000L,
            cores = 8,
            supports64Bit = true,
        )
        assertTrue(shortfalls.isEmpty())
        assertEquals(
            KaraokeDevice.Engine.Stems,
            KaraokeDevice.engineFor(mayRun = true, verdict = KaraokeDevice.Verdict.Unknown),
        )
        assertEquals(
            KaraokeDevice.Engine.Stems,
            KaraokeDevice.engineFor(mayRun = true, verdict = KaraokeDevice.Verdict.Capable),
        )
        assertEquals(
            KaraokeDevice.Engine.Vocals,
            KaraokeDevice.engineFor(mayRun = true, verdict = KaraokeDevice.Verdict.TooSlow),
        )
    }

    @Test
    fun `slow on two threads retries once on four`() {
        val first = KaraokeDevice.timingDecision(
            audioSeconds = 7.3,
            millis = 6_000,
            threads = KaraokeDevice.THREADS,
            cores = 8,
        )
        assertTrue(first is KaraokeDevice.TimingDecision.Retry)
        assertEquals(KaraokeDevice.MORE_THREADS, (first as KaraokeDevice.TimingDecision.Retry).threads)

        val second = KaraokeDevice.timingDecision(
            audioSeconds = 7.3,
            millis = 4_000,
            threads = KaraokeDevice.MORE_THREADS,
            cores = 8,
        )
        assertTrue(second is KaraokeDevice.TimingDecision.Capable)
    }

    @Test
    fun `still slow on four threads ends too slow`() {
        val result = KaraokeDevice.timingDecision(
            audioSeconds = 7.3,
            millis = 6_000,
            threads = KaraokeDevice.MORE_THREADS,
            cores = 8,
        )
        assertTrue(result is KaraokeDevice.TimingDecision.TooSlow)
    }

    @Test
    fun `fewer than eight cores does not retry`() {
        val result = KaraokeDevice.timingDecision(
            audioSeconds = 7.3,
            millis = 6_000,
            threads = KaraokeDevice.THREADS,
            cores = 6,
        )
        assertTrue(result is KaraokeDevice.TimingDecision.TooSlow)
    }

    @Test
    fun `retime drops old verdicts but preserves verdicts under current rules`() {
        assertEquals(
            KaraokeDevice.Verdict.Unknown,
            KaraokeDevice.storedVerdict(
                storedRules = KaraokeDevice.RULES - 1,
                timedHere = true,
                storedOrdinal = KaraokeDevice.Verdict.Capable.ordinal,
            ),
        )
        assertEquals(
            KaraokeDevice.Verdict.Capable,
            KaraokeDevice.storedVerdict(
                storedRules = KaraokeDevice.RULES,
                timedHere = true,
                storedOrdinal = KaraokeDevice.Verdict.Capable.ordinal,
            ),
        )
        assertEquals(
            KaraokeDevice.Verdict.TooSlow,
            KaraokeDevice.storedVerdict(
                storedRules = KaraokeDevice.RULES,
                timedHere = true,
                storedOrdinal = KaraokeDevice.Verdict.TooSlow.ordinal,
            ),
        )
        assertEquals(
            KaraokeDevice.Verdict.Unknown,
            KaraokeDevice.storedVerdict(
                storedRules = KaraokeDevice.RULES,
                timedHere = false,
                storedOrdinal = KaraokeDevice.Verdict.Capable.ordinal,
            ),
        )
    }
}
