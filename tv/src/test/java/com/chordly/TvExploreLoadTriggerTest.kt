package com.chordly

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TvExploreLoadTriggerTest {

    @Test
    fun exploreScreenRequestsLoadWhenShown() {
        val root = File(".").canonicalFile
        val projectRoot = if (File(root, "tv/src").exists()) root else root.parentFile
        val source = File(
            projectRoot,
            "tv/src/main/java/com/chordly/ui/tv/screens/TvExploreScreen.kt",
        ).readText()
        val body = source.substringAfter("fun TvExploreScreen(")

        assertTrue(body.contains("LaunchedEffect(Unit) { viewModel.onExploreShown() }"))
    }
}
