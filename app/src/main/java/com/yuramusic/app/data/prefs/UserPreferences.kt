package com.yuramusic.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yuramusic.app.data.model.StreamQuality
import com.yuramusic.app.data.model.ThemeMode
import com.yuramusic.app.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {

    val profile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            username = prefs[KEY_USERNAME] ?: UserProfile.DEFAULT.username,
            avatarPath = prefs[KEY_AVATAR],
            themeMode = prefs[KEY_THEME]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: UserProfile.DEFAULT.themeMode,
            streamQuality = prefs[KEY_QUALITY]
                ?.let { runCatching { StreamQuality.valueOf(it) }.getOrNull() }
                ?: UserProfile.DEFAULT.streamQuality,
        )
    }.distinctUntilChanged()

    suspend fun setUsername(value: String) {
        context.dataStore.edit {
            it[KEY_USERNAME] = value.trim().ifBlank { UserProfile.DEFAULT.username }
        }
    }

    suspend fun setAvatarPath(value: String?) {
        context.dataStore.edit { prefs ->
            if (value == null) prefs.remove(KEY_AVATAR) else prefs[KEY_AVATAR] = value
        }
    }

    suspend fun setThemeMode(value: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = value.name }
    }

    suspend fun setStreamQuality(value: StreamQuality) {
        context.dataStore.edit { it[KEY_QUALITY] = value.name }
    }

    companion object {
        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_AVATAR = stringPreferencesKey("avatar_path")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_QUALITY = stringPreferencesKey("stream_quality")
    }
}
