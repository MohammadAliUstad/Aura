package com.aura.fx.effects.fx

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.aura.fx.theme.AppFont
import com.aura.fx.theme.builder.getFontFamily
import com.aura.fx.theme.builder.getTypography

/**
 * The theme every on-screen effect runs in (overlays, the charging screen): Material 3
 * Expressive with the wallpaper's dark colours, expressive motion and Google Sans Flex, so the
 * official components (wavy indicators, loading shapes, buttons) look like they belong to Android.
 */
@Composable
fun EffectTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    MaterialExpressiveTheme(
        colorScheme = remember { dynamicDarkColorScheme(ctx) },
        motionScheme = MotionScheme.expressive(),
        typography = remember { getTypography(getFontFamily(AppFont.Google)) },
        content = content,
    )
}
