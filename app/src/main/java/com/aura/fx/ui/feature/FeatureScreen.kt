package com.aura.fx.ui.feature

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.ui.components.DetailScaffold
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.SettingsSwitchItem
import com.aura.fx.ui.effects.Feature
import com.aura.fx.ui.feature.sections.callerSection
import com.aura.fx.ui.feature.sections.chargingSection
import com.aura.fx.ui.feature.sections.edgeSection
import com.aura.fx.ui.feature.sections.gesturesSection
import com.aura.fx.ui.feature.sections.islandSection
import com.aura.fx.ui.feature.sections.panelSection
import com.aura.fx.ui.feature.sections.ringSection
import com.aura.fx.ui.feature.sections.screenOnSection
import com.aura.fx.ui.feature.sections.standbySection
import com.aura.fx.ui.feature.sections.wallpaperSection
import com.aura.fx.ui.feature.sections.widgetSection
import com.aura.fx.ui.permissions.accessGroup

/** Updates the effect settings; each section gets one. */
typealias Edit = ((AuraSettings) -> AuraSettings) -> Unit

@Composable
fun FeatureScreen(
    feature: Feature,
    viewModel: EffectsViewModel,
    onNavigateBack: () -> Unit,
) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val edit: Edit = { viewModel.update(it) }

    DetailScaffold(title = feature.title, subtitle = feature.blurb, onNavigateBack = onNavigateBack) {
        // The master switch, for effects that have one
        feature.isOn(s)?.let { on ->
            item(key = "master") {
                SectionHeader(icon = Icons.Rounded.PowerSettingsNew, title = "Effect")
                SettingsSwitchItem(
                    title = if (on) "On" else "Off",
                    subtitle = if (on) "Runs in the background" else "Switch on to start",
                    checked = on,
                    index = 0,
                    totalCount = 1,
                    onCheckedChange = { v ->
                        haptic.performHapticFeedback(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        edit { feature.set(it, v) }
                    },
                )
            }
        }

        when (feature) {
            Feature.CHARGING -> chargingSection(s, edit)
            Feature.STANDBY -> standbySection(s, edit)
            Feature.EDGE -> edgeSection(s, edit)
            Feature.SCREEN_ON -> screenOnSection(s, edit)
            Feature.RING -> ringSection(s, edit)
            Feature.ISLAND -> islandSection(s, edit)
            Feature.CALLER -> callerSection(s, edit)
            Feature.PANEL -> panelSection(s, edit, onOpenPanel = viewModel::openPanel)
            Feature.GESTURES -> gesturesSection(s, edit)
            Feature.WALLPAPER -> wallpaperSection(s, edit)
            Feature.WIDGET -> widgetSection()
        }

        accessGroup(feature.needs, feature.nice)
    }
}
