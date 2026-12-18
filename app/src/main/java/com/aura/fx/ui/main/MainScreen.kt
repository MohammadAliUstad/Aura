package com.aura.fx.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.fx.cloud.viewmodel.CloudViewModel
import com.aura.fx.navigation.screen.BottomBarScreen
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.tokens.icons
import com.aura.fx.theme.tokens.spacing
import com.aura.fx.theme.viewmodel.ThemeViewModel
import com.aura.fx.ui.components.BottomNavBar
import com.aura.fx.ui.components.LocalBottomBarInset
import com.aura.fx.ui.components.LocalTopBarInset
import com.aura.fx.ui.components.ScrimTopAppBar
import com.aura.fx.ui.components.smoothBottomScrimBrush
import com.aura.fx.ui.effects.EffectsScreen
import com.aura.fx.ui.effects.Feature
import com.aura.fx.ui.settings.SettingsScreen
import com.aura.fx.ui.store.StoreScreen
import com.aura.fx.ui.util.rememberNavTransitions

/** The three tabs under Sessions' floating dock, with its transparent scrim top bar. */
@Composable
fun MainScreen(
    effectsViewModel: EffectsViewModel,
    cloudViewModel: CloudViewModel,
    themeViewModel: ThemeViewModel,
    onOpenFeature: (Feature) -> Unit,
    onAppearance: () -> Unit,
    onAccess: () -> Unit,
    onExit: () -> Unit,
) {
    var currentScreen by rememberSaveable(
        stateSaver = Saver(save = { it.route }, restore = { BottomBarScreen.fromRoute(it) })
    ) { mutableStateOf<BottomBarScreen>(BottomBarScreen.Effects) }
    val saveableStateHolder = rememberSaveableStateHolder()
    val items = BottomBarScreen.items

    BackHandler {
        if (currentScreen != BottomBarScreen.Effects) currentScreen = BottomBarScreen.Effects else onExit()
    }

    val snackbar = remember { SnackbarHostState() }
    val message by cloudViewModel.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); cloudViewModel.clearMessage() }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ScrimTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = currentScreen.icon,
                            contentDescription = null,
                            modifier = Modifier.size(MaterialTheme.icons.mediumLarge),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(MaterialTheme.spacing.s))
                        Text(
                            text = if (currentScreen == BottomBarScreen.Effects) "Aura" else stringResource(currentScreen.title),
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            BottomNavBar(items = items, currentScreen = currentScreen, onSelected = { currentScreen = it })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val transitions = rememberNavTransitions()
        // As in Sessions: pages run up under the transparent bar and down under the floating dock
        val bottomInset = innerPadding.calculateBottomPadding()
        CompositionLocalProvider(
            LocalTopBarInset provides innerPadding.calculateTopPadding(),
            LocalBottomBarInset provides bottomInset + DockContentGap
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        transitions.tabSwitch(forward = items.indexOf(targetState) > items.indexOf(initialState))
                    },
                    label = "TabSwitch"
                ) { screen ->
                    saveableStateHolder.SaveableStateProvider(screen.route) {
                        when (screen) {
                            BottomBarScreen.Effects -> EffectsScreen(viewModel = effectsViewModel, onOpen = onOpenFeature)
                            BottomBarScreen.Store -> StoreScreen(effectsViewModel = effectsViewModel, cloudViewModel = cloudViewModel)
                            BottomBarScreen.Settings -> SettingsScreen(
                                themeViewModel = themeViewModel,
                                onAppearance = onAppearance,
                                onAccess = onAccess,
                            )
                        }
                    }
                }

                // A soft fade into the background along the bottom, under the dock
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(bottomInset + BottomFadeExtra)
                        .background(smoothBottomScrimBrush(MaterialTheme.colorScheme.background, bottomAlpha = 0.95f))
                )
            }
        }
    }
}

/** Space left between the end of a page's content and the top of the nav dock. */
private val DockContentGap = 8.dp

/** How far the bottom fade reaches above the dock. */
private val BottomFadeExtra = 24.dp
