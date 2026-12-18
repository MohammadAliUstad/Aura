package com.aura.fx.ui.feature.sections

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.WallpaperMode
import com.aura.fx.ui.components.ActionButton
import com.aura.fx.ui.components.ChoiceItem
import com.aura.fx.ui.components.ColorItem
import com.aura.fx.ui.components.HintText
import com.aura.fx.ui.components.PreviewCard
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.SliderItem
import com.aura.fx.ui.feature.Edit
import com.aura.fx.wallpaper.AuraWallpaperService
import com.aura.fx.wallpaper.WallpaperRenderer
import com.aura.fx.effects.fx.ToneMaker
import com.aura.fx.widget.BatteryWidget
import com.aura.fx.widget.WidgetArt
import kotlin.math.roundToInt

/** The live wallpaper's own renderer in a plain View, so the preview is the real thing. */
private class WallpaperPreviewView(context: Context) : View(context) {
    val renderer = WallpaperRenderer().apply { battery = 0.68f; dynamicTones = ToneMaker.dynamic(context) }
    private var last = SystemClock.uptimeMillis()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = renderer.resize(w, h)

    override fun onDraw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        renderer.draw(canvas, System.currentTimeMillis(), (now - last) / 1000f)
        last = now
        postInvalidateOnAnimation()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) renderer.touch(event.x, event.y, System.currentTimeMillis())
        return true
    }
}

private fun setLiveWallpaper(context: Context) {
    val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, AuraWallpaperService::class.java))
    runCatching { context.startActivity(intent) }
        .onFailure { runCatching { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } }
}

fun LazyListScope.wallpaperSection(s: AuraSettings, edit: Edit) {
    val w = s.wallpaper
    previewItem {
        PreviewCard {
            AndroidView(
                factory = { WallpaperPreviewView(it) },
                update = { v: WallpaperPreviewView -> v.renderer.config = w },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    item(key = "set") {
        val ctx = LocalContext.current
        ActionButton("Set as wallpaper", Icons.Rounded.Wallpaper, tonal = false, onClick = { setLiveWallpaper(ctx) })
    }
    item(key = "mode") {
        SectionHeader(icon = Icons.Rounded.Palette, title = "Look")
        ChoiceItem("Mode", WallpaperMode.entries, w.mode, { it.label }, 0, 3) { v -> edit { it.copy(wallpaper = it.wallpaper.copy(mode = v)) } }
    }
    item(key = "p1") { ColorItem("First colour", w.primary, 1, 3) { v -> edit { it.copy(wallpaper = it.wallpaper.copy(primary = v)) } } }
    item(key = "p2") { ColorItem("Second colour", w.secondary, 2, 3) { v -> edit { it.copy(wallpaper = it.wallpaper.copy(secondary = v)) } } }
    item(key = "tune") {
        SectionHeader(icon = Icons.Rounded.Tune, title = "Motion")
        SliderItem("Confetti amount", w.density.toFloat(), 10f..200f, { "${it.roundToInt()}" }, 0, 2) { v ->
            edit { it.copy(wallpaper = it.wallpaper.copy(density = v.roundToInt())) }
        }
    }
    item(key = "tilt") {
        SliderItem("Tilt strength", w.tiltStrength, 0f..2f, { "%.1f×".format(it) }, 1, 2) { v ->
            edit { it.copy(wallpaper = it.wallpaper.copy(tiltStrength = v)) }
        }
    }
    item(key = "hint") { HintText("Changes reach the wallpaper the next time it's shown. It draws nothing while hidden, so it costs no battery behind apps.") }
}

fun LazyListScope.widgetSection() {
    previewItem {
        PreviewCard {
            AndroidView(
                factory = { ctx ->
                    android.widget.ImageView(ctx).apply {
                        setImageBitmap(previewRing(ctx))
                    }
                },
                modifier = Modifier.align(Alignment.Center).padding(36.dp),
            )
        }
    }
    item(key = "add") {
        val ctx = LocalContext.current
        ActionButton("Add to home screen", Icons.Rounded.AddToHomeScreen, tonal = false, onClick = {
                val m = ctx.getSystemService(AppWidgetManager::class.java)
                if (m.isRequestPinAppWidgetSupported) m.requestPinAppWidget(ComponentName(ctx, BatteryWidget::class.java), null, null)
            })
    }
    item(key = "hint") { HintText("The ring uses the Energy ring colours and updates as the battery changes.") }
}

private fun previewRing(context: Context): android.graphics.Bitmap =
    WidgetArt.draw(72, charging = true, t = WidgetArt.tones(context, 0L))
