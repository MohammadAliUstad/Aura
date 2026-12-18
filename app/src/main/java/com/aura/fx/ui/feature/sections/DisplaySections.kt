package com.aura.fx.ui.feature.sections

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aura.fx.charging.ChargingActivity
import com.aura.fx.effects.ChargingAnimation
import com.aura.fx.effects.EdgeLighting
import com.aura.fx.effects.EnergyRing
import com.aura.fx.effects.ScreenOnEffect
import com.aura.fx.effects.StandbyClock
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.ChargingStyle
import com.aura.fx.settings.model.ClockStyle
import com.aura.fx.settings.model.EdgeStyle
import com.aura.fx.settings.model.ScreenOnStyle
import com.aura.fx.ui.components.ActionButton
import com.aura.fx.ui.components.ChoiceItem
import com.aura.fx.ui.components.ColorItem
import com.aura.fx.ui.components.HintText
import com.aura.fx.ui.components.PaletteItem
import com.aura.fx.ui.components.PreviewCard
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.SettingsSwitchItem
import com.aura.fx.ui.components.SliderItem
import com.aura.fx.ui.feature.Edit
import kotlin.math.roundToInt

private fun Long.c() = Color(this.toInt())

internal fun LazyListScope.previewItem(content: @Composable () -> Unit) {
    item(key = "preview") {
        SectionHeader(icon = Icons.Rounded.Visibility, title = "Preview")
        content()
    }
}

// ---------------------------------------------------------------- charging

fun LazyListScope.chargingSection(s: AuraSettings, edit: Edit) {
    val c = s.charging
    previewItem {
        PreviewCard {
            // The preview fills and drains so every style shows its full range
            val t = rememberInfiniteTransition(label = "level")
            val level by t.animateFloat(5f, 100f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "l")
            ChargingAnimation(c.style, level.roundToInt(), c.color.c(), c.secondColor.c(), textScale = 0.5f)
        }
    }
    item(key = "try_charging") {
        val ctx = LocalContext.current
        ActionButton("Try full screen", Icons.Rounded.Fullscreen, tonal = true, onClick = { ChargingActivity.preview(ctx, standby = false) })
    }
    item(key = "style") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Style", ChargingStyle.entries, c.style, { it.label }, 0, 4) { v -> edit { it.copy(charging = it.charging.copy(style = v)) } }
    }
    item(key = "palette") {
        PaletteItem("Palette", c.color, c.secondColor, 1, 4) { a, b -> edit { it.copy(charging = it.charging.copy(color = a, secondColor = b)) } }
    }
    item(key = "c1") { ColorItem("Main colour", c.color, 2, 4) { v -> edit { it.copy(charging = it.charging.copy(color = v)) } } }
    item(key = "c2") { ColorItem("Second colour", c.secondColor, 3, 4) { v -> edit { it.copy(charging = it.charging.copy(secondColor = v)) } } }
    item(key = "behaviour") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Behaviour")
        SliderItem("Show for", c.durationSec.toFloat(), 2f..15f, { "${it.roundToInt()} s" }, 0, 3, steps = 12) { v ->
            edit { it.copy(charging = it.charging.copy(durationSec = v.roundToInt())) }
        }
    }
    item(key = "tap") {
        SettingsSwitchItem("Tap to close", "Close the animation with a tap", c.tapToDismiss, index = 1, totalCount = 3,
            onCheckedChange = { v -> edit { it.copy(charging = it.charging.copy(tapToDismiss = v)) } })
    }
    item(key = "standby") {
        SettingsSwitchItem("Then show standby clock", "Stay on a dim clock until unplugged", c.thenStandby, index = 2, totalCount = 3,
            onCheckedChange = { v -> edit { it.copy(charging = it.charging.copy(thenStandby = v)) } })
    }
}

// ---------------------------------------------------------------- standby

fun LazyListScope.standbySection(s: AuraSettings, edit: Edit) {
    val st = s.standby
    previewItem {
        PreviewCard { StandbyClock(st.clockStyle, st.color.c(), 76, true, st.showBattery, st.showDate, false, scale = 0.42f) }
    }
    item(key = "try_standby") {
        val ctx = LocalContext.current
        ActionButton("Try it now", Icons.Rounded.Bedtime, tonal = true, onClick = { ChargingActivity.preview(ctx, standby = true) })
    }
    item(key = "clock") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Clock", ClockStyle.entries, st.clockStyle, { it.label }, 0, 2) { v -> edit { it.copy(standby = it.standby.copy(clockStyle = v)) } }
    }
    item(key = "color") { ColorItem("Colour", st.color, 1, 2) { v -> edit { it.copy(standby = it.standby.copy(color = v)) } } }
    item(key = "opts") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Show")
        SettingsSwitchItem("Battery", null, st.showBattery, index = 0, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(standby = it.standby.copy(showBattery = v)) } })
    }
    item(key = "date") {
        SettingsSwitchItem("Date", null, st.showDate, index = 1, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(standby = it.standby.copy(showDate = v)) } })
    }
    item(key = "burn") {
        SettingsSwitchItem("Protect the screen", "Moves the clock a little every minute (OLED burn-in)", st.burnInShift,
            index = 2, totalCount = 4, onCheckedChange = { v -> edit { it.copy(standby = it.standby.copy(burnInShift = v)) } })
    }
    item(key = "night") {
        SettingsSwitchItem("Night mode", "From 10 pm to 7 am the clock dims right down", st.nightMode,
            index = 3, totalCount = 4, onCheckedChange = { v -> edit { it.copy(standby = it.standby.copy(nightMode = v)) } })
    }
    item(key = "hint") { HintText("Standby starts after the charging animation. Switching it on also switches the charging animation on.") }
}

// ---------------------------------------------------------------- edge lighting

fun LazyListScope.edgeSection(s: AuraSettings, edit: Edit) {
    val e = s.edge
    previewItem {
        PreviewCard {
            val corner = with(LocalDensity.current) { 30.dp.toPx() }
            androidx.compose.runtime.key(e.style) {
                EdgeLighting(e.style, e.color.c(), e.thicknessDp * 0.7f, corner, durationMs = 0, second = e.secondColor.c())
            }
        }
    }
    item(key = "style") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Style", EdgeStyle.entries, e.style, { it.label }, 0, 5) { v -> edit { it.copy(edge = it.edge.copy(style = v)) } }
    }
    item(key = "palette") {
        PaletteItem("Palette", e.color, e.secondColor, 1, 5) { a, b -> edit { it.copy(edge = it.edge.copy(color = a, secondColor = b)) } }
    }
    item(key = "color") { ColorItem("Main colour", e.color, 2, 5) { v -> edit { it.copy(edge = it.edge.copy(color = v)) } } }
    item(key = "color2") { ColorItem("Second colour", e.secondColor, 3, 5) { v -> edit { it.copy(edge = it.edge.copy(secondColor = v)) } } }
    item(key = "thick") {
        SliderItem("Thickness", e.thicknessDp, 2f..14f, { "${it.roundToInt()} dp" }, 4, 5) { v -> edit { it.copy(edge = it.edge.copy(thicknessDp = v)) } }
    }
    item(key = "when") {
        SectionHeader(icon = Icons.Rounded.PlayCircle, title = "Light up for")
        SettingsSwitchItem("Notifications", null, e.onNotifications, index = 0, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(edge = it.edge.copy(onNotifications = v)) } })
    }
    item(key = "calls") {
        SettingsSwitchItem("Calls", null, e.onCalls, index = 1, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(edge = it.edge.copy(onCalls = v)) } })
    }
    item(key = "charge") {
        SettingsSwitchItem("Plugging in", null, e.onCharging, index = 2, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(edge = it.edge.copy(onCharging = v)) } })
    }
    item(key = "appcolor") {
        SettingsSwitchItem("Use each app's colour", "When the notification has one", e.useAppColor, index = 3, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(edge = it.edge.copy(useAppColor = v)) } })
    }
    item(key = "dur") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Timing")
        SliderItem("Glow for", e.durationMs / 1000f, 1f..10f, { "%.1f s".format(it) }, 0, 1) { v ->
            edit { it.copy(edge = it.edge.copy(durationMs = (v * 1000).toLong())) }
        }
    }
    item(key = "hint") { HintText("Edges light while the screen is on. Android doesn't let apps draw while the screen is off.") }
}

// ---------------------------------------------------------------- unlock effect

fun LazyListScope.screenOnSection(s: AuraSettings, edit: Edit) {
    val so = s.screenOn
    previewItem {
        PreviewCard { androidx.compose.runtime.key(so.style, so.color) { ScreenOnEffect(so.style, so.color.c(), loop = true) } }
    }
    item(key = "style") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Style", ScreenOnStyle.entries, so.style, { it.label }, 0, 2) { v -> edit { it.copy(screenOn = it.screenOn.copy(style = v)) } }
    }
    item(key = "color") { ColorItem("Colour", so.color, 1, 2) { v -> edit { it.copy(screenOn = it.screenOn.copy(color = v)) } } }
}

// ---------------------------------------------------------------- energy ring

fun LazyListScope.ringSection(s: AuraSettings, edit: Edit) {
    val r = s.ring
    previewItem {
        PreviewCard {
            Box(Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(22.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF111111)))
                EnergyRing(0.72f, r.color.c(), r.thicknessDp, animate = false)
            }
            Box(Modifier.align(Alignment.Center)) { Text("72%", color = Color.White.copy(alpha = 0.5f)) }
        }
    }
    item(key = "colors") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Colours")
        ColorItem("Normal", r.color, 0, 3) { v -> edit { it.copy(ring = it.ring.copy(color = v)) } }
    }
    item(key = "low") { ColorItem("Low battery", r.lowColor, 1, 3) { v -> edit { it.copy(ring = it.ring.copy(lowColor = v)) } } }
    item(key = "chg") { ColorItem("Charging", r.chargingColor, 2, 3) { v -> edit { it.copy(ring = it.ring.copy(chargingColor = v)) } } }
    item(key = "fit") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Fit")
        SliderItem("Thickness", r.thicknessDp, 1f..6f, { "%.1f dp".format(it) }, 0, 4) { v -> edit { it.copy(ring = it.ring.copy(thicknessDp = v)) } }
    }
    item(key = "gap") {
        SliderItem("Gap from camera", r.gapPx.toFloat(), 0f..20f, { "${it.roundToInt()} px" }, 1, 4) { v ->
            edit { it.copy(ring = it.ring.copy(gapPx = v.roundToInt())) }
        }
    }
    item(key = "lowlvl") {
        SliderItem("Low below", r.lowLevel.toFloat(), 5f..50f, { "${it.roundToInt()}%" }, 2, 4) { v ->
            edit { it.copy(ring = it.ring.copy(lowLevel = v.roundToInt())) }
        }
    }
    item(key = "spin") {
        SettingsSwitchItem("Wave while charging", null, r.animateWhenCharging, index = 3, totalCount = 4,
            onCheckedChange = { v -> edit { it.copy(ring = it.ring.copy(animateWhenCharging = v)) } })
    }
    item(key = "offx") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Position")
        SliderItem("Move left / right", r.offsetX.toFloat(), -30f..30f, { "${it.roundToInt()} px" }, 0, 2, steps = 59) { v ->
            edit { it.copy(ring = it.ring.copy(offsetX = v.roundToInt())) }
        }
    }
    item(key = "offy") {
        SliderItem("Move up / down", r.offsetY.toFloat(), -30f..30f, { "${it.roundToInt()} px" }, 1, 2, steps = 59) { v ->
            edit { it.copy(ring = it.ring.copy(offsetY = v.roundToInt())) }
        }
    }
    item(key = "hint") { HintText("The ring finds your camera from the screen cutout. If it sits a little off on your phone, nudge it with Position. Hidden in landscape.") }
}
