package com.aura.fx.wallpaper

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.aura.fx.effects.fx.ToneMaker
import com.aura.fx.effects.fx.Tones
import com.aura.fx.settings.model.WallpaperConfig
import com.aura.fx.settings.model.WallpaperMode
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Draws the live wallpaper in Material 3 Expressive style: flat tonal colours (the phone's own
 * wallpaper palette by default) and MaterialShapes that turn, drift and morph. Plain
 * android.graphics, so it runs inside WallpaperService and in a View for the in-app preview.
 * Call [draw] every frame with the elapsed time.
 */
class WallpaperRenderer {
    var config = WallpaperConfig()
        set(value) {
            if (value.density != field.density) seedParticles(value.density)
            field = value
        }

    /** The phone's Material You tones; used when the colours are left on "Wallpaper". */
    var dynamicTones: Tones? = null

    /** Device tilt, roughly -1..1 on each axis. */
    var tiltX = 0f
    var tiltY = 0f

    /** Battery 0..1 for the battery mode. */
    var battery = 0.5f

    private var w = 1
    private var h = 1
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val matrix = Matrix()

    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, val r: Float, val kind: Int, var angle: Float, var spin: Float)
    private class Ripple(val x: Float, val y: Float, val start: Long)

    private val bits = mutableListOf<Bit>()
    private val ripples = mutableListOf<Ripple>()
    private val stars = List(90) { Triple(Random.nextFloat(), Random.nextFloat() * 0.6f, Random.nextFloat()) }

    private val confetti: List<RoundedPolygon> by lazy {
        listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Circle, MaterialShapes.Pill)
    }
    private val farMorph by lazy { Morph(MaterialShapes.Cookie12Sided, MaterialShapes.Flower) }
    private val midMorph by lazy { Morph(MaterialShapes.Clover4Leaf, MaterialShapes.Puffy) }

    // Tones are rebuilt only when the colours change
    private var tonesFor: Pair<Long, Long>? = null
    private var cached: Tones? = null
    private val lowTones by lazy { ToneMaker.fromSeeds(Color(0xFFB3261E)) }

    init { seedParticles(config.density) }

    private fun tones(): Tones {
        val dyn = dynamicTones
        if (config.primary == 0L && dyn != null) return dyn
        val key = config.primary to config.secondary
        if (key != tonesFor || cached == null) {
            val p = if (config.primary == 0L) Color(0xFF6750A4) else Color(config.primary.toInt())
            val s = if (config.secondary == 0L) p else Color(config.secondary.toInt())
            cached = ToneMaker.fromSeeds(p, s)
            tonesFor = key
        }
        return cached!!
    }

    private fun seedParticles(n: Int) {
        bits.clear()
        repeat(n.coerceIn(10, 200)) {
            bits += Bit(
                Random.nextFloat(), Random.nextFloat(),
                (Random.nextFloat() - 0.5f) * 0.02f, (Random.nextFloat() - 0.5f) * 0.02f,
                7f + Random.nextFloat() * 16f, Random.nextInt(5),
                Random.nextFloat() * 360f, (Random.nextFloat() - 0.5f) * 40f,
            )
        }
    }

    fun resize(width: Int, height: Int) { w = width.coerceAtLeast(1); h = height.coerceAtLeast(1) }

    fun touch(x: Float, y: Float, now: Long) {
        ripples += Ripple(x, y, now)
        if (ripples.size > 8) ripples.removeAt(0)
        // Push nearby shapes away from the finger and set them spinning
        bits.forEach { d ->
            val dx = d.x * w - x
            val dy = d.y * h - y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            if (dist < w * 0.35f) {
                val f = 1f - dist / (w * 0.35f)
                d.vx += dx / dist * f * 0.05f
                d.vy += dy / dist * f * 0.05f
                d.spin += f * 420f * if (dx > 0) 1f else -1f
            }
        }
    }

    fun draw(c: Canvas, now: Long, dtSec: Float) {
        val t = tones()
        when (config.mode) {
            WallpaperMode.PARALLAX -> drawParallax(c, now, t)
            WallpaperMode.PARTICLES -> drawConfetti(c, now, dtSec, t)
            WallpaperMode.SKY -> drawSky(c, now, t)
            WallpaperMode.BATTERY -> drawBattery(c, now, t)
        }
    }

    // ---------------------------------------------------------------- drawing helpers

    private fun place(cx: Float, cy: Float, d: Float, rot: Float) {
        matrix.setTranslate(-0.5f, -0.5f)
        matrix.postScale(d, d)
        matrix.postRotate(rot)
        matrix.postTranslate(cx, cy)
        path.transform(matrix)
    }

    private fun polygon(
        c: Canvas, p: RoundedPolygon, cx: Float, cy: Float, d: Float, rot: Float,
        color: Color, alpha: Float = 1f, outline: Float = 0f,
    ) {
        path.rewind()
        p.toPath(path)
        place(cx, cy, d, rot)
        paintPath(c, color, alpha, outline)
    }

    private fun morph(c: Canvas, m: Morph, progress: Float, cx: Float, cy: Float, d: Float, rot: Float, color: Color) {
        path.rewind()
        m.toPath(progress, path)
        place(cx, cy, d, rot)
        paintPath(c, color, 1f, 0f)
    }

    private fun paintPath(c: Canvas, color: Color, alpha: Float, outline: Float) {
        val p = if (outline > 0f) stroke.also { it.strokeWidth = outline } else paint
        p.color = color.toArgb()
        p.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        c.drawPath(path, p)
        p.alpha = 255
    }

    private fun wave(c: Canvas, top: Float, amp: Float, lambda: Float, phase: Float, color: Color, width: Float = 0f) {
        path.rewind()
        path.moveTo(0f, top + amp * sin(phase))
        var x = 8f
        while (x <= w + 8f) {
            path.lineTo(x, top + amp * sin(x / lambda * 2f * PI.toFloat() + phase))
            x += 8f
        }
        if (width == 0f) {
            path.lineTo(w.toFloat(), h.toFloat()); path.lineTo(0f, h.toFloat()); path.close()
        }
        paintPath(c, color, 1f, width)
    }

    // ---------------------------------------------------------------- modes

    /** Three layers of big shapes at different depths: far ones barely move with tilt, near ones a lot. */
    private fun drawParallax(c: Canvas, now: Long, t: Tones) {
        c.drawColor(t.surface.toArgb())
        val s = now / 1000f
        val k = config.tiltStrength * w * 0.12f
        fun dx(depth: Float) = tiltX * k * depth
        fun dy(depth: Float) = tiltY * k * depth
        morph(c, farMorph, 0.5f + 0.5f * sin(s * 0.15f), w * 0.85f + dx(0.25f), h * 0.22f + dy(0.25f), w * 1.15f, s * 3f, t.track)
        morph(c, midMorph, 0.5f + 0.5f * sin(s * 0.2f + 2f), w * 0.1f + dx(0.6f), h * 0.6f + dy(0.6f), w * 0.95f, -s * 5f, t.container2)
        polygon(c, MaterialShapes.Sunny, w * 0.78f + dx(1f), h * 0.86f + dy(1f), w * 0.7f, s * 8f, t.container)
        polygon(c, MaterialShapes.Cookie9Sided, w * 0.3f + dx(1.4f), h * 0.36f + dy(1.4f), w * 0.2f, -s * 14f, t.accent)
        polygon(c, MaterialShapes.Pill, w * 0.62f + dx(1.8f), h * 0.5f + dy(1.8f), w * 0.12f, 35f + sin(s * 0.5f) * 10f, t.accent2)
    }

    /** Little MaterialShapes drifting like confetti. A touch scatters and spins them, and a cookie ring ripples out. */
    private fun drawConfetti(c: Canvas, now: Long, dt: Float, t: Tones) {
        c.drawColor(t.surface.toArgb())
        val step = (dt * 60f).coerceIn(0f, 3f)
        val colours = listOf(t.accent, t.accent2, t.container, t.onContainer, t.container2)
        bits.forEach { d ->
            d.x += d.vx * step * 0.1f + tiltX * 0.0008f * step
            d.y += d.vy * step * 0.1f + tiltY * 0.0008f * step
            d.vx *= 0.985f; d.vy *= 0.985f
            d.angle += d.spin * dt
            // Spin settles back to a slow idle turn
            d.spin += ((if (d.spin >= 0) 6f else -6f) - d.spin) * 0.02f * step
            if (d.x < -0.05f) d.x += 1.1f; if (d.x > 1.05f) d.x -= 1.1f
            if (d.y < -0.05f) d.y += 1.1f; if (d.y > 1.05f) d.y -= 1.1f
            polygon(c, confetti[d.kind], d.x * w, d.y * h, d.r * 2f, d.angle, colours[d.kind])
        }
        val it = ripples.iterator()
        while (it.hasNext()) {
            val r = it.next()
            val age = (now - r.start) / 1100f
            if (age >= 1f) { it.remove(); continue }
            val e = 1f - (1f - age) * (1f - age) * (1f - age)
            polygon(c, MaterialShapes.Cookie12Sided, r.x, r.y, e * w * 0.9f, e * 60f, t.accent, 1f - age, 10f * (1f - age) + 2f)
        }
    }

    /** A flat sky that changes through the day, a turning sunny-shaped sun (or a moon), and layered hills. */
    private fun drawSky(c: Canvas, now: Long, t: Tones) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
        val keys = listOf(
            0f to Color(0xFF0E1525), 5.5f to Color(0xFF3B2F55), 7.5f to Color(0xFFF2B8A0),
            10f to Color(0xFFB7D6F2), 16.5f to Color(0xFFC8DDF0), 19f to Color(0xFFE9A98C),
            21f to Color(0xFF231C3D), 24f to Color(0xFF0E1525),
        )
        val i = keys.indexOfLast { it.first <= hour }.coerceIn(0, keys.size - 2)
        val (h0, c0) = keys[i]
        val (h1, c1) = keys[i + 1]
        val sky = lerp(c0, c1, ((hour - h0) / (h1 - h0)).coerceIn(0f, 1f))
        c.drawColor(sky.toArgb())

        val night = hour < 6f || hour > 19.5f
        val s = now / 1000f
        if (night) {
            stars.forEach { (x, y, tw) ->
                paint.color = android.graphics.Color.WHITE
                paint.alpha = (110 + 110 * sin(now / 700f + tw * 10f)).toInt().coerceIn(20, 230)
                c.drawCircle(x * w + tiltX * 10f, y * h + tiltY * 10f, 1.5f + tw * 2f, paint)
            }
            paint.alpha = 255
        }
        val prog = (if (night) ((hour + 24f - 19.5f) % 24f) / 10.5f else (hour - 6f) / 13.5f).coerceIn(0f, 1f)
        val bx = w * (0.1f + 0.8f * prog) + tiltX * 14f
        val by = h * 0.5f - sin(PI.toFloat() * prog) * h * 0.36f + tiltY * 14f
        if (night) {
            polygon(c, MaterialShapes.Circle, bx, by, w * 0.3f, 0f, Color.White, 0.07f)
            polygon(c, MaterialShapes.Circle, bx, by, w * 0.14f, 0f, Color(0xFFEDE7F6))
            // A sky-coloured disc bites the crescent out
            polygon(c, MaterialShapes.Circle, bx + w * 0.045f, by - w * 0.03f, w * 0.12f, 0f, sky)
        } else {
            polygon(c, MaterialShapes.Circle, bx, by, w * 0.42f, 0f, Color.White, 0.18f)
            polygon(c, MaterialShapes.Sunny, bx, by, w * 0.22f, s * 10f, Color(0xFFFFD970))
        }
        // Hills in the wallpaper's own tones, nearest last
        wave(c, h * 0.74f + tiltY * 8f, h * 0.03f, w * 1.3f, 1f + tiltX * 0.2f, t.container2)
        wave(c, h * 0.82f + tiltY * 16f, h * 0.035f, w * 0.9f, 3f + tiltX * 0.4f, t.container)
        wave(c, h * 0.9f + tiltY * 24f, h * 0.025f, w * 0.7f, 5f + tiltX * 0.6f, t.surface)
    }

    /** The battery as water: flat tonal waves with a bright crest. Low battery turns the water red. */
    private fun drawBattery(c: Canvas, now: Long, t: Tones) {
        val level = battery.coerceIn(0f, 1f)
        val water = if (level < 0.2f) lowTones else t
        c.drawColor(t.surface.toArgb())
        val top = h * (1f - level * 0.94f)
        val s = now / 1000f
        val amp = w * 0.028f
        val lambda = w * 0.7f
        val tilt = tiltX * amp * 2f
        wave(c, top - amp * 0.6f + tilt, amp * 0.8f, lambda, -s * 1.2f + 1.7f, water.container2)
        wave(c, top + tilt, amp, lambda, s * 1.6f, water.container)
        wave(c, top + tilt, amp, lambda, s * 1.6f, water.accent, w * 0.012f)
    }
}
