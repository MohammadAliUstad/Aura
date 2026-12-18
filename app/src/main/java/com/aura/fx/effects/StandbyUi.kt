package com.aura.fx.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.fx.effects.fx.ShapePainter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.aura.fx.effects.fx.AuraShapes
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberRoundedFont
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.settings.model.ClockStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The dim "standby" clock shown while charging, in the style of Pixel's expressive lock-screen
 * clocks: rounded Google Sans Flex numerals in tonal colours on black (cheap on OLED).
 */
@Composable
fun StandbyClock(
    style: ClockStyle,
    color: Color,
    level: Int,
    charging: Boolean,
    showBattery: Boolean,
    showDate: Boolean,
    burnInShift: Boolean,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    nightMode: Boolean = false,
) {
    val t = rememberTones(color)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    // Drift a few dp every minute so no pixel stays lit in one place.
    val minute = now / 60_000
    val dx = if (burnInShift) ((minute * 7) % 21 - 10).toInt() else 0
    val dy = if (burnInShift) ((minute * 13) % 31 - 15).toInt() else 0
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val hh = "%02d".format(cal.get(Calendar.HOUR_OF_DAY))
    val mm = "%02d".format(cal.get(Calendar.MINUTE))

    // Night: dim to a third, so a glance at 3 am doesn't wake you
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val night = nightMode && (hour >= 22 || hour < 7)
    val nightAlpha by animateFloatAsState(if (night) 0.35f else 1f, tween(2000), label = "night")
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.offset(dx.dp, dy.dp).graphicsLayer {
                alpha = nightAlpha
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (style) {
                ClockStyle.DIGITAL -> {
                    val font = rememberRoundedFont(weight = 380, width = 100f)
                    Text(
                        buildAnnotatedString {
                            append(hh)
                            withStyle(SpanStyle(color = t.accent)) { append(":") }
                            append(mm)
                        },
                        style = TextStyle(fontFamily = font, fontSize = (92 * scale).sp, letterSpacing = (-2).sp),
                        color = t.onContainer,
                    )
                }
                ClockStyle.MINIMAL -> {
                    // Pixel's big stacked clock: hours in the accent, minutes in the quieter tone
                    val font = rememberRoundedFont(weight = 800, width = 120f)
                    val st = TextStyle(fontFamily = font, fontSize = (124 * scale).sp, lineHeight = (112 * scale).sp, letterSpacing = (-4).sp)
                    Text(hh, style = st, color = t.accent)
                    Text(mm, style = st, color = t.onContainer.copy(alpha = 0.85f))
                }
                ClockStyle.ANALOG -> AnalogClock(now, t, Modifier.size((230 * scale).dp))
                ClockStyle.SHAPE -> {
                    // AOD-style: the time inside a slowly morphing MaterialShape
                    val font = rememberRoundedFont(weight = 700, width = 110f)
                    Box(Modifier.size((240 * scale).dp), contentAlignment = Alignment.Center) {
                        MorphingBlob(t.container, Modifier.fillMaxSize(), AuraShapes.Calm, holdMs = 6000, degreesPerSecond = 3f)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val st = TextStyle(fontFamily = font, fontSize = (64 * scale).sp, lineHeight = (60 * scale).sp)
                            Text(hh, style = st, color = t.onContainer)
                            Text(mm, style = st, color = t.accent)
                        }
                    }
                }
                ClockStyle.WAVY -> {
                    // The minute fills Material's wavy ring as the seconds go by
                    val font = rememberRoundedFont(weight = 500, width = 100f)
                    val sec = cal.get(Calendar.SECOND) / 60f
                    val stroke = with(LocalDensity.current) { (8 * scale).dp.toPx() }
                    Box(Modifier.size((250 * scale).dp), contentAlignment = Alignment.Center) {
                        CircularWavyProgressIndicator(
                            progress = { sec },
                            modifier = Modifier.fillMaxSize(),
                            color = t.accent,
                            trackColor = t.track,
                            stroke = Stroke(stroke, cap = StrokeCap.Round),
                            trackStroke = Stroke(stroke, cap = StrokeCap.Round),
                            gapSize = (6 * scale).dp,
                            amplitude = { 1f },
                            wavelength = (30 * scale).dp,
                            waveSpeed = (6 * scale).dp,
                        )
                        Text("$hh:$mm", style = TextStyle(fontFamily = font, fontSize = (58 * scale).sp), color = t.onContainer)
                    }
                }
            }
            if (showDate) {
                Spacer(Modifier.height((6 * scale).dp))
                Text(
                    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now)),
                    style = TextStyle(fontFamily = rememberRoundedFont(weight = 500), fontSize = (17 * scale).sp),
                    color = t.onContainer.copy(alpha = 0.75f),
                )
            }
            if (showBattery) {
                Spacer(Modifier.height((14 * scale).dp))
                BatteryChip(level, charging, t, scale)
            }
        }
    }
}

/** A small official wavy ring (waving only while charging) and the level. */
@Composable
private fun BatteryChip(level: Int, charging: Boolean, t: Tones, scale: Float) {
    val stroke = with(LocalDensity.current) { (3 * scale).dp.toPx() }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((8 * scale).dp)) {
        CircularWavyProgressIndicator(
            progress = { level / 100f },
            modifier = Modifier.size((22 * scale).dp),
            color = t.accent,
            trackColor = t.track,
            stroke = Stroke(stroke, cap = StrokeCap.Round),
            trackStroke = Stroke(stroke, cap = StrokeCap.Round),
            gapSize = (2 * scale).dp,
            amplitude = { if (charging) 1f else 0f },
            wavelength = (6 * scale).dp,
        )
        Text(
            "$level%",
            style = TextStyle(fontFamily = rememberRoundedFont(weight = 600), fontSize = (15 * scale).sp),
            color = t.onContainer.copy(alpha = 0.8f),
        )
    }
}

/** A cookie-shaped face with thick rounded hands, like Pixel's expressive analog clock. */
@Composable
private fun AnalogClock(now: Long, t: Tones, modifier: Modifier) {
    val painter = remember { ShapePainter() }
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val h = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f
    val m = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
    val s = cal.get(Calendar.SECOND).toFloat()
    Canvas(modifier) {
        val r = min(size.width, size.height) / 2f
        val c = center
        with(painter) { drawPolygon(MaterialShapes.Cookie12Sided, t.track, c, r * 2f, alpha = 0.55f) }
        fun hand(value: Float, perTurn: Float, len: Float, width: Float, col: Color) {
            val a = Math.toRadians(value / perTurn * 360.0 - 90).toFloat()
            drawLine(col, c, Offset(c.x + cos(a) * r * len, c.y + sin(a) * r * len), width, cap = StrokeCap.Round)
        }
        hand(h, 12f, 0.48f, r * 0.13f, t.accent)
        hand(m, 60f, 0.72f, r * 0.08f, t.onContainer)
        // The seconds are a dot travelling round the rim
        val a = Math.toRadians(s / 60f * 360.0 - 90).toFloat()
        drawCircle(t.accent2, r * 0.06f, Offset(c.x + cos(a) * r * 0.82f, c.y + sin(a) * r * 0.82f))
        drawCircle(t.container, r * 0.07f, c)
    }
}
