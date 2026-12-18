package com.aura.fx.settings.repository

import com.aura.fx.settings.datastore.SettingsDataStore
import com.aura.fx.settings.model.AuraSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore,
    externalScope: CoroutineScope
) : SettingsRepository {

    // Read once up front so a service started at boot has the real values from its first frame
    private val _settings = MutableStateFlow(runBlocking { dataStore.read() })

    override val settings: StateFlow<AuraSettings> = _settings.asStateFlow()

    init {
        externalScope.launch {
            dataStore.settings.collect { _settings.value = it }
        }
    }

    override suspend fun update(transform: (AuraSettings) -> AuraSettings) {
        // Show the change at once; the DataStore write follows
        _settings.value = transform(_settings.value)
        dataStore.update(transform)
    }
}
