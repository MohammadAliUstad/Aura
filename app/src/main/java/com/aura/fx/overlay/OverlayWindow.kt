package com.aura.fx.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import com.aura.fx.effects.fx.EffectTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** Compose needs a lifecycle and saved-state owner; a Service has neither, so overlays bring their own. */
private class OverlayOwner : SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

    init {
        controller.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun resume() { registry.currentState = Lifecycle.State.RESUMED }
    fun pause() { registry.currentState = Lifecycle.State.CREATED }
}

/**
 * One floating window drawn with Compose (TYPE_APPLICATION_OVERLAY, needs "Display over other apps").
 * [passThrough] windows never take touches; Android 12+ only lets touches through a full-screen
 * overlay when its alpha is at most 0.8, so those are capped there.
 */
class OverlayWindow(
    private val context: Context,
    val params: WindowManager.LayoutParams,
    content: @Composable () -> Unit,
) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val owner = OverlayOwner()
    val view = ComposeView(context).apply {
        setViewTreeLifecycleOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        // Every overlay draws inside the effect theme (wallpaper colours, expressive motion)
        setContent { EffectTheme(content) }
    }
    var isShowing = false
        private set

    fun show() {
        if (isShowing || !Settings.canDrawOverlays(context)) return
        runCatching {
            wm.addView(view, params)
            owner.resume()
            isShowing = true
        }
    }

    fun hide() {
        if (!isShowing) return
        runCatching { wm.removeViewImmediate(view) }
        owner.pause()
        isShowing = false
    }

    fun update() {
        if (isShowing) runCatching { wm.updateViewLayout(view, params) }
    }

    fun setTouchable(touchable: Boolean) {
        params.flags = if (touchable) params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        else params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        update()
    }

    companion object {
        fun params(
            width: Int = WindowManager.LayoutParams.MATCH_PARENT,
            height: Int = WindowManager.LayoutParams.MATCH_PARENT,
            passThrough: Boolean,
            focusable: Boolean = false,
            gravity: Int = Gravity.TOP or Gravity.START,
        ): WindowManager.LayoutParams {
            var flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            if (!focusable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            if (passThrough) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            else flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            return WindowManager.LayoutParams(
                width, height,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT,
            ).apply {
                this.gravity = gravity
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                if (passThrough && width == WindowManager.LayoutParams.MATCH_PARENT) alpha = 0.8f
            }
        }
    }
}
