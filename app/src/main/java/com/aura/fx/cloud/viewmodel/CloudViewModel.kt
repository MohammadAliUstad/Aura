package com.aura.fx.cloud.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.fx.auth.repository.AuthRepository
import com.aura.fx.cloud.model.Preset
import com.aura.fx.cloud.model.StoreTheme
import com.aura.fx.cloud.repository.CloudRepository
import com.aura.fx.settings.datastore.SettingsDataStore
import com.aura.fx.settings.repository.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudViewModel(
    private val cloud: CloudRepository,
    private val auth: AuthRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val available: Boolean get() = cloud.available

    val store: StateFlow<List<StoreTheme>> = cloud.storeThemes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val presets: StateFlow<List<Preset>> = auth.user
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else cloud.presets(u.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** One-line feedback for the snackbar. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun clearMessage() { _message.value = null }

    fun apply(json: String, storeId: String? = null) {
        val s = SettingsDataStore.decode(json) ?: run { _message.value = "That look couldn't be read"; return }
        viewModelScope.launch {
            settings.replace(s)
            storeId?.let(cloud::countDownload)
            _message.value = "Look applied"
        }
    }

    fun backup() = launchWith("Backed up") { cloud.backup(settings.settings.value) }

    fun restore() {
        viewModelScope.launch {
            cloud.restore()
                .onSuccess { s ->
                    if (s == null) _message.value = "No backup yet"
                    else { settings.replace(s); _message.value = "Restored" }
                }
                .onFailure { _message.value = it.message }
        }
    }

    fun savePreset(name: String) = launchWith("Saved") { cloud.savePreset(name, settings.settings.value) }
    fun deletePreset(id: String) = launchWith("Deleted") { cloud.deletePreset(id) }
    fun publish(name: String) = launchWith("Shared to the store") { cloud.publishTheme(name, settings.settings.value) }

    private fun launchWith(done: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onSuccess { _message.value = done }.onFailure { _message.value = it.message }
        }
    }
}
