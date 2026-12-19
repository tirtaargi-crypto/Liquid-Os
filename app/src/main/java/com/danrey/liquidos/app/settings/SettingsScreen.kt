package com.danrey.liquidos.app.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danrey.liquidos.MainViewModel
import com.danrey.liquidos.app.permissions.PermissionsSection
import com.danrey.liquidos.core.performance.PerformanceManager
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.data.datastore.ThemeMode
import com.danrey.liquidos.design.components.GlassButton
import com.danrey.liquidos.design.components.GlassSegmented
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.SectionLabel
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid

@Composable
fun SettingsScreen(vm: MainViewModel, onAbout: () -> Unit) {
    val c = LocalLiquid.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val perms by vm.permissions.collectAsStateWithLifecycle()
    val snap by vm.perfSnapshot.collectAsStateWithLifecycle()
    val s = settings ?: return
    var confirmClear by remember { mutableStateOf(false) }
    val effective = PerformanceManager.resolve(s.quality, snap)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 120.dp)) {
        item {
            Spacer(Modifier.statusBarsPadding())
            Text("Settings", style = LiquidType.display, color = c.text, modifier = Modifier.padding(top = 16.dp, start = 4.dp))
        }
        item {
            SectionLabel("Appearance")
            GlassSegmented(listOf("System", "Dark", "Light"), s.theme.ordinal, { vm.setTheme(ThemeMode.entries[it]) })
        }
        item {
            SectionLabel("Rendering quality")
            val opts = listOf("Auto", "Ultra", "Balanced", "Lite")
            val sel = when (s.quality) { null -> 0; GlassQuality.ULTRA -> 1; GlassQuality.BALANCED -> 2; GlassQuality.LITE -> 3 }
            GlassSegmented(opts, sel, { vm.setQuality(listOf(null, GlassQuality.ULTRA, GlassQuality.BALANCED, GlassQuality.LITE)[it]) })
            Text(
                "Using ${effective.name}. ${snap.capReason}." +
                    if (s.quality != null && effective != s.quality) " Your choice is lowered automatically for this device." else "",
                style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(start = 6.dp, top = 10.dp),
            )
        }
        item {
            SectionLabel("Animation")
            GlassSurface(Modifier.fillMaxWidth(), radius = 28.dp) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Animated glass", style = LiquidType.bodyStrong, color = c.text)
                        Text("Moving light and fades. Only runs while LiquidOS is on screen, and only on Ultra.", style = LiquidType.caption, color = c.textDim)
                    }
                    Switch(s.animations, { vm.setAnimations(it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White))
                }
            }
        }
        item {
            SectionLabel("Overlay permissions")
            PermissionsSection(perms) { vm.refreshSystemState() }
            Text(
                "LiquidOS cannot see inside other apps, so it cannot detect a login or payment screen inside a selected app. " +
                    "The overlay never takes touches, system dialogs and non-selected apps never get it, and Stop is always one tap away.",
                style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(start = 6.dp, top = 10.dp),
            )
        }
        item {
            SectionLabel("Privacy")
            GlassSurface(Modifier.fillMaxWidth(), radius = 28.dp) {
                Column(Modifier.padding(20.dp)) {
                    listOf(
                        "Everything is stored on this device only.",
                        "No network access: LiquidOS has no internet permission.",
                        "Your app list is never sent anywhere.",
                        "No screen recording and no reading of other apps' content.",
                    ).forEach { Text(it, style = LiquidType.body, color = c.text, modifier = Modifier.padding(bottom = 6.dp)) }
                    Spacer(Modifier.height(8.dp))
                    GlassButton("Clear profiles and activity", { confirmClear = true })
                }
            }
        }
        item {
            SectionLabel("Performance")
            GlassSurface(Modifier.fillMaxWidth(), radius = 28.dp) {
                Column(Modifier.padding(vertical = 10.dp)) {
                    Info("Android", "API ${snap.sdk}")
                    Info("Memory class", "${snap.memoryClassMb} MB" + if (snap.lowRam) " · low-RAM" else "")
                    Info("Battery saver", if (snap.powerSave) "On" else "Off")
                    Info("AGSL shaders", if (snap.agsl) "Available" else "Not available")
                    Info("Window blur", if (snap.windowBlur) "Available" else "Not available")
                    Info("Highest quality", snap.cap.name)
                    Info("Engine polling", "~1.2 s, paused when screen is off")
                }
            }
        }
        item {
            SectionLabel("About App")
            GlassSurface(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAbout), radius = 28.dp) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("LiquidOS ${com.danrey.liquidos.BuildConfig.VERSION_NAME}", style = LiquidType.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                    Text("›", style = LiquidType.title, color = c.textDim)
                }
            }
        }
    }

    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("Clear all data?") },
        text = { Text("This removes every app profile and the activity log. Theme and quality settings stay.") },
        confirmButton = { TextButton({ vm.clearData(); confirmClear = false }) { Text("Clear") } },
        dismissButton = { TextButton({ confirmClear = false }) { Text("Cancel") } },
    )
}

@Composable
private fun Info(k: String, v: String) {
    val c = LocalLiquid.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp)) {
        Text(k, style = LiquidType.body, color = c.textDim, modifier = Modifier.weight(1f))
        Text(v, style = LiquidType.body, color = c.text)
    }
}
