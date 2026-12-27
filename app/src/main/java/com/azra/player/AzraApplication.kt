package com.azra.player

import android.app.Application
import com.azra.player.data.ArtworkLoader
import com.azra.player.data.SettingsRepository

class AzraApplication : Application() {
    lateinit var artwork: ArtworkLoader
        private set
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        artwork = ArtworkLoader(this)
        settings = SettingsRepository(this)
    }
}
