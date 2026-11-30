package com.chordly

import com.chordly.auth.isAllowedSpotifyTokenUrl
import com.chordly.auth.isSpotifyNavigationUrl
import com.chordly.auth.spotifyTokenAccepted
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyWebViewGuardTest {

    private val payload = """{"accessToken":"token","isAnonymous":false}"""

    @Test
    fun acceptsTokenOnlyFromOpenSpotifyOrigin() {
        assertTrue(
            spotifyTokenAccepted(
                "https://open.spotify.com/collection/tracks",
                payload,
            ),
        )
    }

    @Test
    fun rejectsLookalikeAndInsecureOrigins() {
        assertFalse(spotifyTokenAccepted("https://open.spotify.com.evil.example/", payload))
        assertFalse(spotifyTokenAccepted("http://open.spotify.com/", payload))
        assertFalse(spotifyTokenAccepted("https://evil.example/", payload))
        assertFalse(spotifyTokenAccepted("https://accounts.spotify.com/", payload))
    }

    @Test
    fun rejectsMissingPageUrlAndBlankPayload() {
        assertFalse(spotifyTokenAccepted(null, payload))
        assertFalse(spotifyTokenAccepted("https://open.spotify.com/", null))
        assertFalse(spotifyTokenAccepted("https://open.spotify.com/", "   "))
    }

    @Test
    fun navigationStillAllowsSpotifyLoginHosts() {
        assertTrue(isSpotifyNavigationUrl("https://accounts.spotify.com/login"))
        assertTrue(isSpotifyNavigationUrl("https://open.spotify.com/"))
        assertFalse(isSpotifyNavigationUrl("https://open.spotify.com.evil.example/"))
        assertFalse(isSpotifyNavigationUrl("http://open.spotify.com/"))
    }

    @Test
    fun tokenOriginIsExactHost() {
        assertTrue(isAllowedSpotifyTokenUrl("https://open.spotify.com/track/1"))
        assertFalse(isAllowedSpotifyTokenUrl("https://open.spotify.com.evil.example/track/1"))
        assertFalse(isAllowedSpotifyTokenUrl(null))
    }
}
