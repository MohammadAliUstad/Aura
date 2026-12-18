package com.aura.fx.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.RoundedCorner
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Where the camera hole and screen corners are. The cutout sanity checks are adapted from
 * ajitpal/dynamic-island-android (MIT): some OEMs pad the cutout rect to the full status-bar
 * height, so a punch hole's real size is the smaller side of the rect.
 */
data class ScreenGeometry(
    val screenW: Int,
    val screenH: Int,
    val statusBarH: Int,
    /** Camera centre and diameter. A guess near the top-centre when the phone has no cutout. */
    val camX: Int,
    val camY: Int,
    val camD: Int,
    val hasCutout: Boolean,
    /** Radius of the screen's rounded corners, px. */
    val cornerRadius: Float,
) {
    companion object {
        @SuppressLint("DiscouragedApi", "InternalInsetResource")
        fun read(context: Context): ScreenGeometry {
            val wm = context.getSystemService(WindowManager::class.java)
            val bounds = wm.maximumWindowMetrics.bounds
            val sw = bounds.width()
            val sh = bounds.height()
            val density = context.resources.displayMetrics.density
            val sbId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            val sbH = if (sbId > 0) context.resources.getDimensionPixelSize(sbId) else (24 * density).roundToInt()

            // The window's own cutout is in the same coordinates as the overlay windows (it follows
            // a lowered screen resolution, which the raw display's cutout may not)
            val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
            val cutout = runCatching { wm.maximumWindowMetrics.windowInsets.displayCutout }.getOrNull() ?: display?.cutout

            // Best: the cutout's real outline (Android 12+). Bounding rects are often padded, e.g.
            // from the top of the screen down to the hole, so their centre isn't the camera's.
            val exact: RectF? = runCatching {
                cutout?.cutoutPath?.let { p -> RectF().also { p.computeBounds(it, true) } }
            }.getOrNull()?.takeIf { it.width() >= 4 * density && it.width() < sw / 4f && it.top < sbH * 1.5f }
            if (exact != null) {
                val d = minOf(exact.width(), exact.height()).roundToInt()
                return build(context, wm, sw, sh, sbH, exact.centerX().roundToInt(), exact.centerY().roundToInt(), d, true, density)
            }

            val cut: Rect? = runCatching {
                cutout?.boundingRects
                    ?.filter { it.top < sbH && it.width() in 1 until sw / 4 && it.height() in 1..sbH * 2 }
                    ?.minByOrNull { abs(it.centerX() - sw / 2) }
            }.getOrNull()

            val maxCam = (sbH * 0.7f).roundToInt()
            val camD = (cut?.let { minOf(it.width(), it.height()) }?.takeIf { it >= (5 * density) }
                ?: (sbH * 0.5f).roundToInt()).coerceAtMost(maxCam)
            val camX = cut?.centerX() ?: (sw / 2)
            val camY = if (cut != null && cut.height() <= cut.width() * 1.3f) cut.centerY()
            else cut?.let { it.top + camD / 2 } ?: (sbH / 2)

            return build(context, wm, sw, sh, sbH, camX, camY, camD, cut != null, density)
        }

        private fun build(
            @Suppress("UNUSED_PARAMETER") context: Context, wm: WindowManager, sw: Int, sh: Int, sbH: Int,
            camX: Int, camY: Int, camD: Int, hasCutout: Boolean, density: Float,
        ): ScreenGeometry {
            val corner = if (Build.VERSION.SDK_INT >= 31) {
                runCatching {
                    wm.maximumWindowMetrics.windowInsets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
                }.getOrNull()
            } else null
            return ScreenGeometry(
                screenW = sw, screenH = sh, statusBarH = sbH,
                camX = camX, camY = camY, camD = camD, hasCutout = hasCutout,
                cornerRadius = corner ?: (28 * density),
            )
        }
    }
}
