package com.chordly

import com.chordly.data.settings.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CredentialBackupPolicyTest {

    private fun rules(path: String): String = File("src/main/res/xml/$path").readText()

    /** Every credential or Keystore-bound store, and the party identity. */
    private val excluded = listOf(
        "bitchord_tester.xml",
        "bitchord_addon_auth.xml",
        "chordly_tester.xml",
        "chordly_tester_secure.xml",
        "chordly_addon_auth.xml",
        "chordly_addon_auth_secure.xml",
        "chordly_listen_together.xml",
        "chordly_party_secret.xml",
        "chordly_party_secret_plain.xml",
    )

    /** Exclusions Chordly already depends on; upstream's different list must not replace them. */
    private val existing = listOf(
        "chordly_auth.xml",
        "chordly_auth_plain.xml",
        "chordly_sources.xml",
        "chordly_sources_plain.xml",
        "chordly_last_played.xml",
        "chordly_bounded_context.xml",
        "chordly_party_queue_stash.xml",
        "chordly_drive_backup.xml",
        "listening-peers/",
        "listening-synced/",
    )

    @Test
    fun `addon token and tester credentials are excluded from backups`() {
        val backup = rules("backup_rules.xml")
        excluded.forEach { name -> assertTrue("$name missing from backup_rules", backup.contains(name)) }
    }

    @Test
    fun `legacy and current extraction rules exclude addon credentials`() {
        val extraction = rules("data_extraction_rules.xml")
        excluded.forEach { name -> assertTrue("$name missing from data_extraction_rules", extraction.contains(name)) }
    }

    @Test
    fun `existing Chordly exclusions survive the sync`() {
        listOf("backup_rules.xml", "data_extraction_rules.xml").forEach { file ->
            val text = rules(file)
            existing.forEach { name -> assertTrue("$name missing from $file", text.contains(name)) }
        }
    }

    @Test
    fun `settings stay in backup now that their credentials live in AuthStore`() {
        // AppSettings moves every credential into the encrypted AuthStore
        // (moveSecretsOutOfSettings), so the settings file itself is safe to
        // back up — excluding it would cost every user their settings on a
        // device transfer.
        listOf("backup_rules.xml", "data_extraction_rules.xml").forEach { file ->
            assertFalse("chordly_settings.xml must stay in $file", rules(file).contains("chordly_settings.xml"))
        }
    }

    @Test
    fun `resonance api key is excluded from preference exports as a secret`() {
        assertTrue(AppSettings.isSecretSetting("resonance_api_key"))
        assertFalse(AppSettings.isSecretSetting("resonance_server"))
        assertFalse(AppSettings.isSecretSetting("resonance_username"))
    }
}
