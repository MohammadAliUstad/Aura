package com.aura.fx.effects.fx

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/** Motion tokens shared by every effect, so everything moves with one personality. */
object AuraMotion {
    /** Material 3 emphasized easing: quick start, long gentle settle. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** Shape changes (island morph, panel open): a little overshoot, settles fast. */
    fun <T> bouncy() = spring<T>(dampingRatio = 0.62f, stiffness = 420f)

    /** Opacity and colour: no overshoot. */
    fun <T> smooth() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 260f)

    /** Elastic "squish" on a state change. */
    fun <T> squish() = spring<T>(dampingRatio = 0.42f, stiffness = 520f)

    const val ENTER_MS = 520
    const val EXIT_MS = 320
}
