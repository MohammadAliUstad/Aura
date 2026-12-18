package com.aura.fx.ui.feature.sections

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aura.fx.effects.CallerScreen
import com.aura.fx.effects.ControlPanel
import com.aura.fx.effects.IslandContent
import com.aura.fx.effects.IslandState
import com.aura.fx.effects.PanelSlider
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.CallerTheme
import com.aura.fx.settings.model.GestureAction
import com.aura.fx.settings.model.PanelSide
import com.aura.fx.settings.model.PanelStyle
import com.aura.fx.ui.components.ActionButton
import com.aura.fx.ui.components.ChoiceItem
import com.aura.fx.ui.components.ColorItem
import com.aura.fx.ui.components.HintText
import com.aura.fx.ui.components.PreviewCard
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.SettingsSwitchItem
import com.aura.fx.ui.components.SliderItem
import com.aura.fx.ui.feature.Edit
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun Long.c() = Color(this.toInt())

// ---------------------------------------------------------------- dynamic island

private val demoStates = listOf(
    IslandState.Media("Midnight City", "M83", null, true, 0xFFB388FF.toInt()),
    IslandState.Charging(64),
    IslandState.Note("Messages", "Sara: on my way", "", 0xFF40C4FF.toInt()),
    IslandState.Call("Alex"),
    IslandState.Idle,
)

fun LazyListScope.islandSection(s: AuraSettings, edit: Edit) {
    val i = s.island
    previewItem {
        PreviewCard {
            var step by remember { mutableIntStateOf(0) }
            var expanded by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                while (true) { delay(2600); if (!expanded) step = (step + 1) % demoStates.size }
            }
            val d = LocalDensity.current
            Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp)) {
                IslandContent(
                    state = demoStates[step],
                    expanded = expanded,
                    accent = i.accent.c(),
                    idleDiameterPx = with(d) { 12.dp.roundToPx() },
                    compactHeightPx = with(d) { 24.dp.roundToPx() },
                    onTap = { if (demoStates[step] is IslandState.Media) expanded = !expanded },
                    onLongPress = {},
                )
            }
        }
    }
    item(key = "hint_tap") { HintText("Tap the music pill to open its controls. Long-press the island to open Aura.") }
    item(key = "show") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Show")
        SettingsSwitchItem("Now playing", "Needs notification access", i.showMedia, index = 0, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(island = it.island.copy(showMedia = v)) } })
    }
    item(key = "chg") {
        SettingsSwitchItem("Charging", null, i.showCharging, index = 1, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(island = it.island.copy(showCharging = v)) } })
    }
    item(key = "calls") {
        SettingsSwitchItem("Calls", "Needs phone state", i.showCalls, index = 2, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(island = it.island.copy(showCalls = v)) } })
    }
    item(key = "notes") {
        SettingsSwitchItem("Notifications", "Needs notification access", i.showNotifications, index = 3, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(island = it.island.copy(showNotifications = v)) } })
    }
    item(key = "accent") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ColorItem("Accent", i.accent, 0, 3) { v -> edit { it.copy(island = it.island.copy(accent = v)) } }
    }
    item(key = "hole") {
        SliderItem("Fit to camera", i.holeAdjust.toFloat(), -20f..20f, { "${it.roundToInt()} px" }, 1, 3) { v ->
            edit { it.copy(island = it.island.copy(holeAdjust = v.roundToInt())) }
        }
    }
    item(key = "y") {
        SliderItem("Move down", i.yOffsetPx.toFloat(), -20f..40f, { "${it.roundToInt()} px" }, 2, 3) { v ->
            edit { it.copy(island = it.island.copy(yOffsetPx = v.roundToInt())) }
        }
    }
}

// ---------------------------------------------------------------- call themes

fun LazyListScope.callerSection(s: AuraSettings, edit: Edit) {
    val c = s.caller
    previewItem { PreviewCard { CallerScreen(c.theme, c.color.c(), "Alex", scale = 0.45f) } }
    item(key = "theme") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Theme", CallerTheme.entries, c.theme, { it.label }, 0, 2) { v -> edit { it.copy(caller = it.caller.copy(theme = v)) } }
    }
    item(key = "color") { ColorItem("Colour", c.color, 1, 2) { v -> edit { it.copy(caller = it.caller.copy(color = v)) } } }
    item(key = "hint") {
        HintText("Shows over your phone app's incoming-call screen. Tap ✕ to see the normal screen. The caller's name comes from the call notification.")
    }
}

// ---------------------------------------------------------------- volume panel

fun LazyListScope.panelSection(s: AuraSettings, edit: Edit, onOpenPanel: () -> Unit) {
    val p = s.panel
    previewItem {
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            ControlPanel(
                p.style, p.accent.c(),
                listOf(
                    PanelSlider("Media", "♪", 0.6f) {},
                    PanelSlider("Ring", "🔔", 0.4f) {},
                    PanelSlider("Alarm", "⏰", 0.8f) {},
                    PanelSlider("Light", "☀", 0.5f) {},
                ),
            )
        }
    }
    if (p.enabled) {
        item(key = "open") {
            ActionButton("Open the real panel", Icons.Rounded.Tune, tonal = true, onClick = { onOpenPanel() })
        }
    }
    item(key = "style") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Style", PanelStyle.entries, p.style, { it.label }, 0, 2) { v -> edit { it.copy(panel = it.panel.copy(style = v)) } }
    }
    item(key = "accent") { ColorItem("Accent", p.accent, 1, 2) { v -> edit { it.copy(panel = it.panel.copy(accent = v)) } } }
    item(key = "side") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Edge handle")
        ChoiceItem("Side", PanelSide.entries, p.side, { if (it == PanelSide.LEFT) "Left" else "Right" }, 0, 3) { v ->
            edit { it.copy(panel = it.panel.copy(side = v)) }
        }
    }
    item(key = "h") {
        SliderItem("Handle length", p.handleHeight, 0.08f..0.4f, { "${(it * 100).roundToInt()}%" }, 1, 3) { v ->
            edit { it.copy(panel = it.panel.copy(handleHeight = v)) }
        }
    }
    item(key = "y") {
        SliderItem("Handle position", p.handleY, 0.05f..0.8f, { "${(it * 100).roundToInt()}%" }, 2, 3) { v ->
            edit { it.copy(panel = it.panel.copy(handleY = v)) }
        }
    }
    item(key = "hint") {
        HintText("Tap or swipe the thin handle on the screen edge, or add the \"Aura panel\" tile to Quick Settings. Android's own volume pop-up can't be replaced without root, so this sits beside it.")
    }
}

// ---------------------------------------------------------------- gestures

fun LazyListScope.gesturesSection(s: AuraSettings, edit: Edit) {
    val g = s.gestures
    val actions = GestureAction.entries
    item(key = "shake") {
        SectionHeader(icon = Icons.Rounded.Vibration, title = "Gestures")
        ChoiceItem("Shake", actions, g.shake, { it.label }, 0, 3) { v -> edit { it.copy(gestures = it.gestures.copy(shake = v)) } }
    }
    item(key = "flip") {
        ChoiceItem("Flip face down", actions, g.flip, { it.label }, 1, 3) { v -> edit { it.copy(gestures = it.gestures.copy(flip = v)) } }
    }
    item(key = "back") {
        ChoiceItem("Double-tap the back", actions, g.backTap, { it.label }, 2, 3) { v -> edit { it.copy(gestures = it.gestures.copy(backTap = v)) } }
    }
    item(key = "strength") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Sensitivity")
        SliderItem("Shake strength", g.shakeStrength.toFloat(), 1f..5f, { listOf("Gentle", "Light", "Medium", "Firm", "Hard")[it.roundToInt() - 1] }, 0, 3, steps = 3) { v ->
            edit { it.copy(gestures = it.gestures.copy(shakeStrength = v.roundToInt())) }
        }
    }
    item(key = "tap") {
        SliderItem("Back-tap strength", g.backTapStrength.toFloat(), 1f..5f, { listOf("Light", "Soft", "Medium", "Firm", "Hard")[it.roundToInt() - 1] }, 1, 3, steps = 3) { v ->
            edit { it.copy(gestures = it.gestures.copy(backTapStrength = v.roundToInt())) }
        }
    }
    item(key = "vib") {
        SettingsSwitchItem("Vibrate when it fires", null, g.vibrate, index = 2, totalCount = 3,
            onCheckedChange = { v -> edit { it.copy(gestures = it.gestures.copy(vibrate = v)) } })
    }
    item(key = "hint") {
        HintText("Flip face down undoes itself when you pick the phone up (silent goes back to ring, the torch turns off). Back tap only listens while the screen is on.")
    }
}
