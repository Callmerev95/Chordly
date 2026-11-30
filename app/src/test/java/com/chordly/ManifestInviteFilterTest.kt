package com.chordly

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the party invite filters. The new host and scheme are the ones new links
 * use; the old host and scheme stay for one release but must not claim
 * autoVerify — the old domain never published an assetlinks association, and
 * the new one does not yet either.
 */
class ManifestInviteFilterTest {

    private val root: File = generateSequence(File(".").absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile }
        ?: error("repository root not found from ${File(".").absolutePath}")

    private fun manifest(relativePath: String): String = File(root, relativePath).readText()

    private val manifests = listOf("app/src/main/AndroidManifest.xml", "tv/src/main/AndroidManifest.xml")

    @Test
    fun `every manifest registers the new invite target`() {
        for (path in manifests) {
            val text = manifest(path)
            assertTrue("$path missing new invite host", text.contains("android:host=\"chordly-party.thevibehosting.com\""))
            assertTrue("$path missing chordly scheme", text.contains("android:scheme=\"chordly\""))
            assertTrue("$path missing party host", text.contains("android:host=\"party\""))
        }
    }

    @Test
    fun `every manifest keeps the legacy invite target`() {
        for (path in manifests) {
            val text = manifest(path)
            assertTrue("$path missing legacy invite host", text.contains("android:host=\"bitchord.kushagrasingh.in\""))
            assertTrue("$path missing legacy scheme", text.contains("android:scheme=\"bitchord\""))
        }
    }

    @Test
    fun `no filter claims autoVerify`() {
        for (path in manifests) {
            assertFalse("$path must not use autoVerify", manifest(path).contains("autoVerify=\"true\""))
        }
    }
}
