package com.aura.fx.service

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import com.aura.fx.settings.repository.SettingsRepository
import org.koin.java.KoinJavaComponent

/**
 * Quick Settings tile that opens the custom volume / brightness panel. It goes through a
 * see-through activity because that's the only way to collapse the shade first.
 */
class PanelTileService : TileService() {
    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, PanelTrampolineActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

class PanelTrampolineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (currentSettings().value.panel.enabled) {
            // Bringing the app forward also lifts the background limit on starting the service.
            AuraService.start(this)
            AuraEvents.pendingPanel = true
            AuraEvents.panelRequests.tryEmit(Unit)
        }
        finish()
    }
}

/** Brings the effects back after a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                if (currentSettings().value.needsService) AuraService.start(context)
        }
    }
}

/** For receivers and plain activities that can't use `by inject()`. */
internal fun currentSettings() = KoinJavaComponent.get<SettingsRepository>(SettingsRepository::class.java).settings
