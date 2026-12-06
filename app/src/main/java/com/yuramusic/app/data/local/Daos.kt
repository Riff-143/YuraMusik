package com.yuramusic.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class PlaylistMeta(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackCount: Int,
    val artworkUrl: String?,
)

@Dao
interface TrackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tracks: List<TrackEntity>)

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getById(id: String): TrackEntity?

    @Query(
        "SELECT t.* FROM tracks t JOIN liked_songs l ON l.trackId = t.id ORDER BY l.likedAt DESC",
    )
    fun observeLikedTracks(): Flow<List<TrackEntity>>

    @Query(
        "SELECT t.* FROM tracks t JOIN recently_played r ON r.trackId = t.id " +
            "ORDER BY r.playedAt DESC LIMIT 100",
    )
    fun observeRecentTracks(): Flow<List<TrackEntity>>

    @Query(
        "SELECT t.* FROM tracks t JOIN playlist_tracks pt ON pt.trackId = t.id " +
            "WHERE pt.playlistId = :playlistId ORDER BY pt.position ASC",
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>>
}

@Dao
interface PlaylistDao {
    @Query(
        "SELECT p.id AS id, p.name AS name, p.createdAt AS createdAt, " +
            "(SELECT COUNT(*) FROM playlist_tracks pt WHERE pt.playlistId = p.id) AS trackCount, " +
            "(SELECT t.artworkUrl FROM playlist_tracks pt JOIN tracks t ON t.id = pt.trackId " +
            "WHERE pt.playlistId = p.id ORDER BY pt.position LIMIT 1) AS artworkUrl " +
            "FROM playlists p ORDER BY p.createdAt DESC",
    )
    fun observeAll(): Flow<List<PlaylistMeta>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observe(id: Long): Flow<PlaylistEntity?>

    @Insert
    suspend fun insert(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(entity: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrack(playlistId: Long, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearTracks(playlistId: Long)
}

@Dao
interface LikedDao {
    @Query("SELECT trackId FROM liked_songs")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LikedSongEntity)

    @Query("DELETE FROM liked_songs WHERE trackId = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM liked_songs WHERE trackId = :id")
    suspend fun count(id: String): Int
}

@Dao
interface RecentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentTrackEntity)

    @Query(
        "DELETE FROM recently_played WHERE trackId NOT IN " +
            "(SELECT trackId FROM recently_played ORDER BY playedAt DESC LIMIT :limit)",
    )
    suspend fun prune(limit: Int)

    @Query("DELETE FROM recently_played")
    suspend fun clear()
}

@Dao
interface SavedAlbumDao {
    @Query("SELECT * FROM saved_albums ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedAlbumEntity>>

    @Query("SELECT id FROM saved_albums")
    fun observeIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedAlbumEntity)

    @Query("DELETE FROM saved_albums WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT COUNT(*) FROM saved_albums WHERE id = :id")
    suspend fun count(id: String): Int
}
