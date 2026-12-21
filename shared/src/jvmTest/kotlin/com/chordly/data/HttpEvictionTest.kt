package com.chordly.data

import java.util.concurrent.Callable
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class HttpEvictionTest {

    @Test
    fun evictionRunsOnTheNamedDaemonThread() {
        val thread = Http.connectionEvictor
            .submit(Callable { Thread.currentThread() })
            .get(2, TimeUnit.SECONDS)

        assertNotSame(Thread.currentThread(), thread)
        assertTrue(thread.isDaemon)
        assertEquals("Chordly-connection-evictor", thread.name)
    }
}
