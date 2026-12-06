package com.yuramusic.app.data.repo

import com.yuramusic.app.data.local.LikedSongEntity
import com.yuramusic.app.data.local.PlaylistEntity
import com.yuramusic.app.data.local.PlaylistTrackEntity
import com.yuramusic.app.data.local.RecentTrackEntity
import com.yuramusic.app.data.local.YuraDatabase
import com.yuramusic.app.data.local.toDomain
import com.yuramusic.app.data.local.toEntity
import com.yuramusic.app.data.model.Album
import com.yuramusic.app.data.model.AlbumDetail
import com.yuramusic.app.data.model.ArtistDetail
import com.yuramusic.app.data.model.Playlist
import com.yuramusic.app.data.model.Track
import com.yuramusic.app.data.remote.MusicApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Single entry point for all music data: remote catalog + local library.
 */
class MusicRepository(
    private val api: MusicApi,
    private val db: YuraDatabase,
) {

    // ---- Remote catalog ----

    suspend fun searchSongs(query: String): List<Track> = api.searchSongs(query)

    suspend fun searchAlbums(query: String): List<Album> = api.searchAlbums(query)

    suspend fun searchArtists(query: String): List<com.yuramusic.app.data.model.Artist> =
        api.searchArtists(query)

    suspend fun trending(): List<Track> = api.trending()

    suspend fun albumDetail(collectionId: String): AlbumDetail = api.albumDetail(collectionId)

    suspend fun artistDetail(artistId: String): ArtistDetail = api.artistDetail(artistId)

    // ---- Liked songs ----

    val likedTracks: Flow<List<Track>> =
        db.trackDao().observeLikedTracks().map { list -> list.map { it.toDomain() } }

    val likedIds: Flow<Set<String>> =
        db.likedDao().observeIds().map { it.toSet() }

    suspend fun toggleLike(track: Track) {
        db.trackDao().upsert(track.toEntity())
        if (db.likedDao().count(track.id) > 0) {
            db.likedDao().delete(track.id)
        } else {
            db.likedDao().insert(LikedSongEntity(track.id, System.currentTimeMillis()))
        }
    }

    suspend fun isLiked(trackId: String): Boolean = db.likedDao().count(trackId) > 0

    // ---- Recently played ----

    val recentTracks: Flow<List<Track>> =
        db.trackDao().observeRecentTracks().map { list -> list.map { it.toDomain() } }

    suspend fun recordPlay(track: Track) {
        db.trackDao().upsert(track.toEntity())
        db.recentDao().insert(RecentTrackEntity(track.id, System.currentTimeMillis()))
        db.recentDao().prune(RECENT_LIMIT)
    }

    suspend fun clearRecent() = db.recentDao().clear()

    // ---- Playlists ----

    val playlists: Flow<List<Playlist>> = db.playlistDao().observeAll().map { metas ->
        metas.map { Playlist(it.id, it.name, it.trackCount, it.artworkUrl, it.createdAt) }
    }

    fun playlist(id: Long): Flow<Playlist?> =
        db.playlistDao().observe(id).map { entity ->
            entity?.let { Playlist(it.id, it.name, 0, null, it.createdAt) }
        }

    fun playlistTracks(playlistId: Long): Flow<List<Track>> =
        db.trackDao().observePlaylistTracks(playlistId).map { list -> list.map { it.toDomain() } }

    suspend fun createPlaylist(name: String): Long =
        db.playlistDao().insert(
            PlaylistEntity(name = name.trim().ifBlank { "New playlist" }, createdAt = System.currentTimeMillis()),
        )

    suspend fun renamePlaylist(id: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        db.playlistDao().rename(id, trimmed)
    }

    suspend fun deletePlaylist(id: Long) = db.playlistDao().delete(id)

    suspend fun addToPlaylist(playlistId: Long, track: Track) {
        db.trackDao().upsert(track.toEntity())
        val position = db.playlistDao().nextPosition(playlistId)
        db.playlistDao().insertTrack(PlaylistTrackEntity(playlistId, track.id, position))
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: String) =
        db.playlistDao().removeTrack(playlistId, trackId)

    suspend fun clearPlaylist(playlistId: Long) = db.playlistDao().clearTracks(playlistId)

    // ---- Saved albums ----

    val savedAlbums: Flow<List<Album>> =
        db.savedAlbumDao().observeAll().map { list -> list.map { it.toDomain() } }

    val savedAlbumIds: Flow<Set<String>> =
        db.savedAlbumDao().observeIds().map { it.toSet() }

    suspend fun toggleSaveAlbum(album: Album) {
        if (db.savedAlbumDao().count(album.id) > 0) {
            db.savedAlbumDao().delete(album.id)
        } else {
            db.savedAlbumDao().insert(album.toEntity())
        }
    }

    suspend fun isAlbumSaved(albumId: String): Boolean = db.savedAlbumDao().count(albumId) > 0

    companion object {
        private const val RECENT_LIMIT = 100
    }
}
