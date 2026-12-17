package com.chordly.playback.smart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomixModelsTest {
    @Test
    fun `stems model uses the published release asset and local file names`() {
        val stems = AutomixModels.STEMS
        assertEquals("stems_scnet_q8.onnx", stems.fileName)
        assertEquals(26_844_182L, stems.bytes)
        assertEquals(
            "2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5",
            stems.sha256,
        )
        assertEquals(
            "https://github.com/Callmerev95/Chordly-release/releases/latest/download/model_stems_scnet_q8.onnx",
            AutomixModels.releaseUrl(stems),
        )
    }

    @Test
    fun `automix release assets keep the model prefix and plain local names`() {
        assertTrue(AutomixModels.releaseUrl(AutomixModels.BEAT).endsWith("/model_beat_this_final0_q8.onnx"))
        assertTrue(AutomixModels.releaseUrl(AutomixModels.VOCALS).endsWith("/model_vocals_umxhq_int8.onnx"))
        assertEquals("beat_this_final0_q8.onnx", AutomixModels.BEAT.fileName)
        assertEquals("vocals_umxhq_int8.onnx", AutomixModels.VOCALS.fileName)
    }
}
