package com.chordly

import com.chordly.data.listentogether.ListenTogether
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The saved party server preference used to default to the old upstream
 * address. Moving the built-in default must not strand an install there, but it
 * also must never rewrite a server the user chose.
 */
class ListenTogetherServerMigrationTest {

    private val legacy = "https://bitchord-listen-together.onrender.com"
    private val current = "https://chordly-party.thevibehosting.com"

    private fun shouldMigrate(
        saved: String?,
        activeParty: Boolean = false,
        connectionLive: Boolean = false,
    ) = ListenTogether.shouldMigrateServerPreference(
        rawSaved = saved,
        activeParty = activeParty,
        connectionLive = connectionLive,
        legacyDefault = legacy,
        currentDefault = current,
    )

    @Test
    fun `fresh install builds the new default server`() {
        assertEquals(current, ListenTogether.defaultServer)
    }

    @Test
    fun `fresh install has nothing to migrate`() {
        assertFalse(shouldMigrate(null))
        assertFalse(shouldMigrate(""))
        assertFalse(shouldMigrate("   "))
    }

    @Test
    fun `saved old fallback is migrated`() {
        assertTrue(shouldMigrate(legacy))
        assertTrue(shouldMigrate("$legacy/"))
        assertTrue(shouldMigrate(" $legacy "))
    }

    @Test
    fun `saved custom server is kept`() {
        assertFalse(shouldMigrate("https://my-party.example.com"))
        assertFalse(shouldMigrate("https://bitchord.kushagrasingh.in"))
    }

    @Test
    fun `migration never runs mid-party or on a live socket`() {
        assertFalse(shouldMigrate(legacy, activeParty = true))
        assertFalse(shouldMigrate(legacy, connectionLive = true))
    }

    @Test
    fun `real default wiring treats the old fallback as legacy`() {
        assertTrue(
            ListenTogether.shouldMigrateServerPreference(
                rawSaved = legacy,
                activeParty = false,
                connectionLive = false,
            ),
        )
    }
}
