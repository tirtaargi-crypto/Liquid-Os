package com.danrey.liquidos.app.appselector

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.danrey.liquidos.AppEntry
import com.danrey.liquidos.MainViewModel
import com.danrey.liquidos.core.appdetector.AppIconLoader
import com.danrey.liquidos.core.compatibility.CompatStatus
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.design.components.GlassSegmented
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.SectionLabel
import com.danrey.liquidos.design.components.StatusDot
import com.danrey.liquidos.design.theme.LiquidColors
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid
import com.danrey.liquidos.engine.material.GlassMaterial
import com.danrey.liquidos.engine.glassrenderer.liquidGlass

@Composable
private fun statusColor(s: CompatStatus, c: LiquidColors) = when (s) {
    CompatStatus.SUPPORTED -> c.ok
    CompatStatus.LIMITED -> c.warn
    CompatStatus.BLOCKED -> c.danger
}

private fun statusLabel(s: CompatStatus) = when (s) {
    CompatStatus.SUPPORTED -> "Supported"
    CompatStatus.LIMITED -> "Limited"
    CompatStatus.BLOCKED -> "Blocked"
}

@Composable
fun AppIcon(pkg: String, size: Dp) {
    val pm = LocalContext.current.packageManager
    val icon by produceState<ImageBitmap?>(AppIconLoader.cached(pkg), pkg) { value = AppIconLoader.load(pm, pkg) }
    val shape = RoundedCornerShape(size * 0.24f)
    val bmp = icon
    if (bmp != null) Image(bmp, null, Modifier.size(size).clip(shape))
    else Box(Modifier.size(size).clip(shape).background(LocalLiquid.current.textDim.copy(alpha = 0.2f)))
}

@Composable
fun AppsScreen(vm: MainViewModel) {
    val c = LocalLiquid.current
    val apps by vm.apps.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var sheetPkg by rememberSaveable { mutableStateOf<String?>(null) }

    val shown = remember(apps, profiles, query, filter) {
        apps.filter {
            (query.isBlank() || it.app.label.contains(query.trim(), ignoreCase = true)) &&
                (filter == 0 || profiles[it.app.packageName]?.enabled == true)
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp)) {
        Text("Apps", style = LiquidType.display, color = c.text, modifier = Modifier.padding(top = 28.dp, start = 4.dp))
        Spacer(Modifier.height(16.dp))
        GlassSurface(Modifier.fillMaxWidth().height(50.dp), radius = 25.dp) {
            Box(Modifier.fillMaxSize().padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text("Search apps", style = LiquidType.body, color = c.textDim)
                BasicTextField(
                    query, { query = it }, singleLine = true,
                    textStyle = LiquidType.body.copy(color = c.text),
                    cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassSegmented(listOf("All", "Selected"), filter, { filter = it })
        Spacer(Modifier.height(8.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = c.accent, strokeWidth = 2.dp) }
            shown.isEmpty() -> Box(Modifier.fillMaxSize().padding(bottom = 120.dp), Alignment.Center) {
                Text(if (filter == 1) "No apps selected yet." else "No apps match your search.", style = LiquidType.body, color = c.textDim)
            }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                items(shown, key = { it.app.packageName }) { entry ->
                    val p = profiles[entry.app.packageName]
                    AppRow(entry, p?.enabled == true,
                        onOpen = {
                            if (entry.compat.status == CompatStatus.BLOCKED) vm.message(entry.compat.reason)
                            else sheetPkg = entry.app.packageName
                        },
                        onToggle = { vm.toggleApp(entry, it) })
                }
            }
        }
    }

    val open = sheetPkg?.let { pkg -> apps.firstOrNull { it.app.packageName == pkg } }
    if (open != null) ProfileSheet(vm, open, profiles[open.app.packageName]) { sheetPkg = null }
}

@Composable
private fun AppRow(entry: AppEntry, enabled: Boolean, onOpen: () -> Unit, onToggle: (Boolean) -> Unit) {
    val c = LocalLiquid.current
    val blocked = entry.compat.status == CompatStatus.BLOCKED
    val row: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(entry.app.packageName, 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.app.label, style = LiquidType.bodyStrong, color = c.text, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(statusColor(entry.compat.status, c), 6.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(statusLabel(entry.compat.status) + if (enabled) " · Active" else "", style = LiquidType.caption, color = c.textDim)
                }
            }
            Switch(
                checked = enabled, onCheckedChange = onToggle, enabled = !blocked,
                colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White,
                    uncheckedTrackColor = c.textDim.copy(0.25f), uncheckedBorderColor = Color.Transparent, uncheckedThumbColor = Color.White),
            )
        }
    }
    val m = Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onOpen)
    if (enabled) GlassSurface(m, radius = 24.dp, material = c.surface) { row() } else Box(m) { row() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSheet(vm: MainViewModel, entry: AppEntry, saved: AppProfile?, onDismiss: () -> Unit) {
    val c = LocalLiquid.current
    val base = saved ?: AppProfile(entry.app.packageName)
    var draft by remember(entry.app.packageName, saved?.enabled) { mutableStateOf(base) }
    // keep non-slider changes (e.g. tint chosen elsewhere) in sync
    fun commit(p: AppProfile) { draft = p; if (saved != null) vm.updateProfile(p) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.sheet, contentColor = c.text) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 36.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(entry.app.packageName, 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(entry.app.label, style = LiquidType.title, color = c.text, maxLines = 1)
                    Text(statusLabel(entry.compat.status), style = LiquidType.caption, color = statusColor(entry.compat.status, c))
                }
                Switch(draft.enabled && saved?.enabled == true, { vm.toggleApp(entry, it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White))
            }
            Text(entry.compat.reason, style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(top = 10.dp))

            // Live preview of the exact material this profile produces.
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B4A8C), Color(0xFF7A5CFA), Color(0xFF21B5A6)))),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.fillMaxWidth(0.72f).height(54.dp)
                        .liquidGlass(27.dp, GlassMaterial.fromProfile(draft, Color(0xFFB9C4D6)), touchReactive = true),
                    contentAlignment = Alignment.Center,
                ) { Text("Preview", style = LiquidType.bodyStrong, color = Color.White) }
            }

            SectionLabel("Material")
            Slide("Glass intensity", draft.intensity, { draft = draft.copy(intensity = it) }) { commit(draft) }
            Slide("Transparency", draft.transparency, { draft = draft.copy(transparency = it) }) { commit(draft) }
            Slide("Blur (control dock)", draft.blur, { draft = draft.copy(blur = it) }) { commit(draft) }
            Text("Blur is real cross-window blur on Android 12+; other devices skip it.", style = LiquidType.caption, color = c.textDim)
            Slide("Highlight", draft.highlight, { draft = draft.copy(highlight = it) }) { commit(draft) }

            SectionLabel("Tint")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                SWATCHES.forEach { argb ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(Color(argb))
                            .clickable(role = Role.Button) { commit(draft.copy(tint = argb)) },
                    ) { if (draft.tint == argb) Box(Modifier.align(Alignment.Center).size(10.dp).background(Color.White, CircleShape)) }
                }
            }
            Text(
                "Match app icon", style = LiquidType.bodyStrong, color = c.accent,
                modifier = Modifier.padding(top = 12.dp).clickable(role = Role.Button) { vm.suggestTint(entry) { commit(draft.copy(tint = it)) } },
            )

            SectionLabel("Behaviour")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Animation", style = LiquidType.body, color = c.text, modifier = Modifier.weight(1f))
                Switch(draft.animation, { commit(draft.copy(animation = it)) },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White))
            }
            Spacer(Modifier.height(14.dp))
            Text("Rendering quality", style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(bottom = 8.dp))
            val opts = listOf("Auto", "Ultra", "Balanced", "Lite")
            val sel = when (draft.quality) { null -> 0; GlassQuality.ULTRA -> 1; GlassQuality.BALANCED -> 2; GlassQuality.LITE -> 3 }
            GlassSegmented(opts, sel, { commit(draft.copy(quality = listOf(null, GlassQuality.ULTRA, GlassQuality.BALANCED, GlassQuality.LITE)[it])) })
            if (saved == null) Text("Turn the app on to save these settings.", style = LiquidType.caption, color = c.textDim, modifier = Modifier.padding(top = 14.dp))
        }
    }
}

@Composable
private fun Slide(label: String, value: Float, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val c = LocalLiquid.current
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = LiquidType.body, color = c.text, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", style = LiquidType.caption, color = c.textDim)
    }
    Slider(
        value, onChange, onValueChangeFinished = onDone,
        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.accent.copy(alpha = 0.25f)),
    )
}

private val SWATCHES = listOf(0xFF8AB4FF, 0xFFB69CFF, 0xFF7FE0C8, 0xFFFFB86B, 0xFFFF8FA3, 0xFFE6E8EC).map { it.toInt() }
