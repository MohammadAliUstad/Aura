package com.aura.fx.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.aura.fx.effects.fx.AuraMotion
import com.aura.fx.effects.fx.ShapePainter
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.ScreenOnStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** A short Material 3 Expressive flourish when the phone is unlocked. Plays once, then calls [onFinished]. */
@Composable
fun ScreenOnEffect(
    style: ScreenOnStyle,
    color: Color,
    modifier: Modifier = Modifier,
    loop: Boolean = false,
    onFinished: () -> Unit = {},
) {
    val tones = rememberTones(color)
    val p = remember { Animatable(0f) }
    LaunchedEffect(loop) {
        do {
            p.snapTo(0f)
            p.animateTo(1f, tween(1100, easing = LinearEasing))
            if (loop) delay(600)
        } while (loop)
        onFinished()
    }
    val painter = remember { ShapePainter() }
    val bloom = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie12Sided) }
    val wave = remember { Path() }
    Canvas(modifier.fillMaxSize()) {
        val v = p.value
        when (style) {
            ScreenOnStyle.BURST -> burst(painter, tones, v)
            ScreenOnStyle.WAVE -> waveSweep(wave, tones, v)
            ScreenOnStyle.BLOOM -> with(painter) {
                val e = AuraMotion.EmphasizedDecelerate.transform(v)
                val fade = (1f - v) * (1f - v)
                drawMorph(bloom, e, tones.container, center, size.maxDimension * 1.4f * e, e * 90f, alpha = 0.7f * fade)
                drawMorph(bloom, e, tones.accent, center, size.maxDimension * 1.4f * e, e * 90f, alpha = fade,
                    style = Stroke(6.dp.toPx() * (1f - v), cap = StrokeCap.Round))
            }
        }
    }
}

/** Three MaterialShapes spring out of the fingerprint spot, turning as they grow, and fade. */
private val BurstShapes by lazy { listOf(MaterialShapes.Sunny, MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf) }

private fun DrawScope.burst(painter: ShapePainter, t: Tones, v: Float) {
    val origin = Offset(size.width / 2f, size.height * 0.85f)
    for (i in BurstShapes.indices) {
        val shape = BurstShapes[i]
        val c = when (i) { 0 -> t.container; 1 -> t.accent; else -> t.accent2 }
        val delay = i * 0.12f
        val k = ((v - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (k <= 0f) continue
        val e = AuraMotion.EmphasizedDecelerate.transform(k)
        val d = size.maxDimension * (0.25f + 1.6f * e) * (1f - i * 0.22f)
        with(painter) {
            if (i == 0) drawPolygon(shape, c, origin, d, e * 120f, alpha = 0.55f * (1f - k))
            else drawPolygon(shape, c, origin, d, -e * 90f * i, alpha = 1f - k, style = Stroke(5.dp.toPx() * (1f - k * 0.7f)))
        }
    }
}

/** Material's wavy line sweeps down the screen, leaving a faint tonal wash behind it. */
private fun DrawScope.waveSweep(path: Path, t: Tones, v: Float) {
    val e = AuraMotion.Emphasized.transform(v)
    val fade = 1f - v * v
    val amp = 14.dp.toPx()
    val lambda = 64.dp.toPx()
    val twoPi = 2f * PI.toFloat()
    for (layer in 0 until 2) {
        val y = size.height * (e - layer * 0.06f).coerceIn(0f, 1f)
        path.rewind()
        var x = 0f
        path.moveTo(0f, y)
        while (x <= size.width + 6f) {
            path.lineTo(x, y + amp * sin(x / lambda * twoPi - v * 9f + layer * 1.4f))
            x += 6f
        }
        if (layer == 0) {
            drawRect(t.container, size = size.copy(height = y), alpha = 0.22f * fade)
        }
        drawPath(path, if (layer == 0) t.accent else t.accent2, alpha = fade,
            style = Stroke((7 - layer * 3).dp.toPx(), cap = StrokeCap.Round))
    }
}

/**
 * Battery ring around the front camera: Material's official circular wavy progress indicator.
 * It lies flat on battery and starts to wave (the wave springs in) while charging.
 * [levelFrac] 0..1.
 */
@Composable
fun EnergyRing(
    levelFrac: Float,
    color: Color,
    thicknessDp: Float,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val tones = rememberTones(color)
    val amp by animateFloatAsState(if (animate) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 120f), label = "amp")
    val level by animateFloatAsState(levelFrac, AuraMotion.smooth(), label = "lvl")
    val stroke = with(LocalDensity.current) { thicknessDp.dp.toPx() }
    CircularWavyProgressIndicator(
        progress = { level },
        modifier = modifier.fillMaxSize(),
        color = tones.accent,
        trackColor = tones.track,
        stroke = Stroke(stroke, cap = StrokeCap.Round),
        trackStroke = Stroke(stroke, cap = StrokeCap.Round),
        gapSize = (thicknessDp * 0.8f).dp,
        amplitude = { amp },
        wavelength = 7.dp,
        waveSpeed = 4.dp,
    )
}
