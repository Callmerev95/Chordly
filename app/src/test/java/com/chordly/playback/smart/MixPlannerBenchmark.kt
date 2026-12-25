package com.chordly.playback.smart

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local deterministic benchmark for [MixPlanner]. Prints one line per pair so
 * before/after planning cost can be compared under the same inputs. Not a
 * pass/fail timing test.
 */
class MixPlannerBenchmark {

    private fun analysis(
        bpm: Double = 120.0,
        duration: Double = 240.0,
        outroStart: Double = 216.0,
        key: String = "A minor",
        vocals: List<CurveWindow> = emptyList(),
        tailBeats: BeatSide? = null,
        energy: Double = 0.5,
    ) = TrackAnalysis(
        status = TrackAnalysis.STATUS_READY,
        duration = duration,
        bpm = bpm,
        beatInterval = 60 / bpm,
        beatConfidence = 0.9,
        downbeats = listOf(0.5),
        firstBeat = 0.5,
        key = key,
        keyConfidence = 0.9,
        introEndTime = 16.0,
        outroStartTime = outroStart,
        energyCurve = List(240) { EnergySample(it * duration / 240, energy) },
        tailBeats = tailBeats,
        vocalWindows = vocals,
    )

    private fun beats(confidence: Double) = BeatSide(emptyList(), emptyList(), 120.0, confidence)

    private fun sung(level: Float) = CurveWindow(0.0, 10.0, FloatArray(2400) { level })

    @Test
    fun `benchmark planner across representative pairs`() {
        val out = analysis()
        val cases = listOf(
            "groove" to (out to analysis(bpm = 118.0)),
            "groove-clash-key" to (out to analysis(bpm = 118.0, key = "F minor")),
            "groove-clash-vocal" to (
                out.copy(vocalWindows = listOf(sung(0.6f))) to
                    analysis(bpm = 118.0, vocals = listOf(sung(0.6f)))
                ),
            "phrase" to (out to analysis(bpm = 90.0)),
            "phrase-clash" to (
                out.copy(vocalWindows = listOf(sung(0.6f))) to
                    analysis(bpm = 90.0, key = "F minor", vocals = listOf(sung(0.6f)))
                ),
            "soft" to (out.copy(tailBeats = beats(0.4)) to analysis()),
            "unanalysed" to (out to TrackAnalysis()),
            "gapless" to (out.copy(contentEndTime = 238.0) to analysis()),
        )
        val rounds = 250
        println("BENCH_MIX rounds=$rounds")
        println("case\tplans\telapsedMs\tnsPerPlan\tstyle")
        var total = 0L
        for ((name, pair) in cases) {
            val (a, b) = pair
            val input = MixPlanInput(
                out = a,
                into = b,
                outId = "out-$name",
                inId = "in-$name",
                outDurationSec = a.duration,
                inDurationSec = b.duration,
                earliestOutSec = 0.0,
                maxBars = 16,
            )
            var last: MixPlan? = null
            val started = System.nanoTime()
            repeat(rounds) { last = MixPlanner.plan(input) }
            val elapsed = System.nanoTime() - started
            total += elapsed
            val ms = elapsed / 1_000_000.0
            println(
                "$name\t$rounds\t${"%.2f".format(java.util.Locale.ROOT, ms)}" +
                    "\t${elapsed / rounds}\t${last?.style?.id?.id}",
            )
        }
        assertTrue("planner benchmark ran no work", total > 0)
    }
}
