package com.chordly

import com.chordly.data.scrobbling.DeliveryResult
import com.chordly.data.scrobbling.FlushReport
import com.chordly.data.scrobbling.InMemoryScrobbleStorage
import com.chordly.data.scrobbling.ResonanceManager
import com.chordly.data.scrobbling.ScrobbleEntry
import com.chordly.data.scrobbling.ScrobbleOutbox
import com.chordly.data.scrobbling.ScrobbleRetry
import com.chordly.data.scrobbling.ScrobbleRetryEngine
import com.chordly.data.scrobbling.ScrobbleTransport
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ScrobbleRetryTest {

    private fun entry(timestamp: Long = 10) = ScrobbleEntry.lastFm(
        fingerprint = "fp",
        timestamp = timestamp,
        artist = "artist",
        track = "track",
        album = null,
        durationSeconds = 60,
    )

    @Test
    fun `playback and the worker cannot send one listen twice`() = runTest {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        outbox.enqueue(entry())
        var sends = 0
        val transport = ScrobbleTransport {
            delay(50)
            sends++
            DeliveryResult.Delivered
        }
        val engine = ScrobbleRetryEngine(outbox, transport)

        val playback = async { engine.flush() }
        val worker = async { engine.flush() }
        playback.await()
        worker.await()

        assertEquals(1, sends)
        assertTrue(outbox.isEmpty())
        assertEquals(1, outbox.settledCount())
    }

    @Test
    fun `a transient failure keeps the listen and backs off`() {
        var now = 1_000L
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage()) { now }
        outbox.enqueue(entry())
        val engine = ScrobbleRetryEngine(
            outbox,
            ScrobbleTransport { DeliveryResult.Transient("offline") },
        ) { now }

        val report = kotlinx.coroutines.runBlocking { engine.flush() }

        assertEquals(1, report.transient)
        assertEquals(1, outbox.entryCount())
        assertTrue(outbox.due(now + 29_999).isEmpty())
        assertEquals(1, outbox.due(now + 30_000).size)
    }

    @Test
    fun `a permanent rejection is removed and remembered`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val listen = entry()
        outbox.enqueue(listen)
        val engine = ScrobbleRetryEngine(
            outbox,
            ScrobbleTransport { DeliveryResult.Permanent("bad token") },
        )

        val report = kotlinx.coroutines.runBlocking { engine.flush() }

        assertEquals(1, report.permanent)
        assertTrue(outbox.isEmpty())
        assertTrue(outbox.isSettled(listen.id))
    }

    @Test
    fun `a thrown transport failure is treated as transient`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        outbox.enqueue(entry())
        val engine = ScrobbleRetryEngine(
            outbox,
            ScrobbleTransport { throw IOException("network") },
        )

        val report: FlushReport = kotlinx.coroutines.runBlocking { engine.flush() }

        assertEquals(1, report.transient)
        assertEquals(1, outbox.entryCount())
    }

    @Test
    fun `the delay grows exponentially and stops at fifteen minutes`() {
        assertEquals(30_000L, ScrobbleOutbox.backoffMillis(0))
        assertEquals(30_000L, ScrobbleOutbox.backoffMillis(1))
        assertEquals(60_000L, ScrobbleOutbox.backoffMillis(2))
        assertEquals(900_000L, ScrobbleOutbox.backoffMillis(6))
        assertEquals(900_000L, ScrobbleOutbox.backoffMillis(99))
    }

    @Test
    fun `only due listens are attempted`() {
        var now = 1_000L
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage()) { now }
        outbox.enqueue(entry(10))
        outbox.enqueue(entry(11))
        outbox.markTransient("lastfm|10|fp", now)
        val attempted = mutableListOf<String>()
        val engine = ScrobbleRetryEngine(
            outbox,
            ScrobbleTransport {
                attempted += it.id
                DeliveryResult.Delivered
            },
        ) { now }

        kotlinx.coroutines.runBlocking { engine.flush() }

        assertEquals(listOf("lastfm|11|fp"), attempted)
        assertFalse(outbox.isEmpty())
    }

    @Test
    fun `resonance offline queue backs off then delivers once`() {
        var now = 1_000L
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage()) { now }
        val listen = ScrobbleEntry.resonance(
            fingerprint = ResonanceManager.accountFingerprint("https://resonance.env.pm", "user", "key"),
            startMs = 1_700_000_000_000L,
            endMs = 1_700_000_060_000L,
            artist = "artist",
            track = "track",
            album = null,
            durationMs = 60_000L,
        )
        assertTrue(outbox.enqueue(listen))
        var sends = 0
        var offline = true
        val engine = ScrobbleRetryEngine(
            outbox,
            ScrobbleTransport {
                sends++
                if (offline) DeliveryResult.Transient("offline") else DeliveryResult.Delivered
            },
        ) { now }

        val first = kotlinx.coroutines.runBlocking { engine.flush() }
        assertEquals(1, first.transient)
        assertEquals(1, outbox.entryCount())
        assertTrue(outbox.due(now + 29_999).isEmpty())

        now += 30_000
        offline = false
        val second = kotlinx.coroutines.runBlocking { engine.flush() }
        assertEquals(1, second.delivered)
        assertEquals(2, sends)
        assertTrue(outbox.isEmpty())
        assertTrue(outbox.isSettled(listen.id))
    }

    @Test
    fun `resonance status classification separates permanent and transient failures`() {
        assertEquals(DeliveryResult.Delivered, ScrobbleRetry.classifyResonance(200))
        assertEquals(DeliveryResult.Delivered, ScrobbleRetry.classifyResonance(299))
        listOf(400, 401, 403, 404, 422).forEach { code ->
            assertTrue(
                "HTTP $code should be permanent",
                ScrobbleRetry.classifyResonance(code) is DeliveryResult.Permanent,
            )
        }
        listOf(408, 429, 500, 503, ResonanceManager.HTTP_TRANSPORT_FAILURE).forEach { code ->
            assertTrue(
                "HTTP $code should be transient",
                ScrobbleRetry.classifyResonance(code) is DeliveryResult.Transient,
            )
        }
    }
}
