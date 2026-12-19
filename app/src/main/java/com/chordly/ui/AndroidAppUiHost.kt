package com.chordly.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chordly.data.AppleCatalogue
import com.chordly.data.YtMusicRepository
import com.chordly.data.canvas.AppleArtistArtRepository
import com.chordly.data.canvas.CanvasArtwork
import com.chordly.data.canvas.CanvasRepository
import com.chordly.data.settings.AppSettings
import com.chordly.download.Downloads

/** The shared pages' settings and downloads, answered from the phone's own stores. */
object AndroidAppUiHost : AppUiHost {
    override val swipeToPlayNext = AppSettings.swipeToPlayNext
    override val pinnedPlaylists = AppSettings.pinnedPlaylists
    override val librarySort = AppSettings.librarySort

    @Composable
    override fun downloadedIds(): Set<String> {
        val saved by Downloads.saved.collectAsStateWithLifecycle()
        return saved.keys
    }

    internal fun releaseMotionAllowed(album: String, artist: String): Boolean =
        AppSettings.animatedCanvas.value && album.isNotBlank() && artist.isNotBlank()

    internal fun artistMotionAllowed(): Boolean =
        AppSettings.animatedCanvas.value && !AppSettings.disableArtistVideo.value

    override suspend fun releaseMotion(album: String, artist: String): CanvasArtwork? {
        if (!releaseMotionAllowed(album, artist)) return null
        return CanvasRepository.canvasForAlbum(album, artist)
    }

    /**
     * The clip the artist page plays, off the same proven Apple lookup — so
     * opening the artist from the card costs nothing more, and a card never
     * moves with somebody else's face. The YouTube page it is proved against is
     * fetched only when that lookup hasn't settled already.
     */
    override suspend fun artistMotion(browseId: String, artistName: String): CanvasArtwork? {
        if (!artistMotionAllowed()) return null
        val art = AppleArtistArtRepository.artFor(browseId, artistName) {
            YtMusicRepository.artistLanding(browseId).getOrNull()?.let(AppleCatalogue::titlesOf).orEmpty()
        }
        return art?.videoUrl?.takeUnless { AppSettings.disableArtistVideo.value }?.let { CanvasArtwork(url = it) }
    }
}
