package com.aura.fx.settings.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aura.fx.settings.model.AuraSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import timber.log.Timber

/** The whole effects tree is one JSON string, so new options never need a migration. */
class SettingsDataStore(
    private val dataStore: DataStore<Preferences>
) {
    val settings: Flow<AuraSettings> = dataStore.data
        .catch {
            Timber.e(it, "Error reading effect settings")
            emit(emptyPreferences())
        }
        .map { prefs -> prefs[SETTINGS_KEY]?.let(::decode) ?: AuraSettings() }

    suspend fun read(): AuraSettings = settings.first()

    suspend fun update(transform: (AuraSettings) -> AuraSettings) {
        dataStore.edit { prefs ->
            val old = prefs[SETTINGS_KEY]?.let(::decode) ?: AuraSettings()
            prefs[SETTINGS_KEY] = encode(transform(old))
        }
    }

    companion object {
        private val SETTINGS_KEY = stringPreferencesKey("effects_json")

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = true
        }

        fun encode(s: AuraSettings): String = json.encodeToString(AuraSettings.serializer(), s)

        fun decode(raw: String): AuraSettings? =
            runCatching { json.decodeFromString(AuraSettings.serializer(), raw) }
                .onFailure { Timber.w(it, "Couldn't read saved effects, using defaults") }
                .getOrNull()
    }
}
