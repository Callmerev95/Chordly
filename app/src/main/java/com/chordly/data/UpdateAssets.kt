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

internal const val UPDATE_PARTIAL_SUFFIX = ".part"
private const val UPDATE_PARTIAL_META_SUFFIX = ".part.meta"

internal data class PartialDownloadInfo(
    val version: String,
    val url: String,
    val sizeBytes: Long?,
    val sha256: String,
)

internal fun partialInfoFile(partial: File): File =
    File(partial.parentFile, partial.name + ".meta")

internal fun readPartialInfo(partial: File): PartialDownloadInfo? = runCatching {
    val fields = partialInfoFile(partial).readLines()
        .mapNotNull { line ->
            val split = line.indexOf('=')
            if (split <= 0) null else line.substring(0, split) to line.substring(split + 1)
        }
        .toMap()
    val version = fields["version"] ?: return null
    val url = fields["url"] ?: return null
    val sizeRaw = fields["size"] ?: return null
    val sha = fields["sha"] ?: return null
    PartialDownloadInfo(
        version = version,
        url = url,
        sizeBytes = sizeRaw.takeIf { it != "-1" }?.toLongOrNull(),
        sha256 = sha,
    )
}.getOrNull()

internal fun partialInfoMatches(
    info: PartialDownloadInfo?,
    version: String,
    url: String,
    sizeBytes: Long?,
    sha256: String?,
): Boolean {
    val expectedSha = parseSha256(sha256) ?: return false
    return info != null &&
        info.version == version &&
        info.url == url &&
        info.sizeBytes == sizeBytes &&
        parseSha256(info.sha256) == expectedSha
}

internal fun discardPartialFiles(partial: File) {
    partial.delete()
    partialInfoFile(partial).delete()
}

internal fun preparePartial(
    partial: File,
    version: String,
    url: String,
    sizeBytes: Long?,
    sha256: String?,
): Boolean {
    val expectedSha = parseSha256(sha256) ?: return false
    val info = readPartialInfo(partial)
    val length = partial.length()
    val valid = partial.isFile &&
        length > 0 &&
        partialInfoMatches(info, version, url, sizeBytes, expectedSha) &&
        (sizeBytes == null || sizeBytes < 0 || length <= sizeBytes)
    if (!valid) {
        discardPartialFiles(partial)
        runCatching {
            partialInfoFile(partial).writeText(
                buildString {
                    appendLine("version=$version")
                    appendLine("url=$url")
                    appendLine("size=${sizeBytes ?: -1L}")
                    appendLine("sha=$expectedSha")
                },
            )
        }.onFailure { discardPartialFiles(partial) }
    }
    return valid
}

internal fun clearUpdateCacheFiles(
    dir: File,
    downloadActive: Boolean,
    ready: Boolean,
) {
    if (downloadActive || ready) return
    dir.listFiles()?.forEach { file ->
        if (!file.name.endsWith(UPDATE_PARTIAL_SUFFIX) &&
            !file.name.endsWith(UPDATE_PARTIAL_META_SUFFIX)
        ) {
            file.delete()
        }
    }
}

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

internal const val UPDATE_MISSING_ROW_LIMIT = 3
internal const val UPDATE_STALL_TIMEOUT_MS = 60_000L
internal const val UPDATE_TOTAL_TIMEOUT_MS = 15 * 60 * 1_000L
internal const val UPDATE_RECHECK_INTERVAL_MS = 6 * 60 * 60 * 1_000L
internal const val UPDATE_CHECK_RETRY_MILLIS_1 = 1_000L
internal const val UPDATE_CHECK_RETRY_MILLIS_2 = 3_000L

internal enum class DownloadPollStatus {
    Running,
    Pending,
    Paused,
}

internal sealed interface DownloadPollVerdict {
    data object Continue : DownloadPollVerdict
    data object RowMissing : DownloadPollVerdict
    data object Stalled : DownloadPollVerdict
    data object TimedOut : DownloadPollVerdict
}

internal class UpdateDownloadGuard(
    private val startedAtMillis: Long,
    private val stallTimeoutMillis: Long = UPDATE_STALL_TIMEOUT_MS,
    private val totalTimeoutMillis: Long = UPDATE_TOTAL_TIMEOUT_MS,
    private val missingRowLimit: Int = UPDATE_MISSING_ROW_LIMIT,
) {
    private var lastStatus: DownloadPollStatus? = null
    private var lastBytes: Long = -1L
    private var lastProgressAtMillis: Long = startedAtMillis
    private var missingRows: Int = 0

    fun timeout(nowMillis: Long): DownloadPollVerdict? =
        if (nowMillis - startedAtMillis >= totalTimeoutMillis) DownloadPollVerdict.TimedOut else null

    fun onActiveStatus(
        status: DownloadPollStatus,
        bytesSoFar: Long,
        nowMillis: Long,
    ): DownloadPollVerdict {
        timeout(nowMillis)?.let { return it }
        missingRows = 0
        if (status != lastStatus) {
            lastStatus = status
            lastBytes = bytesSoFar
            lastProgressAtMillis = nowMillis
        } else if (status == DownloadPollStatus.Running && bytesSoFar != lastBytes) {
            lastBytes = bytesSoFar
            lastProgressAtMillis = nowMillis
        }
        if (status == DownloadPollStatus.Running &&
            nowMillis - lastProgressAtMillis >= stallTimeoutMillis
        ) {
            return DownloadPollVerdict.Stalled
        }
        return DownloadPollVerdict.Continue
    }

    fun onMissingRow(nowMillis: Long): DownloadPollVerdict {
        timeout(nowMillis)?.let { return it }
        missingRows++
        return if (missingRows >= missingRowLimit) {
            DownloadPollVerdict.RowMissing
        } else {
            DownloadPollVerdict.Continue
        }
    }
}

private const val DM_ERROR_FILE_ERROR = 1001
private const val DM_ERROR_UNHANDLED_HTTP_CODE = 1002
private const val DM_ERROR_HTTP_DATA_ERROR = 1004
private const val DM_ERROR_TOO_MANY_REDIRECTS = 1005
private const val DM_ERROR_INSUFFICIENT_SPACE = 1006
private const val DM_ERROR_DEVICE_NOT_FOUND = 1007
private const val DM_ERROR_CANNOT_RESUME = 1008
private const val DM_ERROR_FILE_ALREADY_EXISTS = 1009
private const val DM_ERROR_BLOCKED = 1010

internal fun downloadFailureMessage(reason: Int): String = when (reason) {
    DM_ERROR_INSUFFICIENT_SPACE -> "Penyimpanan penuh. Kosongkan ruang lalu coba lagi."
    DM_ERROR_FILE_ERROR -> "Tidak bisa menulis file unduhan. Coba lagi."
    DM_ERROR_UNHANDLED_HTTP_CODE -> "Server mengembalikan respons unduhan yang tidak didukung."
    DM_ERROR_HTTP_DATA_ERROR -> "Unduhan terputus karena data dari server tidak valid. Coba lagi."
    DM_ERROR_TOO_MANY_REDIRECTS -> "Server mengalihkan unduhan terlalu banyak kali."
    DM_ERROR_DEVICE_NOT_FOUND -> "Penyimpanan perangkat tidak tersedia. Coba lagi."
    DM_ERROR_CANNOT_RESUME -> "Unduhan tidak bisa dilanjutkan. Coba lagi."
    DM_ERROR_FILE_ALREADY_EXISTS -> "File unduhan sudah ada. Coba lagi."
    DM_ERROR_BLOCKED -> "Unduhan diblokir oleh kebijakan perangkat."
    in 400..599 -> "Server menolak unduhan (HTTP $reason). Coba lagi."
    else -> "Unduhan gagal. Coba lagi."
}

internal fun isTransientUpdateFailure(httpCode: Int?): Boolean =
    httpCode == null || httpCode == 403 || httpCode == 429 || httpCode in 500..599

internal fun updateCheckRetryDelay(attempt: Int, httpCode: Int?): Long? {
    if (!isTransientUpdateFailure(httpCode)) return null
    return when (attempt) {
        0 -> UPDATE_CHECK_RETRY_MILLIS_1
        1 -> UPDATE_CHECK_RETRY_MILLIS_2
        else -> null
    }
}

internal fun shouldRecheckUpdate(lastCheckAt: Long, nowMillis: Long): Boolean =
    lastCheckAt <= 0L || nowMillis - lastCheckAt >= UPDATE_RECHECK_INTERVAL_MS
