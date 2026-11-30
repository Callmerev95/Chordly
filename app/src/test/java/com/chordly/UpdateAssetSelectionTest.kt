package com.chordly

import com.chordly.data.ReleaseAsset
import com.chordly.data.downloadRejection
import com.chordly.data.parseSha256
import com.chordly.data.selectReleaseApk
import com.chordly.data.sha256Hex
import com.chordly.data.verifyApkOrDelete
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UpdateAssetSelectionTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val sha = "a".repeat(64)

    private fun asset(name: String, digest: String? = sha, size: Long? = 1024) =
        ReleaseAsset(name = name, url = "https://example.invalid/$name", sizeBytes = size, sha256 = digest)

    @Test
    fun picksDeviceAbiBeforeUniversal() {
        val universal = asset("app-prod-universal-release.apk")
        val arm64 = asset("app-prod-arm64-v8a-release.apk")
        val x86 = asset("app-prod-x86_64-release.apk")

        val selected = selectReleaseApk(
            listOf(universal, x86, arm64),
            prefix = "app-prod",
            deviceAbis = listOf("arm64-v8a"),
        )

        assertEquals(arm64, selected)
    }

    @Test
    fun neverPicksAnotherAbiWhenDeviceAbiIsAbsent() {
        val universal = asset("app-prod-universal-release.apk")
        val x86 = asset("app-prod-x86_64-release.apk")

        val selected = selectReleaseApk(
            listOf(x86, universal),
            prefix = "app-prod",
            deviceAbis = listOf("arm64-v8a"),
        )

        assertEquals(universal, selected)
    }

    @Test
    fun acceptsUnderscoreAbiNamesToo() {
        val universal = asset("app-prod-universal-release.apk")
        val arm64 = asset("app-prod_arm64-v8a.apk")

        val selected = selectReleaseApk(
            listOf(universal, arm64),
            prefix = "app-prod",
            deviceAbis = listOf("arm64-v8a"),
        )

        assertEquals(arm64, selected)
    }

    @Test
    fun ignoresAssetsOutsideTheAppPrefix() {
        val selected = selectReleaseApk(
            listOf(
                asset("ChordlyWear-prod-release.apk"),
                asset("tv-prod-universal-release.apk"),
                asset("app-prod-universal-release.apk.sha256"),
            ),
            prefix = "app-prod",
            deviceAbis = listOf("arm64-v8a"),
        )

        assertNull(selected)
    }

    @Test
    fun missingOrMalformedDigestIsRejectedBeforeDownload() {
        assertNotNull(downloadRejection(asset("app-prod-universal-release.apk", digest = null)))
        assertNotNull(downloadRejection(asset("app-prod-universal-release.apk", digest = "sha256:nope")))
        assertNull(parseSha256("sha256:nope"))
    }

    @Test
    fun validDigestWithoutSizeIsDownloadable() {
        assertNull(downloadRejection(asset("app-prod-universal-release.apk", size = null)))
    }

    @Test
    fun validDigestAndMatchingSizeIsAccepted() {
        val file = write("payload")
        val digest = sha256Hex(file)!!

        assertNull(verifyApkOrDelete(file, file.length(), digest))
        assertTrue(file.exists())
    }

    @Test
    fun validDigestWithoutSizeIsAccepted() {
        val file = write("payload")
        val digest = sha256Hex(file)!!

        assertNull(verifyApkOrDelete(file, null, digest))
        assertTrue(file.exists())
    }

    @Test
    fun wrongSizeIsRejectedAndDeleted() {
        val file = write("payload")
        val digest = sha256Hex(file)!!

        val error = verifyApkOrDelete(file, file.length() + 1, digest)

        assertNotNull(error)
        assertTrue(!file.exists())
    }

    @Test
    fun wrongDigestIsRejectedAndDeleted() {
        val file = write("payload")

        val error = verifyApkOrDelete(file, null, "b".repeat(64))

        assertNotNull(error)
        assertTrue(!file.exists())
    }

    @Test
    fun fileWithoutExpectedDigestIsRejectedAndDeleted() {
        val file = write("payload")

        val error = verifyApkOrDelete(file, null, null)

        assertNotNull(error)
        assertTrue(!file.exists())
    }

    private fun write(contents: String): File =
        temp.newFile("chordly-update.apk").apply { writeText(contents) }
}
