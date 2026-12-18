package com.aura.fx.effects

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aura.fx.effects.fx.AuraMotion
import com.aura.fx.effects.fx.PolygonShape
import com.aura.fx.effects.fx.Tones
import com.aura.fx.effects.fx.rememberFrameTime
import com.aura.fx.effects.fx.rememberRoundedFont
import com.aura.fx.effects.fx.rememberTones
import kotlin.math.PI
import kotlin.math.sin

sealed interface IslandState {
    data object Idle : IslandState
    /** [color] is the most vivid colour in the album art (0 when there's none). */
    data class Media(val title: String, val artist: String, val art: Bitmap?, val playing: Boolean, val color: Int = 0) : IslandState
    data class Charging(val level: Int) : IslandState
    data class Call(val name: String) : IslandState
    data class Note(val app: String, val title: String, val text: String, val color: Int) : IslandState
}

/** Calls are always green, as on every phone; the tones keep it soft (M3 green, tone 80). */
private val CallSeed = Color(0xFF146C2E)

/**
 * The pill around the camera, in Material 3 Expressive: black like the cutout, with tonal colour
 * only in its content. It squishes on a spring when what it shows changes and morphs between
 * compact and expanded. Album art sits in a slowly turning cookie shape (as on Pixel's media
 * player), music shows Material's squiggly wave, charging the official wavy ring, and a ringing
 * call Material's loading shapes.
 * [idleDiameterPx] matches the camera hole, so the resting island is invisible (black on black).
 */
@Composable
fun IslandContent(
    state: IslandState,
    expanded: Boolean,
    accent: Color,
    idleDiameterPx: Int,
    compactHeightPx: Int,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onPrev: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    val d = LocalDensity.current
    val idle: Dp = with(d) { idleDiameterPx.toDp() }
    val compactH: Dp = with(d) { compactHeightPx.toDp() }

    // Gestures read the latest callbacks, not the ones from the first frame
    val tap by rememberUpdatedState(onTap)
    val longPress by rememberUpdatedState(onLongPress)

    val tones = rememberTones(seedOf(state, accent))
    val corner by animateDpAsState(if (expanded) 36.dp else 50.dp, AuraMotion.bouncy(), label = "corner")

    // A short elastic squish whenever the island changes what it's showing
    val squish = remember { Animatable(1f) }
    LaunchedEffect(state::class, expanded) {
        squish.snapTo(0.92f)
        squish.animateTo(1f, AuraMotion.squish())
    }

    // While the island changes shape, its window is held at the largest size the animation can
    // reach. Otherwise the overlay window (wrap content) is resized on every frame and lags a
    // frame behind the pill, which shows as jumping and clipped edges.
    val kind = state::class to expanded
    var morphing by remember { mutableStateOf(false) }
    LaunchedEffect(kind) {
        morphing = true
        delay(900)
        morphing = false
    }

    Box(
        if (morphing) Modifier.size(width = 372.dp, height = 240.dp) else Modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = squish.value
                    scaleY = 1f + (1f - squish.value) * 0.5f
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .clip(RoundedCornerShape(corner))
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures(onTap = { tap() }, onLongPress = { longPress() }) },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = state to expanded,
                // Same kind of content (a new level, the next song, play/pause) updates in place;
                // only a change of kind (music -> call, compact -> expanded) plays the morph
                contentKey = { (s, exp) -> s::class to exp },
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 80)) + scaleIn(AuraMotion.bouncy(), initialScale = 0.9f))
                        .togetherWith(fadeOut(tween(100)))
                        .using(SizeTransform(clip = false) { _, _ -> AuraMotion.bouncy() })
                },
                label = "island",
            ) { (s, exp) ->
                when {
                    s is IslandState.Idle -> Spacer(Modifier.size(idle))
                    exp && s is IslandState.Media -> MediaExpanded(s, tones, onPrev, onPlayPause, onNext)
                    else -> CompactRow(s, tones, compactH, idle)
                }
            }
        }
    }
}

private fun seedOf(state: IslandState, accent: Color): Color = when (state) {
    is IslandState.Media -> if (state.color != 0) Color(state.color) else accent
    is IslandState.Call -> CallSeed
    is IslandState.Note -> if (state.color != 0) Color(state.color).copy(alpha = 1f) else accent
    is IslandState.Charging, IslandState.Idle -> accent
}

@Composable
private fun CompactRow(s: IslandState, t: Tones, h: Dp, camGap: Dp) {
    val font = rememberRoundedFont(weight = 650)
    val label = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
    Row(
        Modifier.height(h).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (s) {
            is IslandState.Media -> {
                Art(s.art, h - 8.dp, t, spinning = s.playing)
                Spacer(Modifier.width(camGap + 26.dp))
                Squiggle(t.accent, s.playing, Modifier.width(26.dp).height(h - 12.dp))
            }
            is IslandState.Charging -> {
                Box(Modifier.size(h - 8.dp), contentAlignment = Alignment.Center) {
                    CircularWavyProgressIndicator(
                        progress = { s.level / 100f },
                        modifier = Modifier.size(h - 8.dp),
                        color = t.accent,
                        trackColor = t.track,
                        stroke = Stroke(with(LocalDensity.current) { 2.5.dp.toPx() }, cap = StrokeCap.Round),
                        trackStroke = Stroke(with(LocalDensity.current) { 2.5.dp.toPx() }, cap = StrokeCap.Round),
                        gapSize = 2.dp,
                        amplitude = { 1f },
                        wavelength = 5.dp,
                        waveSpeed = 3.dp,
                    )
                    Icon(Icons.Rounded.Bolt, null, tint = t.accent, modifier = Modifier.size(12.dp))
                }
                Spacer(Modifier.width(camGap + 26.dp))
                RollingNumber(s.level, TextStyle(fontFamily = font, fontSize = 15.sp), t.accent)
            }
            is IslandState.Call -> {
                // Material's loading shapes: something is happening, waiting on you
                LoadingIndicator(Modifier.size(h - 4.dp), color = t.accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    s.name, style = label, color = t.onContainer, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 110.dp),
                )
                Spacer(Modifier.width(camGap + 12.dp))
                Box(
                    Modifier.size(h - 8.dp).clip(PolygonShape(MaterialShapes.Cookie9Sided)).background(t.container),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Call, null, tint = t.onContainer, modifier = Modifier.size(14.dp))
                }
            }
            is IslandState.Note -> {
                val time = rememberFrameTime()
                Box(
                    Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = time.value * 45f }
                        .clip(PolygonShape(MaterialShapes.Sunny))
                        .background(t.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    s.title.ifBlank { s.app }, style = label, color = t.onContainer, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 210.dp),
                )
            }
            IslandState.Idle -> Unit
        }
    }
}

@Composable
private fun MediaExpanded(s: IslandState.Media, t: Tones, onPrev: () -> Unit, onPlayPause: () -> Unit, onNext: () -> Unit) {
    Column(Modifier.width(340.dp).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Art(s.art, 60.dp, t, spinning = s.playing)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, color = t.onContainer, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.artist, color = t.onContainer.copy(alpha = 0.65f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        // Pixel's squiggly "now playing" line: it waves while playing and lies flat when paused
        Squiggle(t.accent, s.playing, Modifier.fillMaxWidth().height(16.dp), wavelength = 18.dp, track = t.track)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SideButton(Icons.Rounded.SkipPrevious, t, onPrev)
            PlayButton(s.playing, t, onPlayPause)
            SideButton(Icons.Rounded.SkipNext, t, onNext)
        }
    }
}

@Composable
private fun SideButton(icon: ImageVector, t: Tones, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(contentColor = t.onContainer),
    ) { Icon(icon, null, modifier = Modifier.size(28.dp)) }
}

/**
 * The play button morphs the Material 3 Expressive way: a circle while paused, stretching into a
 * squarer pill while playing, and squashing under your finger.
 */
@Composable
private fun PlayButton(playing: Boolean, t: Tones, onClick: () -> Unit) {
    val click by rememberUpdatedState(onClick)
    val width by animateDpAsState(if (playing) 76.dp else 60.dp, AuraMotion.bouncy(), label = "w")
    val corner by animateDpAsState(if (playing) 18.dp else 30.dp, AuraMotion.bouncy(), label = "c")
    val press = remember { Animatable(1f) }
    Box(
        Modifier
            .width(width)
            .height(60.dp)
            .graphicsLayer { scaleX = press.value; scaleY = 2f - press.value }
            .clip(RoundedCornerShape(corner))
            .background(t.accent)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        press.animateTo(0.88f, spring(0.5f, 900f))
                        tryAwaitRelease()
                        press.animateTo(1f, spring(0.4f, 500f))
                    },
                    onTap = { click() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = t.onAccent, modifier = Modifier.size(30.dp))
    }
}

/** Album art in Material's 9-sided cookie, turning slowly like a record while music plays. */
@Composable
private fun Art(art: Bitmap?, size: Dp, t: Tones, spinning: Boolean) {
    val time = rememberFrameTime()
    val speed by animateFloatAsState(if (spinning) 1f else 0f, tween(900), label = "spin")
    val angle = remember { floatArrayOf(0f, 0f) } // accumulated angle, last time
    val m = Modifier
        .size(size)
        .graphicsLayer {
            val now = time.value
            angle[0] += (now - angle[1]).coerceIn(0f, 0.1f) * 24f * speed
            angle[1] = now
            rotationZ = angle[0]
        }
        .clip(PolygonShape(MaterialShapes.Cookie9Sided))
    if (art != null) Image(art.asImageBitmap(), null, m, contentScale = ContentScale.Crop)
    else Box(m.background(t.container), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MusicNote, null, tint = t.onContainer, modifier = Modifier.size(size * 0.5f))
    }
}

/** Material's squiggly line: the wave springs in while playing and settles flat when paused. */
@Composable
private fun Squiggle(color: Color, playing: Boolean, modifier: Modifier, wavelength: Dp = 9.dp, track: Color? = null) {
    val time = rememberFrameTime()
    val amp by animateFloatAsState(if (playing) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 200f), label = "amp")
    val path = remember { Path() }
    Canvas(modifier) {
        val stroke = 3.dp.toPx()
        val a = (size.height / 2f - stroke) * amp
        val lambda = wavelength.toPx()
        val mid = size.height / 2f
        if (track != null) drawLine(track, androidx.compose.ui.geometry.Offset(0f, mid), androidx.compose.ui.geometry.Offset(size.width, mid), stroke, StrokeCap.Round)
        path.rewind()
        path.moveTo(stroke, mid)
        var x = stroke
        while (x <= size.width - stroke) {
            path.lineTo(x, mid + a * sin(x / lambda * 2f * PI.toFloat() - time.value * 7f))
            x += 2f
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
