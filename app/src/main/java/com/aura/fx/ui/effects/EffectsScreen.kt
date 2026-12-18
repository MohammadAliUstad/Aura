package com.aura.fx.ui.effects

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.aura.fx.effects.fx.AuraShapes
import com.aura.fx.effects.fx.MorphShape
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.PolygonShape
import com.aura.fx.effects.fx.rememberRoundedFont
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.tokens.corners
import com.aura.fx.theme.tokens.spacing
import com.aura.fx.ui.components.bottomBarInset
import com.aura.fx.ui.components.pressClickable
import com.aura.fx.ui.components.topBarInset
import com.aura.fx.ui.permissions.rememberResumeTick

@Composable
fun EffectsScreen(
    viewModel: EffectsViewModel,
    onOpen: (Feature) -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val running by viewModel.serviceRunning.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val tick = rememberResumeTick()
    val haptic = LocalHapticFeedback.current
    val onCount = Feature.entries.count { it.isOn(settings) == true }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MaterialTheme.spacing.m,
            end = MaterialTheme.spacing.m,
            top = topBarInset + MaterialTheme.spacing.s,
            bottom = bottomBarInset + MaterialTheme.spacing.m,
        ),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s),
    ) {
        item(span = { GridItemSpan(2) }) { HeroCard(onCount, running) }
        items(Feature.entries, key = { it.route }) { f ->
            val on = f.isOn(settings)
            val missing = remember(tick, on) { on == true && f.needs.any { !it.granted(ctx) } }
            FeatureCard(
                feature = f,
                on = on,
                missingAccess = missing,
                onClick = { onOpen(f) },
                onToggle = { v ->
                    haptic.performHapticFeedback(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    viewModel.update { f.set(it, v) }
                    // Switching on something that can't work yet: take them to it, where the access list is
                    if (v && f.needs.any { !it.granted(ctx) }) onOpen(f)
                },
            )
        }
    }
}

/** Which MaterialShape each effect's icon grows into when it's switched on. */
private fun shapeFor(f: Feature): RoundedPolygon = when (f) {
    Feature.CHARGING -> MaterialShapes.Cookie9Sided
    Feature.EDGE -> MaterialShapes.Square
    Feature.WALLPAPER -> MaterialShapes.Flower
    Feature.ISLAND -> MaterialShapes.Pill
    Feature.RING -> MaterialShapes.Cookie12Sided
    Feature.SCREEN_ON -> MaterialShapes.SoftBurst
    Feature.STANDBY -> MaterialShapes.Arch
    Feature.CALLER -> MaterialShapes.Clover4Leaf
    Feature.PANEL -> MaterialShapes.Slanted
    Feature.GESTURES -> MaterialShapes.Puffy
    Feature.WIDGET -> MaterialShapes.Sunny
}

/**
 * The summary card in Material 3 Expressive: a primary-container stage with big MaterialShapes
 * morphing behind a huge rounded count, and Material's loading shapes while effects are running.
 */
@Composable
private fun HeroCard(onCount: Int, running: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val font = rememberRoundedFont(weight = 800, width = 115f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(MaterialTheme.corners.extraLarge))
            .background(scheme.primaryContainer)
    ) {
        MorphingBlob(
            scheme.primary.copy(alpha = 0.22f),
            Modifier.size(230.dp).align(Alignment.CenterEnd).offset(x = 70.dp, y = 30.dp),
            holdMs = 2400, degreesPerSecond = 8f,
        )
        MorphingBlob(
            scheme.tertiary.copy(alpha = 0.35f),
            Modifier.size(84.dp).align(Alignment.TopEnd).offset(x = (-36).dp, y = 18.dp),
            shapes = AuraShapes.Calm, holdMs = 1800, degreesPerSecond = -20f,
        )
        Column(Modifier.align(Alignment.BottomStart).padding(MaterialTheme.spacing.l)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    onCount.toString(),
                    style = TextStyle(fontFamily = font, fontSize = 64.sp, lineHeight = 60.sp),
                    color = scheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(MaterialTheme.spacing.s))
                Text(
                    if (onCount == 1) "effect on" else "effects on",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onPrimaryContainer,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(MaterialTheme.spacing.s))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(scheme.surfaceContainerLowest.copy(alpha = 0.6f))
                    .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (running) {
                    LoadingIndicator(Modifier.size(24.dp), color = scheme.primary)
                } else {
                    Box(Modifier.padding(6.dp).size(12.dp).clip(PolygonShape(MaterialShapes.Cookie9Sided)).background(scheme.outline))
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    if (running) "Running in the background" else "Switch an effect on to start",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun FeatureCard(
    feature: Feature,
    on: Boolean?,
    missingAccess: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val active = on == true
    val container by animateColorAsState(
        if (active) scheme.secondaryContainer else scheme.surfaceContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "card",
    )
    val badge by animateColorAsState(
        if (active) scheme.primary else scheme.surfaceContainerHighest,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "badge",
    )
    val tint by animateColorAsState(
        if (active) scheme.onPrimary else scheme.onSurfaceVariant,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tint",
    )
    // Circle when off; springs (overshooting) into the effect's own shape, turning, when on.
    // Features without a switch always wear their shape.
    val morph = remember(feature) { Morph(MaterialShapes.Circle, shapeFor(feature)) }
    val p by animateFloatAsState(
        if (on != false) 1f else 0f, spring(dampingRatio = 0.4f, stiffness = 260f), label = "morph",
    )
    val shape = RoundedCornerShape(MaterialTheme.corners.large)
    Column(
        Modifier
            .pressClickable(shape = shape, onClick = onClick)
            .background(container, shape)
            .heightIn(min = 156.dp)
            .padding(MaterialTheme.spacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .graphicsLayer { rotationZ = p * 30f }
                    .clip(MorphShape(morph, p))
                    .background(badge),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    feature.icon, null, tint = tint,
                    modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = -p * 30f },
                )
            }
            Spacer(Modifier.weight(1f))
            if (on != null) {
                Switch(
                    checked = on,
                    onCheckedChange = onToggle,
                    thumbContent = if (on) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                    } else null,
                )
            }
        }
        Spacer(Modifier.weight(1f, fill = false).height(MaterialTheme.spacing.m))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(feature.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (missingAccess) {
                Spacer(Modifier.size(MaterialTheme.spacing.xs))
                Box(Modifier.size(10.dp).clip(PolygonShape(MaterialShapes.Sunny)).background(scheme.error))
            }
        }
        Text(
            feature.blurb,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
