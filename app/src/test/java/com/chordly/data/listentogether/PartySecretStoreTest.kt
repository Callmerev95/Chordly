package com.chordly.data.listentogether

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartySecretStoreTest {

    @Test
    fun `existing secure secret is used and a stale plaintext copy is removed`() {
        var removed = false
        val store = PartySecretStore(
            readSecure = { "secure-key" },
            writeSecureVerified = { throw AssertionError("secure key already exists") },
            clearSecure = {},
            readLegacy = { throw AssertionError("legacy should not be read") },
            removeLegacy = { removed = true },
        )
        assertEquals("secure-key", store.readOrMigrate())
        assertTrue("a stale plaintext copy must be gone", removed)
    }

    @Test
    fun `legacy plaintext is migrated only after a verified readback`() {
        var secure: String? = null
        var removed = false
        val store = PartySecretStore(
            readSecure = { secure },
            writeSecureVerified = { secure = it; true },
            clearSecure = { secure = null },
            readLegacy = { "legacy-key" },
            removeLegacy = { removed = true },
        )
        assertEquals("legacy-key", store.readOrMigrate())
        assertEquals("legacy-key", secure)
        assertTrue("plaintext must be gone after the encrypted copy reads back", removed)
    }

    @Test
    fun `token falls back to live memory when the secure write fails`() {
        var secure: String? = null
        var removed = false
        val store = PartySecretStore(
            readSecure = { secure },
            writeSecureVerified = { false },
            clearSecure = { secure = null },
            readLegacy = { "legacy-token" },
            removeLegacy = { removed = true },
            fallbackToCandidateOnWriteFailure = true,
        )
        assertEquals("legacy-token", store.readOrMigrate())
        assertNull(secure)
        assertTrue("plaintext token must never survive a failed migration", removed)
    }

    @Test
    fun `pseudonym key fails closed when secure storage is unavailable`() {
        var removed = false
        val store = PartySecretStore(
            readSecure = { null },
            writeSecureVerified = { false },
            clearSecure = {},
            readLegacy = { "legacy-key" },
            removeLegacy = { removed = true },
            generate = { "generated" },
        )
        assertNull(store.readOrMigrate())
        assertTrue("plaintext key must be removed", removed)
    }

    @Test
    fun `pseudonym key is generated only after the secure write verifies`() {
        var secure: String? = null
        val store = PartySecretStore(
            readSecure = { secure },
            writeSecureVerified = { secure = it; true },
            clearSecure = { secure = null },
            readLegacy = { null },
            removeLegacy = {},
            generate = { "generated-key" },
        )
        assertEquals("generated-key", store.readOrMigrate())
        assertEquals("generated-key", secure)
    }

    @Test
    fun `writing a token replaces the secure value and null clears it`() {
        var secure: String? = null
        var removed = false
        val store = PartySecretStore(
            readSecure = { secure },
            writeSecureVerified = { secure = it; true },
            clearSecure = { secure = null },
            readLegacy = { "legacy-token" },
            removeLegacy = { removed = true },
            fallbackToCandidateOnWriteFailure = true,
        )
        assertTrue(store.write("new-token"))
        assertEquals("new-token", secure)
        assertTrue("legacy must be removed on write", removed)
        assertTrue(store.write(null))
        assertNull(secure)
    }
}
