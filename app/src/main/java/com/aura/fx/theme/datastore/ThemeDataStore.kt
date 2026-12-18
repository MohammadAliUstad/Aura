package com.aura.fx.theme.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aura.fx.theme.config.ThemeConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import timber.log.Timber

class ThemeDataStore(
    private val dataStore: DataStore<Preferences>
) {
    // Stream that converts raw DataStore preferences into a ThemeConfiguration object
    val themeConfiguration: Flow<ThemeConfiguration> = dataStore.data
        .catch {
            Timber.e(it, "Error reading theme preferences")
            emit(emptyPreferences())
        }
        .map { prefs ->
            val defaults = ThemeConfiguration()
            ThemeConfiguration(
                themeMode = enumOr(prefs[THEME_MODE_KEY], defaults.themeMode),
                colorTheme = enumOr(prefs[COLOR_THEME_KEY], defaults.colorTheme),
                isAmoledMode = prefs[IS_AMOLED_MODE_KEY] ?: defaults.isAmoledMode,
                appFont = enumOr(prefs[APP_FONT_KEY], defaults.appFont),
                hapticsEnabled = prefs[HAPTICS_KEY] ?: defaults.hapticsEnabled,
            )
        }

    suspend fun updateThemeConfig(config: ThemeConfiguration) {
        dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = config.themeMode.name
            prefs[COLOR_THEME_KEY] = config.colorTheme.name
            prefs[IS_AMOLED_MODE_KEY] = config.isAmoledMode
            prefs[APP_FONT_KEY] = config.appFont.name
            prefs[HAPTICS_KEY] = config.hapticsEnabled
        }
    }

    suspend fun resetToDefaults() {
        Timber.i("Resetting theme preferences to default")
        dataStore.edit { prefs ->
            listOf(THEME_MODE_KEY, COLOR_THEME_KEY, APP_FONT_KEY).forEach { prefs.remove(it) }
            prefs.remove(IS_AMOLED_MODE_KEY); prefs.remove(HAPTICS_KEY)
        }
    }

    private inline fun <reified E : Enum<E>> enumOr(value: String?, fallback: E): E =
        value?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: fallback

    companion object {
        private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        private val COLOR_THEME_KEY = stringPreferencesKey("color_theme")
        private val IS_AMOLED_MODE_KEY = booleanPreferencesKey("is_amoled_mode")
        private val APP_FONT_KEY = stringPreferencesKey("app_font")
        private val HAPTICS_KEY = booleanPreferencesKey("haptics_enabled")
    }
}
