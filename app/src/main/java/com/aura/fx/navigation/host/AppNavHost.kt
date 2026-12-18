package com.aura.fx.navigation.host

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.aura.fx.cloud.viewmodel.CloudViewModel
import com.aura.fx.navigation.screen.AppScreen
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.viewmodel.ThemeViewModel
import com.aura.fx.ui.appearance.AppearanceScreen
import com.aura.fx.ui.effects.Feature
import com.aura.fx.ui.feature.FeatureScreen
import com.aura.fx.ui.main.MainScreen
import com.aura.fx.ui.permissions.AccessScreen
import com.aura.fx.ui.util.rememberNavTransitions

/** Version 1 has no sign-in, so the app opens straight onto the tabs. */
@Composable
fun AppNavHost(
    navController: NavHostController,
    effectsViewModel: EffectsViewModel,
    cloudViewModel: CloudViewModel,
    themeViewModel: ThemeViewModel,
    onExit: () -> Unit,
) {
    val transitions = rememberNavTransitions()
    val back: () -> Unit = { navController.popBackStack() }

    NavHost(
        navController = navController,
        startDestination = AppScreen.Main.route,
        enterTransition = { transitions.enter() },
        exitTransition = { transitions.exit() },
        popEnterTransition = { transitions.popEnter() },
        popExitTransition = { transitions.popExit() }
    ) {
        composable(AppScreen.Main.route) {
            MainScreen(
                effectsViewModel = effectsViewModel,
                cloudViewModel = cloudViewModel,
                themeViewModel = themeViewModel,
                onOpenFeature = { navController.navigate(AppScreen.Feature.of(it.route)) { launchSingleTop = true } },
                onAppearance = { navController.navigate(AppScreen.Appearance.route) { launchSingleTop = true } },
                onAccess = { navController.navigate(AppScreen.Access.route) { launchSingleTop = true } },
                onExit = onExit,
            )
        }

        composable(
            route = AppScreen.Feature.ROUTE,
            arguments = listOf(navArgument(AppScreen.Feature.ARG) { type = NavType.StringType }),
        ) { entry ->
            val feature = Feature.fromRoute(entry.arguments?.getString(AppScreen.Feature.ARG)) ?: Feature.CHARGING
            FeatureScreen(feature = feature, viewModel = effectsViewModel, onNavigateBack = back)
        }

        composable(AppScreen.Appearance.route) {
            AppearanceScreen(onNavigateBack = back, themeViewModel = themeViewModel)
        }

        composable(AppScreen.Access.route) {
            AccessScreen(onNavigateBack = back)
        }
    }
}
