package com.aura.fx.cloud.model

import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.CallerTheme
import com.aura.fx.settings.model.ChargingStyle
import com.aura.fx.settings.model.EdgeStyle
import com.aura.fx.settings.model.PanelStyle
import com.aura.fx.settings.model.ScreenOnStyle
import com.aura.fx.settings.model.WallpaperMode

/** A look that ships with the app, so the store has something to try offline and signed out. */
data class BuiltInLook(val name: String, val blurb: String, val accent: Long, val second: Long, val build: (AuraSettings) -> AuraSettings)

/** Applying a look only changes colours and styles; which effects are on stays as it is. */
val BuiltInLooks = listOf(
    look("Material You", "Your wallpaper's colours, shapes that morph", 0L, 0L, ChargingStyle.SHAPES, EdgeStyle.WAVY, WallpaperMode.PARALLAX, CallerTheme.SHAPES, PanelStyle.TONAL, ScreenOnStyle.BURST),
    look("Lilac", "Soft violet and rose, wavy everything", 0xFF6750A4, 0xFF7D5260, ChargingStyle.RING, EdgeStyle.COMET, WallpaperMode.PARTICLES, CallerTheme.PULSE, PanelStyle.PILL, ScreenOnStyle.BLOOM),
    look("Mint", "Calm teal water", 0xFF006A60, 0xFF4A6267, ChargingStyle.WAVE, EdgeStyle.SWEEP, WallpaperMode.BATTERY, CallerTheme.WAVES, PanelStyle.TONAL, ScreenOnStyle.WAVE),
    look("Peach", "Warm coral and honey", 0xFF9C4146, 0xFF7B5733, ChargingStyle.LOADING, EdgeStyle.PULSE, WallpaperMode.SKY, CallerTheme.SHAPES, PanelStyle.FLOATING, ScreenOnStyle.BURST),
    look("Sky", "Clear blue with a lilac edge", 0xFF0061A4, 0xFF6B5778, ChargingStyle.RIPPLE, EdgeStyle.WAVY, WallpaperMode.PARALLAX, CallerTheme.WAVES, PanelStyle.PILL, ScreenOnStyle.WAVE),
    look("Slate", "Quiet greys, nothing loud", 0xFF5B5F65, 0xFF6F5B6D, ChargingStyle.SHAPES, EdgeStyle.PULSE, WallpaperMode.PARALLAX, CallerTheme.MINIMAL, PanelStyle.TONAL, ScreenOnStyle.BLOOM),
)

private fun look(
    name: String, blurb: String, a: Long, b: Long,
    charging: ChargingStyle, edge: EdgeStyle, wallpaper: WallpaperMode,
    caller: CallerTheme, panel: PanelStyle, screenOn: ScreenOnStyle,
) = BuiltInLook(name, blurb, a, b) { s ->
    s.copy(
        charging = s.charging.copy(style = charging, color = a, secondColor = b),
        edge = s.edge.copy(style = edge, color = a, secondColor = b),
        wallpaper = s.wallpaper.copy(mode = wallpaper, primary = b, secondary = a),
        island = s.island.copy(accent = a),
        panel = s.panel.copy(style = panel, accent = a),
        screenOn = s.screenOn.copy(style = screenOn, color = a),
        ring = s.ring.copy(color = a, chargingColor = b),
        caller = s.caller.copy(theme = caller, color = b),
    )
}
