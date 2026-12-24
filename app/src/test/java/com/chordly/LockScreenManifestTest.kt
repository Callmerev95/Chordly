package com.chordly

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class LockScreenManifestTest {

    private val root: File = generateSequence(File(".").absoluteFile) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile }
        ?: error("repository root not found from ${File(".").absolutePath}")

    private val androidNamespace = "http://schemas.android.com/apk/res/android"

    private fun manifest(): Element {
        val document = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(File(root, "app/src/main/AndroidManifest.xml"))
        return document.documentElement
    }

    private fun androidAttr(element: Element, name: String): String? =
        if (element.hasAttributeNS(androidNamespace, name)) element.getAttributeNS(androidNamespace, name) else null

    @Test
    fun `lock screen uses the Chordly identity and theme`() {
        val application = manifest().getElementsByTagName("application").item(0) as Element
        assertEquals(".ChordlyApplication", androidAttr(application, "name"))
        assertEquals("@style/Theme.Chordly", androidAttr(application, "theme"))

        val activity = manifest().getElementsByTagName("activity")
            .let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
            .first { androidAttr(it, "name") == ".ui.lockscreen.LockScreenActivity" }
        assertEquals("@style/Theme.Chordly", androidAttr(activity, "theme"))
    }

    @Test
    fun `lock screen permission and private over-keyguard activity are declared safely`() {
        val document = manifest()
        val permissions = document.getElementsByTagName("uses-permission")
            .let { nodes -> (0 until nodes.length).map { androidAttr(nodes.item(it) as Element, "name") } }
        assertTrue(permissions.contains("android.permission.SYSTEM_ALERT_WINDOW"))

        val activity = document.getElementsByTagName("activity")
            .let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
            .firstOrNull { androidAttr(it, "name") == ".ui.lockscreen.LockScreenActivity" }
        assertNotNull(activity)
        activity!!
        assertEquals("false", androidAttr(activity, "exported"))
        assertEquals("true", androidAttr(activity, "excludeFromRecents"))
        assertEquals("singleInstance", androidAttr(activity, "launchMode"))
        assertEquals("", androidAttr(activity, "taskAffinity"))
        assertEquals("true", androidAttr(activity, "showWhenLocked"))
    }

    @Test
    fun `lock screen uses keyguard dismissal and never bypasses the keyguard`() {
        val source = File(root, "app/src/main/java/com/chordly/ui/lockscreen/LockScreenActivity.kt").readText()
        assertTrue(source.contains("setShowWhenLocked(true)"))
        assertTrue(source.contains("requestDismissKeyguard"))
        assertTrue(source.contains("isKeyguardLocked"))
        assertFalse(source.contains("FLAG_DISMISS_KEYGUARD"))
        assertFalse(source.contains("disableKeyguard"))
        assertFalse(source.contains("newKeyguardLock"))
    }
}
