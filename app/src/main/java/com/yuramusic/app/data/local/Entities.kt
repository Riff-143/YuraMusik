package com.yuramusic.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.yuramusic.app.data.model.Album
import com.yuramusic.app.data.model.Playlist
import com.yuramusic.app.data.model.Track

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val albumId: String?,
    val artworkUrl: String?,
    val previewUrl: String?,
    val durationMs: Long?,
    val trackNumber: Int?,
    val genre: String?,
    val cachedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("playlistId")],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val position: Int,
)

@Entity(tableName = "liked_songs")
data class LikedSongEntity(
    @PrimaryKey val trackId: String,
    val likedAt: Long,
)

@Entity(tableName = "recently_played")
data class RecentTrackEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long,
)

@Entity(tableName = "saved_albums")
data class SavedAlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val artworkUrl: String?,
    val trackCount: Int?,
    val savedAt: Long,
)

fun Track.toEntity(cachedAt: Long = System.currentTimeMillis()): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    albumId = albumId,
    artworkUrl = artworkUrl,
    previewUrl = previewUrl,
    durationMs = durationMs,
    trackNumber = trackNumber,
    genre = genre,
    cachedAt = cachedAt,
)

fun TrackEntity.toDomain(): Track = Track(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    album = album,
    albumId = albumId,
    artworkUrl = artworkUrl,
    previewUrl = previewUrl,
    durationMs = durationMs,
    trackNumber = trackNumber,
    genre = genre,
)

fun Album.toEntity(): SavedAlbumEntity = SavedAlbumEntity(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    artworkUrl = artworkUrl,
    trackCount = trackCount,
    savedAt = System.currentTimeMillis(),
)

fun SavedAlbumEntity.toDomain(): Album = Album(
    id = id,
    title = title,
    artist = artist,
    artistId = artistId,
    artworkUrl = artworkUrl,
    trackCount = trackCount,
)
