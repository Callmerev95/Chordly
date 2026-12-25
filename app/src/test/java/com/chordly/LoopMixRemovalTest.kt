package com.chordly

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopMixRemovalTest {
    private val root: File = generateSequence(File(".").absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile }
        ?: error("repository root not found from ${File(".").absolutePath}")

    private val removedPaths = listOf(
        "app/src/main/java/com/chordly/playback/loopmix",
        "app/src/main/cpp/jni/loopmix_jni.cpp",
        "native/loopmix",
        "native/third_party/signalsmith-linear",
        "native/third_party/signalsmith-stretch",
    )

    private val forbidden = listOf("LoopMix", "loopmix", "chordly_loopmix", "signalsmith")

    @Test
    fun `loop mix sources, native renderer and third-party headers are gone`() {
        for (path in removedPaths) {
            assertFalse("still present: $path", File(root, path).exists())
        }
    }

    @Test
    fun `CMake and Android sources carry no loop mix wiring`() {
        val cmake = File(root, "app/src/main/cpp/CMakeLists.txt").readText()
        for (token in forbidden) {
            assertFalse("CMakeLists.txt still mentions $token", cmake.contains(token, ignoreCase = true))
        }
        val roots = listOf(
            "app/src/main/java/com/chordly",
            "shared/src/commonMain/kotlin/com/chordly",
            "shared/src/jvmSharedMain/kotlin/com/chordly",
            "native",
        )
        for (dir in roots) {
            val base = File(root, dir)
            if (!base.exists()) continue
            for (file in base.walkTopDown().filter { it.isFile && it.extension in setOf("kt", "java", "cpp", "h", "txt", "md") }) {
                val text = file.readText()
                for (token in forbidden) {
                    assertFalse("${file.relativeTo(root)} still mentions $token", text.contains(token, ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun `no LoopMix library is loaded at runtime`() {
        val renderer = File(root, "app/src/main/java/com/chordly/playback/loopmix/LoopMixRenderer.kt")
        assertFalse(renderer.exists())
        assertTrue(File(root, "app/src/main/java/com/chordly/playback/CrossfadeController.kt").exists())
    }
}
