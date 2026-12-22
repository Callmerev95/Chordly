package com.chordly

import com.chordly.data.AppUpdateChecker
import com.chordly.data.ReleaseAsset
import com.chordly.data.selectReleaseApk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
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

    private fun assetJson(name: String) =
        """{"name":"$name","browser_download_url":"https://example.invalid/$name","state":"uploaded","digest":"sha256:${"a".repeat(64)}","size":1024}"""

    private fun release(
        tag: String,
        vararg assets: String,
        draft: Boolean = false,
        prerelease: Boolean = false,
    ) = """{"tag_name":"$tag","draft":$draft,"prerelease":$prerelease,"assets":[${assets.joinToString(",") { assetJson(it) }}]}"""

    private fun releases(vararg releases: String) =
        Json.parseToJsonElement(releases.joinToString(",", "[", "]")).jsonArray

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

    @Test
    fun tvSkipsNewerReleaseWithoutTvApk() {
        val update = AppUpdateChecker.findTvUpdate(
            releases(
                release("v1.12", "app-prod-universal-release.apk"),
                release("v1.11", "app-prod-universal-release.apk", "tv-prod-universal-release.apk"),
            ),
            listOf("arm64-v8a"),
            BuildConfig.UPDATE_APK_PREFIX,
        )

        assertEquals("1.11", update?.version)
        assertEquals("tv-prod-universal-release.apk", update?.asset?.name)
    }

    @Test
    fun tvPicksNewestReleaseThatCarriesTvApk() {
        val update = AppUpdateChecker.findTvUpdate(
            releases(
                release("v1.10", "tv-prod-universal-release.apk"),
                release("v1.11", "tv-prod-arm64-v8a-release.apk", "tv-prod-universal-release.apk"),
                release("v1.12", "app-prod-universal-release.apk"),
            ),
            listOf("arm64-v8a"),
            BuildConfig.UPDATE_APK_PREFIX,
        )

        assertEquals("1.11", update?.version)
        assertEquals("tv-prod-arm64-v8a-release.apk", update?.asset?.name)
    }

    @Test
    fun tvSkipsDraftAndPrereleaseEvenWhenTheyHaveTvApk() {
        val update = AppUpdateChecker.findTvUpdate(
            releases(
                release("v1.12", "tv-prod-universal-release.apk", draft = true),
                release("v1.11", "tv-prod-universal-release.apk", prerelease = true),
                release("v1.10", "tv-prod-universal-release.apk"),
            ),
            listOf("arm64-v8a"),
            BuildConfig.UPDATE_APK_PREFIX,
        )

        assertEquals("1.10", update?.version)
    }

    @Test
    fun tvHasNothingWhenNoReleaseCarriesTvApk() {
        val update = AppUpdateChecker.findTvUpdate(
            releases(release("v1.12", "app-prod-universal-release.apk")),
            listOf("arm64-v8a"),
            BuildConfig.UPDATE_APK_PREFIX,
        )

        assertNull(update)
    }
}
