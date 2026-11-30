package com.chordly

import com.chordly.download.DownloadStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadPartialRestartTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `a corrupt partial file is discarded rather than appended to`() {
        val part = File(temp.root, ".Artist - Track.flac.part").apply {
            writeText("truncated bytes from the previous process")
        }

        DownloadStore.freshPartialFile(part)

        assertFalse(part.exists())
    }

    @Test
    fun `a retry starts at offset zero`() {
        val part = File(temp.root, ".Artist - Track.flac.part").apply {
            writeText("old")
        }

        DownloadStore.freshPartialFile(part).writeText("new")

        assertEquals("new", part.readText())
    }
}
