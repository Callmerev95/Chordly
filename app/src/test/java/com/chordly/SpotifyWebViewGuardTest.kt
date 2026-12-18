package com.chordly

import com.chordly.auth.PLAIN_REQUESTED_WITH_SCRIPT
import com.chordly.auth.SPOTIFY_SIGN_IN_ORIGINS
import com.chordly.auth.chromeVersionOf
import com.chordly.auth.isAllowedSpotifyTokenUrl
import com.chordly.auth.isSpotifyNavigationUrl
import com.chordly.auth.spotifyTokenAccepted
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mozilla.javascript.Context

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

    @Test
    fun signInIdentityMatchesChromeAndScopesRequestedWith() {
        val ua = "Mozilla/5.0 (Linux; Android 15; Pixel 9a) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/143.0.7499.34 Mobile Safari/537.36"
        assertEquals("143" to "143.0.7499.34", chromeVersionOf(ua))
        assertEquals("143" to "143.0.0.0", chromeVersionOf("Chrome/143 Mobile"))
        assertNull(chromeVersionOf("Mozilla/5.0 Firefox/130.0"))
        assertNull(chromeVersionOf(null))

        assertEquals(
            setOf("https://accounts.spotify.com", "https://challenge.spotify.com"),
            SPOTIFY_SIGN_IN_ORIGINS,
        )

        val harness = """
            var __records = [];
            var location = { href: 'https://accounts.spotify.com/login', origin: 'https://accounts.spotify.com' };
            function URL(u, base) {
              var p = new java.net.URL(new java.net.URL(base), u);
              this.origin = p.protocol + '://' + p.host;
            }
            function Headers(init) {
              this.values = {};
              if (init instanceof Headers) {
                for (var k in init.values) this.values[k] = init.values[k];
              } else if (init) {
                for (var k in init) this.values[String(k).toLowerCase()] = init[k];
              }
            }
            Headers.prototype.has = function(name) {
              return this.values[String(name).toLowerCase()] !== undefined;
            };
            Headers.prototype.set = function(name, value) {
              this.values[String(name).toLowerCase()] = value;
            };
            Headers.prototype.get = function(name) {
              return this.values[String(name).toLowerCase()];
            };
            var window = {
              fetch: function(input, init) {
                __records.push(init && init.headers instanceof Headers
                  ? init.headers.get('X-Requested-With')
                  : null);
                return null;
              }
            };
            function XMLHttpRequest() { this.sent = []; }
            XMLHttpRequest.prototype.open = function(method, url) { this.url = url; };
            XMLHttpRequest.prototype.setRequestHeader = function(name, value) {
              this.sent.push([String(name), String(value)]);
            };
            XMLHttpRequest.prototype.send = function() {};
        """.trimIndent()

        val checks = """
            window.fetch('/same');
            window.fetch('https://accounts.spotify.com/login/code/send', {});
            window.fetch('https://open.spotify.com/x');
            window.fetch('https://accounts.spotify.com.evil.example/x');
            window.fetch('/existing', { headers: new Headers({ 'X-Requested-With': 'Custom' }) });
            if (__records[0] !== 'XMLHttpRequest') throw new Error('relative same-origin missing');
            if (__records[1] !== 'XMLHttpRequest') throw new Error('absolute same-origin missing');
            if (__records[2] !== null) throw new Error('cross-origin leaked');
            if (__records[3] !== null) throw new Error('lookalike leaked');
            if (__records[4] !== 'Custom') throw new Error('existing header overwritten');

            var same = new XMLHttpRequest();
            same.open('POST', '/send');
            same.send();
            if (same.sent.length !== 1 ||
                same.sent[0][0] !== 'X-Requested-With' ||
                same.sent[0][1] !== 'XMLHttpRequest') throw new Error('xhr same-origin missing');

            var cross = new XMLHttpRequest();
            cross.open('POST', 'https://open.spotify.com/send');
            cross.send();
            if (cross.sent.length !== 0) throw new Error('xhr cross-origin leaked');

            var keep = new XMLHttpRequest();
            keep.open('POST', '/send');
            keep.setRequestHeader('X-Requested-With', 'Custom');
            keep.send();
            if (keep.sent.length !== 1 || keep.sent[0][1] !== 'Custom') {
              throw new Error('xhr existing header overwritten');
            }
            'ok';
        """.trimIndent()

        val context = Context.enter()
        try {
            val scope = context.initStandardObjects()
            context.evaluateString(scope, harness, "harness", 1, null)
            context.evaluateString(scope, PLAIN_REQUESTED_WITH_SCRIPT, "identity", 1, null)
            assertEquals("ok", context.evaluateString(scope, checks, "checks", 1, null).toString())
        } finally {
            Context.exit()
        }
    }
}
