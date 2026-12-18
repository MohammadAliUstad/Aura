package com.aura.fx.ui.permissions

import androidx.compose.runtime.Composable
import com.aura.fx.ui.components.DetailScaffold
import com.aura.fx.ui.components.HintText

/** Every access Aura can use, in one place. Each effect's screen lists just the ones it needs. */
@Composable
fun AccessScreen(onNavigateBack: () -> Unit) {
    DetailScaffold(
        title = "Permissions",
        subtitle = "Allow only what the effects you use need",
        onNavigateBack = onNavigateBack,
    ) {
        accessGroup(required = Perm.entries.toList(), title = "All access")
        item { HintText("Notification access only reads what's needed to light the edges and show music. Nothing is stored or sent anywhere.") }
    }
}
