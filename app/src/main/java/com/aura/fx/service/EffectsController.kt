package com.aura.fx.service

import android.content.Context
import com.aura.fx.settings.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/** Keeps [AuraService] running exactly while some feature needs it. */
class EffectsController(
    private val context: Context,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            settings.settings
                .distinctUntilChangedBy { it.needsService }
                .collect { s -> if (s.needsService) AuraService.start(context) else AuraService.stop(context) }
        }
    }

    /** Called when the app comes to the front, where Android always allows starting the service. */
    fun ensureRunning() {
        if (settings.settings.value.needsService) AuraService.start(context)
    }
}
