package com.chordly.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.chordly.BuildConfig
import com.chordly.data.DebugLog as Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

object AppUpdateChecker {

    data class UpdateInfo(
        val version: String,
        val releaseUrl: String,
        val apkUrl: String?,
        val notes: String?,
        val apkSizeBytes: Long? = null,
        val apkSha256: String? = null,
    )

    internal data class UpdateCandidate(
        val release: JsonObject,
        val version: String,
        val asset: ReleaseAsset?,
    )

    private const val CACHE_SUBDIR = "updates"
    private const val MAX_RETRIES = 5
    private const val RETRY_BASE_DELAY_MS = 1_000L
    private const val TAG = "AppUpdate"
    private const val PREFS_NAME = "app_update_prefs"
    private const val KEY_LAST_CHECK = "update_last_check_at"
    private const val TV_APK_PREFIX = "tv-prod"

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/Callmerev95/Chordly-release/releases/latest"
    private const val RECENT_RELEASES_URL =
        "https://api.github.com/repos/Callmerev95/Chordly-release/releases?per_page=30"

    private val json = Json { ignoreUnknownKeys = true }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadQueue = UpdateDownloadQueue(downloadScope)
    private val checkInFlight = AtomicBoolean(false)

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var downloadCancelled = false

    private sealed interface CheckAttempt {
        data object Ok : CheckAttempt
        data class HttpFailure(val code: Int?) : CheckAttempt
        data object ParseFailure : CheckAttempt
    }

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available = _available.asStateFlow()

    sealed interface DownloadState {
        data object Idle : DownloadState
        data class Downloading(val fraction: Float) : DownloadState
        data class Ready(val file: File) : DownloadState
        data class Failed(val message: String) : DownloadState
    }

    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download = _download.asStateFlow()

    private fun getPrefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getApkFile(context: Context, version: String): File {
        val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
        return File(dir, "chordly-$version.apk")
    }

    fun getDownloadedApk(context: Context): File? {
        val info = _available.value ?: return null
        val file = getApkFile(context, info.version)
        if (!file.isFile || file.length() <= 0L) return null
        return if (verifyApkOrDelete(file, info.apkSizeBytes, info.apkSha256) == null) file else null
    }

    suspend fun check(context: Context) = withContext(Dispatchers.IO) {
        if (!checkInFlight.compareAndSet(false, true)) return@withContext
        try {
            runCheck(context.applicationContext)
        } finally {
            checkInFlight.set(false)
        }
    }

    private suspend fun runCheck(context: Context) {
        var retries = 0
        var parseRetried = false
        while (true) {
            val attempt = try {
                checkOnce()
            } catch (error: CancellationException) {
                throw error
            } catch (error: IOException) {
                Log.w(TAG, "update check transient failure", error)
                CheckAttempt.HttpFailure(null)
            } catch (error: Exception) {
                Log.w(TAG, "update check parse failure", error)
                CheckAttempt.ParseFailure
            }
            if (parseRetried && attempt != CheckAttempt.Ok) {
                recordCheck(context)
                return
            }
            when (attempt) {
                CheckAttempt.Ok -> {
                    recordCheck(context)
                    return
                }
                is CheckAttempt.HttpFailure -> {
                    val retryDelay = updateCheckRetryDelay(retries, attempt.code)
                    if (retryDelay == null) {
                        recordCheck(context)
                        return
                    }
                    Log.d(TAG, "retrying update check in ${retryDelay}ms after HTTP ${attempt.code}")
                    delay(retryDelay)
                    retries++
                }
                CheckAttempt.ParseFailure -> {
                    if (parseRetried) {
                        recordCheck(context)
                        return
                    }
                    parseRetried = true
                    Log.w(TAG, "retrying update check once after a malformed response")
                    delay(UPDATE_CHECK_RETRY_MILLIS_1)
                }
            }
        }
    }

    private fun checkOnce(): CheckAttempt {
        val prefix = BuildConfig.UPDATE_APK_PREFIX
        val abis = Build.SUPPORTED_ABIS.toList()
        val isTv = prefix == TV_APK_PREFIX
        val request = Request.Builder()
            .url(if (isTv) RECENT_RELEASES_URL else LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        Http.client.newCall(request).execute().use { response ->
            Log.d(TAG, "release API HTTP ${response.code}")
            if (!response.isSuccessful) return CheckAttempt.HttpFailure(response.code)
            val body = response.body?.string() ?: return CheckAttempt.ParseFailure
            val parsed = json.parseToJsonElement(body)
            val candidate = if (isTv) {
                val releases = parsed as? JsonArray ?: return CheckAttempt.ParseFailure
                findTvUpdate(releases, abis, prefix) ?: run {
                    Log.d(TAG, "no TV release asset found")
                    return CheckAttempt.Ok
                }
            } else {
                val release = parsed as? JsonObject ?: return CheckAttempt.ParseFailure
                val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull
                    ?: return CheckAttempt.ParseFailure
                UpdateCandidate(
                    release = release,
                    version = tag.removePrefix("v"),
                    asset = selectReleaseApk(releaseAssets(release), prefix, abis),
                )
            }
            val url = candidate.release["html_url"]?.jsonPrimitive?.contentOrNull
                ?: return CheckAttempt.ParseFailure
            val asset = candidate.asset
            val notes = candidate.release["body"]?.jsonPrimitive?.contentOrNull
            val latest = candidate.version
            val newer = isNewer(latest, BuildConfig.VERSION_NAME)
            Log.d(
                TAG,
                "latest=$latest current=${BuildConfig.VERSION_NAME} " +
                    "isNewer=$newer asset=${asset?.name} sha=${asset?.sha256 != null}",
            )
            if (newer) {
                _available.value = UpdateInfo(
                    version = latest,
                    releaseUrl = url,
                    apkUrl = asset?.url,
                    notes = notes,
                    apkSizeBytes = asset?.sizeBytes,
                    apkSha256 = asset?.sha256,
                )
            }
            return CheckAttempt.Ok
        }
    }

    internal fun findTvUpdate(
        releases: JsonArray,
        supportedAbis: List<String>,
        prefix: String,
    ): UpdateCandidate? {
        var best: UpdateCandidate? = null
        for (release in releases.filterIsInstance<JsonObject>()) {
            if (release["draft"]?.jsonPrimitive?.contentOrNull == "true") continue
            if (release["prerelease"]?.jsonPrimitive?.contentOrNull == "true") continue
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: continue
            val version = tag.removePrefix("v")
            if (version.firstOrNull()?.isDigit() != true) continue
            val asset = selectReleaseApk(releaseAssets(release), prefix, supportedAbis) ?: continue
            if (best == null || isNewer(version, best.version)) {
                best = UpdateCandidate(release, version, asset)
            }
        }
        return best
    }

    private fun recordCheck(context: Context) {
        getPrefs(context).edit()
            .putLong(KEY_LAST_CHECK, System.currentTimeMillis())
            .apply()
    }

    fun recheckIfStale(context: Context) {
        val appContext = context.applicationContext
        val lastCheck = getPrefs(appContext).getLong(KEY_LAST_CHECK, 0L)
        if (!shouldRecheckUpdate(lastCheck, System.currentTimeMillis())) return
        scope.launch { check(appContext) }
    }

    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        val active = downloadQueue.isActive
        val ready = _download.value is DownloadState.Ready
        if (active || ready) return@withContext
        clearUpdateCacheFiles(File(context.cacheDir, CACHE_SUBDIR), active, ready)
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.listFiles()?.forEach { file ->
            if (file.name.startsWith("chordly-", ignoreCase = true) &&
                file.name.endsWith(".apk", ignoreCase = true)
            ) {
                file.delete()
            }
        }
    }

    private fun releaseAssets(release: JsonObject): List<ReleaseAsset> = runCatching {
        release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.mapNotNull { asset ->
                if (asset["state"]?.jsonPrimitive?.contentOrNull != "uploaded") {
                    return@mapNotNull null
                }
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val size = asset["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                val sha = parseSha256(asset["digest"]?.jsonPrimitive?.contentOrNull)
                ReleaseAsset(name, url, size, sha)
            }
            .orEmpty()
    }.getOrDefault(emptyList())

    fun startDownload(context: Context) {
        val appContext = context.applicationContext
        downloadQueue.start { downloadApk(appContext) }
    }

    suspend fun downloadApk(context: Context): Unit = withContext(Dispatchers.IO) {
        val info = _available.value ?: return@withContext
        val url = info.apkUrl ?: return@withContext
        val rejection = downloadRejection(
            ReleaseAsset(
                name = "",
                url = url,
                sizeBytes = info.apkSizeBytes,
                sha256 = info.apkSha256,
            ),
        )
        if (rejection != null) {
            _download.value = DownloadState.Failed(rejection)
            return@withContext
        }
        val expectedSha = parseSha256(info.apkSha256) ?: return@withContext
        downloadCancelled = false
        _download.value = DownloadState.Downloading(0f)

        val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
        val target = File(dir, "chordly-${info.version}.apk")
        val partial = File(dir, target.name + UPDATE_PARTIAL_SUFFIX)
        val meta = partialInfoFile(partial)

        if (target.isFile && verifyApkOrDelete(target, info.apkSizeBytes, expectedSha) == null) {
            discardPartialFiles(partial)
            _download.value = DownloadState.Ready(target)
            return@withContext
        }
        dir.listFiles()?.forEach { if (it != partial && it != meta) it.delete() }
        preparePartial(partial, info.version, url, info.apkSizeBytes, expectedSha)

        var attempt = 0
        while (true) {
            try {
                if (!transfer(url, partial)) {
                    _download.value = DownloadState.Idle
                    return@withContext
                }
                val failure = verifyApkOrDelete(partial, info.apkSizeBytes, expectedSha)
                if (failure != null) {
                    discardPartialFiles(partial)
                    _download.value = DownloadState.Failed(failure)
                    return@withContext
                }
                target.delete()
                if (!partial.renameTo(target)) {
                    throw IOException("Tidak bisa menyimpan file update. Coba lagi.")
                }
                discardPartialFiles(partial)
                _download.value = DownloadState.Ready(target)
                return@withContext
            } catch (e: CancellationException) {
                _download.value = DownloadState.Idle
                throw e
            } catch (e: IOException) {
                if (downloadCancelled) {
                    _download.value = DownloadState.Idle
                    return@withContext
                }
                if (++attempt > MAX_RETRIES) {
                    _download.value = DownloadState.Failed(e.message ?: "Unduhan gagal. Coba lagi.")
                    return@withContext
                }
                delay(RETRY_BASE_DELAY_MS shl (attempt - 1))
            } catch (e: Exception) {
                _download.value = if (downloadCancelled) {
                    DownloadState.Idle
                } else {
                    DownloadState.Failed(e.message ?: "Unduhan gagal. Coba lagi.")
                }
                return@withContext
            }
        }
    }

    private fun isTransient(code: Int): Boolean =
        code == 408 || code == 425 || code == 429 || code >= 500

    internal fun transfer(url: String, partial: File): Boolean {
        val have = partial.length()
        val request = Request.Builder().url(url)
            .header("Accept-Encoding", "identity")
            .apply { if (have > 0) header("Range", "bytes=$have-") }
            .build()
        val call = Http.client.newCall(request)
        activeCall = call
        try {
            if (downloadCancelled) return false
            call.execute().use { response ->
                if (response.code == 416) {
                    val size = response.header("Content-Range")?.substringAfter("/")?.trim()?.toLongOrNull()
                    if (size == have && have > 0) return true
                    discardPartialFiles(partial)
                    throw IOException("Unduhan tidak bisa dilanjutkan. Coba lagi.")
                }
                if (isTransient(response.code)) {
                    throw IOException("Server sementara tidak tersedia (HTTP ${response.code}). Coba lagi.")
                }
                if (!response.isSuccessful) {
                    throw IOException("Server menolak unduhan (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IOException("Respons unduhan kosong.")
                val resumed = response.code == 206 && have > 0
                if (resumed) {
                    val start = response.header("Content-Range")
                        ?.removePrefix("bytes ")?.substringBefore("-")?.toLongOrNull()
                    if (start != have) {
                        discardPartialFiles(partial)
                        throw IOException("Server melanjutkan unduhan dari posisi yang salah.")
                    }
                }
                val offset = if (resumed) have else 0L
                val remaining = body.contentLength().takeIf { it > 0 }
                val total = remaining?.let { it + offset }

                var written = offset
                body.byteStream().use { input ->
                    FileOutputStream(partial, resumed).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (downloadCancelled) return false
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            written += read
                            total?.let {
                                _download.value =
                                    DownloadState.Downloading((written.toFloat() / it).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                if (total != null && written != total) {
                    throw IOException("Koneksi terputus sebelum unduhan selesai.")
                }
            }
        } finally {
            activeCall = null
        }
        return true
    }

    fun cancelDownload() {
        downloadCancelled = true
        activeCall?.cancel()
        downloadQueue.cancel()
    }

    fun onDownloadCompleted(context: Context, downloadId: Long) = Unit

    fun resetDownload() {
        _download.value = DownloadState.Idle
    }

    fun installApk(context: Context, file: File) {
        val info = _available.value
        if (info == null) {
            _download.value = DownloadState.Failed("Informasi update tidak tersedia. Coba lagi.")
            return
        }
        val verifyError = verifyApkOrDelete(file, info.apkSizeBytes, info.apkSha256)
        if (verifyError != null) {
            _download.value = DownloadState.Failed(verifyError)
            return
        }

        val archive = runCatching {
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        }.getOrNull()
        if (archive == null || archive.packageName != context.packageName) {
            file.delete()
            _download.value = DownloadState.Failed("Paket APK tidak cocok dengan aplikasi ini.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            if (opened) return
        }
        val launched = runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            context.startActivity(
                Intent(Intent.ACTION_INSTALL_PACKAGE)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                    .putExtra(Intent.EXTRA_RETURN_RESULT, true)
                    .addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_ACTIVITY_NEW_TASK,
                    ),
            )
        }.isSuccess
        if (!launched) {
            _download.value = DownloadState.Failed("Tidak bisa membuka installer update.")
        }
    }

    private data class ParsedVersion(val parts: List<Int>, val isPreRelease: Boolean)

    private fun parseVersion(raw: String): ParsedVersion {
        val dash = raw.indexOf('-')
        val base = if (dash >= 0) raw.substring(0, dash) else raw
        return ParsedVersion(base.split(".").map { it.toIntOrNull() ?: 0 }, dash >= 0)
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val l = parseVersion(latest)
        val c = parseVersion(current)
        for (i in 0 until maxOf(l.parts.size, c.parts.size)) {
            val a = l.parts.getOrElse(i) { 0 }
            val b = c.parts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return c.isPreRelease && !l.isPreRelease
    }
}

internal class UpdateDownloadQueue(private val scope: CoroutineScope) {
    @Volatile
    private var job: Job? = null

    val isActive: Boolean
        get() = job?.isActive == true

    fun start(block: suspend () -> Unit) {
        if (job?.isActive == true) return
        val previous = job
        job = scope.launch {
            previous?.join()
            block()
        }
    }

    fun cancel() {
        job?.cancel()
    }
}
