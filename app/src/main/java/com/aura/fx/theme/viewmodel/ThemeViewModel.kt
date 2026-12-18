package com.aura.fx.theme.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.fx.theme.AppFont
import com.aura.fx.theme.config.ThemeConfiguration
import com.aura.fx.theme.repository.ThemeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
    private val repository: ThemeRepository
) : ViewModel() {

    val themeConfiguration: StateFlow<ThemeConfiguration> = repository.themeConfiguration

    // Derived stream for the current font, used by the font selector
    val currentFont: StateFlow<AppFont> = themeConfiguration
        .map { it.appFont }
        .stateIn(viewModelScope, SharingStarted.Eagerly, themeConfiguration.value.appFont)

    fun updateTheme(config: ThemeConfiguration) {
        viewModelScope.launch { repository.setThemeConfig(config) }
    }

    fun update(transform: (ThemeConfiguration) -> ThemeConfiguration) =
        updateTheme(transform(themeConfiguration.value))

    fun setFont(font: AppFont) = update { it.copy(appFont = font) }
}
