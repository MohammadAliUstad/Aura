package com.aura.fx.effects.fx

import android.content.Context
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator

/**
 * Rich haptics built from Android's primitives, timed to the visuals. Falls back to a plain
 * predefined click on phones whose motor can't play primitives.
 */
object AuraHaptics {

    /** Charger connected: a soft rise into a thud, in step with the light burst. */
    fun plugIn(context: Context) = play(context, VibrationEffect.EFFECT_HEAVY_CLICK) {
        addPrimitive(Composition.PRIMITIVE_QUICK_RISE, 0.35f)
        addPrimitive(Composition.PRIMITIVE_THUD, 0.8f, 40)
    }

    /** Island or panel opening. */
    fun expand(context: Context) = play(context, VibrationEffect.EFFECT_TICK) {
        addPrimitive(Composition.PRIMITIVE_QUICK_RISE, 0.5f)
        addPrimitive(Composition.PRIMITIVE_TICK, 0.6f, 30)
    }

    /** Small confirmations: a gesture firing, a look applied. */
    fun tick(context: Context) = play(context, VibrationEffect.EFFECT_TICK) {
        addPrimitive(Composition.PRIMITIVE_LOW_TICK, 0.8f)
    }

    /** Two light taps, for the back-tap gesture. */
    fun doubleTick(context: Context) = play(context, VibrationEffect.EFFECT_DOUBLE_CLICK) {
        addPrimitive(Composition.PRIMITIVE_TICK, 0.7f)
        addPrimitive(Composition.PRIMITIVE_TICK, 0.7f, 70)
    }

    private fun play(context: Context, fallback: Int, build: Composition.() -> Unit) {
        val v = context.getSystemService(Vibrator::class.java) ?: return
        if (!v.hasVibrator()) return
        val needed = intArrayOf(
            Composition.PRIMITIVE_QUICK_RISE, Composition.PRIMITIVE_THUD,
            Composition.PRIMITIVE_TICK, Composition.PRIMITIVE_LOW_TICK,
        )
        val effect = if (v.areAllPrimitivesSupported(*needed)) {
            VibrationEffect.startComposition().apply(build).compose()
        } else {
            VibrationEffect.createPredefined(fallback)
        }
        runCatching { v.vibrate(effect) }
    }
}
