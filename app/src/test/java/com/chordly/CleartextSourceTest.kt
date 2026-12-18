package com.chordly

import com.chordly.data.sources.addon.cleartextAddonRefusal
import com.chordly.data.sources.cleartextAllowedFor
import com.chordly.data.sources.isLocalNetworkHost
import com.chordly.data.webdav.WebDavConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CleartextSourceTest {

    @Test
    fun `release builds refuse plain-HTTP addons with an actionable message`() {
        val refusal = cleartextAddonRefusal("http://192.168.1.10:8080", cleartextAllowed = false)
        assertNotNull(refusal)
        assertTrue(refusal!!.contains("HTTPS"))
        assertNull(cleartextAddonRefusal("https://addon.example", cleartextAllowed = false))
    }

    @Test
    fun `debug builds still allow local HTTP addon development`() {
        assertNull(cleartextAddonRefusal("http://127.0.0.1:8080", cleartextAllowed = true))
    }

    @Test
    fun `release builds refuse plain-HTTP WebDAV`() {
        val refusal = WebDavConfig.cleartextRefusal("http://dav.local", cleartextAllowed = false)
        assertNotNull(refusal)
        assertTrue(refusal!!.contains("HTTPS"))
        assertNull(WebDavConfig.cleartextRefusal("https://dav.example", cleartextAllowed = false))
        assertNull(WebDavConfig.cleartextRefusal("http://dav.local", cleartextAllowed = true))
    }

    @Test
    fun `prod allows plain HTTP only to this phone and the local network`() {
        listOf(
            "localhost", "127.0.0.1", "127.5.5.5", "::1", "[::1]",
            "192.168.1.10", "10.0.0.5", "172.16.0.1", "172.31.255.254", "100.64.0.1", "100.101.102.103",
            "fd12:3456::1", "fc00::5", "nas.local", "NAS.LOCAL.",
        ).forEach { assertTrue(it, isLocalNetworkHost(it)) }
        listOf(
            "addon.example", "8.8.8.8", "172.32.0.1", "169.254.169.254", "0.0.0.0",
            "fe80::1", "local", "evil.local.example.com", "fcc.gov",
        ).forEach { assertFalse(it, isLocalNetworkHost(it)) }
    }

    @Test
    fun `flavor policy keeps dev permissive and prod fail closed`() {
        assertTrue(cleartextAllowedFor("addon.example", "dev"))
        assertFalse(cleartextAllowedFor("addon.example", "prod"))
        assertTrue(cleartextAllowedFor("192.168.1.10", "prod"))
        assertTrue(cleartextAllowedFor("nas.local", "prod"))
        assertFalse(cleartextAllowedFor("169.254.169.254", "prod"))
    }

    @Test
    fun `manifest allows cleartext and delegates the host rule to policy`() {
        val main = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        ).firstOrNull { it.exists() }
        val dev = listOf(
            File("src/dev/AndroidManifest.xml"),
            File("app/src/dev/AndroidManifest.xml"),
        ).firstOrNull { it.exists() }
        assertNotNull("main manifest should be reachable from the app test", main)
        assertNotNull("dev manifest should be reachable from the app test", dev)
        assertTrue(main!!.readText().contains("android:usesCleartextTraffic=\"true\""))
        assertFalse(dev!!.readText().contains("android:usesCleartextTraffic"))
    }
}
