package com.chordly

import com.chordly.data.sources.addon.AddonUrlCodec
import com.chordly.data.sources.addon.cleartextAddonRefusal
import com.chordly.data.sources.cleartextAllowedFor
import com.chordly.data.webdav.WebDavConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonUrlCodecTest {

    private val base = "https://addon.example.com/token-path"

    @Test
    fun `base64 share blob decodes back to its base URL`() {
        val blob = AddonUrlCodec.encode(base)
        assertNull("plain URL is not a share blob", AddonUrlCodec.decode(base))
        assertEquals(base, AddonUrlCodec.decode(blob))
        assertEquals(base, AddonUrlCodec.resolve(blob))
    }

    @Test
    fun `plain JSON and plain URL keep working`() {
        assertEquals(base, AddonUrlCodec.resolve("""{"url":"$base"}"""))
        assertEquals(base, AddonUrlCodec.resolve("""{"baseUrl":"$base"}"""))
        assertEquals(base, AddonUrlCodec.resolve("  $base/  ").trim().trimEnd('/'))
    }

    @Test
    fun `Chordly share scheme wraps the blob without leaking the host`() {
        val blob = AddonUrlCodec.encode(base)
        assertEquals(base, AddonUrlCodec.decode("chordly-addon://$blob"))
        assertFalse(blob.contains("addon.example"))
    }

    @Test
    fun `broken oversized and non-HTTP blobs are rejected`() {
        assertNull(AddonUrlCodec.decode("not valid base64!!!"))
        assertNull(AddonUrlCodec.decode(AddonUrlCodec.encode(base).dropLast(4) + "!!!!"))
        assertNull(AddonUrlCodec.decode("a".repeat(5_000)))
        assertNull(AddonUrlCodec.decode(AddonUrlCodec.encode("file:///etc/passwd")))
        assertNull(AddonUrlCodec.decode(AddonUrlCodec.encode("javascript:alert(1)")))
        val forbidden = """{"url":"file:///etc/passwd"}"""
        assertNull(AddonUrlCodec.decode(forbidden))
        assertEquals(forbidden, AddonUrlCodec.resolve(forbidden))
    }

    @Test
    fun `decoded cleartext URL still obeys the prod host policy`() {
        val local = AddonUrlCodec.decode(AddonUrlCodec.encode("http://192.168.1.10:8080"))!!
        val public = AddonUrlCodec.decode(AddonUrlCodec.encode("http://8.8.8.8/addon"))!!
        assertEquals("http://192.168.1.10:8080", local)
        assertEquals("http://8.8.8.8/addon", public)

        val localAllowed = cleartextAllowedFor("192.168.1.10", "prod")
        val publicAllowed = cleartextAllowedFor("8.8.8.8", "prod")
        assertTrue(localAllowed)
        assertFalse(publicAllowed)
        assertNull(cleartextAddonRefusal(local, localAllowed))
        assertNotNull(cleartextAddonRefusal(public, publicAllowed))
        assertNull(WebDavConfig.cleartextRefusal(local, localAllowed))
        assertNotNull(WebDavConfig.cleartextRefusal(public, publicAllowed))
    }
}
