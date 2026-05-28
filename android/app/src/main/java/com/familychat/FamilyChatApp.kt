package com.familychat

import android.app.Application
import com.familychat.utils.SettingsRepository

class FamilyChatApp : Application() {
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
    }
}
