package com.chordly

import com.chordly.data.ReleaseAsset
import com.chordly.data.selectReleaseApk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateApkPrefixTest {

    private fun asset(name: String) = ReleaseAsset(
        name = name,
        url = "https://example.invalid/$name",
        sizeBytes = 1024,
        sha256 = "a".repeat(64),
    )

    @Test
    fun tvPrefixSelectsRealTvReleaseAssets() {
        assertEquals("tv-prod", BuildConfig.UPDATE_APK_PREFIX)

        val universal = asset("tv-prod-universal-release.apk")
        val arm64 = asset("tv-prod-arm64-v8a-release.apk")

        assertEquals(
            arm64,
            selectReleaseApk(
                listOf(universal, arm64),
                prefix = BuildConfig.UPDATE_APK_PREFIX,
                deviceAbis = listOf("arm64-v8a"),
            ),
        )
        assertEquals(
            universal,
            selectReleaseApk(
                listOf(universal),
                prefix = BuildConfig.UPDATE_APK_PREFIX,
                deviceAbis = listOf("arm64-v8a"),
            ),
        )
    }

    @Test
    fun tvPrefixDoesNotPickPhoneOrWearAssets() {
        val assets = listOf(
            asset("app-prod-universal-release.apk"),
            asset("ChordlyWear-prod-release.apk"),
        )

        assertNull(
            selectReleaseApk(
                assets,
                prefix = BuildConfig.UPDATE_APK_PREFIX,
                deviceAbis = listOf("arm64-v8a"),
            ),
        )
    }
}
