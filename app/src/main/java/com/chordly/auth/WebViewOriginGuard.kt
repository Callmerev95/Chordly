package com.chordly.auth

import java.net.URI

internal fun hostOf(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return runCatching {
        val uri = URI(url)
        if (!uri.scheme.equals("https", ignoreCase = true)) return@runCatching null
        uri.host?.lowercase()
    }.getOrNull()
}

internal fun isAllowedSpotifyTokenUrl(url: String?): Boolean =
    hostOf(url) == "open.spotify.com"

internal fun isSpotifyNavigationUrl(url: String?): Boolean {
    val host = hostOf(url) ?: return false
    return host == "spotify.com" || host.endsWith(".spotify.com")
}

internal fun isAllowedDiscordUrl(url: String?): Boolean {
    val host = hostOf(url) ?: return false
    return host == "discord.com" || host.endsWith(".discord.com")
}

internal fun spotifyTokenAccepted(pageUrl: String?, payload: String?): Boolean =
    !payload.isNullOrBlank() && isAllowedSpotifyTokenUrl(pageUrl)

internal fun discordTokenAccepted(pageUrl: String?, message: String?): Boolean =
    !message.isNullOrBlank() &&
        message != "null" &&
        message != "undefined" &&
        isAllowedDiscordUrl(pageUrl)
