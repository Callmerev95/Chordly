package com.chordly

import com.chordly.ui.components.SUPPORTED_LANGUAGES
import com.chordly.ui.components.languageDisplayNameRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationTest {

    @Test
    fun supportedLanguages_containsVietnamese() {
        val viLanguage = SUPPORTED_LANGUAGES.firstOrNull { it.tag == "vi" }
        assertNotNull("Vietnamese language must be in SUPPORTED_LANGUAGES", viLanguage)
        assertEquals(R.string.vietnamese, viLanguage?.nameRes)
        assertEquals(R.string.vietnamese, languageDisplayNameRes("vi"))
    }

    @Test
    fun supportedLanguages_containsPersianAndSwedish() {
        val fa = SUPPORTED_LANGUAGES.firstOrNull { it.tag == "fa" }
        val sv = SUPPORTED_LANGUAGES.firstOrNull { it.tag == "sv" }
        assertNotNull("Persian language must be in SUPPORTED_LANGUAGES", fa)
        assertNotNull("Swedish language must be in SUPPORTED_LANGUAGES", sv)
        assertEquals(R.string.persian, fa?.nameRes)
        assertEquals(R.string.swedish, sv?.nameRes)
        assertEquals(R.string.persian, languageDisplayNameRes("fa"))
        assertEquals(R.string.swedish, languageDisplayNameRes("sv"))
    }

    @Test
    fun vazirmatnFontsAndLicenseExist() {
        val cwd = File(".").canonicalFile
        val projectRoot = if (File(cwd, "app/src/main/res").exists()) cwd else cwd.parentFile
        val fontDir = if (File(cwd, "app/src/main/res").exists()) {
            File(cwd, "app/src/main/res/font")
        } else {
            File(cwd, "src/main/res/font")
        }
        for (weight in listOf("regular", "medium", "semibold", "bold", "extrabold")) {
            val font = File(fontDir, "vazirmatn_$weight.ttf")
            assertTrue("Missing Vazirmatn font: $font", font.exists() && font.length() > 0)
        }
        val license = File(projectRoot, "licenses/Vazirmatn-OFL.txt")
        assertTrue("Missing Vazirmatn license: $license", license.exists() && license.length() > 0)
    }

    @Test
    fun localesConfig_matchesSupportedLanguages() {
        val projectRoot = File(".").canonicalFile
        val resDir = if (File(projectRoot, "app/src/main/res").exists()) {
            File(projectRoot, "app/src/main/res")
        } else {
            File(projectRoot, "src/main/res")
        }
        val localesConfigFile = File(resDir, "xml/locales_config.xml")
        assertTrue("locales_config.xml must exist", localesConfigFile.exists())

        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(localesConfigFile)
        val localeNodes = doc.getElementsByTagName("locale")

        val configuredLocales = mutableListOf<String>()
        for (i in 0 until localeNodes.length) {
            val node = localeNodes.item(i)
            val name = node.attributes.getNamedItem("android:name")?.nodeValue
            if (name != null) configuredLocales.add(name)
        }

        assertTrue("locales_config.xml must include 'vi'", configuredLocales.contains("vi"))
        assertTrue("locales_config.xml must include 'fa'", configuredLocales.contains("fa"))
        assertTrue("locales_config.xml must include 'sv'", configuredLocales.contains("sv"))

        for (lang in SUPPORTED_LANGUAGES) {
            assertTrue(
                "locales_config.xml must include '${lang.tag}'",
                configuredLocales.contains(lang.tag),
            )
        }
    }
}
