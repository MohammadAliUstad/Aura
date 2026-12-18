package com.aura.fx.effects.fx

import android.content.Context
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * The colour roles every effect draws with, the way Material You builds a dark scheme: flat tonal
 * colours picked by lightness, never raw neon. One seed in, a whole family out.
 *
 *  accent       the bold colour (progress, strokes)          ~ primary (tone 80)
 *  onAccent     text/icons on accent                         ~ onPrimary (tone 20)
 *  container    big shapes, fills                            ~ primaryContainer (tone 30)
 *  onContainer  text on container                            ~ onPrimaryContainer (tone 90)
 *  accent2      the partner colour                           ~ tertiary (tone 80)
 *  container2   partner fill                                 ~ tertiaryContainer (tone 30)
 *  track        inactive track / quiet outlines              ~ surfaceContainerHighest
 *  surface      tinted near-black backdrop                   ~ surfaceContainerLow
 */
@Immutable
data class Tones(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
    val accent2: Color,
    val container2: Color,
    val track: Color,
    val surface: Color,
)

object ToneMaker {

    /** Wallpaper colours (Material You). */
    fun dynamic(context: Context): Tones {
        val s = dynamicDarkColorScheme(context)
        return Tones(
            accent = s.primary, onAccent = s.onPrimary,
            container = s.primaryContainer, onContainer = s.onPrimaryContainer,
            accent2 = s.tertiary, container2 = s.tertiaryContainer,
            track = s.surfaceContainerHighest, surface = s.surfaceContainerLow,
        )
    }

    /** A tonal family from one or two seeds. Seeds this loud get their chroma capped, as M3 does. */
    fun fromSeeds(seed: Color, second: Color = seed): Tones {
        val (_, c, h) = toOklch(seed)
        val (_, c2raw, h2raw) = toOklch(second)
        // A grey seed (white, mono) stays grey; a single seed gets a hue-shifted partner like tertiary
        val h2 = if (second == seed) h + 60.0 else h2raw
        val c2 = if (second == seed) c else c2raw
        val chroma = c.coerceAtMost(0.13)
        val chroma2 = c2.coerceAtMost(0.12)
        return Tones(
            accent = fromOklch(0.84, chroma, h),
            onAccent = fromOklch(0.30, chroma.coerceAtMost(0.08), h),
            container = fromOklch(0.40, chroma.coerceAtMost(0.10), h),
            onContainer = fromOklch(0.94, chroma.coerceAtMost(0.05), h),
            accent2 = fromOklch(0.85, chroma2, h2),
            container2 = fromOklch(0.40, chroma2.coerceAtMost(0.09), h2),
            track = fromOklch(0.30, chroma.coerceAtMost(0.025), h),
            surface = fromOklch(0.17, chroma.coerceAtMost(0.015), h),
        )
    }

    /** One colour lifted to the accent tone: what a swatch of [seed] should look like. */
    fun accentOf(seed: Color): Color {
        val (_, c, h) = toOklch(seed)
        return fromOklch(0.84, c.coerceAtMost(0.13), h)
    }

    // ---- OKLab / OKLCH (Björn Ottosson's matrices) on sRGB

    private fun toLinear(c: Float): Double {
        val v = c.toDouble()
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun toGamma(v: Double): Float {
        val c = v.coerceIn(0.0, 1.0)
        return (if (c <= 0.0031308) c * 12.92 else 1.055 * c.pow(1 / 2.4) - 0.055).toFloat()
    }

    private fun toOklch(color: Color): Triple<Double, Double, Double> {
        val r = toLinear(color.red); val g = toLinear(color.green); val b = toLinear(color.blue)
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val L = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val A = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val B = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        return Triple(L, hypot(A, B), Math.toDegrees(atan2(B, A)))
    }

    private fun fromOklch(L: Double, Cin: Double, hDeg: Double): Color {
        // Pull chroma in until the colour fits sRGB, so tones stay clean instead of clipping
        var C = Cin
        repeat(12) {
            val rgb = oklabToLinear(L, C * cos(Math.toRadians(hDeg)), C * sin(Math.toRadians(hDeg)))
            if (rgb.all { it in -0.0005..1.0005 }) {
                return Color(toGamma(rgb[0]), toGamma(rgb[1]), toGamma(rgb[2]))
            }
            C *= 0.8
        }
        val rgb = oklabToLinear(L, 0.0, 0.0)
        return Color(toGamma(rgb[0]), toGamma(rgb[1]), toGamma(rgb[2]))
    }

    private fun oklabToLinear(L: Double, a: Double, b: Double): DoubleArray {
        val l = (L + 0.3963377774 * a + 0.2158037573 * b).pow(3)
        val m = (L - 0.1055613458 * a - 0.0638541728 * b).pow(3)
        val s = (L - 0.0894841775 * a - 1.2914855480 * b).pow(3)
        return doubleArrayOf(
            4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
        )
    }
}

/** True when a colour means "use the wallpaper colours" (stored as 0, i.e. fully transparent). */
val Color.isWallpaper: Boolean get() = alpha == 0f

/**
 * The tones for an effect. A transparent [color] (a stored 0) means wallpaper colours;
 * otherwise the seeds are turned into a tonal family.
 */
@Composable
fun rememberTones(color: Color, second: Color = color): Tones {
    val ctx = LocalContext.current
    return remember(color, second) {
        when {
            color.isWallpaper -> ToneMaker.dynamic(ctx)
            second.isWallpaper -> ToneMaker.fromSeeds(color)
            else -> ToneMaker.fromSeeds(color, second)
        }
    }
}
