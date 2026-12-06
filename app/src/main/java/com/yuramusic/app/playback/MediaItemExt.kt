package com.yuramusic.app.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.yuramusic.app.data.model.Track

/**
 * Converts domain [Track]s into ExoPlayer [MediaItem]s and back, so the
 * queue and the now-playing metadata can be reconstructed at any time.
 */
fun Track.toMediaItem(): MediaItem {
    val extras = android.os.Bundle().apply {
        putString(EXTRA_ARTIST_ID, artistId)
        putString(EXTRA_ALBUM, album)
        putString(EXTRA_ALBUM_ID, albumId)
        putString(EXTRA_ARTWORK, artworkUrl)
        putLong(EXTRA_DURATION, durationMs ?: 0L)
        putInt(EXTRA_TRACK_NUMBER, trackNumber ?: 0)
        putString(EXTRA_GENRE, genre)
    }
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(previewUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUrl?.let(Uri::parse))
                .setExtras(extras)
                .build(),
        )
        .build()
}

fun MediaItem.toTrackOrNull(): Track? {
    val id = mediaId.takeIf { it.isNotBlank() } ?: return null
    val meta = mediaMetadata
    val extras = meta.extras
    return Track(
        id = id,
        title = meta.title?.toString() ?: "",
        artist = meta.artist?.toString() ?: "",
        artistId = extras?.getString(EXTRA_ARTIST_ID),
        album = extras?.getString(EXTRA_ALBUM) ?: meta.albumTitle?.toString(),
        albumId = extras?.getString(EXTRA_ALBUM_ID),
        artworkUrl = extras?.getString(EXTRA_ARTWORK),
        previewUrl = localConfiguration?.uri?.toString(),
        durationMs = extras?.getLong(EXTRA_DURATION)?.takeIf { it > 0L },
        trackNumber = extras?.getInt(EXTRA_TRACK_NUMBER)?.takeIf { it > 0 },
        genre = extras?.getString(EXTRA_GENRE),
    )
}

fun playbackServiceComponent(context: Context): ComponentName =
    ComponentName(context, PlaybackService::class.java)

private const val EXTRA_ARTIST_ID = "artistId"
private const val EXTRA_ALBUM = "album"
private const val EXTRA_ALBUM_ID = "albumId"
private const val EXTRA_ARTWORK = "artwork"
private const val EXTRA_DURATION = "durationMs"
private const val EXTRA_TRACK_NUMBER = "trackNumber"
private const val EXTRA_GENRE = "genre"
