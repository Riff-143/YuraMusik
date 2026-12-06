package com.yuramusic.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.yuramusic.app.data.local.YuraDatabase
import com.yuramusic.app.data.prefs.UserPreferences
import com.yuramusic.app.data.remote.MusicApi
import com.yuramusic.app.data.repo.MusicRepository
import com.yuramusic.app.playback.PlayerController

/**
 * Application-wide service locator. Deliberately lightweight: no cloud
 * clients, no authentication, no user sessions — everything lives on-device.
 */
class YuraApp : Application() {

    lateinit var database: YuraDatabase
        private set
    lateinit var preferences: UserPreferences
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var player: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, YuraDatabase::class.java, "yuramusic.db")
            .fallbackToDestructiveMigration()
            .build()
        preferences = UserPreferences(this)
        repository = MusicRepository(MusicApi(), database)
        player = PlayerController(this)
        player.connect()
    }

    companion object {
        fun from(context: Context): YuraApp =
            context.applicationContext as YuraApp
    }
}
