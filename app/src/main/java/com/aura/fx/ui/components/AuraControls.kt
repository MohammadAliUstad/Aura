package com.aura.fx.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.aura.fx.effects.fx.AuraPalettes
import com.aura.fx.effects.fx.MorphShape
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.rememberTones
import com.aura.fx.theme.tokens.corners
import com.aura.fx.theme.tokens.spacing

/**
 * The single colours offered wherever an effect colour can be picked. They're seeds: each is
 * turned into soft Material tones, so even a strong pick looks calm on screen. 0 = wallpaper.
 */
val EffectSwatches = listOf(
    0L, 0xFF6750A4, 0xFF7D5260, 0xFFB4235A, 0xFF9C4146, 0xFF8B5000, 0xFF6A5F00,
    0xFF4C662B, 0xFF006A60, 0xFF006874, 0xFF0061A4, 0xFF5B5F65, 0xFFFFFFFF,
)

/**
 * One block in a grouped list, styled like Sessions' settings items: surfaceContainer with large
 * outer corners and small inner ones ([itemShape]), so a run of them reads as one card.
 */
@Composable
fun GroupItem(index: Int, count: Int, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(itemShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = MaterialTheme.spacing.m + MaterialTheme.spacing.s, vertical = MaterialTheme.spacing.sm)
    ) { content() }
}

@Composable
private fun ItemLabel(title: String, value: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Choices as a Material 3 Expressive connected button group: toggle buttons that share a pill,
 * with the selected one morphing to fully round. Up to three fill the width; more scroll.
 */
@Composable
fun <T> ChoiceItem(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    index: Int,
    count: Int,
    onPick: (T) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val fill = options.size <= 3
    GroupItem(index, count) {
        Column {
            ItemLabel(title)
            Spacer(Modifier.height(MaterialTheme.spacing.s))
            Row(
                if (fill) Modifier.fillMaxWidth() else Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { i, o ->
                    val isSel = o == selected
                    ToggleButton(
                        checked = isSel,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onPick(o)
                        },
                        shapes = when (i) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ),
                        modifier = (if (fill) Modifier.weight(1f) else Modifier).semantics { role = Role.RadioButton },
                    ) {
                        if (isSel) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        }
                        Text(label(o), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * A colour as Pixel's "Wallpaper & style" shows one: a circle split into the tones it makes
 * (accent on top, partner and container below). Picked, it springs into a 9-sided cookie.
 */
@Composable
fun ToneSwatch(primary: Long, secondary: Long, selected: Boolean, diameter: Dp, onClick: () -> Unit) {
    val tones = rememberTones(Color(primary.toInt()), Color(if (secondary == primary) 0 else secondary.toInt()))
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }
    val p by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 300f), label = "swatch")
    Box(
        Modifier
            .size(diameter)
            .graphicsLayer { rotationZ = p * 40f }
            .pressClickable(shape = CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().clip(MorphShape(morph, p))) {
            drawRect(tones.accent, size = Size(size.width, size.height / 2f))
            drawRect(tones.accent2, topLeft = Offset(0f, size.height / 2f), size = Size(size.width / 2f, size.height / 2f))
            drawRect(tones.container, topLeft = Offset(size.width / 2f, size.height / 2f), size = Size(size.width / 2f, size.height / 2f))
        }
        when {
            selected -> Box(
                Modifier.size(diameter * 0.42f).graphicsLayer { rotationZ = -p * 40f; scaleX = p; scaleY = p }
                    .clip(CircleShape).background(tones.onAccent),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, null, tint = tones.accent, modifier = Modifier.size(diameter * 0.28f)) }
            primary == 0L -> Box(
                Modifier.size(diameter * 0.42f).clip(CircleShape).background(tones.onAccent.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Wallpaper, "Wallpaper colours", tint = tones.accent, modifier = Modifier.size(diameter * 0.26f)) }
        }
    }
}

/** One colour, from the swatch row. The first swatch follows the wallpaper. */
@Composable
fun ColorItem(title: String, selected: Long, index: Int, count: Int, onPick: (Long) -> Unit) {
    val haptic = LocalHapticFeedback.current
    GroupItem(index, count) {
        Column {
            ItemLabel(title, if (selected == 0L) "Wallpaper" else null)
            Spacer(Modifier.height(MaterialTheme.spacing.sm))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EffectSwatches.forEach { c ->
                    ToneSwatch(c, c, c == selected, 44.dp) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onPick(c)
                    }
                }
            }
        }
    }
}

/**
 * Colour families as tonal swatches. Picking one sets both colours, which is how most people
 * should choose; the single-colour rows stay for fine-tuning.
 */
@Composable
fun PaletteItem(
    title: String,
    primary: Long,
    secondary: Long,
    index: Int,
    count: Int,
    onPick: (Long, Long) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    GroupItem(index, count) {
        Column {
            ItemLabel(title, AuraPalettes.firstOrNull { it.primary == primary && it.secondary == secondary }?.name ?: "Custom")
            Spacer(Modifier.height(MaterialTheme.spacing.sm))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
            ) {
                AuraPalettes.forEach { p ->
                    val isSel = p.primary == primary && p.secondary == secondary
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ToneSwatch(p.primary, p.secondary, isSel, 56.dp) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onPick(p.primary, p.secondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            p.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** A slider that saves once on release, so settings aren't written dozens of times a second. */
@Composable
fun SliderItem(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    index: Int,
    count: Int,
    steps: Int = 0,
    onChange: (Float) -> Unit,
) {
    var v by remember(value) { mutableFloatStateOf(value) }
    GroupItem(index, count) {
        Column {
            ItemLabel(title, format(v))
            Slider(
                value = v,
                onValueChange = { v = it },
                onValueChangeFinished = { onChange(v) },
                valueRange = range,
                steps = steps,
            )
        }
    }
}

/**
 * A phone on a tonal stage for the live previews at the top of each effect: a big MaterialShape
 * turns slowly behind it, the way Pixel's own settings show off a feature.
 */
@Composable
fun PreviewCard(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MaterialTheme.corners.extraLarge))
            .background(scheme.surfaceContainerLow)
            .padding(vertical = MaterialTheme.spacing.l),
        contentAlignment = Alignment.Center,
    ) {
        MorphingBlob(
            scheme.primaryContainer.copy(alpha = 0.55f),
            Modifier.size(300.dp).offset(x = 90.dp, y = 40.dp),
            holdMs = 3000, degreesPerSecond = 6f,
        )
        MorphingBlob(
            scheme.tertiaryContainer.copy(alpha = 0.5f),
            Modifier.size(140.dp).align(Alignment.TopStart).offset(x = (-30).dp, y = (-20).dp),
            holdMs = 3600, degreesPerSecond = -9f,
        )
        Box(
            Modifier
                .width(196.dp)
                .aspectRatio(9f / 19.5f)
                .clip(RoundedCornerShape(34.dp))
                .background(scheme.surfaceContainerHighest)
                .padding(5.dp)
                .clip(RoundedCornerShape(29.dp))
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(29.dp)),
            content = content,
        )
    }
}

/**
 * The main action under a preview: a Material 3 Expressive button whose corners morph on press
 * (round at rest, squarer while held).
 */
@Composable
fun ActionButton(text: String, icon: ImageVector? = null, tonal: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = MaterialTheme.spacing.s), contentAlignment = Alignment.Center) {
        val content: @Composable () -> Unit = {
            if (icon != null) {
                Icon(icon, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            }
            Text(text)
        }
        if (tonal) FilledTonalButton(onClick = onClick, shapes = ButtonDefaults.shapes()) { content() }
        else Button(onClick = onClick, shapes = ButtonDefaults.shapes()) { content() }
    }
}

/** Small helper text under a group. */
@Composable
fun HintText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.m, vertical = MaterialTheme.spacing.xs),
    )
}
