package com.aura.fx.settings.repository

import com.aura.fx.settings.model.AuraSettings
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    // Always-current effect settings; services read .value directly
    val settings: StateFlow<AuraSettings>

    suspend fun update(transform: (AuraSettings) -> AuraSettings)

    suspend fun replace(settings: AuraSettings) = update { settings }
}
