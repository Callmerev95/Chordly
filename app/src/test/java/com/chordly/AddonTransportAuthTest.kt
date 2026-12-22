package com.chordly

import com.chordly.data.Http
import com.chordly.data.proxy.ProxyConfig
import com.chordly.data.proxy.ProxyRouter
import com.chordly.data.sources.SourceStream
import com.chordly.data.sources.StreamLengthProbe
import com.chordly.data.sources.addon.AddonClient
import com.chordly.data.sources.module.ModuleManager
import com.chordly.data.webdav.WebDavAuth
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonTransportAuthTest {

    @Test
    fun addonRequestsDoNotInheritWebDavCredentials() {
        val server = MockWebServer().apply { start() }
        WebDavAuth.update(server.url("/").host, "Basic dXNlcjpwYXNz")
        try {
            server.enqueue(MockResponse().setBody("{}"))
            AddonClient.client
                .newCall(Request.Builder().url(server.url("/manifest.json")).build())
                .execute()
                .use { assertEquals(200, it.code) }
            assertNull(
                "an addon endpoint must not receive the saved WebDAV Authorization header",
                server.takeRequest().getHeader("Authorization"),
            )

            server.enqueue(MockResponse().setBody("{}"))
            Http.client
                .newCall(Request.Builder().url(server.url("/webdav")).build())
                .execute()
                .use { assertEquals(200, it.code) }
            assertEquals(
                "the WebDAV client must still authenticate its own host",
                "Basic dXNlcjpwYXNz",
                server.takeRequest().getHeader("Authorization"),
            )
        } finally {
            WebDavAuth.update(null, null)
            server.shutdown()
        }
    }

    @Test
    fun moduleIndexRequestsDoNotInheritWebDavCredentials() = runBlocking {
        val server = MockWebServer().apply { start() }
        WebDavAuth.update(server.url("/").host, "Basic dXNlcjpwYXNz")
        try {
            server.enqueue(MockResponse().setBody("""{"category:music":[]}"""))
            val result = ModuleManager("test").fetchIndex(server.url("/index.json").toString())
            assertTrue(result.isSuccess)
            assertNull(
                "a module index must not receive the saved WebDAV Authorization header",
                server.takeRequest().getHeader("Authorization"),
            )
        } finally {
            WebDavAuth.update(null, null)
            server.shutdown()
        }
    }

    @Test
    fun proxyRoutingDoesNotCarryWebDavCredentialsToAddonTraffic() {
        val proxy = MockWebServer()
        proxy.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = MockResponse().setBody("{}")
        }
        proxy.start()
        WebDavAuth.update("target.invalid", "Basic dXNlcjpwYXNz")
        ProxyRouter.setGlobal(
            ProxyConfig(enabled = true, host = proxy.url("/").host, port = proxy.url("/").port),
        )
        Http.evictConnections()
        try {
            Http.transportClient
                .newCall(Request.Builder().url("http://target.invalid/manifest.json").build())
                .execute()
                .use { assertEquals(200, it.code) }
            assertNull(
                "proxied addon traffic must not receive the WebDAV Authorization header",
                proxy.takeRequest().getHeader("Authorization"),
            )

            Http.client
                .newCall(Request.Builder().url("http://target.invalid/webdav").build())
                .execute()
                .use { assertEquals(200, it.code) }
            assertEquals(
                "the WebDAV client still authenticates its own host",
                "Basic dXNlcjpwYXNz",
                proxy.takeRequest().getHeader("Authorization"),
            )
        } finally {
            ProxyRouter.setGlobal(ProxyConfig())
            Http.evictConnections()
            WebDavAuth.update(null, null)
            proxy.shutdown()
        }
    }

    @Test
    fun addonStreamProbeDoesNotInheritWebDavCredentials() = runBlocking {
        val server = MockWebServer().apply { start() }
        WebDavAuth.update(server.url("/").host, "Basic dXNlcjpwYXNz")
        try {
            server.enqueue(
                MockResponse()
                    .setResponseCode(206)
                    .setHeader("Content-Range", "bytes 0-0/12345"),
            )
            val bytes = StreamLengthProbe.bytesOf(SourceStream(server.url("/stream").toString()))
            assertEquals(12345L, bytes)
            assertNull(
                "an addon stream probe must not receive the saved WebDAV Authorization header",
                server.takeRequest().getHeader("Authorization"),
            )
        } finally {
            WebDavAuth.update(null, null)
            server.shutdown()
        }
    }
}
