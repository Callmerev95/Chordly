package com.chordly

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SharedLocaleStringsTest {
    private fun parse(file: File): Document =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)

    private fun translatableKeys(doc: Document): Set<String> {
        val keys = mutableSetOf<String>()
        for (tagName in listOf("string", "plurals", "string-array")) {
            val nodes = doc.getElementsByTagName(tagName)
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                if (element.getAttribute("translatable") == "false") continue
                val name = element.getAttribute("name")
                if (name.isNotEmpty()) keys.add(name)
            }
        }
        return keys
    }

    @Test
    fun everySharedLocaleMatchesBaseKeysWithoutOrphans() {
        val root = File(".").canonicalFile
        val resDir = listOf(File(root, "src/commonMain/composeResources"), File(root, "sharedUi/src/commonMain/composeResources"))
            .first { it.exists() }
        val baseKeys = translatableKeys(parse(File(resDir, "values/strings.xml")))
        val localeDirs = resDir.listFiles { file -> file.isDirectory && file.name.startsWith("values-") && file.name != "values-night" }
            ?: emptyArray()
        for (dir in localeDirs) {
            val file = File(dir, "strings.xml")
            if (!file.exists()) continue
            val keys = translatableKeys(parse(file))
            val missing = baseKeys - keys
            val orphan = keys - baseKeys
            assertTrue("${dir.name} missing keys: $missing", missing.isEmpty())
            assertTrue("${dir.name} orphan keys: $orphan", orphan.isEmpty())
        }
    }
}
