package com.aura.fx.wallpaper

import com.aura.fx.settings.repository.SettingsRepository
import org.koin.android.ext.android.inject
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.aura.fx.settings.model.WallpaperMode
import com.aura.fx.effects.fx.ToneMaker

/** Live wallpaper. Draws at ~30 fps while visible, nothing at all while hidden. */
class AuraWallpaperService : WallpaperService() {

    private val settingsRepo: SettingsRepository by inject()

    override fun onCreateEngine(): Engine = AuraEngine()

    private inner class AuraEngine : Engine(), SensorEventListener {
        private val renderer = WallpaperRenderer()
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var last = SystemClock.uptimeMillis()
        private val sensors by lazy { getSystemService(SensorManager::class.java) }

        private val frame = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, 33)
            }
        }

        private val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { readBattery(i) }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            renderer.dynamicTones = ToneMaker.dynamic(this@AuraWallpaperService)
            renderer.config = settingsRepo.settings.value.wallpaper
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderer.resize(width, height)
            drawFrame()
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            if (v) {
                renderer.config = settingsRepo.settings.value.wallpaper
                sensors.getDefaultSensor(Sensor.TYPE_GRAVITY)?.let {
                    sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                if (renderer.config.mode == WallpaperMode.BATTERY) {
                    registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::readBattery)
                }
                last = SystemClock.uptimeMillis()
                handler.post(frame)
            } else {
                handler.removeCallbacks(frame)
                sensors.unregisterListener(this)
                runCatching { unregisterReceiver(batteryReceiver) }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frame)
            sensors.unregisterListener(this)
            runCatching { unregisterReceiver(batteryReceiver) }
            super.onSurfaceDestroyed(holder)
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) renderer.touch(event.x, event.y, System.currentTimeMillis())
        }

        override fun onSensorChanged(e: SensorEvent) {
            // Smooth the gravity vector so the parallax glides instead of jittering.
            renderer.tiltX += ((-e.values[0] / 9.81f) - renderer.tiltX) * 0.15f
            renderer.tiltY += ((e.values[1] / 9.81f - 0.6f) - renderer.tiltY) * 0.15f
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

        private fun readBattery(i: Intent) {
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0) renderer.battery = level / scale.toFloat()
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            val now = SystemClock.uptimeMillis()
            val dt = (now - last) / 1000f
            last = now
            val canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
            try {
                renderer.config = settingsRepo.settings.value.wallpaper
                renderer.draw(canvas, System.currentTimeMillis(), dt)
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }
    }
}
