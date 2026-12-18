package com.aura.fx.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aura.fx.navigation.screen.BottomBarScreen

/** Height of the dock. */
private val DockHeight: Dp = 64.dp

/** Height of each tab's capsule inside the dock. */
private val TabHeight = 48.dp

/**
 * The floating pill dock from Sessions and Hajime: each tab is just its icon, and the selected
 * one grows into a filled capsule that also spells out its name. Sessions animates Lottie icons;
 * Aura uses Material icons with a small pop instead, so it needs no animation files.
 */
@Composable
fun BottomNavBar(
    items: List<BottomBarScreen>,
    currentScreen: BottomBarScreen,
    onSelected: (BottomBarScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.height(DockHeight),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                items.forEach { screen ->
                    DockTab(
                        screen = screen,
                        isSelected = screen == currentScreen,
                        onClick = { if (screen != currentScreen) onSelected(screen) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTab(
    screen: BottomBarScreen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val container by animateColorAsState(
        targetValue = if (isSelected) colors.primaryContainer else Color.Transparent,
        animationSpec = motion.fastEffectsSpec(),
        label = "dockTabContainer"
    )
    val content by animateColorAsState(
        targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "dockTabContent"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 12.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "dockTabPad"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "dockTabIcon"
    )
    val title = stringResource(screen.title)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(TabHeight)
            .clip(CircleShape)
            .background(container)
            // No ripple and no press scale: the capsule growing is the feedback
            .selectable(
                selected = isSelected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onClick()
                }
            )
            .padding(horizontal = horizontalPad)
    ) {
        Icon(
            imageVector = screen.icon,
            contentDescription = title,
            tint = content,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
        )
        // The name slides out beside the icon on the selected tab only
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(motion.fastEffectsSpec()) +
                expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.Start),
            exit = fadeOut(motion.fastEffectsSpec()) +
                shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.Start)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}
