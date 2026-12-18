package com.aura.fx.ui.store

import com.aura.fx.effects.fx.AuraShapes
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import com.aura.fx.effects.fx.MorphingBlob
import com.aura.fx.effects.fx.PolygonShape
import com.aura.fx.effects.fx.rememberTones
import androidx.compose.material3.MaterialShapes
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.fx.cloud.model.BuiltInLook
import com.aura.fx.cloud.model.BuiltInLooks
import com.aura.fx.cloud.viewmodel.CloudViewModel
import com.aura.fx.settings.datastore.SettingsDataStore
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.tokens.corners
import com.aura.fx.theme.tokens.spacing
import com.aura.fx.ui.components.GroupItem
import com.aura.fx.ui.components.HintText
import com.aura.fx.ui.components.SectionHeader
import com.aura.fx.ui.components.bottomBarInset
import com.aura.fx.ui.components.pressClickable
import com.aura.fx.ui.components.topBarInset

/**
 * Version 1: featured looks built into the app (offline), plus community looks read from
 * Firestore when the build has Firebase. Sharing and saved presets need sign-in, which is off
 * for now; that code stays in CloudViewModel / AuthViewModel, unused.
 */
@Composable
fun StoreScreen(
    effectsViewModel: EffectsViewModel,
    cloudViewModel: CloudViewModel,
) {
    val haptic = LocalHapticFeedback.current
    val store by cloudViewModel.store.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = MaterialTheme.spacing.m,
            end = MaterialTheme.spacing.m,
            top = topBarInset,
            bottom = bottomBarInset + MaterialTheme.spacing.m,
        ),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs),
    ) {
        item(key = "featured_h") { SectionHeader(icon = Icons.Rounded.Star, title = "Featured looks") }
        item(key = "featured") {
            // Material's official multi-browse carousel: big hero tile, smaller ones peeking
            val state = rememberCarouselState { BuiltInLooks.size }
            HorizontalMultiBrowseCarousel(
                state = state,
                preferredItemWidth = 200.dp,
                itemSpacing = MaterialTheme.spacing.s,
                modifier = Modifier.fillMaxWidth().height(260.dp),
            ) { i ->
                val look = BuiltInLooks[i]
                LookTile(
                    look,
                    Modifier.maskClip(RoundedCornerShape(MaterialTheme.corners.extraLarge)),
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    effectsViewModel.update(look.build)
                }
            }
        }
        item(key = "featured_hint") { HintText("Looks change colours and styles only. Which effects are on stays the same.") }

        // Shown only when the build has Firebase and someone has shared a look
        if (cloudViewModel.available && store.isNotEmpty()) {
            item(key = "community_h") { SectionHeader(icon = Icons.Rounded.Public, title = "Community") }
            val top = store.take(30)
            top.forEachIndexed { i, t ->
                item(key = "store_${t.id}") {
                    GroupItem(i, top.size) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LookDots(t.settingsJson)
                            Spacer(Modifier.width(MaterialTheme.spacing.sm))
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "by ${t.author} · ${t.downloads} uses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                cloudViewModel.apply(t.settingsJson, t.id)
                            }) { Icon(Icons.Rounded.Download, "Apply") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LookTile(look: BuiltInLook, modifier: Modifier, onApply: () -> Unit) {
    // A live sample of the look: its tonal family, with shapes that morph and turn
    val tones = rememberTones(Color(look.accent.toInt()), Color(look.second.toInt()))
    Box(
        modifier
            .fillMaxSize()
            .background(tones.surface)
            .pressClickable(onClick = onApply)
    ) {
        MorphingBlob(
            tones.container,
            Modifier.size(210.dp).align(Alignment.TopEnd).offset(x = 60.dp, y = (-30).dp),
            holdMs = 2200, degreesPerSecond = 10f,
        )
        MorphingBlob(
            tones.container2,
            Modifier.size(90.dp).align(Alignment.CenterStart).offset(x = (-24).dp, y = 10.dp),
            shapes = AuraShapes.Calm, holdMs = 1700, degreesPerSecond = -16f,
        )
        Box(Modifier.padding(18.dp).size(36.dp).clip(PolygonShape(MaterialShapes.Sunny)).background(tones.accent))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(look.name, style = MaterialTheme.typography.titleLarge, color = tones.onContainer, maxLines = 1)
            Text(
                look.blurb,
                style = MaterialTheme.typography.bodySmall,
                color = tones.onContainer.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Two dots in a look's main colours, read from its settings. */
@Composable
private fun LookDots(json: String) {
    val s = remember(json) { SettingsDataStore.decode(json) }
    val tones = rememberTones(Color((s?.charging?.color ?: 0L).toInt()), Color((s?.charging?.secondColor ?: 0L).toInt()))
    Box(Modifier.size(36.dp)) {
        Box(Modifier.size(26.dp).clip(PolygonShape(MaterialShapes.Cookie9Sided)).background(tones.accent))
        Box(Modifier.size(26.dp).align(Alignment.BottomEnd).clip(PolygonShape(MaterialShapes.Clover4Leaf)).background(tones.accent2))
    }
}
