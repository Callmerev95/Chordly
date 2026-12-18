package com.chordly

import com.chordly.data.model.Song
import com.chordly.data.scrobbling.InMemoryScrobbleStorage
import com.chordly.data.scrobbling.ResonanceManager
import com.chordly.data.scrobbling.ResonancePlayTracker
import com.chordly.data.scrobbling.ScrobbleOutbox
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class ResonanceManagerTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun song(id: String = "track1") = Song(
        videoId = id,
        title = "track $id",
        artist = "artist",
        thumbnailUrl = null,
        durationText = "3:44",
        albumName = "album",
    )

    @Test
    fun `normalizeServer leaves empty unconfigured`() {
        assertEquals("", ResonanceManager.normalizeServer(null))
        assertEquals("", ResonanceManager.normalizeServer(""))
        assertEquals("", ResonanceManager.normalizeServer("   "))
    }

    @Test
    fun `normalizeServer adds https and strips trailing slash`() {
        assertEquals("https://resonance.env.pm", ResonanceManager.normalizeServer("resonance.env.pm"))
        assertEquals("https://resonance.env.pm", ResonanceManager.normalizeServer("https://resonance.env.pm/"))
        assertEquals("http://localhost:8080", ResonanceManager.normalizeServer("http://localhost:8080"))
    }

    @Test
    fun `normalizeServer rejects non-http schemes and paths`() {
        assertEquals("", ResonanceManager.normalizeServer("ftp://example.com"))
        assertEquals("", ResonanceManager.normalizeServer("https://example.com/api/v1"))
        assertEquals("", ResonanceManager.normalizeServer("https://exa mple.com"))
    }

    @Test
    fun `plain http is identified for the setup dialog`() {
        assertTrue(ResonanceManager.isPlainHttp("http://localhost:8080"))
        assertTrue(ResonanceManager.isPlainHttp("HTTP://resonance.local"))
        assertFalse(ResonanceManager.isPlainHttp("https://resonance.env.pm"))
        assertFalse(ResonanceManager.isPlainHttp("resonance.env.pm"))
    }

    @Test
    fun `isConfigured needs all three`() {
        assertFalse(ResonanceManager.isConfigured("", "knucklehead", "key"))
        assertFalse(ResonanceManager.isConfigured("https://resonance.env.pm", "", "key"))
        assertFalse(ResonanceManager.isConfigured("https://resonance.env.pm", "knucklehead", ""))
        assertTrue(ResonanceManager.isConfigured("resonance.env.pm", "knucklehead", "key"))
    }

    @Test
    fun `account fingerprint uses server username and api key`() {
        val base = ResonanceManager.accountFingerprint("https://resonance.env.pm/", "knucklehead", "key")
        assertTrue(base.isNotBlank())
        assertEquals(
            base,
            ResonanceManager.accountFingerprint("resonance.env.pm", " knucklehead ", "key"),
        )
        assertTrue(base != ResonanceManager.accountFingerprint("https://other.env.pm", "knucklehead", "key"))
        assertTrue(base != ResonanceManager.accountFingerprint("https://resonance.env.pm", "other", "key"))
        assertTrue(base != ResonanceManager.accountFingerprint("https://resonance.env.pm", "knucklehead", "other"))
        assertEquals("", ResonanceManager.accountFingerprint("", "knucklehead", "key"))
        assertEquals("", ResonanceManager.accountFingerprint("resonance.env.pm", "knucklehead", ""))
    }

    @Test
    fun `listens url carries the username`() {
        assertEquals(
            "https://resonance.env.pm/api/v1/users/knucklehead/listens",
            ResonanceManager.listensUrl("https://resonance.env.pm/", "knucklehead"),
        )
    }

    @Test
    fun `now playing and profile urls carry the username`() {
        assertEquals(
            "https://resonance.env.pm/api/v1/users/knucklehead/nowplaying",
            ResonanceManager.nowPlayingUrl("resonance.env.pm", "knucklehead"),
        )
        assertEquals(
            "https://resonance.env.pm/api/v1/users/knucklehead/profile",
            ResonanceManager.profileUrl("resonance.env.pm", "knucklehead"),
        )
    }

    @Test
    fun `username path segment is encoded`() {
        assertEquals(
            "https://resonance.env.pm/api/v1/users/a+b/listens",
            ResonanceManager.listensUrl("resonance.env.pm", "a b"),
        )
    }

    @Test
    fun `control characters survive JSON escaping`() {
        val value = "line1\rline2\tTabbed\\path\"quoted\"\u0001"
        val parsed = Json.parseToJsonElement(
            "{\"track\":\"${ResonanceManager.escapeJson(value)}\"}",
        ).jsonObject.getValue("track").jsonPrimitive.content
        assertEquals(value, parsed)
    }

    @Test
    fun `listened_at is RFC 3339`() {
        val iso = ResonanceManager.listenedAtIso(1_767_225_600L)
        assertEquals("2026-01-01T00:00:00Z", iso)
        assertEquals(1_767_225_600L, Instant.parse(iso).epochSecond)
    }

    @Test
    fun `implausible timestamps clamp to now`() {
        val before = System.currentTimeMillis() / 1000L
        val iso = ResonanceManager.listenedAtIso(0L)
        val after = System.currentTimeMillis() / 1000L
        val parsed = Instant.parse(iso).epochSecond
        assertTrue(parsed in before - 1..after + 1)
    }

    @Test
    fun `threshold defaults to 45 percent`() {
        assertEquals(100_800L, ResonanceManager.thresholdMs(224_000L, 45))
    }

    @Test
    fun `threshold honors the chosen percent`() {
        assertEquals(200_000L, ResonanceManager.thresholdMs(200_000L, 100))
        assertEquals(20_000L, ResonanceManager.thresholdMs(200_000L, 10))
    }

    @Test
    fun `threshold clamps out-of-range percents`() {
        assertEquals(200_000L, ResonanceManager.thresholdMs(200_000L, 150))
        assertEquals(2_000L, ResonanceManager.thresholdMs(200_000L, 0))
    }

    @Test
    fun `threshold is unknown without a duration`() {
        assertEquals(-1L, ResonanceManager.thresholdMs(0L, 45))
        assertEquals(-1L, ResonanceManager.thresholdMs(-5L, 45))
    }

    @Test
    fun `finished resonance listen is queued with fingerprint only`() {
        val storage = InMemoryScrobbleStorage()
        val outbox = ScrobbleOutbox(storage)
        val apiKey = "secret-api-key"
        val queued = ResonanceManager.queueFinished(
            server = "https://resonance.env.pm",
            username = "knucklehead",
            apiKey = apiKey,
            song = song(),
            startMs = 1_700_000_000_000L,
            endMs = 1_700_000_120_000L,
            durationMsOverride = 224_000L,
            outbox = outbox,
        )

        assertTrue(queued)
        val entry = outbox.due(1_700_000_000_000L).single()
        assertEquals("resonance|1700000000|${ResonanceManager.accountFingerprint("https://resonance.env.pm", "knucklehead", apiKey)}", entry.id)
        assertEquals(224_000L, entry.durationMs)
        assertFalse(storage.value.orEmpty().contains(apiKey))
    }

    @Test
    fun `submit listen sends bearer auth and listen payload`() {
        server.enqueue(MockResponse().setResponseCode(200))
        val base = server.url("/").toString().trimEnd('/')
        val status = runBlocking {
            ResonanceManager.submitListen(
                server = base,
                username = "knucklehead",
                apiKey = "key",
                artist = "artist",
                track = "track",
                album = "album",
                durationMs = 224_000L,
                listenedAtSeconds = 1_767_225_600L,
            )
        }

        assertEquals(200, status)
        val recorded = server.takeRequest()
        assertEquals("/api/v1/users/knucklehead/listens", recorded.path)
        assertEquals("Bearer key", recorded.getHeader("Authorization"))
        val body = Json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
        assertEquals("artist", body.getValue("artist").jsonPrimitive.content)
        assertEquals("track", body.getValue("track").jsonPrimitive.content)
        assertEquals("album", body.getValue("album").jsonPrimitive.content)
        assertEquals("2026-01-01T00:00:00Z", body.getValue("listened_at").jsonPrimitive.content)
        assertEquals("224000", body.getValue("duration_ms").jsonPrimitive.content)
    }

    @Test
    fun `submit playing now sends bearer auth and expires_in`() {
        server.enqueue(MockResponse().setResponseCode(204))
        val base = server.url("/").toString().trimEnd('/')
        val ok = runBlocking {
            ResonanceManager.submitPlayingNow(
                server = base,
                username = "knucklehead",
                apiKey = "key",
                song = song(),
                positionMs = 10_000L,
                durationMsOverride = 224_000L,
            )
        }

        assertTrue(ok)
        val recorded = server.takeRequest()
        assertEquals("/api/v1/users/knucklehead/nowplaying", recorded.path)
        assertEquals("Bearer key", recorded.getHeader("Authorization"))
        val body = Json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
        assertEquals("track track1", body.getValue("track").jsonPrimitive.content)
        assertEquals("214", body.getValue("expires_in").jsonPrimitive.content)
    }

    @Test
    fun `credential check uses profile endpoint`() {
        server.enqueue(MockResponse().setResponseCode(200))
        val base = server.url("/").toString().trimEnd('/')
        val ok = runBlocking {
            ResonanceManager.checkCredentials(base, "knucklehead", "key")
        }

        assertTrue(ok)
        val recorded = server.takeRequest()
        assertEquals("/api/v1/users/knucklehead/profile", recorded.path)
        assertEquals("Bearer key", recorded.getHeader("Authorization"))
    }

    @Test
    fun `credential check reports rejection`() {
        server.enqueue(MockResponse().setResponseCode(401))
        val base = server.url("/").toString().trimEnd('/')
        assertFalse(runBlocking { ResonanceManager.checkCredentials(base, "knucklehead", "bad") })
    }

    @Test
    fun `now playing is sent once per play start`() {
        val tracker = ResonancePlayTracker()
        assertTrue(tracker.shouldSendNowPlaying(100L))
        assertFalse(tracker.shouldSendNowPlaying(100L))
        assertTrue(tracker.shouldSendNowPlaying(200L))
    }

    @Test
    fun `threshold count suppresses end of track queue end and shutdown`() {
        val tracker = ResonancePlayTracker()
        assertTrue(tracker.fireThreshold(100L))
        assertFalse(tracker.fireThreshold(100L))
        assertFalse(tracker.shouldSubmitOnFinished(100L))
        assertFalse(tracker.shouldSubmitOnFinished(100L))
        assertFalse(tracker.shouldSubmitOnShutdown(100L, 200_000L, 224_000L, 45))
        assertTrue(tracker.shouldSubmitOnFinished(200L))
    }

    @Test
    fun `shutdown only submits a play that reached its threshold`() {
        val tracker = ResonancePlayTracker()
        assertFalse(tracker.shouldSubmitOnShutdown(100L, 100_000L, 224_000L, 45))
        assertFalse(tracker.shouldSubmitOnShutdown(100L, 200_000L, 0L, 45))
        assertTrue(tracker.shouldSubmitOnShutdown(100L, 100_800L, 224_000L, 45))
    }

    @Test
    fun `new play with same video id gets a fresh threshold`() {
        val tracker = ResonancePlayTracker()
        assertTrue(tracker.fireThreshold(100L))
        assertTrue(tracker.shouldSubmitOnFinished(200L))
        assertTrue(tracker.fireThreshold(200L))
        assertFalse(tracker.shouldSubmitOnFinished(200L))
    }

    @Test
    fun `finished entry with blank account is not queued`() {
        val outbox = ScrobbleOutbox(InMemoryScrobbleStorage())
        assertFalse(
            ResonanceManager.queueFinished(
                server = "",
                username = "knucklehead",
                apiKey = "key",
                song = song(),
                startMs = 1_700_000_000_000L,
                endMs = 1_700_000_100_000L,
                outbox = outbox,
            ),
        )
        assertTrue(outbox.isEmpty())
        assertNotNull(ResonanceManager.parseDurationMs("3:44"))
    }
}
