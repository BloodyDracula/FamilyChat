package com.familychat.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.familychat.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

enum class DefaultCamera { FRONT, BACK }

data class AppSettings(
    val signalUrl: String = BuildConfig.DEFAULT_SIGNAL_URL,
    val turnUrl: String = BuildConfig.DEFAULT_TURN_URL,
    val turnUser: String = BuildConfig.DEFAULT_TURN_USER,
    val turnPass: String = BuildConfig.DEFAULT_TURN_PASS,
    val defaultCamera: DefaultCamera = DefaultCamera.FRONT,
    val autoAcceptVideo: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val signalUrl = stringPreferencesKey("signal_url")
        val turnUrl = stringPreferencesKey("turn_url")
        val turnUser = stringPreferencesKey("turn_user")
        val turnPass = stringPreferencesKey("turn_pass")
        val defaultCamera = stringPreferencesKey("default_camera")
        val autoAcceptVideo = booleanPreferencesKey("auto_accept_video")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            signalUrl = prefs[Keys.signalUrl] ?: BuildConfig.DEFAULT_SIGNAL_URL,
            turnUrl = prefs[Keys.turnUrl] ?: BuildConfig.DEFAULT_TURN_URL,
            turnUser = prefs[Keys.turnUser] ?: BuildConfig.DEFAULT_TURN_USER,
            turnPass = prefs[Keys.turnPass] ?: BuildConfig.DEFAULT_TURN_PASS,
            defaultCamera = if (prefs[Keys.defaultCamera] == "back") DefaultCamera.BACK else DefaultCamera.FRONT,
            autoAcceptVideo = prefs[Keys.autoAcceptVideo] ?: false,
        )
    }

    suspend fun save(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.signalUrl] = settings.signalUrl
            prefs[Keys.turnUrl] = settings.turnUrl
            prefs[Keys.turnUser] = settings.turnUser
            prefs[Keys.turnPass] = settings.turnPass
            prefs[Keys.defaultCamera] = if (settings.defaultCamera == DefaultCamera.BACK) "back" else "front"
            prefs[Keys.autoAcceptVideo] = settings.autoAcceptVideo
        }
    }
}
