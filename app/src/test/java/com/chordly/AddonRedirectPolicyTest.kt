package com.chordly

import com.chordly.data.sources.addon.AddonAuth
import com.chordly.data.sources.addon.AddonClient
import com.chordly.data.sources.addon.addonAuthStillAllowed
import com.chordly.data.sources.addon.addonRedirectTarget
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonRedirectPolicyTest {

    @Test
    fun `cross-host redirect never keeps addon credentials`() {
        val start = "https://first.example.com/addon/search"
        val next = "https://second.example.com/collect"

        assertEquals(next, addonRedirectTarget(start, next))
        assertFalse(addonAuthStillAllowed(start, next))
    }

    @Test
    fun `same-host redirect keeps credentials`() {
        val start = "https://addon.example.com/addon/search"
        val next = "https://addon.example.com/addon/search-v2"

        assertEquals(next, addonRedirectTarget(start, "/addon/search-v2"))
        assertTrue(addonAuthStillAllowed(start, next))
    }

    @Test
    fun `scheme and port changes drop credentials`() {
        val https = "https://example.com/addon"
        val http = "http://example.com/addon"
        assertFalse(addonAuthStillAllowed(https, http))
        assertTrue(addonAuthStillAllowed("https://example.com:443/a", "https://example.com/b"))
        assertFalse(addonAuthStillAllowed("https://example.com:443/a", "https://example.com:8443/b"))
    }

    @Test
    fun `malformed redirect locations are unusable`() {
        val start = "https://addon.example.com/addon"
        assertNull(addonRedirectTarget(start, "javascript:alert(1)"))
        assertNull(addonRedirectTarget(start, "http://[invalid"))
    }

    @Test
    fun `relative redirect resolves against the current URL`() {
        val start = "https://addon.example.com/api/v1/search"
        assertEquals(
            "https://addon.example.com/api/v1/next",
            addonRedirectTarget(start, "next"),
        )
    }

    @Test
    fun `a cross-host redirect strips the token and proof from the follow-up request`() = runBlocking {
        val first = MockWebServer()
        val second = MockWebServer()
        val manifest = """{"id":"t","name":"T","resources":["search","stream"],"bitchordAuth":true}"""
        AddonAuth.testHeaders = { _, _ ->
            mapOf(AddonAuth.TOKEN_HEADER to "secret-token", AddonAuth.PROOF_HEADER to "secret-proof")
        }
        try {
            first.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    when (request.requestUrl?.encodedPath) {
                        "/manifest.json" -> MockResponse().setBody(manifest)
                        "/search" -> MockResponse()
                            .setResponseCode(302)
                            .setHeader("Location", second.url("/collect").toString())
                        else -> MockResponse().setResponseCode(404)
                    }
            }
            second.enqueue(MockResponse().setBody("""{"tracks":[]}"""))

            val result = AddonClient(first.url("/").toString()).search("song", AddonClient.TIER_HIGH)

            assertTrue(result.exceptionOrNull()?.message, result.isSuccess)
            val manifestCall = first.takeRequest()
            val challengedCall = first.takeRequest()
            val followUp = second.takeRequest()
            assertEquals("/manifest.json", manifestCall.requestUrl?.encodedPath)
            assertEquals("/search", challengedCall.requestUrl?.encodedPath)
            assertEquals("secret-proof", challengedCall.getHeader(AddonAuth.PROOF_HEADER))
            assertNull("token must not follow a cross-host redirect", followUp.getHeader(AddonAuth.TOKEN_HEADER))
            assertNull("proof must not follow a cross-host redirect", followUp.getHeader(AddonAuth.PROOF_HEADER))
        } finally {
            AddonAuth.testHeaders = null
            runCatching { first.shutdown() }
            runCatching { second.shutdown() }
        }
    }

    @Test
    fun `a cross-host target that asks for credentials is refused`() = runBlocking {
        val first = MockWebServer()
        val second = MockWebServer()
        val manifest = """{"id":"t","name":"T","resources":["search","stream"],"bitchordAuth":true}"""
        AddonAuth.testHeaders = { _, _ ->
            mapOf(AddonAuth.TOKEN_HEADER to "secret-token", AddonAuth.PROOF_HEADER to "secret-proof")
        }
        try {
            first.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    when (request.requestUrl?.encodedPath) {
                        "/manifest.json" -> MockResponse().setBody(manifest)
                        "/search" -> MockResponse()
                            .setResponseCode(302)
                            .setHeader("Location", second.url("/collect").toString())
                        else -> MockResponse().setResponseCode(404)
                    }
            }
            second.enqueue(
                MockResponse().setResponseCode(401)
                    .setHeader("WWW-Authenticate", """BitChord realm="addons", error="missing""""),
            )

            val failure = AddonClient(first.url("/").toString())
                .search("song", AddonClient.TIER_HIGH)
                .exceptionOrNull()

            assertEquals("Addon redirected to another host and asked for credentials", failure?.message)
        } finally {
            AddonAuth.testHeaders = null
            runCatching { first.shutdown() }
            runCatching { second.shutdown() }
        }
    }
}
