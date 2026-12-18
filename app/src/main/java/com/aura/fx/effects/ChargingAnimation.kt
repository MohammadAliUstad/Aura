package com.aura.fx.effects

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.fx.effects.fx.AuraMotion
import com.aura.fx.effects.fx.AuraShapes
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.PolygonShape
import com.aura.fx.effects.fx.ShaderCanvas
import com.aura.fx.effects.fx.ShapePainter
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberFrameTime
import com.aura.fx.effects.fx.rememberRoundedFont
import com.aura.fx.effects.fx.rememberShader
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.ChargingStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private typealias Enter = Animatable<Float, AnimationVector1D>

/**
 * Full-screen charging animation in Material 3 Expressive: flat tonal colours from the wallpaper
 * (or the chosen seed), the official wavy progress indicators and loading shapes, and
 * MaterialShapes that morph and spin. Used by the real charging screen and the in-app preview,
 * so what you pick is exactly what you get.
 *
 * [level] 0..100. [playBurst] plays the plug-in entrance once when it first appears.
 */
@Composable
fun ChargingAnimation(
    style: ChargingStyle,
    level: Int,
    color: Color,
    second: Color,
    modifier: Modifier = Modifier,
    showText: Boolean = true,
    textScale: Float = 1f,
    subtitle: String? = null,
    playBurst: Boolean = true,
) {
    val tones = rememberTones(color, second)
    // The fill eases to a new level instead of jumping
    val smooth = animateFloatAsState(level.coerceIn(0, 100) / 100f, AuraMotion.smooth(), label = "level")

    // Plug-in: the hero element springs in from small and turned, overshooting a little
    val enter = remember(style) { Animatable(if (playBurst) 0f else 1f) }
    LaunchedEffect(style) {
        if (playBurst) enter.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 140f))
    }
    val status = subtitle ?: if (level >= 100) "Fully charged" else "Charging"

    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val w = maxWidth
        val k = w / 400.dp // 1 on a typical phone, smaller in the preview
        key(style) {
            when (style) {
                ChargingStyle.SHAPES -> ShapesStyle(tones, smooth, enter, w, k, level, status, showText, textScale)
                ChargingStyle.WAVE -> WaveStyle(tones, smooth, enter, k, level, status, showText, textScale)
                ChargingStyle.RING -> RingStyle(tones, smooth, enter, w, k, level, status, showText, textScale)
                ChargingStyle.LOADING -> LoadingStyle(tones, smooth, enter, w, k, level, status, showText, textScale)
                ChargingStyle.RIPPLE -> RippleStyle(tones, enter, k, level, status, showText, textScale)
            }
        }
        if (level >= 100) FullBurst(tones)
    }
}

/**
 * Reaching 100%: a one-off burst of MaterialShapes confetti from the centre, spinning out on an
 * expressive curve and fading as it falls.
 */
@Composable
private fun FullBurst(t: Tones) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(1800, easing = androidx.compose.animation.core.LinearEasing)) }
    val painter = remember { ShapePainter() }
    val shapes = remember {
        listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Pill, MaterialShapes.Heart)
    }
    if (p.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val v = p.value
        val e = AuraMotion.EmphasizedDecelerate.transform(v)
        val colours = listOf(t.accent, t.accent2, t.container, t.onContainer)
        for (i in 0 until 28) {
            val ang = i * 2.399963f // golden angle spreads them evenly
            val speed = 0.35f + (i % 5) * 0.09f
            val r = size.minDimension * speed * e
            val x = center.x + kotlin.math.cos(ang) * r
            val y = center.y + kotlin.math.sin(ang) * r + v * v * size.height * 0.25f
            with(painter) {
                drawPolygon(
                    shapes[i % shapes.size], colours[i % colours.size], Offset(x, y),
                    (14 + (i % 4) * 6).dp.toPx(), v * (300f + i * 20f), alpha = 1f - v,
                )
            }
        }
    }
}

private fun Modifier.popIn(enter: Enter) = graphicsLayer {
    val e = enter.value
    scaleX = 0.35f + 0.65f * e
    scaleY = 0.35f + 0.65f * e
    rotationZ = (1f - e) * -60f
    alpha = (e * 2f).coerceIn(0f, 1f)
}

// ---------------------------------------------------------------- Shape shift

/** A big MaterialShape that keeps morphing (cookie, clover, sunny...) inside the official wavy ring. */
@Composable
private fun ShapesStyle(
    t: Tones, level: State<Float>, enter: Enter, w: Dp, k: Float,
    pct: Int, status: String, showText: Boolean, textScale: Float,
) {
    val stroke = with(LocalDensity.current) { (9.dp * k).toPx() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(w * 0.84f).popIn(enter), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator(
                progress = { level.value },
                modifier = Modifier.fillMaxSize(),
                color = t.accent,
                trackColor = t.track,
                stroke = Stroke(stroke, cap = StrokeCap.Round),
                trackStroke = Stroke(stroke, cap = StrokeCap.Round),
                gapSize = 6.dp * k,
                amplitude = { 1f },
                wavelength = 34.dp * k,
                waveSpeed = 14.dp * k,
            )
            MorphingBlob(t.container, Modifier.size(w * 0.62f), AuraShapes.Cycle, holdMs = 1600, degreesPerSecond = 14f)
            if (showText) Percent(pct, t.onContainer, 76.sp * textScale)
        }
        if (showText) {
            Spacer(Modifier.height(28.dp * k))
            StatusPill(status, t, textScale)
        }
    }
}

// ---------------------------------------------------------------- Wave fill

/**
 * The screen fills like a glass of water: two flat tonal waves with a bright crest, and little
 * MaterialShapes rising through it like bubbles, turning as they go.
 */
@Composable
private fun WaveStyle(
    t: Tones, level: State<Float>, enter: Enter, k: Float,
    pct: Int, status: String, showText: Boolean, textScale: Float,
) {
    val time = rememberFrameTime()
    val painter = remember { ShapePainter() }
    val back = remember { Path() }
    val front = remember { Path() }
    val crest = remember { Path() }
    val bubbles = remember {
        listOf(MaterialShapes.Cookie6Sided, MaterialShapes.Circle, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny)
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val tt = time.value
            val lv = level.value.coerceIn(0.03f, 1f) * enter.value.coerceIn(0f, 1.15f)
            val surf = size.height * (1f - lv * 0.94f)
            val amp = 11.dp.toPx() * k
            val lambda = size.width * 0.62f
            val twoPi = 2f * PI.toFloat()

            fun wave(p: Path, phase: Float, a: Float, dy: Float, close: Boolean) {
                p.rewind()
                p.moveTo(0f, surf + dy + a * sin(phase))
                var x = 6f
                while (x <= size.width + 6f) {
                    p.lineTo(x, surf + dy + a * sin((x / lambda) * twoPi + phase))
                    x += 6f
                }
                if (close) {
                    p.lineTo(size.width, size.height); p.lineTo(0f, size.height); p.close()
                }
            }
            wave(back, -tt * 1.3f + 1.7f, amp * 0.8f, -7.dp.toPx() * k, true)
            wave(front, tt * 1.7f, amp, 0f, true)
            wave(crest, tt * 1.7f, amp, 0f, false)
            drawPath(back, t.container2)
            drawPath(front, t.container)
            drawPath(crest, t.accent, style = Stroke(4.dp.toPx() * k, cap = StrokeCap.Round))

            // Shape bubbles rise from the bottom, turning, and fade out under the surface
            for (i in 0 until 9) {
                val speed = 0.07f + (i % 4) * 0.025f
                val p = (tt * speed + i * 0.137f) % 1f
                val x = size.width * (0.08f + ((i * 0.618f) % 1f) * 0.84f) + sin(tt * 1.3f + i) * 10.dp.toPx() * k
                val y = size.height - (size.height - surf - 16.dp.toPx() * k).coerceAtLeast(0f) * p
                val fade = (1f - p) * (p * 6f).coerceAtMost(1f)
                with(painter) {
                    drawPolygon(
                        bubbles[i % bubbles.size], t.accent, Offset(x, y),
                        (10 + (i % 3) * 6).dp.toPx() * k, tt * (40f + i * 9f), alpha = 0.5f * fade,
                    )
                }
            }
        }
        if (showText) {
            Column(
                Modifier.align(Alignment.Center).offset(y = (-60).dp * k),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Percent(pct, t.onContainer, 92.sp * textScale)
                Spacer(Modifier.height(12.dp * k))
                StatusPill(status, t, textScale)
            }
        }
    }
}

// ---------------------------------------------------------------- Wavy ring

/** One bold, thick official wavy ring; a spinning sunny badge with the bolt above the number. */
@Composable
private fun RingStyle(
    t: Tones, level: State<Float>, enter: Enter, w: Dp, k: Float,
    pct: Int, status: String, showText: Boolean, textScale: Float,
) {
    val stroke = with(LocalDensity.current) { (18.dp * k).toPx() }
    val time = rememberFrameTime()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(w * 0.8f).popIn(enter), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator(
                progress = { level.value },
                modifier = Modifier.fillMaxSize(),
                color = t.accent,
                trackColor = t.track,
                stroke = Stroke(stroke, cap = StrokeCap.Round),
                trackStroke = Stroke(stroke, cap = StrokeCap.Round),
                gapSize = 10.dp * k,
                amplitude = { 1f },
                wavelength = 52.dp * k,
                waveSpeed = 20.dp * k,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(44.dp * k)
                        .graphicsLayer { rotationZ = time.value * 30f }
                        .clip(PolygonShape(MaterialShapes.Sunny))
                        .background(t.container2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Bolt, null, tint = t.accent2,
                        modifier = Modifier.size(24.dp * k).graphicsLayer { rotationZ = -time.value * 30f },
                    )
                }
                if (showText) Percent(pct, t.accent, 80.sp * textScale)
            }
        }
        if (showText) {
            Spacer(Modifier.height(28.dp * k))
            StatusPill(status, t, textScale)
        }
    }
}

// ---------------------------------------------------------------- Morphing (loading indicator)

/** Material's own contained loading indicator, blown up big, over an official wavy line. */
@Composable
private fun LoadingStyle(
    t: Tones, level: State<Float>, enter: Enter, w: Dp, k: Float,
    pct: Int, status: String, showText: Boolean, textScale: Float,
) {
    val lineStroke = with(LocalDensity.current) { (6.dp * k).toPx() }
    val target = w * 0.56f
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(target).popIn(enter), contentAlignment = Alignment.Center) {
            // Drawn at its native 48 dp and scaled, so its own proportions and motion stay intact
            ContainedLoadingIndicator(
                modifier = Modifier.graphicsLayer {
                    val s = target.toPx() / 48.dp.toPx()
                    scaleX = s; scaleY = s
                },
                containerColor = t.container,
                indicatorColor = t.accent,
                containerShape = PolygonShape(MaterialShapes.Cookie12Sided),
                polygons = AuraShapes.Cycle,
            )
        }
        if (showText) {
            Spacer(Modifier.height(24.dp * k))
            Percent(pct, t.onContainer, 72.sp * textScale)
        }
        Spacer(Modifier.height(12.dp * k))
        LinearWavyProgressIndicator(
            progress = { level.value },
            modifier = Modifier.width(w * 0.66f).height(18.dp * k),
            color = t.accent,
            trackColor = t.track,
            stroke = Stroke(lineStroke, cap = StrokeCap.Round),
            trackStroke = Stroke(lineStroke, cap = StrokeCap.Round),
            amplitude = { 1f },
            wavelength = 28.dp * k,
            waveSpeed = 16.dp * k,
        )
        if (showText) {
            Spacer(Modifier.height(20.dp * k))
            StatusPill(status, t, textScale)
        }
    }
}

// ---------------------------------------------------------------- Sparkle ripple

/**
 * Like Pixel's own charging ripple: a soft ring of twinkling grain rolls up from the charging
 * port. The only shader left; everything else is shapes and official components.
 */
private const val SPARKLE = """
uniform float2 iResolution;
uniform float iTime;
uniform float enter;
layout(color) uniform half4 c1;
layout(color) uniform half4 c2;

half4 main(float2 fc) {
    float2 origin = float2(iResolution.x * 0.5, iResolution.y * 1.02);
    float maxR = length(iResolution) * 1.1;
    float d = length(fc - origin);
    float3 col = float3(0.0);
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        float p = fract(iTime / 3.4 + fi * 0.5);
        float e = 1.0 - pow(1.0 - p, 3.0);
        float R = e * maxR;
        float w = mix(30.0, 260.0, e);
        float band = smoothstep(w, 0.0, abs(d - R));
        float inside = step(d, R) * 0.07;
        // Grain that twinkles: a fresh random pattern 14 times a second
        float h = hash21(floor(fc / 2.5) + floor(iTime * 14.0) * 7.13 + fi * 31.0);
        float sparkle = smoothstep(0.86, 1.0, h);
        float a = (band * (0.18 + 1.1 * sparkle) + inside) * (1.0 - p) * enter;
        col += mix(lin(c1), lin(c2), fi) * a;
    }
    return half4(outColor(col, fc), 1.0);
}
"""

@Composable
private fun RippleStyle(
    t: Tones, enter: Enter, k: Float,
    pct: Int, status: String, showText: Boolean, textScale: Float,
) {
    val shader = rememberShader(SPARKLE)
    val c1 = t.accent.toArgb()
    val c2 = t.accent2.toArgb()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ShaderCanvas(shader, Modifier.fillMaxSize()) { s ->
            s.setFloatUniform("enter", enter.value.coerceIn(0f, 1f))
            s.setColorUniform("c1", c1)
            s.setColorUniform("c2", c2)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.popIn(enter)) {
            MorphingBlob(t.container, Modifier.size(56.dp * k), AuraShapes.Calm, holdMs = 1200, degreesPerSecond = 40f)
            if (showText) {
                Spacer(Modifier.height(10.dp * k))
                Percent(pct, t.onContainer, 84.sp * textScale)
                Spacer(Modifier.height(16.dp * k))
                StatusPill(status, t, textScale)
            }
        }
    }
}

// ---------------------------------------------------------------- readout pieces

/** The level in rounded Google Sans Flex, digits rolling like an odometer. */
@Composable
private fun Percent(value: Int, color: Color, size: TextUnit) {
    val font = rememberRoundedFont(weight = 760, width = 112f)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(160)
        enter.animateTo(1f, tween(AuraMotion.ENTER_MS, easing = AuraMotion.EmphasizedDecelerate))
    }
    Box(Modifier.graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 20.dp.toPx() }) {
        RollingNumber(
            value = value,
            style = TextStyle(fontFamily = font, fontSize = size, letterSpacing = (-2).sp, fontFeatureSettings = "tnum"),
            color = color,
        )
    }
}

/** "Charging · Full in 42 min" in a tonal pill with the bolt, like a Pixel status chip. */
@Composable
private fun StatusPill(text: String, t: Tones, scale: Float) {
    val s = scale.coerceAtLeast(0.6f)
    Row(
        Modifier
            .clip(CircleShape)
            .background(t.track)
            .padding(horizontal = 14.dp * s, vertical = 8.dp * s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp * s),
    ) {
        Icon(Icons.Rounded.Bolt, null, tint = t.accent, modifier = Modifier.size(18.dp * s))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp * s), color = t.onContainer)
    }
}

/**
 * A number whose digits roll like an odometer: each digit slides on a bouncy spring as it
 * changes, and unchanged digits stay still.
 */
@Composable
fun RollingNumber(value: Int, style: TextStyle, color: Color, suffix: String = "%") {
    val text = value.toString()
    Row(verticalAlignment = Alignment.Bottom) {
        text.forEachIndexed { index, ch ->
            // Keyed by position from the right, so "99" -> "100" rolls the right digits
            key(text.length - index) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val up = targetState > initialState
                        (slideInVertically(AuraMotion.bouncy()) { if (up) it else -it } + fadeIn(tween(220)))
                            .togetherWith(slideOutVertically(AuraMotion.bouncy()) { if (up) -it else it } + fadeOut(tween(160)))
                            .using(SizeTransform(clip = true))
                    },
                    label = "digit",
                ) { c -> Text(c.toString(), style = style, color = color) }
            }
        }
        if (suffix.isNotEmpty()) {
            Text(
                suffix,
                style = style.copy(fontSize = style.fontSize * 0.42f, letterSpacing = 0.sp),
                color = color.copy(alpha = 0.75f),
                modifier = Modifier.padding(bottom = (style.fontSize.value * 0.16f).dp, start = 2.dp),
            )
        }
    }
}
