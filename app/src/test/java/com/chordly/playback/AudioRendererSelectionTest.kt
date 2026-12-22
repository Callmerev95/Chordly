package com.chordly.playback

import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioRendererSelectionTest {

    @Test
    fun `AC-4 asks the platform decoder selector first`() {
        var askedFor: String? = null
        val selector = MediaCodecSelector { mimeType, _, _ ->
            askedFor = mimeType
            emptyList()
        }
        withoutUnreliablePlatformDecoders(selector, ffmpegDecodesAlac = true)
            .getDecoderInfos(MimeTypes.AUDIO_AC4, false, false)
        assertEquals(MimeTypes.AUDIO_AC4, askedFor)
    }

    @Test
    fun `E-AC-3 keeps using the platform decoder selector`() {
        var askedFor: String? = null
        val selector = MediaCodecSelector { mimeType, _, _ ->
            askedFor = mimeType
            emptyList()
        }
        withoutUnreliablePlatformDecoders(selector, ffmpegDecodesAlac = true)
            .getDecoderInfos(MimeTypes.AUDIO_E_AC3_JOC, false, false)
        assertEquals(MimeTypes.AUDIO_E_AC3_JOC, askedFor)
    }

    @Test
    fun `ALAC still bypasses platform decoders when FFmpeg can decode it`() {
        var askedFor: String? = null
        val selector = MediaCodecSelector { mimeType, _, _ ->
            askedFor = mimeType
            emptyList()
        }
        val result = withoutUnreliablePlatformDecoders(selector, ffmpegDecodesAlac = true)
            .getDecoderInfos(MimeTypes.AUDIO_ALAC, false, false)
        assertEquals(emptyList<Any>(), result)
        assertNull(askedFor)
    }
}
