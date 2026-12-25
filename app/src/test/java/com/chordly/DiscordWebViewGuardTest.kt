package com.chordly

import com.chordly.auth.browserUserAgent
import com.chordly.auth.discordTokenAccepted
import com.chordly.auth.isAllowedDiscordUrl
import com.chordly.data.discord.SuperProperties
import org.junit.Assert.assertEquals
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

    @Test
    fun webIdentityMatchesTheWebViewLogin() {
        val platform = "Mozilla/5.0 (Linux; Android 14; Pixel) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Version/4.0 Chrome/129.0.0.0 Mobile Safari/537.36; wv"
        val agent = browserUserAgent(platform)
        assertFalse(agent.contains("; wv"))
        assertFalse(agent.contains("Version/"))
        assertTrue(agent.contains("Chrome/129.0.0.0"))
        assertEquals("Android", SuperProperties.OS)
        assertEquals("Android Chrome", SuperProperties.BROWSER)
    }
}
