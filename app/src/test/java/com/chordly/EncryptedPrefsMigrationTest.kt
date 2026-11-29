package com.chordly

import com.chordly.auth.EncryptedPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The credential-store migration contract: legacy plaintext is copied into the
 * encrypted store, verified readback, and only then deleted.
 */
class EncryptedPrefsMigrationTest {

    @Test
    fun `legacy plaintext is moved and deleted after a successful readback`() {
        val plain = mutableMapOf<String, Any?>("code" to "K7Q2M-9XW4T")
        val secure = mutableMapOf<String, Any?>()

        val moved = EncryptedPrefs.migrate(
            entries = plain.toMap(),
            writeEncrypted = { snapshot -> secure.putAll(snapshot); true },
            readEncrypted = { secure.toMap() },
            deletePlaintext = { plain.clear() },
        )

        assertTrue(moved)
        assertEquals("K7Q2M-9XW4T", secure["code"])
        assertTrue("plaintext must be gone once the encrypted copy reads back", plain.isEmpty())
    }

    @Test
    fun `plaintext is kept when the encrypted copy does not read back`() {
        val plain = mutableMapOf<String, Any?>("code" to "abc")
        val secure = mutableMapOf<String, Any?>()

        val moved = EncryptedPrefs.migrate(
            entries = plain.toMap(),
            writeEncrypted = { true },
            readEncrypted = { secure.toMap() },
            deletePlaintext = { plain.clear() },
        )

        assertFalse(moved)
        assertEquals("abc", plain["code"])
    }

    @Test
    fun `an empty legacy store needs no migration`() {
        var deleted = false
        val moved = EncryptedPrefs.migrate(
            entries = emptyMap(),
            writeEncrypted = { false },
            readEncrypted = { emptyMap() },
            deletePlaintext = { deleted = true },
        )

        assertTrue(moved)
        assertFalse(deleted)
    }
}
