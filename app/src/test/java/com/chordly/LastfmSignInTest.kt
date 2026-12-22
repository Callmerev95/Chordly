package com.chordly

import com.chordly.data.scrobbling.LastFM
import com.chordly.data.webdav.WebDavAuth
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Last.fm's web sign-in: waiting for the person to approve the token. */
class LastfmSignInTest {

    private lateinit var previous: LastFM.RuntimeConfig

    private val approved = LastFM.Authentication(LastFM.Session(name = "listener", key = "sk", subscriber = 0))

    private fun refused(code: Int) = Result.failure<LastFM.Authentication>(LastFM.LastFmException(code, "no"))

    @Before
    fun setUp() {
        previous = LastFM.currentConfig()
    }

    @After
    fun tearDown() {
        LastFM.configure(
            endpoint = previous.endpoint,
            apiKey = previous.apiKey,
            secret = previous.secret,
            sessionKey = previous.sessionKey,
        )
    }

    @Test
    fun `keeps asking until the token is approved`() = runTest {
        var asked = 0
        val result = LastFM.awaitSession("t", pollMs = 1) {
            asked++
            if (asked < 3) refused(LastFM.ERROR_TOKEN_UNAUTHORIZED) else Result.success(approved)
        }
        assertEquals(3, asked)
        assertEquals("sk", result.getOrThrow().session.key)
    }

    @Test
    fun `a dropped connection while switching apps is not the end`() = runTest {
        var asked = 0
        val result = LastFM.awaitSession("t", pollMs = 1) {
            asked++
            if (asked == 1) Result.failure(IOException("offline")) else Result.success(approved)
        }
        assertTrue(result.isSuccess)
    }

    @Test
    fun `temporary approval errors keep polling`() = runTest {
        var asked = 0
        val result = LastFM.awaitSession("t", pollMs = 1) {
            asked++
            when (asked) {
                1 -> refused(16)
                2 -> refused(503)
                3 -> Result.failure(IOException("offline"))
                else -> Result.success(approved)
            }
        }
        assertEquals(4, asked)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `an expired or rejected token stops at once`() = runTest {
        var asked = 0
        val result = LastFM.awaitSession("t", pollMs = 1) {
            asked++
            refused(LastFM.ERROR_TOKEN_EXPIRED)
        }
        assertEquals(1, asked)
        assertEquals(LastFM.ERROR_TOKEN_EXPIRED, (result.exceptionOrNull() as LastFM.LastFmException).code)
    }

    @Test
    fun `never approved times out as expired`() = runTest {
        val result = LastFM.awaitSession("t", pollMs = 5, timeoutMs = 20) {
            refused(LastFM.ERROR_TOKEN_UNAUTHORIZED)
        }
        assertEquals(LastFM.ERROR_TOKEN_EXPIRED, (result.exceptionOrNull() as LastFM.LastFmException).code)
    }

    @Test
    fun `which answers mean not yet`() {
        assertTrue(LastFM.isAwaitingApproval(refused(14)))
        assertTrue(LastFM.isAwaitingApproval(refused(503)))
        assertTrue(LastFM.isAwaitingApproval(refused(16)))
        assertFalse(LastFM.isAwaitingApproval(refused(15)))
        assertFalse(LastFM.isAwaitingApproval(refused(33)))
        assertFalse(LastFM.isAwaitingApproval(Result.success(approved)))
    }

    @Test
    fun `token request posts only to configured endpoint without WebDAV credentials`() = runTest {
        val server = MockWebServer().apply { start() }
        WebDavAuth.update(server.url("/").host, "Basic dXNlcjpwYXNz")
        try {
            server.enqueue(MockResponse().setBody("""{"token":"tok-123"}"""))
            LastFM.configure(server.url("/2.0/").toString(), "key", "secret", null)

            assertEquals("tok-123", LastFM.getToken().getOrThrow().token)

            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/2.0/", request.path)
            assertNull(request.getHeader("Authorization"))
            assertTrue(request.getHeader("User-Agent").orEmpty().startsWith("Chordly/"))
            val body = request.body.readUtf8()
            assertTrue(body.contains("method=auth.getToken"))
            assertTrue(body.contains("api_key=key"))
            assertTrue(body.contains("api_sig="))
        } finally {
            WebDavAuth.update(null, null)
            server.shutdown()
        }
    }

    @Test
    fun `error code in the body is read before the HTTP status`() = runTest {
        val server = MockWebServer().apply { start() }
        try {
            server.enqueue(
                MockResponse()
                    .setResponseCode(403)
                    .setBody("""{"error":14,"message":"Token has not been authorized"}"""),
            )
            LastFM.configure(server.url("/2.0/").toString(), "key", "secret", null)

            val failure = LastFM.getSession("t").exceptionOrNull() as LastFM.LastFmException

            assertEquals(14, failure.code)
            assertEquals("Token has not been authorized", failure.message)
            assertTrue(server.takeRequest().body.readUtf8().contains("method=auth.getSession"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `API redirects to another origin are not followed`() = runTest {
        val first = MockWebServer().apply { start() }
        val second = MockWebServer().apply { start() }
        WebDavAuth.update(first.url("/").host, "Basic dXNlcjpwYXNz")
        try {
            first.enqueue(
                MockResponse()
                    .setResponseCode(302)
                    .setHeader("Location", second.url("/steal").toString()),
            )
            second.enqueue(MockResponse().setBody("""{"token":"leaked"}"""))
            LastFM.configure(first.url("/2.0/").toString(), "key", "secret", null)

            val failure = LastFM.getToken().exceptionOrNull() as LastFM.LastFmException

            assertEquals(302, failure.code)
            assertNull(first.takeRequest().getHeader("Authorization"))
            assertNull(second.takeRequest(100, TimeUnit.MILLISECONDS))
        } finally {
            WebDavAuth.update(null, null)
            first.shutdown()
            second.shutdown()
        }
    }

    @Test
    fun `approval URL uses the official origin and carries no secret or session`() {
        LastFM.configure(LastFM.DEFAULT_API_ENDPOINT, "key&x", "s3cret", "session-key")

        val url = LastFM.getAuthUrl("tok /?&")

        assertTrue(url.startsWith("https://www.last.fm/api/auth/?api_key=key%26x&token=tok%20%2F%3F%26"))
        assertTrue(LastFM.isAllowedAuthUrl(url))
        assertFalse(url.contains("s3cret"))
        assertFalse(url.contains("session-key"))
    }

    @Test
    fun `approval URL supports LibreFM but rejects untrusted endpoints`() {
        LastFM.configure(LastFM.LIBREFM_API_ENDPOINT, "key", "secret", null)
        val libre = LastFM.getAuthUrl("tok")
        assertEquals("https://libre.fm/api/auth?api_key=key&token=tok", libre)
        assertTrue(LastFM.isAllowedAuthUrl(libre))

        LastFM.configure("https://evil.example/2.0/", "key", "secret", null)
        assertFalse(LastFM.isAllowedAuthUrl("https://www.last.fm/api/auth/?api_key=key&token=tok"))
        assertFalse(
            runCatching { LastFM.getAuthUrl("tok") }.isSuccess,
        )
    }

    @Test
    fun `approval URL validation rejects lookalikes, wrong paths, and insecure URLs`() {
        LastFM.configure(LastFM.DEFAULT_API_ENDPOINT, "key", "secret", null)
        assertFalse(LastFM.isAllowedAuthUrl("https://www.last.fm.evil.example/api/auth/?api_key=key"))
        assertFalse(LastFM.isAllowedAuthUrl("http://www.last.fm/api/auth/?api_key=key"))
        assertFalse(LastFM.isAllowedAuthUrl("https://www.last.fm/api/other/?api_key=key"))
        assertFalse(LastFM.isAllowedAuthUrl("https://user@www.last.fm/api/auth/?api_key=key"))
        assertFalse(LastFM.isAllowedAuthUrl("not a url"))
    }

    @Test
    fun `password sign in is gone`() {
        val names = LastFM::class.java.declaredMethods.map { it.name }
        assertFalse(names.any { it.contains("MobileSession", ignoreCase = true) })
    }
}
