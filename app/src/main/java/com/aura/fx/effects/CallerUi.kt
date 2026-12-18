package com.aura.fx.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.aura.fx.effects.fx.AuraShapes
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.ShapePainter
import com.aura.fx.effects.fx.rememberFrameTime
import com.aura.fx.effects.fx.rememberRoundedFont
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.CallerTheme
import kotlin.math.PI
import kotlin.math.sin

private val AcceptSeed = Color(0xFF146C2E)

/** Where the backdrop shapes sit, as fractions of the screen. */
private val Spots = listOf(0.15f to 0.12f, 0.9f to 0.3f, 0.05f to 0.62f, 0.85f to 0.82f, 0.45f to 0.97f)
private val DeclineBg = Color(0xFF93000A)   // M3 dark errorContainer
private val DeclineFg = Color(0xFFFFDAD6)   // M3 dark onErrorContainer

/**
 * Full-screen incoming call in Material 3 Expressive: flat tonal backdrops made of MaterialShapes
 * or waves, the caller's initial inside a morphing shape, and big shape-shifting answer buttons.
 * Buttons are optional so the preview can hide them.
 */
@Composable
fun CallerScreen(
    theme: CallerTheme,
    color: Color,
    name: String,
    modifier: Modifier = Modifier,
    onAccept: (() -> Unit)? = null,
    onDecline: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    scale: Float = 1f,
) {
    val t = rememberTones(color)
    val accept = rememberTones(AcceptSeed)
    val time = rememberFrameTime()
    val painter = remember { ShapePainter() }
    val wave = remember { Path() }
    val font = rememberRoundedFont(weight = 600)
    val backdrop = remember {
        listOf(MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Puffy, MaterialShapes.Flower)
    }

    Box(modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val tt = time.value
            when (theme) {
                CallerTheme.SHAPES -> {
                    drawRect(t.surface)
                    Spots.forEachIndexed { i, (x, y) ->
                        val c = when (i % 3) { 0 -> t.container; 1 -> t.container2; else -> t.track }
                        val drift = sin(tt * 0.4f + i) * 14.dp.toPx()
                        with(painter) {
                            drawPolygon(
                                backdrop[i], c, Offset(size.width * x + drift, size.height * y - drift),
                                size.width * (0.42f + 0.1f * (i % 2)), tt * (6f + i * 2f) * if (i % 2 == 0) 1 else -1,
                            )
                        }
                    }
                }
                CallerTheme.WAVES -> {
                    drawRect(t.surface)
                    for (i in 0 until 3) {
                        val c = when (i) { 0 -> t.track; 1 -> t.container2; else -> t.container }
                        val base = size.height * (0.56f + i * 0.09f)
                        val amp = (16 - i * 3).dp.toPx()
                        val lambda = size.width * (0.8f - i * 0.12f)
                        wave.rewind()
                        wave.moveTo(0f, base)
                        var x = 0f
                        while (x <= size.width + 8f) {
                            wave.lineTo(x, base + amp * sin(x / lambda * 2f * PI.toFloat() + tt * (0.8f + i * 0.35f) + i))
                            x += 8f
                        }
                        wave.lineTo(size.width, size.height); wave.lineTo(0f, size.height); wave.close()
                        drawPath(wave, c)
                    }
                }
                CallerTheme.PULSE -> {
                    val c = Offset(size.width / 2f, size.height * 0.3f)
                    for (i in 0 until 4) {
                        val p = ((tt * 0.45f) + i / 4f) % 1f
                        with(painter) {
                            drawPolygon(
                                MaterialShapes.Cookie12Sided, t.accent, c, size.width * (0.35f + 0.9f * p), p * 40f,
                                alpha = (1f - p) * 0.9f, style = Stroke(4.dp.toPx() * (1f - p) + 1f, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                CallerTheme.MINIMAL -> drawRect(t.surface)
            }
        }

        if (onClose != null) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 40.dp, end = 12.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = t.track, contentColor = t.onContainer),
            ) { Icon(Icons.Rounded.Close, "Show the normal call screen") }
        }

        Column(
            Modifier.fillMaxSize().padding(top = (110 * scale).dp, bottom = (72 * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size((132 * scale).dp), contentAlignment = Alignment.Center) {
                MorphingBlob(t.container, Modifier.fillMaxSize(), AuraShapes.Calm, holdMs = 900, degreesPerSecond = 20f)
                Text(
                    name.firstOrNull()?.uppercase() ?: "?",
                    style = TextStyle(fontFamily = font, fontSize = (54 * scale).sp),
                    color = t.onContainer,
                )
            }
            Spacer(Modifier.height((22 * scale).dp))
            Text(name, style = TextStyle(fontFamily = font, fontSize = (34 * scale).sp), color = t.onContainer)
            Spacer(Modifier.height((10 * scale).dp))
            Text(
                "Incoming call",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = (14 * scale).sp),
                color = t.onContainer,
                modifier = Modifier.clip(CircleShape).background(t.track).padding(horizontal = (14 * scale).dp, vertical = (6 * scale).dp),
            )
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                AnswerButton(Icons.Rounded.CallEnd, DeclineBg, DeclineFg, scale, onDecline, morphing = false)
                AnswerButton(Icons.Rounded.Call, accept.accent, accept.onAccent, scale, onAccept, morphing = true)
            }
        }
    }
}

/** A big round button; the answer button keeps morphing circle -> cookie -> circle to invite a tap. */
@Composable
private fun AnswerButton(
    icon: ImageVector, bg: Color, fg: Color, scale: Float, onClick: (() -> Unit)?, morphing: Boolean,
) {
    val time = rememberFrameTime()
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val painter = remember { ShapePainter() }
    // The morph is read only while drawing, so each frame redraws pixels without recomposing
    Box(
        Modifier
            .size((80 * scale).dp)
            .graphicsLayer {
                val s = if (morphing) 1f + 0.06f * (sin(time.value * 3.2f) * 0.5f + 0.5f) else 1f
                scaleX = s; scaleY = s
            }
            .drawBehind {
                if (morphing) {
                    val phase = sin(time.value * 3.2f) * 0.5f + 0.5f
                    with(painter) { drawMorph(morph, phase, bg, center, size.minDimension, time.value * 25f) }
                } else drawCircle(bg)
            }
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size((32 * scale).dp))
    }
}
