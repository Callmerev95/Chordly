package com.chordly.playback

import android.content.Context
import androidx.media3.common.MediaItem
import com.chordly.data.model.QueueTier
import com.chordly.data.model.Song

object ChristmasProgress {

    data class Playlist(val browseId: String, val shuffle: Boolean)

    val PLAYLISTS = listOf(
        Playlist("VLPLyORnIW1xT6zGkZuHOleCkyUdTIlSQkS9", shuffle = false),
        Playlist("VLRDCLAK5uy_kOeihDkxwRjMxrIyvzrY3K-iUiWeaxZhY", shuffle = true),
    )

    const val FULL_QUEUE_MAX = 100

    private val ordered = PLAYLISTS.filterNot { it.shuffle }.map { it.browseId }.toSet()

    private const val PREFS = "christmas_progress"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    internal fun orderedPlaylistIds(): Set<String> = ordered

    internal fun progressPlaylistId(
        queueTier: QueueTier?,
        playbackSourceId: String?,
        videoId: String,
    ): String? {
        if (queueTier != QueueTier.CONTEXT || videoId.isBlank()) return null
        return playbackSourceId?.takeIf { it in ordered }
    }

    internal fun resumeOrder(songs: List<Song>, lastVideoId: String?): List<Song> {
        if (lastVideoId == null) return songs
        val at = songs.indexOfFirst { it.videoId == lastVideoId }
        if (at < 0 || at + 1 >= songs.size) return songs
        val start = at + 1
        return songs.drop(start) + songs.take(start)
    }

    fun onTrackBecameCurrent(context: Context, item: MediaItem?) {
        item ?: return
        val song = item.toSong()
        val playlist = progressPlaylistId(item.queueTier, song.playbackSourceId, song.videoId) ?: return
        prefs(context).edit().putString(playlist, song.videoId).apply()
    }

    fun lastPlayed(context: Context, browseId: String): String? =
        prefs(context).getString(browseId, null)
}
