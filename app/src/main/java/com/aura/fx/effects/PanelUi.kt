package com.aura.fx.effects

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.PanelStyle

/** One slider in the panel. [value] 0..1; [onChange] fires while dragging. */
data class PanelSlider(val label: String, val glyph: String, val value: Float, val onChange: (Float) -> Unit)

private fun iconFor(glyph: String): ImageVector = when (glyph) {
    "♪" -> Icons.Rounded.MusicNote
    "🔔" -> Icons.Rounded.Notifications
    "⏰" -> Icons.Rounded.Alarm
    "☀" -> Icons.Rounded.LightMode
    else -> Icons.Rounded.Tune
}

/**
 * The custom volume / brightness panel, built like Material 3 Expressive's sliders: thick tracks
 * whose active part is split from the rest by a gap and a bar handle that narrows while you
 * drag, outer corners round and inner corners tight.
 */
@Composable
fun ControlPanel(style: PanelStyle, accent: Color, sliders: List<PanelSlider>, modifier: Modifier = Modifier) {
    val t = rememberTones(accent)
    val container = when (style) {
        PanelStyle.TONAL -> Modifier.clip(RoundedCornerShape(36.dp)).background(t.surface).padding(16.dp)
        PanelStyle.PILL -> Modifier.clip(CircleShape).background(t.surface).padding(horizontal = 14.dp, vertical = 26.dp)
        PanelStyle.FLOATING -> Modifier.padding(4.dp)
    }
    Row(modifier.then(container), horizontalArrangement = Arrangement.spacedBy(if (style == PanelStyle.FLOATING) 10.dp else 12.dp)) {
        sliders.forEach { VerticalSlider(it, style, t) }
    }
}

@Composable
private fun VerticalSlider(s: PanelSlider, style: PanelStyle, t: Tones, height: Dp = 230.dp) {
    var v by remember { mutableFloatStateOf(s.value) }
    var dragging by remember { mutableStateOf(false) }
    val change by rememberUpdatedState(s.onChange)
    val trackW = if (style == PanelStyle.PILL) 60.dp else 52.dp
    val handle by animateDpAsState(if (dragging) 2.dp else 4.dp, spring(0.5f, 800f), label = "handle")

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(trackW)
                .height(height)
                .then(
                    if (style == PanelStyle.FLOATING) Modifier.shadow(10.dp, RoundedCornerShape(trackW / 2), clip = false)
                    else Modifier
                )
                .pointerInput(Unit) {
                    fun set(y: Float) {
                        v = (1f - y / size.height).coerceIn(0f, 1f)
                        change(v)
                    }
                    detectDragGestures(
                        onDragStart = { dragging = true; set(it.y) },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { c, _ -> set(c.position.y) }
                }
                .pointerInput(Unit) { detectTapGestures { v = (1f - it.y / size.height).coerceIn(0f, 1f); change(v) } },
            contentAlignment = Alignment.BottomCenter,
        ) {
            val path = remember { Path() }
            Canvas(Modifier.fillMaxSize()) { drawSplitTrack(path, v, t, handle.toPx(), style) }
            Icon(
                iconFor(s.glyph), s.label,
                tint = if (v > 0.12f) t.onAccent else t.onContainer,
                modifier = Modifier.padding(bottom = 14.dp).size(22.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(s.label, style = MaterialTheme.typography.labelMedium, color = t.onContainer)
    }
}

/** Active part (bottom), a gap, a bar handle, another gap, then the inactive part (top). */
private fun DrawScope.drawSplitTrack(path: Path, v: Float, t: Tones, handleH: Float, style: PanelStyle) {
    val outer = size.width / 2f
    val inner = 4.dp.toPx()
    val gap = 6.dp.toPx()
    val y = size.height * (1f - v)
    val inactiveColor = if (style == PanelStyle.FLOATING) t.surface else t.track

    fun block(top: Float, bottom: Float, topR: Float, bottomR: Float, color: Color) {
        if (bottom - top < 1f) return
        val tr = topR.coerceAtMost((bottom - top) / 2f)
        val br = bottomR.coerceAtMost((bottom - top) / 2f)
        path.rewind()
        path.addRoundRect(
            RoundRect(
                0f, top, size.width, bottom,
                topLeftCornerRadius = CornerRadius(tr), topRightCornerRadius = CornerRadius(tr),
                bottomLeftCornerRadius = CornerRadius(br), bottomRightCornerRadius = CornerRadius(br),
            )
        )
        drawPath(path, color)
    }
    block(0f, y - gap - handleH / 2f, outer, inner, inactiveColor)
    block(y + gap + handleH / 2f, size.height, inner, outer, t.accent)
    // The handle: a bar across, a little wider than the track
    drawRoundRect(
        t.accent,
        topLeft = Offset(-3.dp.toPx(), y - handleH / 2f),
        size = Size(size.width + 6.dp.toPx(), handleH),
        cornerRadius = CornerRadius(handleH / 2f),
    )
}

/** Thin strip on the screen edge that opens the panel. */
@Composable
fun EdgeHandle(accent: Color, onOpen: () -> Unit) {
    val t = rememberTones(accent)
    Box(
        Modifier
            .width(14.dp)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectTapGestures { onOpen() }
            }
            .pointerInput(Unit) {
                detectDragGestures { _, drag -> if (kotlin.math.abs(drag.x) > 8f) onOpen() }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight(0.8f).clip(CircleShape).background(t.accent.copy(alpha = 0.7f)))
    }
}
