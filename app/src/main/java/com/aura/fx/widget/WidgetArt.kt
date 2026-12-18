package com.aura.fx.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.graphics.shapes.toPath
import com.aura.fx.effects.fx.ToneMaker
import com.aura.fx.effects.fx.Tones
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The battery widget's picture, drawn like Material 3 Expressive's own widgets: a 12-sided
 * cookie in the tonal container colour, ringed by a progress arc that goes wavy while charging,
 * with a gap before the quiet track (as Material's progress indicators do).
 */
object WidgetArt {

    /** Tones for a stored colour (0 = the phone's wallpaper colours). */
    fun tones(context: Context, color: Long): Tones =
        if (color == 0L) ToneMaker.dynamic(context) else ToneMaker.fromSeeds(Color(color.toInt()))

    fun draw(level: Int, charging: Boolean, t: Tones, size: Int = 360): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // The cookie
        val cookie = MaterialShapes.Cookie12Sided.toPath(Path())
        cookie.transform(Matrix().apply { setScale(s * 0.78f, s * 0.78f); postTranslate(s * 0.11f, s * 0.11f) })
        paint.color = t.container.toArgb()
        c.drawPath(cookie, paint)

        // Track and progress arc around it
        val stroke = s * 0.045f
        val r = s * 0.5f - stroke * 1.6f
        val cx = s / 2f
        val cy = s / 2f
        val frac = (level / 100f).coerceIn(0f, 1f)
        val gap = 0.035f // fraction of a turn
        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        fun path(from: Float, to: Float, amp: Float): Path {
            val p = Path()
            val steps = ((to - from) * 360).toInt().coerceAtLeast(2)
            for (i in 0..steps) {
                val f = from + (to - from) * i / steps
                val a = (f * 2f * PI.toFloat()) - PI.toFloat() / 2f
                val rr = r + amp * sin(f * 2f * PI.toFloat() * 16f)
                val x = cx + cos(a) * rr
                val y = cy + sin(a) * rr
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            return p
        }
        if (frac < 1f - gap * 2) {
            arc.color = t.track.toArgb()
            c.drawPath(path(frac + gap, 1f - gap, 0f), arc)
        }
        if (frac > 0.005f) {
            arc.color = t.accent.toArgb()
            c.drawPath(path(0f, frac, if (charging) stroke * 0.55f else 0f), arc)
        }
        return bmp
    }
}
