package com.danrey.liquidos.design.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.data.datastore.ThemeMode
import com.danrey.liquidos.engine.glassrenderer.LocalGlassAnimated
import com.danrey.liquidos.engine.glassrenderer.LocalGlassClock
import com.danrey.liquidos.engine.glassrenderer.LocalGlassQuality
import com.danrey.liquidos.engine.material.GlassMaterial

@Immutable
class LiquidColors(
    val isDark: Boolean,
    val bg0: Color, val bg1: Color,
    val text: Color, val textDim: Color,
    val accent: Color, val ok: Color, val warn: Color, val danger: Color,
    val sheet: Color,
    val blobs: List<Color>,
    val surface: GlassMaterial,
    val strong: GlassMaterial,
    val selection: GlassMaterial,
)

private val DarkColors = LiquidColors(
    isDark = true,
    bg0 = Color(0xFF0E0F12), bg1 = Color(0xFF181A20),
    text = Color(0xFFF2F3F5), textDim = Color(0xFF9AA0AB),
    accent = Color(0xFF8AB4FF), ok = Color(0xFF6FD6A3), warn = Color(0xFFF2C46D), danger = Color(0xFFFF7B7B),
    sheet = Color(0xFF1A1C22),
    blobs = listOf(Color(0x593B6FD8), Color(0x407A5CFA), Color(0x2E21B5A6)),
    surface = GlassMaterial(Color(0xFFB9C4D6), 0.10f, 0.8f, 0.8f),
    strong = GlassMaterial(Color(0xFFC3CCDB), 0.16f, 0.9f, 0.9f),
    selection = GlassMaterial(Color(0xFF9DB8E8), 0.20f, 1f, 1f),
)

private val LightColors = LiquidColors(
    isDark = false,
    bg0 = Color(0xFFEEF0F4), bg1 = Color(0xFFDDE2EA),
    text = Color(0xFF14161A), textDim = Color(0xFF5E6573),
    accent = Color(0xFF2F6BE0), ok = Color(0xFF1E9E62), warn = Color(0xFFB27A12), danger = Color(0xFFD64545),
    sheet = Color(0xFFF4F6F9),
    blobs = listOf(Color(0x666A9BFF), Color(0x4DB59BFF), Color(0x4D6FD8C8)),
    surface = GlassMaterial(Color(0xFFFFFFFF), 0.50f, 0.9f, 0.7f),
    strong = GlassMaterial(Color(0xFFFFFFFF), 0.64f, 1f, 0.8f),
    selection = GlassMaterial(Color(0xFFFFFFFF), 0.78f, 1f, 0.9f),
)

val LocalLiquid = compositionLocalOf { DarkColors }

object LiquidType {
    private val f = FontFamily.SansSerif
    val display = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, letterSpacing = (-0.8).sp)
    val title = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, letterSpacing = (-0.3).sp)
    val body = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp)
    val bodyStrong = TextStyle(fontFamily = f, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    val caption = TextStyle(fontFamily = f, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp)
    val label = TextStyle(fontFamily = f, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, letterSpacing = 0.6.sp)
}

@Composable
fun resolveDark(mode: ThemeMode) = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun LiquidTheme(
    dark: Boolean,
    quality: GlassQuality,
    clock: State<Float>,
    animated: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) darkColorScheme(primary = colors.accent, onSurface = colors.text, surface = colors.sheet)
    else lightColorScheme(primary = colors.accent, onSurface = colors.text, surface = colors.sheet)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(
        LocalLiquid provides colors,
        LocalGlassQuality provides quality,
        LocalGlassClock provides clock,
        LocalGlassAnimated provides animated,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
