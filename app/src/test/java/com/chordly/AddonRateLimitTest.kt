package com.chordly

import com.chordly.data.sources.addon.AddonClient
import com.chordly.data.sources.addon.AddonUnavailable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

class AddonRateLimitTest {

    private lateinit var server: MockWebServer
    private val calls = AtomicInteger()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                calls.incrementAndGet()
                return when (request.requestUrl?.encodedPath) {
                    "/manifest.json" -> MockResponse().setBody(
                        """{"id":"a","name":"Addon","resources":["search","stream"]}""",
                    )
                    else -> rateLimited()
                }
            }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun rateLimited(retryAfter: String = "60") = MockResponse()
        .setResponseCode(429)
        .setHeader("Retry-After", retryAfter)

    @Test
    fun `a long cooldown fails search fast and stays quiet on the next call`() = runBlocking {
        val client = AddonClient(server.url("/").toString())
        assertTrue(client.manifest().isSuccess)

        val first = withTimeoutOrNull(2_000) { client.search("song", AddonClient.TIER_LOSSLESS) }
        assertNotNull("search blocked instead of falling back", first)
        assertTrue(first!!.exceptionOrNull() is AddonUnavailable)
        val afterFirst = calls.get()

        val second = withTimeoutOrNull(1_000) { client.search("other", AddonClient.TIER_LOSSLESS) }
        assertNotNull("second search blocked on the recorded cooldown", second)
        assertTrue(second!!.exceptionOrNull() is AddonUnavailable)
        assertEquals(afterFirst, calls.get())
    }

    @Test
    fun `an HTTP-date cooldown also fails fast`() = runBlocking {
        val target = System.currentTimeMillis() + 60_000
        val header = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("GMT") }
            .format(Date(target))
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                if (request.requestUrl?.encodedPath == "/manifest.json") {
                    MockResponse().setBody(
                        """{"id":"a","name":"Addon","resources":["search","stream"]}""",
                    )
                } else {
                    rateLimited(header)
                }
        }
        val client = AddonClient(server.url("/").toString())
        assertTrue(client.manifest().isSuccess)

        val answer = withTimeoutOrNull(2_000) { client.stream("t1", AddonClient.TIER_LOSSLESS) }
        assertNotNull("stream blocked instead of falling back", answer)
        assertTrue(answer!!.exceptionOrNull() is AddonUnavailable)
    }
}
