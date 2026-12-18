package com.aura.fx.settings.model

import kotlinx.serialization.Serializable

/**
 * Everything the user can customise, in one tree. Stored on the phone as JSON (DataStore) and,
 * when signed in, backed up to Firestore. Colours are ARGB longs so they serialise cleanly.
 * A colour of 0 means "from the wallpaper" (Material You), the default everywhere.
 */
@Serializable
data class AuraSettings(
    val charging: ChargingConfig = ChargingConfig(),
    val edge: EdgeConfig = EdgeConfig(),
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val island: IslandConfig = IslandConfig(),
    val panel: PanelConfig = PanelConfig(),
    val screenOn: ScreenOnConfig = ScreenOnConfig(),
    val ring: RingConfig = RingConfig(),
    val standby: StandbyConfig = StandbyConfig(),
    val caller: CallerConfig = CallerConfig(),
    val gestures: GestureConfig = GestureConfig(),
) {
    /** True when any feature needs the background service running. */
    val needsService: Boolean
        get() = charging.enabled || edge.enabled || island.enabled || panel.enabled ||
            screenOn.enabled || ring.enabled || caller.enabled || gestures.anyEnabled
}

@Serializable
enum class ChargingStyle(val label: String) {
    // Saved settings with the old v1 names fall back to the default (coerceInputValues)
    SHAPES("Shape shift"), WAVE("Wave fill"), RING("Wavy ring"), LOADING("Morphing"), RIPPLE("Sparkle")
}

@Serializable
data class ChargingConfig(
    val enabled: Boolean = false,
    val style: ChargingStyle = ChargingStyle.SHAPES,
    val color: Long = 0L,
    val secondColor: Long = 0L,
    val durationSec: Int = 5,
    val tapToDismiss: Boolean = true,
    /** After the animation, stay on a dim clock while charging. */
    val thenStandby: Boolean = false,
)

@Serializable
enum class EdgeStyle(val label: String) {
    COMET("Comet"), SWEEP("Sweep"), WAVY("Wavy"), PULSE("Breathe")
}

@Serializable
data class EdgeConfig(
    val enabled: Boolean = false,
    val style: EdgeStyle = EdgeStyle.COMET,
    val color: Long = 0L,
    val secondColor: Long = 0L,
    /** Use each notification's own app colour when it has one. */
    val useAppColor: Boolean = true,
    val thicknessDp: Float = 5f,
    val durationMs: Long = 3500,
    val onNotifications: Boolean = true,
    val onCalls: Boolean = true,
    val onCharging: Boolean = false,
    /** Package name -> colour overrides. */
    val appColors: Map<String, Long> = emptyMap(),
)

@Serializable
enum class WallpaperMode(val label: String) {
    PARALLAX("Shape parallax"), PARTICLES("Shape confetti"), SKY("Time of day"), BATTERY("Battery water")
}

@Serializable
data class WallpaperConfig(
    val mode: WallpaperMode = WallpaperMode.PARALLAX,
    val primary: Long = 0L,
    val secondary: Long = 0L,
    val density: Int = 60,
    val tiltStrength: Float = 1f,
)

@Serializable
data class IslandConfig(
    val enabled: Boolean = false,
    val showMedia: Boolean = true,
    val showCharging: Boolean = true,
    val showCalls: Boolean = true,
    val showNotifications: Boolean = true,
    val accent: Long = 0L,
    /** Fine-tune the resting size against the camera hole, in px. */
    val holeAdjust: Int = 0,
    val yOffsetPx: Int = 0,
)

@Serializable
enum class PanelStyle(val label: String) { TONAL("Tonal"), PILL("Pill"), FLOATING("Floating") }

@Serializable
enum class PanelSide { LEFT, RIGHT }

@Serializable
data class PanelConfig(
    val enabled: Boolean = false,
    val style: PanelStyle = PanelStyle.TONAL,
    val side: PanelSide = PanelSide.RIGHT,
    val accent: Long = 0L,
    /** Height of the edge handle as a fraction of the screen. */
    val handleHeight: Float = 0.18f,
    /** Handle position from the top, as a fraction of the screen. */
    val handleY: Float = 0.35f,
)

@Serializable
enum class ScreenOnStyle(val label: String) { BURST("Shape burst"), WAVE("Wave sweep"), BLOOM("Morph bloom") }

@Serializable
data class ScreenOnConfig(
    val enabled: Boolean = false,
    val style: ScreenOnStyle = ScreenOnStyle.BURST,
    val color: Long = 0L,
)

@Serializable
data class RingConfig(
    val enabled: Boolean = false,
    val thicknessDp: Float = 2.5f,
    val color: Long = 0L,
    val lowColor: Long = 0xFFFFB4AB,
    val chargingColor: Long = 0L,
    val lowLevel: Int = 20,
    /** Extra gap between the camera hole and the ring, px. */
    val gapPx: Int = 4,
    /** Nudge the ring onto the camera if a phone reports its hole slightly off, px. */
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    val animateWhenCharging: Boolean = true,
)

@Serializable
enum class ClockStyle(val label: String) { DIGITAL("Digital"), ANALOG("Analog"), MINIMAL("Minimal"), SHAPE("Shape"), WAVY("Wavy ring") }

@Serializable
data class StandbyConfig(
    val clockStyle: ClockStyle = ClockStyle.DIGITAL,
    val color: Long = 0L,
    val showBattery: Boolean = true,
    val showDate: Boolean = true,
    /** Slowly move the clock to protect OLED screens. */
    val burnInShift: Boolean = true,
    /** From 22:00 to 07:00 the clock dims right down, easy on the eyes in bed. */
    val nightMode: Boolean = true,
)

@Serializable
enum class CallerTheme(val label: String) { SHAPES("Shapes"), WAVES("Waves"), PULSE("Pulse"), MINIMAL("Minimal") }

@Serializable
data class CallerConfig(
    val enabled: Boolean = false,
    val theme: CallerTheme = CallerTheme.SHAPES,
    val color: Long = 0L,
)

@Serializable
enum class GestureAction(val label: String) {
    NONE("Nothing"), TORCH("Torch on/off"), SILENT("Silent / vibrate"), CAMERA("Open camera"),
    PLAY_PAUSE("Play / pause"), PANEL("Open volume panel"), SCREEN_EFFECT("Show screen effect")
}

@Serializable
data class GestureConfig(
    val shake: GestureAction = GestureAction.NONE,
    val flip: GestureAction = GestureAction.NONE,
    val backTap: GestureAction = GestureAction.NONE,
    /** 1 (gentle) .. 5 (hard shake needed). */
    val shakeStrength: Int = 3,
    /** 1 (light tap) .. 5 (firm tap). */
    val backTapStrength: Int = 3,
    val vibrate: Boolean = true,
) {
    val anyEnabled: Boolean
        get() = shake != GestureAction.NONE || flip != GestureAction.NONE || backTap != GestureAction.NONE
}
