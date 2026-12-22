package com.chordly

import com.chordly.data.scrobbling.InMemoryScrobbleStorage
import com.chordly.data.scrobbling.ResonanceManager
import com.chordly.data.scrobbling.ScrobbleEntry
import com.chordly.data.scrobbling.ScrobbleOutbox
import com.chordly.data.scrobbling.ScrobbleProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrobbleOutboxTest {

    private fun lastFm(
        fingerprint: String = "fp",
        timestamp: Long,
        track: String = "track",
    ) = ScrobbleEntry.lastFm(
        fingerprint = fingerprint,
        timestamp = timestamp,
        artist = "artist",
        track = track,
        album = null,
        durationSeconds = 60,
    )

    @Test
    fun `an accepted listen survives a new outbox instance`() {
        val storage = InMemoryScrobbleStorage()
        val first = ScrobbleOutbox(storage)
        assertTrue(first.enqueue(lastFm(timestamp = 10)))

        val afterProcessDeath = ScrobbleOutbox(storage)
        assertEquals(listOf("lastfm|10|fp"), afterProcessDeath.ids())
        assertFalse(afterProcessDeath.isEmpty())
    }

    @Test
    fun `a delivered listen is not queued again by playback or handoff`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val entry = lastFm(timestamp = 10)
        assertTrue(outbox.enqueue(entry))
        outbox.markDelivered(entry.id)

        assertFalse(outbox.enqueue(entry))
        assertTrue(outbox.isSettled(entry.id))
        assertTrue(outbox.isEmpty())
    }

    @Test
    fun `a listen already waiting is not queued twice`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        val entry = lastFm(timestamp = 10)

        assertTrue(outbox.enqueue(entry))
        assertFalse(outbox.enqueue(entry))
        assertEquals(1, outbox.entryCount())
    }

    @Test
    fun `the settled window keeps only the newest five hundred`() {
        var now = 0L
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage()) { now }
        repeat(ScrobbleOutbox.MAX_SETTLED + 1) { index ->
            now = index.toLong()
            outbox.markDelivered("lastfm|$index|fp", now)
        }

        assertEquals(ScrobbleOutbox.MAX_SETTLED, outbox.settledCount())
        assertFalse(outbox.isSettled("lastfm|0|fp"))
        assertTrue(outbox.isSettled("lastfm|${ScrobbleOutbox.MAX_SETTLED}|fp"))
    }

    @Test
    fun `settled entries older than the replay window are pruned on load`() {
        val storage = InMemoryScrobbleStorage()
        val then = ScrobbleOutbox(storage) { 0L }
        then.markDelivered("lastfm|1|fp", 0L)

        val nextWeek = ScrobbleOutbox(storage) { ScrobbleOutbox.SETTLED_TTL_MS + 1 }
        assertEquals(0, nextWeek.settledCount())
        assertFalse(nextWeek.isSettled("lastfm|1|fp"))
    }

    @Test
    fun `clearing one provider leaves the other provider alone`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        outbox.enqueue(lastFm(timestamp = 10))
        outbox.enqueue(
            ScrobbleEntry.listenBrainz(
                fingerprint = "lb",
                startMs = 1_700_000_000_000,
                endMs = 1_700_000_060_000,
                artist = "artist",
                track = "track",
                album = null,
                durationMs = 60_000,
            ),
        )

        outbox.clear(ScrobbleProvider.LASTFM)

        assertEquals(1, outbox.entryCount())
        assertTrue(outbox.ids().single().startsWith("listenbrainz|"))
    }

    @Test
    fun `a credential change drops the queue but the same credential does not`() {
        assertFalse(ScrobbleOutbox.credentialChanged("same", "same"))
        assertTrue(ScrobbleOutbox.credentialChanged("old", "new"))
        assertTrue(ScrobbleOutbox.credentialChanged("old", ""))
    }

    @Test
    fun `clearing resonance leaves other providers and keeps only a fingerprint`() {
        val storage = InMemoryScrobbleStorage()
        val outbox = ScrobbleOutbox(storage)
        val apiKey = "resonance-secret"
        outbox.enqueue(lastFm(timestamp = 10))
        outbox.enqueue(
            ScrobbleEntry.resonance(
                fingerprint = ResonanceManager.accountFingerprint("https://resonance.env.pm", "user", apiKey),
                startMs = 1_700_000_000_000L,
                endMs = 1_700_000_060_000L,
                artist = "artist",
                track = "track",
                album = null,
                durationMs = 60_000L,
            ),
        )

        assertTrue(outbox.ids().any { it.startsWith("resonance|") })
        assertFalse(storage.value.orEmpty().contains(apiKey))
        outbox.clear(ScrobbleProvider.RESONANCE)
        assertEquals(1, outbox.entryCount())
        assertTrue(outbox.ids().single().startsWith("lastfm|"))
    }
}
