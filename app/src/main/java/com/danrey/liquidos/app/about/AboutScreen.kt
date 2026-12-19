package com.danrey.liquidos.app.about

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danrey.liquidos.BuildConfig
import com.danrey.liquidos.design.components.LiquidMark
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalLiquid.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp)) {
        Text(
            "‹  Settings", style = LiquidType.bodyStrong, color = c.accent,
            modifier = Modifier.padding(top = 20.dp).clickable(role = Role.Button, onClick = onBack).padding(vertical = 8.dp, horizontal = 4.dp),
        )
        AnimatedVisibility(
            visible, enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 12 },
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 28.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LiquidMark(96.dp)
                Spacer(Modifier.height(20.dp))
                Text("LiquidOS", style = LiquidType.display, color = c.text)
                Text("Version ${BuildConfig.VERSION_NAME}", style = LiquidType.caption, color = c.textDim)
                Spacer(Modifier.height(32.dp))
                Row2("Developer", "DanRey")
                Row2("Platform", "Android")
                Row2("Engine", "LiquidOS Hybrid Engine")
                Spacer(Modifier.height(28.dp))
                Text(
                    "Platform transformasi visual Android independen yang menggunakan teknologi Liquid Glass.",
                    style = LiquidType.body, color = c.text, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(32.dp))
                Divider()
                Spacer(Modifier.height(16.dp))
                Text("© 2026 DanRey. All rights reserved.", style = LiquidType.caption, color = c.textDim, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Row2(k: String, v: String) {
    val c = LocalLiquid.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(k, style = LiquidType.body, color = c.textDim, modifier = Modifier.weight(1f))
        Text(v, style = LiquidType.bodyStrong, color = c.text)
    }
    Divider()
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(LocalLiquid.current.textDim.copy(alpha = 0.28f)))
}
