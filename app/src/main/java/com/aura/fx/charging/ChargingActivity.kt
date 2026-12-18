package com.aura.fx.charging

import com.aura.fx.settings.repository.SettingsRepository
import org.koin.android.ext.android.inject
import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.aura.fx.effects.fx.EffectTheme
import com.aura.fx.effects.fx.ShapeReveal
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.aura.fx.effects.fx.AuraHaptics
import com.aura.fx.effects.fx.AuraMotion
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aura.fx.effects.ChargingAnimation
import com.aura.fx.effects.StandbyClock
import kotlinx.coroutines.delay
import java.lang.ref.WeakReference

/**
 * Full-screen charging animation, shown over the lock screen when a charger is plugged in.
 * Optionally turns into the dim standby clock afterwards, and closes when unplugged.
 */
class ChargingActivity : ComponentActivity() {

    private val settingsRepo: SettingsRepository by inject()

    private var level by mutableIntStateOf(0)
    private var charging by mutableStateOf(true)

    private val battery = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = read(i)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = WeakReference(this)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::read)

        val standbyOnly = intent.getBooleanExtra(EXTRA_STANDBY, false)
        if (!standbyOnly) AuraHaptics.plugIn(this)

        setContent {
            val s by settingsRepo.settings.collectAsState()
            var showStandby by remember { mutableStateOf(standbyOnly) }
            val scope = rememberCoroutineScope()
            // Whole-screen fade: in on arrival, out before closing, never a hard cut
            val presence = remember { Animatable(0f) }
            val leave: () -> Unit = {
                scope.launch {
                    presence.animateTo(0f, tween(AuraMotion.EXIT_MS, easing = AuraMotion.EmphasizedAccelerate))
                    finish()
                }
            }
            exitRequest = leave

            LaunchedEffect(Unit) {
                presence.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 90f))
                if (!standbyOnly) {
                    delay(s.charging.durationSec * 1000L)
                    if (s.charging.thenStandby) {
                        showStandby = true
                        dimForStandby()
                    } else leave()
                } else dimForStandby()
            }

            // Wallpaper colours, Google Sans Flex and expressive motion, like the overlays
            EffectTheme {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        // Opens and closes through a 12-sided cookie, Material 3 Expressive style
                        .clip(ShapeReveal(MaterialShapes.Cookie12Sided, presence.value))
                        .graphicsLayer {
                            alpha = (presence.value * 1.6f).coerceIn(0f, 1f)
                            val sc = 1.06f - 0.06f * presence.value
                            scaleX = sc; scaleY = sc
                        }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (showStandby || s.charging.tapToDismiss) leave()
                        },
                ) {
                    Crossfade(showStandby, animationSpec = tween(700), label = "mode") { standby ->
                        if (standby) {
                            StandbyClock(
                                style = s.standby.clockStyle,
                                color = Color(s.standby.color.toInt()),
                                level = level,
                                charging = charging,
                                showBattery = s.standby.showBattery,
                                showDate = s.standby.showDate,
                                burnInShift = s.standby.burnInShift,
                                nightMode = s.standby.nightMode,
                            )
                        } else {
                            ChargingAnimation(
                                style = s.charging.style,
                                level = level,
                                color = Color(s.charging.color.toInt()),
                                second = Color(s.charging.secondColor.toInt()),
                                subtitle = timeToFull,
                            )
                        }
                    }
                }
            }
        }
    }

    /** "Full in 1 h 12 min", from Android's own estimate, when it has one. */
    private val timeToFull: String?
        get() {
            if (level >= 100) return "Fully charged"
            val ms = getSystemService(BatteryManager::class.java)?.computeChargeTimeRemaining() ?: -1L
            if (ms <= 0) return null
            val min = (ms / 60_000).toInt()
            return if (min >= 60) "Full in ${min / 60} h ${min % 60} min" else "Full in $min min"
        }

    private var exitRequest: (() -> Unit)? = null

    private fun dimForStandby() {
        window.attributes = window.attributes.apply { screenBrightness = 0.05f }
    }

    private fun read(i: Intent) {
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (l >= 0) level = l * 100 / sc
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (!plugged && !intent.getBooleanExtra(EXTRA_PREVIEW, false)) exitRequest?.invoke() ?: finish()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(battery) }
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_STANDBY = "standby"
        const val EXTRA_PREVIEW = "preview"
        private var current: WeakReference<Activity>? = null

        fun closeAll() { current?.get()?.finish() }

        /** Opens the real screen from the app, even when not charging. */
        fun preview(context: Context, standby: Boolean) {
            context.startActivity(
                Intent(context, ChargingActivity::class.java)
                    .putExtra(EXTRA_PREVIEW, true)
                    .putExtra(EXTRA_STANDBY, standby)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
