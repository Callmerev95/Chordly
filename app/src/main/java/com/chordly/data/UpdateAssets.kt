package com.chordly.data

import java.io.File
import java.security.MessageDigest

internal data class ReleaseAsset(
    val name: String,
    val url: String,
    val sizeBytes: Long?,
    val sha256: String?,
)

private val SHA256_HEX = Regex("^[a-f0-9]{64}$")

internal fun parseSha256(raw: String?): String? {
    val value = raw?.trim()?.removePrefix("sha256:")?.lowercase() ?: return null
    return value.takeIf { SHA256_HEX.matches(it) }
}

/**
 * The release asset this build should install: an APK carrying [prefix] whose
 * name matches one of the device's ABIs, else the universal build. ABI must win
 * over universal, or every device would download the larger APK.
 */
internal fun selectReleaseApk(
    assets: List<ReleaseAsset>,
    prefix: String,
    deviceAbis: List<String>,
): ReleaseAsset? {
    val candidates = assets.filter { asset ->
        asset.name.startsWith(prefix, ignoreCase = true) &&
            asset.name.endsWith(".apk", ignoreCase = true)
    }
    val byAbi = deviceAbis.firstNotNullOfOrNull { abi ->
        candidates.firstOrNull { matchesAbi(assetStem(it.name), abi) }
    }
    return byAbi ?: candidates.firstOrNull { isUniversal(assetStem(it.name)) }
}

/** Why [asset] cannot be downloaded, or null when it is safe to enqueue. */
internal fun downloadRejection(asset: ReleaseAsset): String? {
    if (parseSha256(asset.sha256) == null) {
        return "Rilis tidak menyediakan checksum; unduh manual."
    }
    if (asset.sizeBytes != null && asset.sizeBytes < 0) {
        return "Ukuran aset rilis tidak valid; unduh manual."
    }
    return null
}

/**
 * Verifies [file] against the release metadata, deleting it on any mismatch.
 * Returns null when the APK is intact, else the reason it was rejected.
 *
 * SHA-256 is the integrity check and is required; size is only an extra check
 * when the release published one.
 */
internal fun verifyApkOrDelete(
    file: File,
    expectedSize: Long?,
    expectedSha256: String?,
): String? {
    val expected = parseSha256(expectedSha256)
    if (expected == null) {
        file.delete()
        return "Checksum update tidak tersedia; unduh manual."
    }
    if (!file.isFile) return "File update tidak ditemukan."
    if (expectedSize != null && expectedSize >= 0 && file.length() != expectedSize) {
        file.delete()
        return "Ukuran file update tidak cocok."
    }
    val actual = sha256Hex(file)
    if (actual == null || actual != expected) {
        file.delete()
        return "Checksum file update tidak cocok."
    }
    return null
}

internal fun sha256Hex(file: File): String? = runCatching {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    digest.digest().joinToString("") { byte -> "%02x".format(byte) }
}.getOrNull()

private fun assetStem(name: String): String =
    name.removeSuffix(".apk").removeSuffix(".APK")

private fun matchesAbi(stem: String, abi: String): Boolean {
    val lower = stem.lowercase()
    val token = abi.lowercase()
    return lower.endsWith("-$token") ||
        lower.endsWith("_$token") ||
        lower.contains("-$token-") ||
        lower.contains("_${token}_")
}

private fun isUniversal(stem: String): Boolean {
    val lower = stem.lowercase()
    return lower.endsWith("-universal") ||
        lower.endsWith("_universal") ||
        lower.contains("-universal-") ||
        lower.contains("_universal_")
}
