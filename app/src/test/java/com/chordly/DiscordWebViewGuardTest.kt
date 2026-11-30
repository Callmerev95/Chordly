package com.chordly

import com.chordly.auth.discordTokenAccepted
import com.chordly.auth.isAllowedDiscordUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscordWebViewGuardTest {

    private val token = "mfa.example-token"

    @Test
    fun acceptsTokenOnlyFromDiscordOrigin() {
        assertTrue(discordTokenAccepted("https://discord.com/app", token))
        assertTrue(discordTokenAccepted("https://canary.discord.com/channels/@me", token))
    }

    @Test
    fun rejectsRedirectAndLookalikeOrigins() {
        assertFalse(discordTokenAccepted("https://discord.com.evil.example/app", token))
        assertFalse(discordTokenAccepted("https://evil.example/app", token))
        assertFalse(discordTokenAccepted("http://discord.com/app", token))
        assertFalse(discordTokenAccepted(null, token))
    }

    @Test
    fun rejectsBlankOrNullAlerts() {
        assertFalse(discordTokenAccepted("https://discord.com/app", null))
        assertFalse(discordTokenAccepted("https://discord.com/app", ""))
        assertFalse(discordTokenAccepted("https://discord.com/app", "null"))
    }

    @Test
    fun discordOriginRequiresHttpsAndExactSuffix() {
        assertTrue(isAllowedDiscordUrl("https://discord.com/login"))
        assertFalse(isAllowedDiscordUrl("https://discord.com.evil.example/"))
        assertFalse(isAllowedDiscordUrl("http://discord.com/"))
        assertFalse(isAllowedDiscordUrl(null))
    }
}
