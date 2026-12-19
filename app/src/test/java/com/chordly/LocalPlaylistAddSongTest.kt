package com.chordly

import com.chordly.data.model.Song
import com.chordly.data.spotify.LocalPlaylistStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalPlaylistAddSongTest {

    private val made = mutableListOf<String>()

    @After
    fun tearDown() = made.forEach(LocalPlaylistStore::deletePlaylist)

    private fun song(id: String) = Song(videoId = id, title = id, artist = "A", thumbnailUrl = null)

    @Test
    fun `addSong appends a new song at the end`() {
        val playlist = LocalPlaylistStore.savePlaylist("Device", listOf(song("a"))).also { made += it.browseId }
        LocalPlaylistStore.addSong(playlist.browseId, song("b"))
        assertEquals(listOf("a", "b"), LocalPlaylistStore.getPlaylist(playlist.browseId)!!.songs.map { it.videoId })
    }

    @Test
    fun `addSong ignores a duplicate and unknown playlist`() {
        val playlist = LocalPlaylistStore.savePlaylist("Device", listOf(song("a"))).also { made += it.browseId }
        LocalPlaylistStore.addSong(playlist.browseId, song("a"))
        LocalPlaylistStore.addSong("local:playlist:missing", song("b"))
        assertEquals(listOf("a"), LocalPlaylistStore.getPlaylist(playlist.browseId)!!.songs.map { it.videoId })
    }
}
