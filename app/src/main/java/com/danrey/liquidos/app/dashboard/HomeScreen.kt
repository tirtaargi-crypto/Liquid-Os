package com.danrey.liquidos.app.dashboard

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danrey.liquidos.MainViewModel
import com.danrey.liquidos.core.compatibility.CompatStatus
import com.danrey.liquidos.core.performance.PerformanceManager
import com.danrey.liquidos.core.sessionmanager.SessionState
import com.danrey.liquidos.design.components.GlassButton
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.LiquidMark
import com.danrey.liquidos.design.components.SectionLabel
import com.danrey.liquidos.design.components.StatusDot
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid

@Composable
fun HomeScreen(vm: MainViewModel, onApps: () -> Unit, onPermissions: () -> Unit) {
    val c = LocalLiquid.current
    val session by vm.session.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val perms by vm.permissions.collectAsStateWithLifecycle()
    val snap by vm.perfSnapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val activity by vm.activity.collectAsStateWithLifecycle()

    val running = session is SessionState.Running
    val installed = apps.associateBy { it.app.packageName }
    val selected = profiles.values.filter { it.enabled && installed.containsKey(it.packageName) }
    val supported = selected.count { installed[it.packageName]?.compat?.status == CompatStatus.SUPPORTED }
    val limited = selected.count { installed[it.packageName]?.compat?.status == CompatStatus.LIMITED }
    val blocked = apps.count { it.compat.status == CompatStatus.BLOCKED }
    val effective = PerformanceManager.resolve(settings?.quality, snap)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 120.dp),
    ) {
        item { Spacer(Modifier.statusBarsPadding()) }
        item {
            Row(Modifier.padding(top = 16.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                LiquidMark(46.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("LiquidOS", style = LiquidType.display, color = c.text)
                    Text("Hybrid Liquid Glass Engine", style = LiquidType.caption, color = c.textDim)
                }
            }
        }
        item {
            Spacer(Modifier.height(24.dp))
            GlassSurface(Modifier.fillMaxWidth(), radius = 32.dp, material = c.strong, touchReactive = true) {
                Column(Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(if (running) c.ok else c.textDim, 10.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(if (running) "Engine running" else "Engine stopped", style = LiquidType.title, color = c.text)
                    }
                    Spacer(Modifier.height(6.dp))
                    val line = when (val s = session) {
                        is SessionState.Running -> s.activeLabel?.let { "Glass active on $it" } ?: "Waiting for a selected app to open"
                        SessionState.Idle -> if (selected.isEmpty()) "Select apps to get started" else "Ready · ${selected.size} app(s) selected"
                    }
                    Text(line, style = LiquidType.body, color = c.textDim)
                    Spacer(Modifier.height(14.dp))
                    Text("Rendering  ${effective.name}", style = LiquidType.bodyStrong, color = c.text)
                    Text(
                        (if (snap.agsl) "AGSL shader" else "Canvas glass") + " · " + snap.capReason,
                        style = LiquidType.caption, color = c.textDim,
                    )
                    Spacer(Modifier.height(20.dp))
                    GlassButton(
                        text = if (running) "Stop engine" else "Start engine",
                        primary = !running,
                        onClick = {
                            if (running) vm.stopEngine() else when (vm.startEngine()) {
                                MainViewModel.StartResult.STARTED -> Unit
                                MainViewModel.StartResult.NEEDS_PERMISSIONS -> { vm.message("Grant the required permissions first"); onPermissions() }
                                MainViewModel.StartResult.NO_APPS -> { vm.message("Select at least one app first"); onApps() }
                            }
                        },
                    )
                }
            }
        }
        item {
            SectionLabel("Overview")
            GlassSurface(Modifier.fillMaxWidth(), radius = 28.dp) {
                Column(Modifier.padding(vertical = 18.dp, horizontal = 8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Stat("Selected", selected.size.toString(), Modifier.weight(1f))
                        Stat("Supported", supported.toString(), Modifier.weight(1f))
                        Stat("Limited", limited.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "$blocked of ${apps.size} installed apps are blocked and never overlaid.",
                        style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
        item {
            SectionLabel("Quick actions")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton("Choose apps", onApps, Modifier.weight(1f), subtitle = "${selected.size} selected")
                GlassButton(
                    "Permissions", onPermissions, Modifier.weight(1f),
                    subtitle = if (perms.allGranted) "All granted" else "${perms.missing} missing",
                )
            }
        }
        item { SectionLabel("Recent activity") }
        if (activity.isEmpty()) {
            item { Text("Nothing yet. Start the engine to see activity here.", style = LiquidType.body, color = c.textDim, modifier = Modifier.padding(start = 6.dp)) }
        } else {
            items(activity.take(6).size) { i ->
                val e = activity[i]
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(c.accent, 6.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(e.text, style = LiquidType.body, color = c.text, modifier = Modifier.weight(1f))
                    Text(
                        DateUtils.getRelativeTimeSpanString(e.timestamp, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString(),
                        style = LiquidType.caption, color = c.textDim,
                    )
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    val c = LocalLiquid.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = LiquidType.display, color = c.text)
        Text(label, style = LiquidType.caption, color = c.textDim)
    }
}
