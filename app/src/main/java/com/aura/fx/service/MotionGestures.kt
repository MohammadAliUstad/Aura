package com.aura.fx.service

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.aura.fx.settings.model.GestureConfig
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Shake, flip face-down and back-tap, all from the accelerometer, no special permission.
 *
 * Back tap is a heuristic: two short, sharp spikes on the Z axis (through the phone) within
 * 120–450 ms, while X/Y stay calm. It won't be as good as a Pixel's trained model, so it has a
 * strength setting and only listens while the screen is on.
 */
class MotionGestures(
    private val sensors: SensorManager,
    private val onShake: () -> Unit,
    private val onFlipDown: () -> Unit,
    private val onFlipUp: () -> Unit,
    private val onBackTap: () -> Unit,
) : SensorEventListener {

    var config = GestureConfig()
    private var registered = false
    private var fast = false

    // Shake
    private var shakeCount = 0
    private var lastShakeSpike = 0L
    private var lastShakeFire = 0L

    // Flip
    private var faceDownSince = 0L
    private var isFaceDown = false

    // Back tap: high-pass filtered acceleration.
    private val gravity = FloatArray(3)
    private var lastTapSpike = 0L
    private var firstTap = 0L
    private var lastTapFire = 0L

    /** [screenOn] decides whether the fast sampling needed for back tap is used. */
    fun start(screenOn: Boolean) {
        val wantFast = screenOn && config.backTap != com.aura.fx.settings.model.GestureAction.NONE
        if (registered && wantFast == fast) return
        stop()
        val acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensors.registerListener(this, acc, if (wantFast) SensorManager.SENSOR_DELAY_FASTEST else SensorManager.SENSOR_DELAY_GAME)
        registered = true
        fast = wantFast
    }

    fun stop() {
        if (registered) sensors.unregisterListener(this)
        registered = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
        val now = SystemClock.elapsedRealtime()

        // Low-pass to find gravity; what's left is the quick motion.
        val a = 0.9f
        gravity[0] = a * gravity[0] + (1 - a) * x
        gravity[1] = a * gravity[1] + (1 - a) * y
        gravity[2] = a * gravity[2] + (1 - a) * z
        val lx = x - gravity[0]; val ly = y - gravity[1]; val lz = z - gravity[2]

        if (config.shake != com.aura.fx.settings.model.GestureAction.NONE) detectShake(x, y, z, now)
        if (config.flip != com.aura.fx.settings.model.GestureAction.NONE) detectFlip(z, now)
        if (fast) detectBackTap(lx, ly, lz, now)
    }

    private fun detectShake(x: Float, y: Float, z: Float, now: Long) {
        val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val threshold = 1.8f + config.shakeStrength * 0.35f
        if (g > threshold && now - lastShakeSpike > 120) {
            shakeCount = if (now - lastShakeSpike < 600) shakeCount + 1 else 1
            lastShakeSpike = now
            if (shakeCount >= 3 && now - lastShakeFire > 1500) {
                lastShakeFire = now
                shakeCount = 0
                onShake()
            }
        }
    }

    private fun detectFlip(z: Float, now: Long) {
        val down = z < -8.5f
        if (down) {
            if (faceDownSince == 0L) faceDownSince = now
            if (!isFaceDown && now - faceDownSince > 800) { isFaceDown = true; onFlipDown() }
        } else {
            faceDownSince = 0L
            if (isFaceDown && z > 3f) { isFaceDown = false; onFlipUp() }
        }
    }

    private fun detectBackTap(lx: Float, ly: Float, lz: Float, now: Long) {
        val spike = 1.6f + config.backTapStrength * 0.6f
        val side = abs(lx) + abs(ly)
        if (abs(lz) > spike && side < abs(lz) * 0.8f && now - lastTapSpike > 90) {
            lastTapSpike = now
            val gap = now - firstTap
            if (firstTap != 0L && gap in 120..450) {
                firstTap = 0L
                if (now - lastTapFire > 1000) { lastTapFire = now; onBackTap() }
            } else {
                firstTap = now
            }
        }
        if (firstTap != 0L && now - firstTap > 450) firstTap = 0L
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
