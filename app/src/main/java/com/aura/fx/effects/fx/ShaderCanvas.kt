package com.aura.fx.effects.fx

import android.graphics.RuntimeShader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.runtime.withFrameNanos

/**
 * Seconds since first composition, ticking once per display frame (60/90/120 Hz alike).
 * Read it only inside a draw lambda: then a new frame redraws without recomposing anything.
 */
@Composable
fun rememberFrameTime(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> time.floatValue = (now - start) / 1_000_000_000f }
        }
    }
    return time
}

/** One compiled shader per source, kept for the composable's lifetime. */
@Composable
fun rememberShader(source: String): RuntimeShader = remember(source) { RuntimeShader(ShaderLib.COMMON + source) }

/**
 * Fills the area with [shader]. [uniforms] sets per-frame values; iResolution and iTime are set
 * here. Nothing is allocated per frame: the shader and its brush are reused.
 */
@Composable
fun ShaderCanvas(
    shader: RuntimeShader,
    modifier: Modifier = Modifier,
    time: State<Float> = rememberFrameTime(),
    uniforms: DrawScope.(RuntimeShader) -> Unit = {},
) {
    val brush = remember(shader) { ShaderBrush(shader) }
    Canvas(modifier) {
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iTime", time.value)
        uniforms(shader)
        drawRect(brush)
    }
}
