package com.chordly

import com.chordly.data.settings.AppSettings
import com.chordly.data.stats.ArtistFacts
import com.chordly.data.webdav.WebDavAuth
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Genres for the Replay, read from a MusicBrainz artist search. */
class ArtistGenresTest {

    private fun artist(name: String, vararg tags: Pair<String, Int>, aliases: List<String> = emptyList()) =
        """{"name":"$name","sort-name":"$name",""" +
            """"aliases":[${aliases.joinToString(",") { """{"name":"$it"}""" }}],""" +
            """"tags":[${tags.joinToString(",") { (tag, count) -> """{"name":"$tag","count":$count}""" }}]}"""

    private fun search(vararg artists: String) = """{"artists":[${artists.joinToString(",")}]}"""

    @Test
    fun `most voted genres first, non-genres dropped`() {
        val body = search(
            artist("Radiohead", "british" to 40, "rock" to 10, "alternative rock" to 30, "seen live" to 50),
        )
        assertEquals(listOf("Alternative Rock", "Rock"), ArtistFacts.genresFromMusicBrainz(body, "radiohead"))
    }

    @Test
    fun `at most two genres per artist`() {
        val body = search(artist("Radiohead", "rock" to 50, "alternative rock" to 40, "metal" to 30))
        assertEquals(listOf("Rock", "Alternative Rock"), ArtistFacts.genresFromMusicBrainz(body, "Radiohead"))
    }

    @Test
    fun `somebody else with a similar name is not used`() {
        val body = search(artist("Radiohead Tribute Band", "rock" to 5))
        assertTrue(ArtistFacts.genresFromMusicBrainz(body, "Radiohead").isEmpty())
    }

    @Test
    fun `sort-name and alias are the same artist`() {
        val sortName = """{"name":"Ye","sort-name":"West, Kanye","tags":[{"name":"hip hop","count":9}]}"""
        assertEquals(listOf("Hip-Hop"), ArtistFacts.genresFromMusicBrainz(search(sortName), "west, kanye"))

        val body = search(artist("Ye", "hip hop" to 9, aliases = listOf("Kanye West")))
        assertEquals(listOf("Hip-Hop"), ArtistFacts.genresFromMusicBrainz(body, "Kanye West"))
    }

    @Test
    fun `nothing usable in the response gives nothing`() {
        assertTrue(ArtistFacts.genresFromMusicBrainz("""{"artists":[]}""", "x").isEmpty())
        assertTrue(ArtistFacts.genresFromMusicBrainz("not json", "x").isEmpty())
        assertTrue(ArtistFacts.genresFromMusicBrainz("""{"artists":"oops"}""", "x").isEmpty())
        assertTrue(
            ArtistFacts.genresFromMusicBrainz(
                """{"artists":[{"name":"x","tags":[{"name":{},"count":2},{"count":5}]}]}""",
                "x",
            ).isEmpty(),
        )
    }

    @Test
    fun `quotes in a name can't break out of the phrase`() {
        assertEquals("artist:\"The \\\"Band\\\"\"", ArtistFacts.musicBrainzQuery(" The \"Band\" "))
        assertEquals("artist:\"A\\\\B\"", ArtistFacts.musicBrainzQuery("A\\B"))
    }

    @Test
    fun `fetch uses Chordly transport, caches genres, and respects replayGenres`() {
        val server = MockWebServer().apply { start() }
        val previous = AppSettings.replayGenres.value
        val artistName = "Cache Artist T57"
        try {
            WebDavAuth.update(server.url("/").host, "Basic dXNlcjpwYXNz")
            AppSettings.replayGenres.value = true
            server.enqueue(MockResponse().setBody(search(artist(artistName, "rock" to 10))))

            assertTrue(
                ArtistFacts.fetchMusicBrainzGenres(
                    artistName,
                    baseUrl = server.url("/ws/2/artist/").toString(),
                ),
            )

            val request = server.takeRequest()
            assertNull(request.getHeader("Authorization"))
            assertTrue(request.getHeader("User-Agent").orEmpty().startsWith("Chordly/"))
            val path = request.path.orEmpty()
            assertTrue(path.contains("fmt=json"))
            assertTrue(path.contains("limit=5"))
            assertTrue(path.contains("query=artist%3A%22Cache%20Artist%20T57%22"))
            assertEquals(listOf("Rock"), ArtistFacts.genresFor(artistName))

            AppSettings.replayGenres.value = false
            assertFalse(ArtistFacts.genresAvailable)
            assertTrue(ArtistFacts.genresFor(artistName).isEmpty())
        } finally {
            AppSettings.replayGenres.value = previous
            WebDavAuth.update(null, null)
            server.shutdown()
        }
    }

    @Test
    fun `rate limit and malformed responses leave cached genres intact`() {
        val server = MockWebServer().apply { start() }
        val previous = AppSettings.replayGenres.value
        val artistName = "Keep Cache T57"
        try {
            AppSettings.replayGenres.value = true
            val base = server.url("/ws/2/artist/").toString()
            server.enqueue(MockResponse().setBody(search(artist(artistName, "rock" to 10))))
            assertTrue(ArtistFacts.fetchMusicBrainzGenres(artistName, baseUrl = base, now = 1L))
            assertEquals(listOf("Rock"), ArtistFacts.genresFor(artistName))

            server.enqueue(MockResponse().setResponseCode(503))
            assertFalse(ArtistFacts.fetchMusicBrainzGenres(artistName, baseUrl = base, now = 2L))
            assertEquals(listOf("Rock"), ArtistFacts.genresFor(artistName))

            server.enqueue(MockResponse().setBody("not json"))
            assertFalse(ArtistFacts.fetchMusicBrainzGenres(artistName, baseUrl = base, now = 3L))
            assertEquals(listOf("Rock"), ArtistFacts.genresFor(artistName))
        } finally {
            AppSettings.replayGenres.value = previous
            server.shutdown()
        }
    }
}
