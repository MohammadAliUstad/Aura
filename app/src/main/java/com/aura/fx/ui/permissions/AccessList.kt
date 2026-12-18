package com.aura.fx.ui.permissions

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aura.fx.theme.tokens.spacing
import com.aura.fx.ui.components.GroupItem
import com.aura.fx.ui.components.SectionHeader

/** Bumps whenever the app comes back to the front, so access states are read again. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    return tick
}

/** A titled group of access rows. [optional] ones are marked as such. */
fun LazyListScope.accessGroup(required: List<Perm>, optional: List<Perm> = emptyList(), title: String = "Access") {
    val all = required + optional
    if (all.isEmpty()) return
    item { SectionHeader(icon = Icons.Rounded.Shield, title = title) }
    all.forEachIndexed { i, p ->
        item(key = "perm_${p.name}") { AccessRow(p, optional = p in optional, index = i, count = all.size) }
    }
}

@Composable
fun AccessRow(p: Perm, optional: Boolean, index: Int, count: Int) {
    val ctx = LocalContext.current
    val tick = rememberResumeTick()
    var localTick by remember { mutableIntStateOf(0) }
    // After one refusal, Android may stop showing its prompt; the next tap goes to the app's settings
    var refusedOnce by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        localTick++
        if (!ok) refusedOnce++
    }
    val granted = remember(tick, localTick) { p.granted(ctx) }

    GroupItem(index, count) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    p.title + if (optional) "  ·  optional" else "",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(p.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(MaterialTheme.spacing.sm))
            if (granted) {
                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            } else {
                FilledTonalButton(onClick = {
                    val r = p.runtime
                    if (r != null && refusedOnce == 0) launcher.launch(r)
                    else p.settingsIntent(ctx)?.let { runCatching { ctx.startActivity(it) } }
                }) { Text("Allow") }
            }
        }
    }
}
