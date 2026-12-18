package com.aura.fx.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.fx.BuildConfig
import com.aura.fx.theme.tokens.spacing
import com.aura.fx.theme.viewmodel.ThemeViewModel
import com.aura.fx.ui.components.HintText
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.SettingsListItem
import com.aura.fx.ui.components.SettingsSwitchItem
import com.aura.fx.ui.components.bottomBarInset
import com.aura.fx.ui.components.topBarInset
import com.aura.fx.ui.permissions.Perm
import com.aura.fx.ui.permissions.rememberResumeTick

@Composable
fun SettingsScreen(
    themeViewModel: ThemeViewModel,
    onAppearance: () -> Unit,
    onAccess: () -> Unit,
) {
    val theme by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val tick = rememberResumeTick()
    val missing = remember(tick) { Perm.entries.count { !it.granted(ctx) } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MaterialTheme.spacing.m,
            end = MaterialTheme.spacing.m,
            top = topBarInset,
            bottom = bottomBarInset + MaterialTheme.spacing.m,
        ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs),
    ) {
        item { SectionHeader(icon = Icons.Rounded.Palette, title = "Look and feel") }
        item {
            SettingsListItem(
                title = "Appearance",
                subtitle = "Theme mode, colours, AMOLED black and font",
                index = 0,
                totalCount = 2,
                onClick = onAppearance,
            )
        }
        item {
            SettingsSwitchItem(
                title = "Haptic feedback",
                subtitle = "Small taps as you use the app",
                checked = theme.hapticsEnabled,
                checkedIcon = Icons.Rounded.Vibration,
                index = 1,
                totalCount = 2,
                onCheckedChange = { v -> themeViewModel.update { it.copy(hapticsEnabled = v) } },
            )
        }

        item { SectionHeader(icon = Icons.Rounded.Shield, title = "Access") }
        item {
            SettingsListItem(
                title = "Permissions",
                subtitle = if (missing == 0) "Everything is allowed" else "$missing not allowed yet. Each effect lists what it needs.",
                index = 0,
                totalCount = 1,
                onClick = onAccess,
            )
        }
        item {
            HintText("Some phones (Xiaomi, Oppo, Samsung) also close background apps on their own. If effects stop, set Aura's battery use to Unrestricted and allow autostart.")
        }

        item { SectionHeader(icon = Icons.Rounded.Info, title = "About") }
        item {
            SettingsListItem(
                title = "Aura ${BuildConfig.VERSION_NAME}",
                subtitle = "Everything runs on your phone. No account, no tracking.",
                index = 0,
                totalCount = 2,
                onClick = {},
            )
        }
        item {
            SettingsListItem(
                title = "Open source credits",
                subtitle = "Edge light trail from prince11jose/edgeLighting, camera cutout sizing from ajitpal/dynamic-island-android (both MIT)",
                index = 1,
                totalCount = 2,
                onClick = {},
            )
        }
    }
}
