package com.aura.fx.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalHapticFeedback
import com.aura.fx.theme.builder.getColorScheme
import com.aura.fx.theme.builder.getFontFamily
import com.aura.fx.theme.builder.getTypography
import com.aura.fx.theme.config.ThemeConfiguration
import com.aura.fx.theme.config.ThemeMode
import com.aura.fx.theme.tokens.LocalDesignTokens
import com.aura.fx.theme.tokens.TokensCompact

// Same theme system as Sessions and Quill: palettes, AMOLED, fonts, tokens, expressive motion.
@Composable
fun AuraTheme(
    themeConfiguration: ThemeConfiguration,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = getColorScheme(themeConfiguration = themeConfiguration)
    val isDark = when (themeConfiguration.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val amoledActive = isDark && themeConfiguration.isAmoledMode

    val currentTypography = remember(themeConfiguration.appFont) {
        getTypography(getFontFamily(themeConfiguration.appFont))
    }

    CompositionLocalProvider(
        LocalDesignTokens provides TokensCompact,
        LocalHapticFeedback provides rememberGatedHaptics(hapticsEnabled),
        LocalAmoledActive provides amoledActive
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = currentTypography,
            content = content,
            motionScheme = MotionScheme.expressive()
        )
    }
}
