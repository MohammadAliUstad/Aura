package com.aura.fx.navigation.screen

// Defines all available navigation routes in the application
sealed class AppScreen(val route: String) {
    data object Main : AppScreen("main")
    data object Appearance : AppScreen("appearance")
    data object Account : AppScreen("account")
    data object Access : AppScreen("access")

    /** One effect's settings; [ROUTE] takes the feature's route as its argument. */
    data object Feature : AppScreen("feature") {
        const val ARG = "id"
        const val ROUTE = "feature/{$ARG}"
        fun of(id: String) = "feature/$id"
    }
}
