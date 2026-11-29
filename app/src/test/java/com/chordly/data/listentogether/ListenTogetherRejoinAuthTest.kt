package com.chordly.data.listentogether

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListenTogetherRejoinAuthTest {

    @Test
    fun `live token is preferred over a stored one`() {
        assertEquals(
            "live-token",
            partyRejoinToken(
                live = "live-token",
                stored = "stored-token",
                activeCode = "ABC123",
                activeServer = "https://party.example",
                code = "ABC123",
                serverBase = "https://party.example",
            ),
        )
    }

    @Test
    fun `stored token is used when memory is empty`() {
        assertEquals(
            "stored-token",
            partyRejoinToken(
                live = null,
                stored = "stored-token",
                activeCode = "ABC123",
                activeServer = "https://party.example",
                code = "ABC123",
                serverBase = "https://party.example",
            ),
        )
    }

    @Test
    fun `token is not sent for another party or another server`() {
        assertNull(
            partyRejoinToken(
                live = "live-token",
                stored = "stored-token",
                activeCode = "ABC123",
                activeServer = "https://party.example",
                code = "XYZ789",
                serverBase = "https://party.example",
            ),
        )
        assertNull(
            partyRejoinToken(
                live = "live-token",
                stored = "stored-token",
                activeCode = "ABC123",
                activeServer = "https://party.example",
                code = "ABC123",
                serverBase = "https://other.example",
            ),
        )
    }

    @Test
    fun `rejoin header uses the bearer scheme`() {
        assertEquals("Bearer live-token", partyAuthorizationHeader("live-token"))
        assertNull(partyAuthorizationHeader(null))
        assertNull(partyAuthorizationHeader("  "))
    }
}
