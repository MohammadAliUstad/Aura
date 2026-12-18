package com.aura.fx.settings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.repository.SettingsRepository
import com.aura.fx.service.AuraEvents
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class EffectsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AuraSettings> = repository.settings

    val serviceRunning: StateFlow<Boolean> = AuraEvents.running

    fun update(transform: (AuraSettings) -> AuraSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    fun apply(settings: AuraSettings) {
        viewModelScope.launch { repository.replace(settings) }
    }

    fun openPanel() {
        AuraEvents.panelRequests.tryEmit(Unit)
    }
}
