package com.chordly.data

import android.app.DownloadManager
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.File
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

    private const val CACHE_SUBDIR = "updates"
    private const val TAG = "AppUpdate"
    private const val PREFS_NAME = "app_update_prefs"
    private const val KEY_DOWNLOAD_ID = "update_download_id"
    private const val KEY_DOWNLOAD_VERSION = "update_download_version"
    private const val KEY_DOWNLOAD_SIZE = "update_download_size"
    private const val KEY_DOWNLOAD_SHA = "update_download_sha256"
    private const val KEY_DOWNLOAD_STARTED = "update_download_started_at"
    private const val KEY_LAST_CHECK = "update_last_check_at"

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/Callmerev95/Chordly-release/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val checkInFlight = AtomicBoolean(false)
    private var pollingJob: Job? = null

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
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "Download").apply { mkdirs() }
        return File(dir, "chordly-$version.apk")
    }

    fun getDownloadedApk(context: Context): File? {
        val version = _available.value?.version
            ?: getPrefs(context).getString(KEY_DOWNLOAD_VERSION, null)
            ?: return null
        val file = getApkFile(context, version)
        return if (file.exists() && file.length() > 0) file else null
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
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        Http.client.newCall(request).execute().use { response ->
            Log.d(TAG, "release API HTTP ${response.code}")
            if (!response.isSuccessful) return CheckAttempt.HttpFailure(response.code)
            val body = response.body?.string() ?: return CheckAttempt.ParseFailure
            val release = json.parseToJsonElement(body) as? JsonObject ?: return CheckAttempt.ParseFailure
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: return CheckAttempt.ParseFailure
            val url = release["html_url"]?.jsonPrimitive?.contentOrNull ?: return CheckAttempt.ParseFailure
            val asset = selectReleaseApk(
                releaseAssets(release),
                BuildConfig.UPDATE_APK_PREFIX,
                Build.SUPPORTED_ABIS.toList(),
            )
            val notes = release["body"]?.jsonPrimitive?.contentOrNull
            val latest = tag.removePrefix("v")
            val newer = isNewer(latest, BuildConfig.VERSION_NAME)
            Log.d(
                TAG,
                "tag=$tag latest=$latest current=${BuildConfig.VERSION_NAME} " +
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
        File(context.cacheDir, CACHE_SUBDIR).listFiles()?.forEach { it.delete() }
        val prefs = getPrefs(context)
        val savedVersion = prefs.getString(KEY_DOWNLOAD_VERSION, null)
        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        downloadsDir?.listFiles()?.forEach { file ->
            if (file.name.startsWith("chordly-", ignoreCase = true) && file.name.endsWith(".apk", ignoreCase = true)) {
                if (savedVersion == null || file.name != "chordly-$savedVersion.apk") {
                    file.delete()
                }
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

    fun downloadApk(context: Context) {
        val info = _available.value ?: return
        val url = info.apkUrl ?: return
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
            return
        }
        val sha = parseSha256(info.apkSha256) ?: return
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        val target = getApkFile(context, info.version)

        if (_download.value is DownloadState.Ready &&
            verifyApkOrDelete(target, info.apkSizeBytes, sha) == null
        ) {
            _download.value = DownloadState.Ready(target)
            return
        }

        cancelDownload(context)

        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle("Chordly v${info.version}")
            .setDescription("Downloading update...")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, target.name)

        val downloadId = try {
            dm.enqueue(request)
        } catch (error: Exception) {
            Log.w(TAG, "download enqueue failed", error)
            _download.value = DownloadState.Failed("Tidak bisa memulai unduhan. Coba lagi.")
            return
        }
        val startedAt = System.currentTimeMillis()
        getPrefs(context).edit()
            .putLong(KEY_DOWNLOAD_ID, downloadId)
            .putString(KEY_DOWNLOAD_VERSION, info.version)
            .putLong(KEY_DOWNLOAD_SIZE, info.apkSizeBytes ?: -1L)
            .putString(KEY_DOWNLOAD_SHA, sha)
            .putLong(KEY_DOWNLOAD_STARTED, startedAt)
            .apply()

        _download.value = DownloadState.Downloading(0f)
        startPolling(context, downloadId, info.version, info.apkSizeBytes, sha, startedAt)
    }

    private fun startPolling(
        context: Context,
        downloadId: Long,
        version: String,
        expectedSize: Long?,
        expectedSha256: String?,
        startedAtMillis: Long,
    ) {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: run {
                _download.value = DownloadState.Failed("Layanan unduhan tidak tersedia. Coba lagi.")
                return@launch
            }
            val guard = UpdateDownloadGuard(startedAtMillis)
            while (isActive) {
                val now = System.currentTimeMillis()
                if (guard.timeout(now) != null) {
                    failDownload(context, downloadId, version, "Unduhan melebihi batas waktu. Coba lagi.")
                    return@launch
                }
                try {
                    var verdict: DownloadPollVerdict = DownloadPollVerdict.Continue
                    val cursor = dm.query(DownloadManager.Query().setFilterById(downloadId))
                    try {
                        if (cursor != null && cursor.moveToFirst()) {
                            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            val status = if (statusIdx != -1) cursor.getInt(statusIdx) else -1
                            when (status) {
                                DownloadManager.STATUS_RUNNING,
                                DownloadManager.STATUS_PENDING,
                                DownloadManager.STATUS_PAUSED -> {
                                    val soFarIdx =
                                        cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                                    val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                                    val soFar = if (soFarIdx != -1) cursor.getLong(soFarIdx) else 0L
                                    val total = if (totalIdx != -1) cursor.getLong(totalIdx) else 0L
                                    val pollStatus = when (status) {
                                        DownloadManager.STATUS_RUNNING -> DownloadPollStatus.Running
                                        DownloadManager.STATUS_PENDING -> DownloadPollStatus.Pending
                                        else -> DownloadPollStatus.Paused
                                    }
                                    verdict = guard.onActiveStatus(pollStatus, soFar, now)
                                    if (verdict == DownloadPollVerdict.Continue) {
                                        val fraction = if (total > 0) {
                                            (soFar.toFloat() / total).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        _download.value = DownloadState.Downloading(fraction)
                                    }
                                }
                                DownloadManager.STATUS_SUCCESSFUL -> {
                                    _download.value = verifiedDownload(
                                        context,
                                        version,
                                        expectedSize,
                                        expectedSha256,
                                    )
                                    return@launch
                                }
                                DownloadManager.STATUS_FAILED -> {
                                    val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                                    val reason = if (reasonIdx != -1) cursor.getInt(reasonIdx) else -1
                                    _download.value = DownloadState.Failed(downloadFailureMessage(reason))
                                    return@launch
                                }
                                else -> {
                                    verdict = guard.onMissingRow(now)
                                }
                            }
                        } else {
                            verdict = guard.onMissingRow(now)
                        }
                    } finally {
                        cursor?.close()
                    }
                    when (verdict) {
                        DownloadPollVerdict.Stalled -> {
                            failDownload(context, downloadId, version, "Unduhan berhenti. Coba lagi.")
                            return@launch
                        }
                        DownloadPollVerdict.TimedOut -> {
                            failDownload(context, downloadId, version, "Unduhan melebihi batas waktu. Coba lagi.")
                            return@launch
                        }
                        DownloadPollVerdict.RowMissing -> {
                            pollingJob?.cancel()
                            pollingJob = null
                            getApkFile(context, version).delete()
                            clearDownloadPrefs(context)
                            _download.value = DownloadState.Idle
                            return@launch
                        }
                        DownloadPollVerdict.Continue -> Unit
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w(TAG, "download poll failed", error)
                }
                delay(500)
            }
        }
    }

    private fun failDownload(context: Context, downloadId: Long, version: String, message: String) {
        pollingJob?.cancel()
        pollingJob = null
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        runCatching { dm?.remove(downloadId) }
        getApkFile(context, version).delete()
        clearDownloadPrefs(context)
        _download.value = DownloadState.Failed(message)
    }

    private fun clearDownloadPrefs(context: Context) {
        getPrefs(context).edit()
            .remove(KEY_DOWNLOAD_ID)
            .remove(KEY_DOWNLOAD_VERSION)
            .remove(KEY_DOWNLOAD_SIZE)
            .remove(KEY_DOWNLOAD_SHA)
            .remove(KEY_DOWNLOAD_STARTED)
            .apply()
    }

    fun onDownloadCompleted(context: Context, downloadId: Long) {
        val prefs = getPrefs(context)
        val savedId = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (savedId != downloadId) return

        val version = _available.value?.version ?: prefs.getString(KEY_DOWNLOAD_VERSION, null) ?: return
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        val cursor = dm.query(DownloadManager.Query().setFilterById(downloadId))
        if (cursor != null && cursor.moveToFirst()) {
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val status = if (statusIdx != -1) cursor.getInt(statusIdx) else -1
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                pollingJob?.cancel()
                val (size, sha) = expectedDownload(context)
                _download.value = verifiedDownload(context, version, size, sha)
            } else if (status == DownloadManager.STATUS_FAILED) {
                pollingJob?.cancel()
                val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                val reason = if (reasonIdx != -1) cursor.getInt(reasonIdx) else -1
                _download.value = DownloadState.Failed(downloadFailureMessage(reason))
            }
            cursor.close()
        } else {
            cursor?.close()
        }
    }

    fun syncDownloadStatus(context: Context) {
        val prefs = getPrefs(context)
        val savedId = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        val savedVersion = prefs.getString(KEY_DOWNLOAD_VERSION, null)
        val currentVersion = _available.value?.version ?: savedVersion

        if (savedId == -1L) return
        if (currentVersion == null) {
            clearDownloadPrefs(context)
            _download.value = DownloadState.Idle
            return
        }

        val target = getApkFile(context, currentVersion)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        val (expectedSize, expectedSha256) = expectedDownload(context)
        val startedAt = prefs.getLong(KEY_DOWNLOAD_STARTED, 0L).takeIf { it > 0L }
            ?: System.currentTimeMillis().also {
                prefs.edit().putLong(KEY_DOWNLOAD_STARTED, it).apply()
            }
        val cursor = dm.query(DownloadManager.Query().setFilterById(savedId))
        if (cursor != null && cursor.moveToFirst()) {
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val status = if (statusIdx != -1) cursor.getInt(statusIdx) else -1
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    if (target.exists() && target.length() > 0) {
                        _download.value = verifiedDownload(
                            context,
                            currentVersion,
                            expectedSize,
                            expectedSha256,
                        )
                    } else {
                        clearDownloadPrefs(context)
                        _download.value = DownloadState.Idle
                    }
                }
                DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING, DownloadManager.STATUS_PAUSED -> {
                    val soFarIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val soFar = if (soFarIdx != -1) cursor.getLong(soFarIdx) else 0L
                    val total = if (totalIdx != -1) cursor.getLong(totalIdx) else 0L
                    val fraction = if (total > 0) (soFar.toFloat() / total).coerceIn(0f, 1f) else 0f
                    _download.value = DownloadState.Downloading(fraction)
                    startPolling(context, savedId, currentVersion, expectedSize, expectedSha256, startedAt)
                }
                DownloadManager.STATUS_FAILED -> {
                    val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                    val reason = if (reasonIdx != -1) cursor.getInt(reasonIdx) else -1
                    _download.value = DownloadState.Failed(downloadFailureMessage(reason))
                }
            }
            cursor.close()
        } else {
            cursor?.close()
            if (target.exists() && target.length() > 0) {
                val state = verifiedDownload(
                    context,
                    currentVersion,
                    expectedSize,
                    expectedSha256,
                )
                _download.value = state
                if (state is DownloadState.Failed) clearDownloadPrefs(context)
            } else {
                clearDownloadPrefs(context)
                _download.value = DownloadState.Idle
            }
        }
    }

    fun onDialogDismissed(context: Context) {
        val prefs = getPrefs(context)
        val savedId = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (savedId != -1L) {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            val cursor = dm?.query(DownloadManager.Query().setFilterById(savedId))
            val hasRow = try {
                cursor?.moveToFirst() == true
            } finally {
                cursor?.close()
            }
            if (hasRow) return
        }
        val version = _available.value?.version ?: prefs.getString(KEY_DOWNLOAD_VERSION, null)
        val file = version?.let { getApkFile(context, it) }
        val (expectedSize, expectedSha256) = expectedDownload(context)
        if (file != null && verifyApkOrDelete(file, expectedSize, expectedSha256) == null) return
        pollingJob?.cancel()
        pollingJob = null
        clearDownloadPrefs(context)
        _download.value = DownloadState.Idle
    }

    private fun expectedDownload(context: Context): Pair<Long?, String?> {
        val prefs = getPrefs(context)
        val size = prefs.getLong(KEY_DOWNLOAD_SIZE, -1L).takeIf { it >= 0 }
        val sha = parseSha256(prefs.getString(KEY_DOWNLOAD_SHA, null))
        return size to sha
    }

    private fun verifiedDownload(
        context: Context,
        version: String,
        expectedSize: Long?,
        expectedSha256: String?,
    ): DownloadState {
        val target = getApkFile(context, version)
        val error = verifyApkOrDelete(target, expectedSize, expectedSha256)
        return if (error == null) DownloadState.Ready(target) else DownloadState.Failed(error)
    }

    fun cancelDownload(context: Context? = null) {
        pollingJob?.cancel()
        pollingJob = null
        context?.let { ctx ->
            val prefs = getPrefs(ctx)
            val savedId = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
            if (savedId != -1L) {
                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                dm?.remove(savedId)
            }
            val savedVersion = prefs.getString(KEY_DOWNLOAD_VERSION, null)
            if (savedVersion != null) {
                val file = getApkFile(ctx, savedVersion)
                if (file.exists()) file.delete()
            }
            clearDownloadPrefs(ctx)
        }
        _download.value = DownloadState.Idle
    }

    fun resetDownload() {
        _download.value = DownloadState.Idle
    }

    fun installApk(context: Context, file: File) {
        val info = _available.value
        val (savedSize, savedSha) = expectedDownload(context)
        val expectedSize = info?.apkSizeBytes ?: savedSize
        val expectedSha = parseSha256(info?.apkSha256) ?: savedSha
        val verifyError = verifyApkOrDelete(file, expectedSize, expectedSha)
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
