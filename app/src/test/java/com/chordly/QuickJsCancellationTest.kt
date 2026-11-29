package com.chordly

import com.chordly.data.sources.module.QuickJsExecutor
import kotlinx.coroutines.Job
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A coroutine that gives up must ask QuickJS to stop evaluating.
 *
 * The native interpreter does not observe Kotlin coroutine cancellation on
 * its own. Without this hook a cancelled lookup would keep the interpreter
 * busy until the evaluation timeout, holding a pool slot and a download slot
 * for work nobody is waiting for.
 */
class QuickJsCancellationTest {

    @Test
    fun `cancelling the call interrupts the interpreter`() {
        val job = Job()
        var interrupts = 0

        val hook = QuickJsExecutor.interruptOnCancellation(job) { interrupts++ }
        job.cancel()

        assertEquals(1, interrupts)
        hook?.dispose()
    }

    @Test
    fun `normal completion does not interrupt the interpreter`() {
        val job = Job()
        var interrupts = 0

        val hook = QuickJsExecutor.interruptOnCancellation(job) { interrupts++ }
        job.complete()

        assertEquals(0, interrupts)
        hook?.dispose()
    }

    @Test
    fun `no job installs no hook`() {
        var interrupts = 0
        assertNull(QuickJsExecutor.interruptOnCancellation(null) { interrupts++ })
        assertEquals(0, interrupts)
    }
}
