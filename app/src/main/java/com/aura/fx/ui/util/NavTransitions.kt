package com.aura.fx.ui.util

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/*
 * Material 3 motion for screen changes, the same as Sessions' and Quill's NavTransitions.
 * Shared axis X for opening a screen and going back (both move 30 dp, the old one fades out
 * quickly and the new one fades in after it); fade through for swapping unrelated content.
 * Aura has no sign-in or onboarding sections, so it only needs these two.
 */

private const val DURATION_MS = 300

/** The share of the duration in which the outgoing screen fades out (Material: 90 of 300 ms). */
private const val FADE_OUT_SHARE = 0.3f

/** Material 3's emphasized easing. */
private val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun rememberNavTransitions(): NavTransitions {
    val slideDistancePx = with(LocalDensity.current) { 30.dp.roundToPx() }
    return remember(slideDistancePx) { NavTransitions(slideDistancePx) }
}

class NavTransitions(private val slideDistancePx: Int) {

    /** Switching tabs: [forward] when the new tab is to the right of the old one. */
    fun tabSwitch(forward: Boolean): ContentTransform =
        sharedAxisIn(forward) togetherWith sharedAxisOut(forward)

    fun fadeThrough(): ContentTransform = fadeThroughIn() togetherWith fadeOut(fadeOutSpec())

    fun enter(): EnterTransition = sharedAxisIn(forward = true)
    fun exit(): ExitTransition = sharedAxisOut(forward = true)
    fun popEnter(): EnterTransition = sharedAxisIn(forward = false)
    fun popExit(): ExitTransition = sharedAxisOut(forward = false)

    private fun sharedAxisIn(forward: Boolean): EnterTransition =
        slideInHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) {
            if (forward) slideDistancePx else -slideDistancePx
        } + fadeIn(fadeInSpec())

    private fun sharedAxisOut(forward: Boolean): ExitTransition =
        slideOutHorizontally(tween(DURATION_MS, easing = EmphasizedEasing)) {
            if (forward) -slideDistancePx else slideDistancePx
        } + fadeOut(fadeOutSpec())

    private fun fadeThroughIn(): EnterTransition =
        fadeIn(fadeInSpec()) + scaleIn(
            tween(DURATION_MS - fadeOutMs(), delayMillis = fadeOutMs(), easing = EmphasizedEasing),
            initialScale = 0.92f
        )
}

private fun fadeOutMs() = (DURATION_MS * FADE_OUT_SHARE).toInt()

private fun fadeInSpec() = tween<Float>(DURATION_MS - fadeOutMs(), delayMillis = fadeOutMs(), easing = LinearOutSlowInEasing)

private fun fadeOutSpec() = tween<Float>(fadeOutMs(), easing = FastOutLinearInEasing)
