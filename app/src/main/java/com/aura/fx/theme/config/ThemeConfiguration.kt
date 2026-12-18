package com.aura.fx.theme.config

import com.aura.fx.theme.AppFont

// Holds all user-customizable theme settings in a single state object.
// Aura defaults to dark Twilight: the effects are made to be seen on black.
data class ThemeConfiguration(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val colorTheme: ColorTheme = ColorTheme.TWILIGHT,
    val isAmoledMode: Boolean = false,
    val appFont: AppFont = AppFont.Google,
    val hapticsEnabled: Boolean = true,
)
