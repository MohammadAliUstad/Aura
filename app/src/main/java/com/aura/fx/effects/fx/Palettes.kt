package com.aura.fx.effects.fx

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.scale

/**
 * Colour families, picked the way Pixel's "Wallpaper & style" offers them: a seed and a partner,
 * turned into tones by [ToneMaker]. The first one (0, 0) follows the wallpaper.
 */
data class AuraPalette(val name: String, val primary: Long, val secondary: Long)

val AuraPalettes = listOf(
    AuraPalette("Wallpaper", 0L, 0L),
    AuraPalette("Lilac", 0xFF6750A4, 0xFF7D5260),
    AuraPalette("Mint", 0xFF006A60, 0xFF4A6267),
    AuraPalette("Sky", 0xFF0061A4, 0xFF6B5778),
    AuraPalette("Peach", 0xFF9C4146, 0xFF7B5733),
    AuraPalette("Lemon", 0xFF6A5F00, 0xFF3F6654),
    AuraPalette("Rose", 0xFFB4235A, 0xFF7E5700),
    AuraPalette("Moss", 0xFF4C662B, 0xFF386663),
    AuraPalette("Slate", 0xFF5B5F65, 0xFF6F5B6D),
)

object ColorTools {
    /**
     * The most vivid colour in an image (album art), for the island's glow. Ignores near-black,
     * near-white and grey pixels, which make dull accents.
     */
    fun vividColor(bitmap: Bitmap?, fallback: Int): Int {
        if (bitmap == null || bitmap.isRecycled) return fallback
        val small = runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false).scale(16, 16) }.getOrNull() ?: return fallback
        val hsv = FloatArray(3)
        var best = fallback
        var bestScore = 0f
        for (y in 0 until small.height) for (x in 0 until small.width) {
            val c = small.getPixel(x, y)
            Color.colorToHSV(c, hsv)
            val score = hsv[1] * hsv[2] * (if (hsv[2] in 0.25f..0.97f) 1f else 0.2f)
            if (score > bestScore) { bestScore = score; best = c }
        }
        if (bestScore < 0.12f) return fallback
        // Lift it so it glows rather than smoulders
        Color.colorToHSV(best, hsv)
        hsv[2] = hsv[2].coerceAtLeast(0.9f)
        hsv[1] = hsv[1].coerceIn(0.45f, 0.9f)
        return Color.HSVToColor(hsv)
    }

    /** A lighter partner for one colour, for effects that need two. */
    fun partner(c: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        hsv[0] = (hsv[0] + 38f) % 360f
        hsv[1] = (hsv[1] * 0.8f)
        return Color.HSVToColor(hsv)
    }
}
