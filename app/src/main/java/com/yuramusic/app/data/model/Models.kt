package com.yuramusic.app.data.model

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val artworkUrl: String? = null,
    val previewUrl: String? = null,
    val durationMs: Long? = null,
    val trackNumber: Int? = null,
    val genre: String? = null,
)

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val artworkUrl: String? = null,
    val trackCount: Int? = null,
    val releaseDate: String? = null,
    val genre: String? = null,
)

data class Artist(
    val id: String,
    val name: String,
    val genre: String? = null,
)

data class AlbumDetail(
    val album: Album,
    val tracks: List<Track>,
)

data class ArtistDetail(
    val artist: Artist,
    val topTracks: List<Track>,
    val albums: List<Album>,
)

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val artworkUrl: String?,
    val createdAt: Long,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class StreamQuality { AUTO, HIGH, DATA_SAVER }

data class UserProfile(
    val username: String,
    val avatarPath: String?,
    val themeMode: ThemeMode,
    val streamQuality: StreamQuality,
) {
    companion object {
        val DEFAULT = UserProfile(
            username = "Listener",
            avatarPath = null,
            themeMode = ThemeMode.SYSTEM,
            streamQuality = StreamQuality.AUTO,
        )
    }
}
