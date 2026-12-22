package com.chordly

import com.chordly.data.AppUpdateChecker
import com.chordly.data.UpdateDownloadQueue
import com.chordly.data.clearUpdateCacheFiles
import com.chordly.data.partialInfoFile
import com.chordly.data.preparePartial
import com.chordly.data.sha256Hex
import com.chordly.data.verifyApkOrDelete
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class AppUpdateDownloadTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var server: MockWebServer
    private val ranges = mutableListOf<String?>()
    private val payload = ByteArray(300_000) { (it % 251).toByte() }
    private var supportsRange = true

    @Before
    fun setUp() {
        AppUpdateChecker::class.java.getDeclaredField("downloadCancelled")
            .apply { isAccessible = true }
            .setBoolean(AppUpdateChecker, false)
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val range = request.getHeader("Range")
                ranges += range
                val start = range?.removePrefix("bytes=")?.removeSuffix("-")?.toLongOrNull()
                if (!supportsRange || start == null) return body(payload, 200)
                if (start >= payload.size) {
                    return MockResponse().setResponseCode(416)
                        .setHeader("Content-Range", "bytes */${payload.size}")
                }
                return tail(start.toInt())
            }
        }
        server.start()
    }

    @After
    fun tearDown() = server.shutdown()

    private fun body(bytes: ByteArray, code: Int) =
        MockResponse().setResponseCode(code).setBody(okio.Buffer().write(bytes))

    private fun tail(start: Int, rangeStart: Int = start) =
        body(payload.copyOfRange(start, payload.size), 206)
            .setHeader("Content-Range", "bytes $rangeStart-${payload.size - 1}/${payload.size}")

    private fun url() = server.url("/chordly.apk").toString()

    @Test
    fun freshDownloadWritesWholeFile() {
        val file = tmp.newFile().also { it.delete() }
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
        assertNull(ranges.single())
    }

    @Test
    fun partialFileIsContinuedWithRange() {
        val file = tmp.newFile()
        file.writeBytes(payload.copyOfRange(0, 100_000))
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
        assertEquals("bytes=100000-", ranges.single())
    }

    @Test
    fun serverIgnoringRangeRestartsFromScratch() {
        supportsRange = false
        val file = tmp.newFile()
        file.writeBytes(ByteArray(100_000) { 7 })
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
    }

    @Test
    fun alreadyCompletePartialIsAccepted() {
        val file = tmp.newFile()
        file.writeBytes(payload)
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
    }

    @Test
    fun stalePartialIsDiscardedOn416() {
        val file = tmp.newFile()
        file.writeBytes(ByteArray(payload.size + 10))
        try {
            AppUpdateChecker.transfer(url(), file)
            org.junit.Assert.fail("expected a retryable IOException")
        } catch (_: IOException) {
        }
        assertFalse(file.exists())
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
    }

    @Test
    fun droppedConnectionKeepsBytesAndResumes() {
        server.dispatcher = object : Dispatcher() {
            private var first = true
            override fun dispatch(request: RecordedRequest): MockResponse {
                ranges += request.getHeader("Range")
                if (first) {
                    first = false
                    return body(payload, 200).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)
                }
                val start = request.getHeader("Range")!!.removePrefix("bytes=").removeSuffix("-").toInt()
                return tail(start)
            }
        }
        val file = tmp.newFile().also { it.delete() }
        try {
            AppUpdateChecker.transfer(url(), file)
            org.junit.Assert.fail("expected the truncated body to fail")
        } catch (_: IOException) {
        }
        assertTrue(file.length() < payload.size)
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertArrayEquals(payload, file.readBytes())
        assertTrue(ranges.last()!!.startsWith("bytes="))
    }

    @Test
    fun asksForPlainBytes() {
        val file = tmp.newFile().also { it.delete() }
        AppUpdateChecker.transfer(url(), file)
        assertEquals("identity", server.takeRequest().getHeader("Accept-Encoding"))
    }

    @Test
    fun rangeAnswerStartingElsewhereIsRejected() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = tail(0, rangeStart = 0)
        }
        val file = tmp.newFile()
        file.writeBytes(payload.copyOfRange(0, 100_000))
        try {
            AppUpdateChecker.transfer(url(), file)
            org.junit.Assert.fail("expected the mismatched range to be refused")
        } catch (_: IOException) {
        }
        assertFalse(file.exists())
    }

    @Test
    fun transientStatusesAreRetryable() {
        for (code in listOf(408, 425, 429, 500, 503)) {
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = MockResponse().setResponseCode(code)
            }
            val file = tmp.newFile().also { it.delete() }
            try {
                AppUpdateChecker.transfer(url(), file)
                org.junit.Assert.fail("expected HTTP $code to be retryable")
            } catch (_: IOException) {
            }
        }
    }

    @Test
    fun otherClientErrorsFailAtOnce() {
        for (code in listOf(400, 403, 404)) {
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest) = MockResponse().setResponseCode(code)
            }
            val file = tmp.newFile().also { it.delete() }
            try {
                AppUpdateChecker.transfer(url(), file)
                org.junit.Assert.fail("expected HTTP $code to fail")
            } catch (e: IOException) {
                assertTrue(e.message!!.contains("HTTP $code"))
            }
        }
    }

    @Test
    fun cancelStopsAStalledConnection() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)
        }
        val file = tmp.newFile().also { it.delete() }
        var outcome: Result<Boolean>? = null
        val worker = Thread { outcome = runCatching { AppUpdateChecker.transfer(url(), file) } }
        worker.start()
        Thread.sleep(500)
        AppUpdateChecker.cancelDownload()
        worker.join(3_000)
        assertFalse("cancel should have interrupted the stalled request", worker.isAlive)
        assertTrue(outcome?.getOrNull() != true)
    }

    @Test
    fun verifyAcceptsMatchingSizeAndDigest() {
        val file = tmp.newFile().also { it.writeBytes(payload) }
        assertNull(verifyApkOrDelete(file, payload.size.toLong(), sha256Hex(file)))
    }

    @Test
    fun verifyRejectsWrongSizeOrDigest() {
        val file = tmp.newFile().also { it.writeBytes(payload) }
        assertTrue(verifyApkOrDelete(file, payload.size + 1L, sha256Hex(file)) != null)
        val second = tmp.newFile().also { it.writeBytes(payload) }
        assertTrue(verifyApkOrDelete(second, null, "b".repeat(64)) != null)
    }

    @Test
    fun resumedFileStillMatchesTheDigestOfTheWholeFile() {
        val file = tmp.newFile()
        file.writeBytes(payload.copyOfRange(0, 100_000))
        assertTrue(AppUpdateChecker.transfer(url(), file))
        assertNull(verifyApkOrDelete(file, payload.size.toLong(), sha256Hex(file)))
    }

    @Test
    fun partialMetadataMustMatchEveryReleaseField() {
        val partial = File(tmp.root, "chordly-1.9.7.apk.part")
        val digest = "a".repeat(64)
        val url = "https://example.invalid/chordly.apk"

        assertFalse(preparePartial(partial, "1.9.7", url, 100L, digest))
        assertTrue(partialInfoFile(partial).exists())

        partial.writeBytes(ByteArray(50))
        assertTrue(preparePartial(partial, "1.9.7", url, 100L, digest))

        assertFalse(preparePartial(partial, "1.9.8", url, 100L, digest))
        assertFalse(partial.exists())

        assertFalse(preparePartial(partial, "1.9.7", "$url?v=2", 100L, digest))
        assertFalse(preparePartial(partial, "1.9.7", url, 101L, digest))
        assertFalse(preparePartial(partial, "1.9.7", url, 100L, "b".repeat(64)))
    }

    @Test
    fun clearCacheKeepsPartialAndMetadataUnlessActiveOrReady() {
        val dir = tmp.newFolder()
        val target = File(dir, "chordly-1.9.7.apk").apply { writeBytes(ByteArray(10)) }
        val partial = File(dir, "chordly-1.9.7.apk.part").apply { writeBytes(ByteArray(5)) }
        val meta = partialInfoFile(partial).apply { writeText("meta") }
        val stale = File(dir, "chordly-1.9.6.apk").apply { writeBytes(ByteArray(3)) }

        clearUpdateCacheFiles(dir, downloadActive = true, ready = false)
        assertTrue(target.exists())
        assertTrue(stale.exists())

        clearUpdateCacheFiles(dir, downloadActive = false, ready = true)
        assertTrue(target.exists())
        assertTrue(stale.exists())

        clearUpdateCacheFiles(dir, downloadActive = false, ready = false)
        assertFalse(target.exists())
        assertFalse(stale.exists())
        assertTrue(partial.exists())
        assertTrue(meta.exists())
    }

    @Test
    fun restartWaitsForPreviousDownloadToFinish() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        try {
            val queue = UpdateDownloadQueue(scope)
            val firstStarted = CompletableDeferred<Unit>()
            val cleanupStarted = CompletableDeferred<Unit>()
            val releaseCleanup = CompletableDeferred<Unit>()
            val secondStarted = CompletableDeferred<Unit>()

            queue.start {
                try {
                    firstStarted.complete(Unit)
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable) {
                        cleanupStarted.complete(Unit)
                        releaseCleanup.await()
                    }
                }
            }
            withTimeout(2_000) { firstStarted.await() }
            queue.cancel()
            withTimeout(2_000) { cleanupStarted.await() }

            queue.start {
                secondStarted.complete(Unit)
            }
            assertFalse(secondStarted.isCompleted)
            releaseCleanup.complete(Unit)
            withTimeout(2_000) { secondStarted.await() }
        } finally {
            scope.cancel()
        }
    }
}
