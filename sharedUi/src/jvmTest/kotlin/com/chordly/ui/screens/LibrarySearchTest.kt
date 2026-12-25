package com.chordly.ui.screens

import androidx.compose.ui.unit.dp
import com.chordly.data.model.HomeShelf
import com.chordly.data.model.ShelfItem
import com.chordly.data.settings.LibrarySort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibrarySearchTest {
    private fun item(title: String, subtitle: String = "", browseId: String? = title) =
        ShelfItem(title = title, subtitle = subtitle, thumbnailUrl = null, videoId = null, browseId = browseId)

    @Test fun blankQueryMatchesEverything() {
        assertTrue(item("Gym").matchesLibraryQuery(""))
        assertTrue(item("Gym").matchesLibraryQuery("   "))
    }

    @Test fun matchesTitleIgnoringCase() {
        assertTrue(item("Late Night Drive").matchesLibraryQuery("night"))
        assertTrue(item("Late Night Drive").matchesLibraryQuery("LATE"))
    }

    @Test fun matchesSubtitle() {
        assertTrue(item("Discovery", "Album • Daft Punk • 2001").matchesLibraryQuery("daft"))
    }

    @Test fun everyWordMustMatchSomewhere() {
        val album = item("Discovery", "Album • Daft Punk")
        assertTrue(album.matchesLibraryQuery("discovery punk"))
        assertFalse(album.matchesLibraryQuery("discovery justice"))
    }

    @Test fun noMatch() {
        val shelf = listOf(item("Workout"), item("Gym"))
        assertFalse(item("Workout").matchesLibraryQuery("chill"))
        assertTrue(shelf.filter { it.matchesLibraryQuery("chill") }.isEmpty())
    }

    @Test fun onlyPlaylistsAndAlbumsUseTheNewPage() {
        assertTrue(usesSpotifyStylePage(HomeShelf("Playlists", emptyList())))
        assertTrue(usesSpotifyStylePage(HomeShelf("Albums", emptyList())))
        assertFalse(usesSpotifyStylePage(HomeShelf("Artists", emptyList())))
        assertFalse(usesSpotifyStylePage(HomeShelf("On device", emptyList())))
    }

    @Test fun filtersAShelfAndCountsMatches() {
        val shelf = listOf(item("Chill Vibes"), item("Gym"), item("Chill Hop"))
        val filtered = shelf.filter { it.matchesLibraryQuery("chill") }
        assertEquals(listOf("Chill Vibes", "Chill Hop"), filtered.map { it.title })
        assertEquals(2, filtered.size)
    }

    @Test fun defaultViewIsListAndToggleUsesGridColumns() {
        assertFalse(LIBRARY_DEFAULT_GRID_VIEW)
        assertEquals(1, libraryGridColumnCount(gridView = false, maxWidth = 400.dp))
        assertTrue(libraryGridColumnCount(gridView = true, maxWidth = 400.dp) > 1)
    }

    @Test fun itemKeysNeverCollideWithFixedRows() {
        val fixed = setOf("search", "controls", "leading", "empty")
        val item = item(title = "search", browseId = "search")
        assertEquals("item:search", libraryItemKey(item))
        assertTrue(fixed.none { it == libraryItemKey(item) })
        assertTrue(libraryItemKey(item).startsWith("item:"))
    }

    @Test fun sortsShelfByTitleAndKeepsDefaultOrder() {
        val original = listOf(item("Zebra"), item("alpha"), item("Mango"))
        val shelf = HomeShelf("Playlists", original)
        assertEquals(original, shelf.sortedForLibrary(LibrarySort.DEFAULT).items)
        assertEquals(
            listOf("alpha", "Mango", "Zebra"),
            shelf.sortedForLibrary(LibrarySort.TITLE_ASC).items.map { it.title },
        )
        assertEquals(
            listOf("Zebra", "Mango", "alpha"),
            shelf.sortedForLibrary(LibrarySort.TITLE_DESC).items.map { it.title },
        )
    }

    @Test fun libraryChipsShowAvailableShelvesAndAlwaysPlaylists() {
        val playlists = HomeShelf("Playlists", emptyList())
        val albums = HomeShelf("albums", emptyList())
        val artists = HomeShelf("Artists", emptyList())

        assertEquals(listOf(playlists), libraryFilterShelves(emptyList()))
        assertEquals(
            listOf("Playlists", "albums", "Artists"),
            libraryFilterShelves(listOf(artists, albums, playlists)).map { it.title },
        )
        assertNotEquals(
            listOf("Playlists"),
            libraryFilterShelves(listOf(albums)).map { it.title },
        )
    }
}
