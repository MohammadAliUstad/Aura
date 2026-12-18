package com.aura.fx.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.aura.fx.R
import com.aura.fx.service.currentSettings

/** Home-screen widget: a Material You cookie with a wavy battery ring and the clock. Updated by the service on level changes. */
class BatteryWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val l = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 50) ?: 50
        val sc = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        push(context, manager, ids, l * 100 / sc, charging)
    }

    companion object {
        fun updateAll(context: Context, level: Int, charging: Boolean) {
            val m = AppWidgetManager.getInstance(context)
            val ids = m.getAppWidgetIds(ComponentName(context, BatteryWidget::class.java))
            if (ids.isNotEmpty()) push(context, m, ids, level, charging)
        }

        private fun push(context: Context, m: AppWidgetManager, ids: IntArray, level: Int, charging: Boolean) {
            val ring = currentSettings().value.ring
            val color = when {
                charging -> ring.chargingColor
                level <= ring.lowLevel -> ring.lowColor
                else -> ring.color
            }
            val tones = WidgetArt.tones(context, color)
            val views = RemoteViews(context.packageName, R.layout.widget_battery).apply {
                setImageViewBitmap(R.id.ring, WidgetArt.draw(level, charging, tones))
                setTextViewText(R.id.level, "$level%")
                setTextColor(R.id.clock, tones.onContainer.toArgb())
                setTextColor(R.id.level, tones.accent.toArgb())
            }
            m.updateAppWidget(ids, views)
        }
    }
}
