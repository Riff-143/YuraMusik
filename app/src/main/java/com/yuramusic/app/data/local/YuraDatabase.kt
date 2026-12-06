package com.yuramusic.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        LikedSongEntity::class,
        RecentTrackEntity::class,
        SavedAlbumEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class YuraDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun likedDao(): LikedDao
    abstract fun recentDao(): RecentDao
    abstract fun savedAlbumDao(): SavedAlbumDao
}
