package com.aura.fx.navigation.screen

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.aura.fx.R

// Defines the main bottom navigation screens
sealed class BottomBarScreen(
    val route: String,
    @StringRes val title: Int,
    val icon: ImageVector,
) {
    data object Effects : BottomBarScreen("effects", R.string.nav_effects, Icons.Rounded.AutoAwesome)
    data object Store : BottomBarScreen("store", R.string.nav_store, Icons.Rounded.Storefront)
    data object Settings : BottomBarScreen("settings", R.string.nav_settings, Icons.Rounded.Settings)

    companion object {
        val items: List<BottomBarScreen> get() = listOf(Effects, Store, Settings)

        // Maps a string route to its corresponding screen object
        fun fromRoute(route: String): BottomBarScreen = when (route) {
            Store.route -> Store
            Settings.route -> Settings
            else -> Effects
        }
    }
}
