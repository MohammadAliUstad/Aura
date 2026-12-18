package com.aura.fx.ui.effects

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.GestureAction
import com.aura.fx.ui.permissions.Perm

/** Every effect Aura offers: how it shows on the Effects tab, and the access it needs. */
enum class Feature(
    val route: String,
    val title: String,
    val blurb: String,
    val icon: ImageVector,
    val needs: List<Perm>,
    val nice: List<Perm> = emptyList(),
) {
    CHARGING("charging", "Charging animation", "Liquid, orb, particles and more when you plug in",
        Icons.Rounded.BatteryChargingFull, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST), listOf(Perm.BATTERY)),
    EDGE("edge", "Edge lighting", "Glowing edges for notifications, calls and charging",
        Icons.Rounded.BorderOuter, listOf(Perm.OVERLAY, Perm.LISTENER, Perm.NOTIFICATIONS_POST), listOf(Perm.BATTERY)),
    WALLPAPER("wallpaper", "Live wallpaper", "Tilt, touch, time of day or battery reactive",
        Icons.Rounded.Wallpaper, emptyList()),
    ISLAND("island", "Dynamic island", "Music, charging, calls and alerts around the camera",
        Icons.Rounded.GraphicEq, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST), listOf(Perm.LISTENER, Perm.PHONE, Perm.BATTERY)),
    RING("ring", "Energy ring", "A battery ring around the front camera",
        Icons.Rounded.DonutLarge, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST), listOf(Perm.BATTERY)),
    SCREEN_ON("unlock", "Unlock effect", "A ripple, scan or bloom when you unlock",
        Icons.Rounded.AutoAwesome, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST)),
    STANDBY("standby", "Charging standby", "A dim clock while the phone charges",
        Icons.Rounded.Bedtime, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST)),
    CALLER("caller", "Call themes", "An animated full-screen incoming call",
        Icons.Rounded.Call, listOf(Perm.OVERLAY, Perm.PHONE, Perm.NOTIFICATIONS_POST), listOf(Perm.ANSWER, Perm.LISTENER)),
    PANEL("panel", "Volume panel", "Custom volume and brightness sliders",
        Icons.Rounded.Tune, listOf(Perm.OVERLAY, Perm.NOTIFICATIONS_POST), listOf(Perm.WRITE_SETTINGS)),
    GESTURES("gestures", "Gestures", "Shake, flip or tap the back for shortcuts",
        Icons.Rounded.Gesture, listOf(Perm.NOTIFICATIONS_POST), listOf(Perm.OVERLAY, Perm.DND, Perm.BATTERY)),
    WIDGET("widget", "Battery widget", "A glowing battery ring for your home screen",
        Icons.Rounded.Widgets, emptyList());

    /** Null for features with no on/off switch (the wallpaper and widget are added from the system). */
    fun isOn(s: AuraSettings): Boolean? = when (this) {
        CHARGING -> s.charging.enabled
        EDGE -> s.edge.enabled
        ISLAND -> s.island.enabled
        RING -> s.ring.enabled
        SCREEN_ON -> s.screenOn.enabled
        STANDBY -> s.charging.thenStandby
        CALLER -> s.caller.enabled
        PANEL -> s.panel.enabled
        GESTURES -> s.gestures.anyEnabled
        WALLPAPER, WIDGET -> null
    }

    fun set(s: AuraSettings, on: Boolean): AuraSettings = when (this) {
        CHARGING -> s.copy(charging = s.charging.copy(enabled = on))
        EDGE -> s.copy(edge = s.edge.copy(enabled = on))
        ISLAND -> s.copy(island = s.island.copy(enabled = on))
        RING -> s.copy(ring = s.ring.copy(enabled = on))
        SCREEN_ON -> s.copy(screenOn = s.screenOn.copy(enabled = on))
        // Standby follows the charging animation, so switching it on switches that on too
        STANDBY -> s.copy(charging = s.charging.copy(thenStandby = on, enabled = s.charging.enabled || on))
        CALLER -> s.copy(caller = s.caller.copy(enabled = on))
        PANEL -> s.copy(panel = s.panel.copy(enabled = on))
        GESTURES -> s.copy(
            gestures = if (on) s.gestures.copy(shake = GestureAction.TORCH)
            else s.gestures.copy(shake = GestureAction.NONE, flip = GestureAction.NONE, backTap = GestureAction.NONE)
        )
        WALLPAPER, WIDGET -> s
    }

    companion object {
        fun fromRoute(route: String?): Feature? = entries.firstOrNull { it.route == route }
    }
}
