package com.aura.fx.effects

import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aura.fx.effects.fx.AuraMotion
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberFrameTime
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.EdgeStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import android.graphics.Path as AndroidPath

/**
 * Light along the screen's real rounded edge, drawn the Material 3 Expressive way: bold flat
 * strokes with round caps in tonal colours (no neon glow), moving on expressive easing, with the
 * wavy line from Material's progress indicators for the "Wavy" style.
 * The head-and-tail comet idea comes from prince11jose/edgeLighting (MIT); this drawing is Aura's own.
 */
@Composable
fun EdgeLighting(
    style: EdgeStyle,
    color: Color,
    thicknessDp: Float,
    cornerRadiusPx: Float,
    durationMs: Long,
    modifier: Modifier = Modifier,
    second: Color = color,
    onFinished: () -> Unit = {},
) {
    val tones = rememberTones(color, second)
    // Strokes spring out from nothing (a little overshoot), then shrink away at the end
    val grow = remember { Animatable(0f) }
    LaunchedEffect(durationMs) {
        grow.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 260f))
        if (durationMs > 0) {
            delay(durationMs)
            grow.animateTo(0f, tween(420, easing = AuraMotion.EmphasizedAccelerate))
            onFinished()
        }
    }
    val time = rememberFrameTime()
    val thickPx = with(LocalDensity.current) { thicknessDp.dp.toPx() }
    val outline = remember { EdgeOutline() }

    Canvas(modifier.fillMaxSize()) {
        val g = grow.value
        if (g <= 0.001f) return@Canvas
        val thick = thickPx * g
        outline.prepare(size.width, size.height, cornerRadiusPx, thickPx * 0.5f + 1f, 4f)
        val t = time.value
        when (style) {
            EdgeStyle.COMET -> comet(outline, tones, t, thick)
            EdgeStyle.SWEEP -> sweep(outline, tones, t, thick)
            EdgeStyle.WAVY -> wavy(outline, tones, t, thick, g)
            EdgeStyle.PULSE -> breathe(outline, tones, t, thick)
        }
    }
}

// ---------------------------------------------------------------- styles

/** Material's emphasized curve (fast out, long settle), as a plain function for per-frame use. */
private fun emphasized(x: Float): Float = AuraMotion.Emphasized.transform(x.coerceIn(0f, 1f))

/**
 * Two dashes chasing round the edge. Each lap surges then settles on the emphasized curve, and a
 * dash stretches while it's fast and squashes as it slows, like the M3 indeterminate indicator.
 */
private fun DrawScope.comet(o: EdgeOutline, tones: Tones, t: Float, thick: Float) {
    o.drawWhole(this, tones.track, Stroke(thick * 0.35f, cap = StrokeCap.Round), alpha = 0.7f)
    val lap = 2.2f
    for (i in 0 until 2) {
        val x = t / lap + i * 0.5f
        val f = x - floor(x)
        val pos = (floor(x) + emphasized(f)) * o.length
        val speed = (emphasized(f + 0.02f) - emphasized(f)) / 0.02f
        val len = o.length * (0.035f + 0.045f * speed).coerceIn(0.035f, 0.2f)
        o.drawSegment(this, o.start + pos - len, len, if (i == 0) tones.accent else tones.accent2, Stroke(thick, cap = StrokeCap.Round))
    }
}

/** From the top centre the light runs down both sides and meets at the bottom, then gathers back. */
private fun DrawScope.sweep(o: EdgeOutline, tones: Tones, t: Float, thick: Float) {
    val cycle = 3.0f
    val c = (t % cycle) / cycle
    val half = o.length / 2f
    val stroke = Stroke(thick, cap = StrokeCap.Round)
    when {
        c < 0.4f -> { // grow from the top
            val p = emphasized(c / 0.4f) * half
            o.drawSegment(this, o.start - p, p, tones.accent, stroke)
            o.drawSegment(this, o.start, p, tones.accent2, stroke)
        }
        c < 0.55f -> { // whole outline, both colours
            o.drawSegment(this, o.start - half, half, tones.accent, stroke)
            o.drawSegment(this, o.start, half, tones.accent2, stroke)
        }
        else -> { // gather down into the bottom
            val p = emphasized(((c - 0.55f) / 0.4f).coerceAtMost(1f)) * half
            o.drawSegment(this, o.start - half, half - p, tones.accent, stroke)
            o.drawSegment(this, o.start + p, half - p, tones.accent2, stroke)
        }
    }
}

/** The whole outline as Material's wavy line, the wave travelling round and swelling in. */
private fun DrawScope.wavy(o: EdgeOutline, tones: Tones, t: Float, thick: Float, grow: Float) {
    val amp = thick * 0.9f * grow
    val lambda = 34.dp.toPx()
    val path = o.wavyPath(amp, lambda, t * 2.4f, thick * 0.5f)
    val colour = lerp(tones.accent, tones.accent2, 0.5f + 0.5f * sin(t * 0.9f))
    drawPath(path.asComposePath(), colour, style = Stroke(thick * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A calm double outline that breathes in width and drifts between the two tones. */
private fun DrawScope.breathe(o: EdgeOutline, tones: Tones, t: Float, thick: Float) {
    val b = 0.5f + 0.5f * sin(t * 2.6f)
    val colour = lerp(tones.accent, tones.accent2, 0.5f + 0.5f * sin(t * 0.7f))
    o.drawWhole(this, colour, Stroke(thick * (0.55f + 0.6f * b)))
    o.drawWhole(this, tones.container, Stroke(thick * 0.3f), alpha = 0.4f + 0.5f * b, inset = thick * 2.2f)
}

// ---------------------------------------------------------------- geometry

/**
 * The screen outline (a rounded rectangle with the display's real corner radius), measured once
 * per size: its length, where its top centre is, and points with inward normals for the wave.
 */
private class EdgeOutline {
    private var w = 0f
    private var h = 0f
    private var r = 0f
    private var inset = 0f
    private val base = AndroidPath()
    private val measure = PathMeasure()
    private val seg = AndroidPath()
    private val wave = AndroidPath()
    private val insetPath = AndroidPath()
    private var px = FloatArray(0)
    private var py = FloatArray(0)
    private var nx = FloatArray(0)
    private var ny = FloatArray(0)
    private var step = 4f
    var length = 0f
        private set
    /** Distance along the outline of the top centre: where effects start. */
    var start = 0f
        private set

    fun prepare(width: Float, height: Float, radius: Float, inset: Float, step: Float) {
        if (width == w && height == h && radius == r && inset == this.inset) return
        w = width; h = height; r = radius; this.inset = inset; this.step = step
        base.rewind()
        base.addRoundRect(RectF(inset, inset, w - inset, h - inset), (r - inset).coerceAtLeast(0f), (r - inset).coerceAtLeast(0f), AndroidPath.Direction.CW)
        measure.setPath(base, true)
        length = measure.length
        val n = (length / step).toInt().coerceAtLeast(8)
        px = FloatArray(n); py = FloatArray(n); nx = FloatArray(n); ny = FloatArray(n)
        val pos = FloatArray(2)
        val tan = FloatArray(2)
        var best = Float.MAX_VALUE
        for (i in 0 until n) {
            measure.getPosTan(i * length / n, pos, tan)
            px[i] = pos[0]; py[i] = pos[1]
            // Clockwise on screen (y down): inward is the tangent turned a quarter clockwise
            nx[i] = -tan[1]; ny[i] = tan[0]
            val dist = abs(pos[0] - w / 2f) + abs(pos[1] - inset)
            if (dist < best) { best = dist; start = i * length / n }
        }
    }

    fun drawWhole(scope: DrawScope, color: Color, stroke: Stroke, alpha: Float = 1f, inset: Float = 0f) {
        val p = if (inset == 0f) base else insetPath.also {
            it.rewind()
            val i = this.inset + inset
            it.addRoundRect(RectF(i, i, w - i, h - i), (r - i).coerceAtLeast(0f), (r - i).coerceAtLeast(0f), AndroidPath.Direction.CW)
        }
        scope.drawPath(p.asComposePath(), color, alpha = alpha, style = stroke)
    }

    /** Draws [len] of the outline from distance [from], wrapping past the start point. */
    fun drawSegment(scope: DrawScope, from: Float, len: Float, color: Color, stroke: Stroke) {
        if (len <= 0.5f) return
        val a = ((from % length) + length) % length
        val b = a + len.coerceAtMost(length)
        seg.rewind()
        if (b <= length) {
            measure.getSegment(a, b, seg, true)
        } else {
            measure.getSegment(a, length, seg, true)
            measure.getSegment(0f, b - length, seg, true)
        }
        scope.drawPath(seg.asComposePath(), color, style = stroke)
    }

    /** The outline pushed inward by a travelling sine, so the wave never leaves the screen. */
    fun wavyPath(amp: Float, lambda: Float, phase: Float, base: Float): AndroidPath {
        wave.rewind()
        val n = px.size
        // A whole number of waves round the outline, so the seam at the start doesn't show
        val waves = (length / lambda).coerceAtLeast(1f).let { round(it) }
        val k = 2f * PI.toFloat() * waves / n
        for (i in 0 until n) {
            val off = base + amp * (0.5f + 0.5f * sin(i * k - phase))
            val x = px[i] + nx[i] * off
            val y = py[i] + ny[i] * off
            if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
        }
        wave.close()
        return wave
    }
}
