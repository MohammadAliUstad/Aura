package com.aura.fx.service

import com.aura.fx.settings.repository.SettingsRepository
import org.koin.android.ext.android.inject
import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.fx.MainActivity
import com.aura.fx.R
import com.aura.fx.charging.ChargingActivity
import com.aura.fx.settings.model.AuraSettings
import com.aura.fx.settings.model.GestureAction
import com.aura.fx.settings.model.PanelSide
import com.aura.fx.effects.CallerScreen
import com.aura.fx.effects.ControlPanel
import com.aura.fx.effects.EdgeHandle
import com.aura.fx.effects.EdgeLighting
import com.aura.fx.effects.EnergyRing
import com.aura.fx.effects.IslandContent
import com.aura.fx.effects.IslandState
import com.aura.fx.effects.PanelSlider
import com.aura.fx.effects.ScreenOnEffect
import com.aura.fx.effects.fx.AuraHaptics
import com.aura.fx.effects.fx.ColorTools
import com.aura.fx.overlay.OverlayWindow
import com.aura.fx.overlay.ScreenGeometry
import com.aura.fx.widget.BatteryWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One foreground service hosts every background effect, so there's a single notification and a
 * single place that listens to the battery, the screen, calls, media and motion.
 */
class AuraService : Service() {

    private val settingsRepo: SettingsRepository by inject()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val main = Handler(Looper.getMainLooper())
    private val s: AuraSettings get() = settingsRepo.settings.value
    private lateinit var geo: ScreenGeometry

    // ------------------------------------------------------------------ shared state

    private var level by mutableIntStateOf(50)
    private var charging by mutableStateOf(false)
    private var screenOn = true

    private data class EdgeTrigger(val id: Long, val color: Int, val second: Int)
    private var edgeTrigger by mutableStateOf<EdgeTrigger?>(null)
    private var screenOnTrigger by mutableStateOf(0L)

    private var islandBase by mutableStateOf<IslandState>(IslandState.Idle)
    private var islandTransient by mutableStateOf<IslandState?>(null)
    private var islandCall by mutableStateOf<IslandState.Call?>(null)
    private var islandExpanded by mutableStateOf(false)
    private var transientJob: Job? = null

    private var callerName = "Unknown caller"
    private var callerNameAt = 0L
    private var callRinging by mutableStateOf(false)

    // ------------------------------------------------------------------ overlays

    private lateinit var edgeWindow: OverlayWindow
    private lateinit var screenOnWindow: OverlayWindow
    private lateinit var islandWindow: OverlayWindow
    private lateinit var ringWindow: OverlayWindow
    private lateinit var callerWindow: OverlayWindow
    private lateinit var handleWindow: OverlayWindow
    private lateinit var panelWindow: OverlayWindow

    private lateinit var gestures: MotionGestures

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        goForeground()
        AuraEvents.serviceRunning.value = true
        geo = ScreenGeometry.read(this)
        buildOverlays()

        gestures = MotionGestures(
            getSystemService(SensorManager::class.java),
            onShake = { main.post { perform(s.gestures.shake) } },
            onFlipDown = { main.post { perform(s.gestures.flip) } },
            onFlipUp = { main.post { undoFlip() } },
            onBackTap = { main.post { perform(s.gestures.backTap) } },
        )

        registerSystemReceivers()
        listenToCalls()
        listenToMedia()

        scope.launch { settingsRepo.settings.collect { applySettings(it) } }
        scope.launch { AuraEvents.events.collect(::onEvent) }
        scope.launch { AuraEvents.panelRequests.collect { openPanel() } }
        if (AuraEvents.pendingPanel) main.postDelayed({ openPanel() }, 300)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        AuraEvents.serviceRunning.value = false
        scope.cancel()
        runCatching { unregisterReceiver(systemReceiver) }
        gestures.stop()
        stopCallListening()
        stopMedia()
        listOf(edgeWindow, screenOnWindow, islandWindow, ringWindow, callerWindow, handleWindow, panelWindow).forEach { it.hide() }
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        geo = ScreenGeometry.read(this)
        placeIsland(); placeRing(); placeHandle()
        applySettings(s)
    }

    private val landscape get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun goForeground() {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_aura)
            .setContentTitle("Aura effects are on")
            .setContentText("Tap to customise")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    // ------------------------------------------------------------------ settings

    private fun applySettings(set: AuraSettings) {
        if (!set.needsService) { stopSelf(); return }

        if (set.island.enabled && !landscape) { placeIsland(); islandWindow.show() } else islandWindow.hide()
        if (set.ring.enabled && !landscape && screenOn) { placeRing(); ringWindow.show() } else ringWindow.hide()
        if (set.panel.enabled) { placeHandle(); handleWindow.show() } else { handleWindow.hide(); panelWindow.hide() }

        gestures.config = set.gestures
        if (set.gestures.anyEnabled && (screenOn || set.gestures.shake != GestureAction.NONE || set.gestures.flip != GestureAction.NONE)) {
            gestures.start(screenOn)
        } else gestures.stop()

        if (set.caller.enabled || set.island.showCalls) listenToCalls()
        if (set.island.enabled && set.island.showMedia) listenToMedia()
    }

    // ------------------------------------------------------------------ overlays

    private fun buildOverlays() {
        edgeWindow = OverlayWindow(this, OverlayWindow.params(passThrough = true)) {
            val st by settingsRepo.settings.collectAsState()
            val trig = edgeTrigger
            if (trig != null) key(trig.id) {
                EdgeLighting(
                    style = st.edge.style,
                    color = Color(trig.color),
                    second = Color(trig.second),
                    thicknessDp = st.edge.thicknessDp,
                    cornerRadiusPx = geo.cornerRadius,
                    durationMs = st.edge.durationMs,
                    onFinished = {
                        if (edgeTrigger?.id == trig.id) { edgeTrigger = null; edgeWindow.hide() }
                    },
                )
            }
        }

        screenOnWindow = OverlayWindow(this, OverlayWindow.params(passThrough = true)) {
            val st by settingsRepo.settings.collectAsState()
            val id = screenOnTrigger
            if (id != 0L) key(id) {
                ScreenOnEffect(st.screenOn.style, Color(st.screenOn.color.toInt()), onFinished = {
                    if (screenOnTrigger == id) { screenOnTrigger = 0L; screenOnWindow.hide() }
                })
            }
        }

        islandWindow = OverlayWindow(
            this,
            OverlayWindow.params(
                width = WindowManager.LayoutParams.WRAP_CONTENT,
                height = WindowManager.LayoutParams.WRAP_CONTENT,
                passThrough = false,
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ),
        ) {
            val st by settingsRepo.settings.collectAsState()
            val state = islandCall ?: islandTransient ?: islandBase
            val compactH = (geo.camD + 10 * resources.displayMetrics.density).roundToInt()
            IslandContent(
                state = state,
                expanded = islandExpanded,
                accent = Color(st.island.accent.toInt()),
                idleDiameterPx = (geo.camD + st.island.holeAdjust).coerceAtLeast(4),
                compactHeightPx = compactH,
                onTap = {
                    if (state is IslandState.Media) {
                        islandExpanded = !islandExpanded
                        AuraHaptics.expand(this@AuraService)
                    }
                    else if (state is IslandState.Note) { islandTransient = null }
                },
                onLongPress = {
                    startActivity(Intent(this@AuraService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                onPrev = { media?.transportControls?.skipToPrevious() },
                onPlayPause = {
                    media?.let { c ->
                        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
                        else c.transportControls.play()
                    }
                },
                onNext = { media?.transportControls?.skipToNext() },
            )
        }

        ringWindow = OverlayWindow(this, OverlayWindow.params(width = 1, height = 1, passThrough = true)) {
            val st by settingsRepo.settings.collectAsState()
            val col = when {
                charging -> st.ring.chargingColor
                level <= st.ring.lowLevel -> st.ring.lowColor
                else -> st.ring.color
            }
            EnergyRing(
                levelFrac = level / 100f,
                color = Color(col.toInt()),
                thicknessDp = st.ring.thicknessDp,
                animate = charging && st.ring.animateWhenCharging,
            )
        }

        callerWindow = OverlayWindow(this, OverlayWindow.params(passThrough = false)) {
            val st by settingsRepo.settings.collectAsState()
            if (callRinging) {
                CallerScreen(
                    theme = st.caller.theme,
                    color = Color(st.caller.color.toInt()),
                    name = callerName,
                    onAccept = { answerCall() },
                    onDecline = { declineCall() },
                    onClose = { callerWindow.hide() },
                )
            }
        }

        handleWindow = OverlayWindow(this, OverlayWindow.params(width = 1, height = 1, passThrough = false)) {
            val st by settingsRepo.settings.collectAsState()
            EdgeHandle(Color(st.panel.accent.toInt())) { openPanel() }
        }

        panelWindow = OverlayWindow(this, OverlayWindow.params(passThrough = false)) {
            val st by settingsRepo.settings.collectAsState()
            val audio = remember { getSystemService(AudioManager::class.java) }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { panelWindow.hide() },
                contentAlignment = if (st.panel.side == PanelSide.RIGHT) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                ControlPanel(
                    style = st.panel.style,
                    accent = Color(st.panel.accent.toInt()),
                    sliders = panelSliders(audio),
                    modifier = Modifier.padding(16.dp).clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) { /* swallow taps so the panel doesn't close */ },
                )
            }
        }
    }

    private fun panelSliders(audio: AudioManager): List<PanelSlider> {
        fun stream(label: String, glyph: String, type: Int) = PanelSlider(
            label, glyph,
            audio.getStreamVolume(type) / audio.getStreamMaxVolume(type).coerceAtLeast(1).toFloat(),
        ) { v ->
            runCatching { audio.setStreamVolume(type, (v * audio.getStreamMaxVolume(type)).roundToInt(), 0) }
        }
        val list = mutableListOf(
            stream("Media", "♪", AudioManager.STREAM_MUSIC),
            stream("Ring", "🔔", AudioManager.STREAM_RING),
            stream("Alarm", "⏰", AudioManager.STREAM_ALARM),
        )
        if (Settings.System.canWrite(this)) {
            val cur = Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
            list += PanelSlider("Light", "☀", cur) { v ->
                runCatching {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, (v * 254 + 1).roundToInt())
                }
            }
        }
        return list
    }

    private fun placeIsland() {
        val p = islandWindow.params
        p.x = geo.camX - geo.screenW / 2
        val compactH = (geo.camD + 10 * resources.displayMetrics.density).roundToInt()
        p.y = (geo.camY - compactH / 2).coerceAtLeast(0) + s.island.yOffsetPx
        islandWindow.update()
    }

    private fun placeRing() {
        val d = resources.displayMetrics.density
        val size = (geo.camD + 2 * (s.ring.gapPx + s.ring.thicknessDp * d)).roundToInt() + 2
        val p = ringWindow.params
        p.width = size; p.height = size
        p.x = geo.camX - size / 2 + s.ring.offsetX
        p.y = geo.camY - size / 2 + s.ring.offsetY
        ringWindow.update()
    }

    private fun placeHandle() {
        val p = handleWindow.params
        val d = resources.displayMetrics.density
        p.width = (14 * d).roundToInt()
        p.height = (geo.screenH * s.panel.handleHeight).roundToInt()
        p.gravity = Gravity.TOP or if (s.panel.side == PanelSide.RIGHT) Gravity.END else Gravity.START
        p.x = 0
        p.y = (geo.screenH * s.panel.handleY).roundToInt()
        handleWindow.update()
    }

    private fun flashEdges(color: Int) {
        if (!screenOn) return
        // The user's own colour keeps its chosen partner; app colours get a generated one
        val second = if (color == s.edge.color.toInt()) s.edge.secondColor.toInt() else ColorTools.partner(color)
        edgeTrigger = EdgeTrigger(SystemClock.uptimeMillis(), color, second)
        edgeWindow.show()
    }

    private fun playScreenOn() {
        screenOnTrigger = SystemClock.uptimeMillis()
        screenOnWindow.show()
    }

    private fun showTransient(state: IslandState, ms: Long = 3500) {
        if (!s.island.enabled) return
        islandTransient = state
        transientJob?.cancel()
        transientJob = scope.launch { delay(ms); islandTransient = null }
    }

    private fun openPanel() {
        AuraEvents.pendingPanel = false
        if (panelWindow.isShowing) return
        panelWindow.show()
    }

    // ------------------------------------------------------------------ events

    private fun onEvent(e: AuraEvent) {
        when (e) {
            is AuraEvent.CallerName -> { callerName = e.name; callerNameAt = SystemClock.uptimeMillis(); if (islandCall != null) islandCall = IslandState.Call(e.name) }
            is AuraEvent.Notification -> {
                val st = s
                if (e.isCall) {
                    if (st.edge.enabled && st.edge.onCalls) flashEdges(edgeColor(e.pkg, e.color))
                    return
                }
                if (st.edge.enabled && st.edge.onNotifications) flashEdges(edgeColor(e.pkg, e.color))
                if (st.island.enabled && st.island.showNotifications) {
                    showTransient(IslandState.Note(appLabel(e.pkg), e.title, e.text, e.color))
                }
            }
            AuraEvent.ListenerConnected -> listenToMedia()
        }
    }

    private fun edgeColor(pkg: String, notifColor: Int): Int {
        val st = s.edge
        st.appColors[pkg]?.let { return it.toInt() }
        if (st.useAppColor && notifColor != 0 && notifColor != android.graphics.Color.BLACK) return notifColor or 0xFF000000.toInt()
        return st.color.toInt()
    }

    private fun appLabel(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    // ------------------------------------------------------------------ battery & screen

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_BATTERY_CHANGED -> onBattery(i)
                Intent.ACTION_POWER_CONNECTED -> onPowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> { charging = false; ChargingActivity.closeAll() }
                Intent.ACTION_SCREEN_ON -> { screenOn = true; applySettings(s) }
                Intent.ACTION_SCREEN_OFF -> { screenOn = false; islandExpanded = false; panelWindow.hide(); applySettings(s) }
                Intent.ACTION_USER_PRESENT -> if (s.screenOn.enabled) playScreenOn()
            }
        }
    }

    private fun registerSystemReceivers() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, systemReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        screenOn = getSystemService(PowerManager::class.java).isInteractive
    }

    private var lastWidgetLevel = -1

    private fun onBattery(i: Intent) {
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (l >= 0) level = (l * 100f / sc).roundToInt()
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        if (level != lastWidgetLevel) {
            lastWidgetLevel = level
            BatteryWidget.updateAll(this, level, charging)
        }
    }

    private fun onPowerConnected() {
        charging = true
        val st = s
        if (st.charging.enabled && Settings.canDrawOverlays(this)) {
            // Holding "Display over other apps" is what lets a service open an activity from the background.
            runCatching {
                startActivity(Intent(this, ChargingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
            }
        }
        if (st.edge.enabled && st.edge.onCharging) flashEdges(s.charging.color.toInt())
        if (st.island.enabled && st.island.showCharging) showTransient(IslandState.Charging(level))
    }

    // ------------------------------------------------------------------ calls

    private var telephonyCallback: Any? = null

    private fun listenToCalls() {
        if (telephonyCallback != null) return
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return
        val tm = getSystemService(TelephonyManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 31) {
            val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) { main.post { onCallState(state) } }
            }
            runCatching { tm.registerTelephonyCallback(mainExecutor, cb); telephonyCallback = cb }
        } else {
            @Suppress("DEPRECATION")
            val l = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) { onCallState(state) }
            }
            @Suppress("DEPRECATION")
            runCatching { tm.listen(l, PhoneStateListener.LISTEN_CALL_STATE); telephonyCallback = l }
        }
    }

    private fun stopCallListening() {
        val tm = getSystemService(TelephonyManager::class.java) ?: return
        val cb = telephonyCallback ?: return
        if (Build.VERSION.SDK_INT >= 31 && cb is TelephonyCallback) {
            runCatching { tm.unregisterTelephonyCallback(cb) }
        } else if (cb is PhoneStateListener) {
            @Suppress("DEPRECATION")
            runCatching { tm.listen(cb, PhoneStateListener.LISTEN_NONE) }
        }
        telephonyCallback = null
    }

    private fun onCallState(state: Int) {
        val st = s
        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                // The caller's name arrives through the dialer's notification, usually just after.
                if (SystemClock.uptimeMillis() - callerNameAt > 10_000) callerName = "Incoming call"
                callRinging = true
                if (st.caller.enabled) callerWindow.show()
                if (st.island.enabled && st.island.showCalls) islandCall = IslandState.Call(callerName)
            }
            TelephonyManager.CALL_STATE_OFFHOOK -> {
                callRinging = false
                callerWindow.hide()
                if (st.island.enabled && st.island.showCalls) islandCall = IslandState.Call(callerName)
            }
            else -> {
                callRinging = false
                callerWindow.hide()
                islandCall = null
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun answerCall() {
        if (checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
            @Suppress("DEPRECATION")
            runCatching { getSystemService(TelecomManager::class.java).acceptRingingCall() }
        }
        callerWindow.hide()
    }

    @SuppressLint("MissingPermission")
    private fun declineCall() {
        if (checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
            @Suppress("DEPRECATION")
            runCatching { getSystemService(TelecomManager::class.java).endCall() }
        }
        callerWindow.hide()
    }

    // ------------------------------------------------------------------ media

    private var media: MediaController? = null
    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshMedia()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refreshMedia()
        override fun onSessionDestroyed() { bindMedia(null) }
    }

    private fun listenToMedia() {
        if (sessionsListener != null || !NotificationWatcher.isEnabled(this)) return
        val msm = getSystemService(MediaSessionManager::class.java) ?: return
        val comp = NotificationWatcher.component(this)
        val l = MediaSessionManager.OnActiveSessionsChangedListener { list -> bindMedia(list?.firstOrNull()) }
        runCatching {
            msm.addOnActiveSessionsChangedListener(l, comp, main)
            sessionsListener = l
            bindMedia(msm.getActiveSessions(comp).firstOrNull())
        }
    }

    private fun stopMedia() {
        sessionsListener?.let { runCatching { getSystemService(MediaSessionManager::class.java).removeOnActiveSessionsChangedListener(it) } }
        sessionsListener = null
        bindMedia(null)
    }

    private fun bindMedia(c: MediaController?) {
        if (media?.sessionToken == c?.sessionToken) return
        media?.unregisterCallback(mediaCallback)
        media = c
        c?.registerCallback(mediaCallback, main)
        refreshMedia()
    }

    private var lastArt: Bitmap? = null
    private var lastArtColor = 0
    private var lastTrack = ""

    private fun refreshMedia() {
        val c = media
        val md = c?.metadata
        if (c == null || md == null || !s.island.showMedia) { islandBase = IslandState.Idle; islandExpanded = false; return }
        val art: Bitmap? = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        if (title.isBlank()) { islandBase = IslandState.Idle; return }
        // Every read of the metadata hands back a NEW Bitmap object for the same cover, and many
        // players report progress several times a second. Keep one bitmap per track, so the
        // island's state only changes when something visible changes (that was the flicker).
        val artist0 = md.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val track = title + "|" + artist0 + "|" + md.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        if (track != lastTrack || (lastArt == null && art != null)) {
            lastTrack = track
            lastArt = art
            lastArtColor = ColorTools.vividColor(art, 0)
        }
        val next = IslandState.Media(title, artist0, lastArt, playing, lastArtColor)
        if (next != islandBase) islandBase = next
    }

    // ------------------------------------------------------------------ gesture actions

    private var torchOn = false
    private var ringerBeforeFlip: Int? = null
    private var torchFromFlip = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { torchOn = enabled }
    }
    private val camera by lazy {
        getSystemService(CameraManager::class.java).also { it.registerTorchCallback(torchCallback, main) }
    }

    private fun perform(action: GestureAction) {
        if (action == GestureAction.NONE) return
        if (s.gestures.vibrate) {
            if (action == s.gestures.backTap) AuraHaptics.doubleTick(this) else AuraHaptics.tick(this)
        }
        when (action) {
            GestureAction.TORCH -> setTorch(!torchOn)
            GestureAction.SILENT -> toggleSilent()
            GestureAction.CAMERA -> runCatching {
                startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            GestureAction.PLAY_PAUSE -> {
                val audio = getSystemService(AudioManager::class.java)
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            }
            GestureAction.PANEL -> openPanel()
            GestureAction.SCREEN_EFFECT -> playScreenOn()
            GestureAction.NONE -> Unit
        }
        if (action == s.gestures.flip) {
            if (action == GestureAction.TORCH) torchFromFlip = true
        }
    }

    private fun undoFlip() {
        when (s.gestures.flip) {
            GestureAction.SILENT -> ringerBeforeFlip?.let { prev ->
                runCatching { getSystemService(AudioManager::class.java).ringerMode = prev }
                ringerBeforeFlip = null
            }
            GestureAction.TORCH -> if (torchFromFlip) { setTorch(false); torchFromFlip = false }
            else -> Unit
        }
    }

    private fun setTorch(on: Boolean) = runCatching {
        val id = camera.cameraIdList.firstOrNull {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return@runCatching
        camera.setTorchMode(id, on)
    }

    private fun toggleSilent() {
        val audio = getSystemService(AudioManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        // Going fully silent needs Do Not Disturb access; without it, vibrate is the quiet option.
        val quiet = if (nm.isNotificationPolicyAccessGranted) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_VIBRATE
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            ringerBeforeFlip = AudioManager.RINGER_MODE_NORMAL
            runCatching { audio.ringerMode = quiet }
        } else {
            ringerBeforeFlip = null
            runCatching { audio.ringerMode = AudioManager.RINGER_MODE_NORMAL }
        }
    }

    private fun buzz() {
        val v = getSystemService(Vibrator::class.java) ?: return
        v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
    }

    companion object {
        const val CHANNEL_ID = "aura_running"
        private const val NOTIF_ID = 7

        fun start(context: Context) {
            // Can be refused when the app is in the background on Android 12+; the app retries on next open.
            runCatching { ContextCompat.startForegroundService(context, Intent(context, AuraService::class.java)) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AuraService::class.java))
        }
    }
}
