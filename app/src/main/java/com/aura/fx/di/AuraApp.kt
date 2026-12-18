package com.aura.fx.di

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.aura.fx.BuildConfig
import com.aura.fx.di.module.authModule
import com.aura.fx.di.module.cloudModule
import com.aura.fx.di.module.coreModule
import com.aura.fx.di.module.dataStoreModule
import com.aura.fx.di.module.settingsModule
import com.aura.fx.di.module.themeModule
import com.aura.fx.di.module.viewModelModule
import com.aura.fx.service.AuraService
import com.aura.fx.service.EffectsController
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import timber.log.Timber

// Main Application class responsible for global initialization
class AuraApp : Application() {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        startKoin {
            androidLogger()
            androidContext(this@AuraApp)
            modules(
                coreModule,
                dataStoreModule,
                settingsModule,
                themeModule,
                authModule,
                cloudModule,
                viewModelModule,
            )
        }

        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(AuraService.CHANNEL_ID, "Effects running", NotificationManager.IMPORTANCE_MIN).apply {
                description = "Keeps Aura's effects running in the background"
                setShowBadge(false)
            }
        )

        // Starts and stops the background service as features are switched on and off
        get<EffectsController>().start()
    }
}
