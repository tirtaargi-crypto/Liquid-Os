package com.danrey.liquidos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.danrey.liquidos.app.about.AboutScreen
import com.danrey.liquidos.app.appselector.AppsScreen
import com.danrey.liquidos.app.dashboard.HomeScreen
import com.danrey.liquidos.app.settings.SettingsScreen
import com.danrey.liquidos.core.performance.PerformanceManager
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.LiquidBackdrop
import com.danrey.liquidos.design.navigation.FloatingNavBar
import com.danrey.liquidos.design.navigation.Tab
import com.danrey.liquidos.design.theme.LiquidTheme
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid
import com.danrey.liquidos.design.theme.resolveDark
import kotlinx.coroutines.delay

/** One shared frame clock for every animated glass surface; ticks only while the app is resumed. */
@Composable
private fun rememberGlassClock(active: Boolean): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val start = withFrameNanos { it }
            while (true) withFrameNanos { time.floatValue = (it - start) / 1_000_000_000f }
        }
    }
    return time
}

@Composable
fun LiquidApp(vm: MainViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snap by vm.perfSnapshot.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshSystemState() }

    val s = settings
    if (s == null) { Box(Modifier.fillMaxSize().background(Color(0xFF0E0F12))); return }

    val quality = PerformanceManager.resolve(s.quality, snap)
    val animated = s.animations && quality == GlassQuality.ULTRA
    val clock = rememberGlassClock(animated)

    LiquidTheme(resolveDark(s.theme), quality, clock, animated) {
        var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
        var showAbout by rememberSaveable { mutableStateOf(false) }
        var toast by remember { mutableStateOf<String?>(null) }
        BackHandler(showAbout) { showAbout = false }
        BackHandler(!showAbout && tab != Tab.HOME) { tab = Tab.HOME }
        LaunchedEffect(Unit) { vm.messages.collect { toast = it } }
        LaunchedEffect(toast) { if (toast != null) { delay(3200); toast = null } }

        Box(Modifier.fillMaxSize()) {
            LiquidBackdrop()
            AnimatedContent(
                targetState = tab to showAbout,
                transitionSpec = { (fadeIn(tween(240)) + scaleIn(tween(240), 0.98f)) togetherWith fadeOut(tween(120)) },
                label = "screens",
            ) { (t, about) ->
                when {
                    t == Tab.SETTINGS && about -> AboutScreen(onBack = { showAbout = false })
                    t == Tab.HOME -> HomeScreen(vm, onApps = { tab = Tab.APPS }, onPermissions = { tab = Tab.SETTINGS })
                    t == Tab.APPS -> AppsScreen(vm)
                    else -> SettingsScreen(vm, onAbout = { showAbout = true })
                }
            }
            if (!showAbout) {
                FloatingNavBar(
                    tab, { tab = it },
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 28.dp, vertical = 12.dp),
                )
            }
            AnimatedVisibility(
                toast != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 24.dp, end = 24.dp),
                enter = fadeIn() + slideInVertically { -it }, exit = fadeOut(),
            ) {
                val c = LocalLiquid.current
                GlassSurface(Modifier.fillMaxWidth(), radius = 22.dp, material = c.strong) {
                    Text(toast ?: "", style = LiquidType.body, color = c.text, modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp))
                }
            }
        }
    }
}
