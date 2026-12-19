package com.danrey.liquidos.engine.glassrenderer

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.RoundRect
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.design.theme.LocalLiquid
import com.danrey.liquidos.engine.material.GlassMaterial
import com.danrey.liquidos.engine.shader.GlassAgsl
import kotlinx.coroutines.launch

val LocalGlassQuality = compositionLocalOf { GlassQuality.LITE }
val LocalGlassClock = compositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }
val LocalGlassAnimated = compositionLocalOf { false }

/** AGSL-backed painter. Created only on Android 13+. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class AgslGlassPainter {
    private val shader = RuntimeShader(GlassAgsl.SRC)
    private val brush = object : ShaderBrush() {
        override fun createShader(size: Size): Shader = shader
    }

    fun draw(
        scope: DrawScope, radiusPx: Float, m: GlassMaterial, time: Float,
        touch: Offset, touchPower: Float, ultra: Boolean,
    ) {
        val s = scope.size
        shader.setFloatUniform("size", s.width, s.height)
        shader.setFloatUniform("radius", radiusPx)
        shader.setFloatUniform("tint", m.tint.red, m.tint.green, m.tint.blue, m.tintAlpha)
        shader.setFloatUniform("intensity", m.intensity * (0.4f + 0.6f * m.highlight))
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("touch", touch.x, touch.y)
        shader.setFloatUniform("touchPower", touchPower)
        shader.setFloatUniform("mode", if (ultra) 1f else 0f)
        scope.drawRect(brush)
    }
}

/**
 * Draws a Liquid Glass surface behind the content of this modifier.
 * ULTRA/BALANCED use the AGSL material on Android 13+; everything else (and LITE) uses the
 * Canvas fallback, so the visual language is the same on every device.
 */
fun Modifier.liquidGlass(
    radius: Dp = 28.dp,
    material: GlassMaterial? = null,
    touchReactive: Boolean = false,
): Modifier = composed {
    val liquid = LocalLiquid.current
    val m = material ?: liquid.surface
    val quality = LocalGlassQuality.current
    val clock = LocalGlassClock.current
    val animated = LocalGlassAnimated.current
    val useAgsl = quality != GlassQuality.LITE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val painter = remember(useAgsl) {
        if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AgslGlassPainter() else null
    }
    val power = remember { Animatable(0f) }
    var touch by remember { mutableStateOf(Offset(-10_000f, -10_000f)) }
    val scope = rememberCoroutineScope()

    val reactive = if (touchReactive && quality != GlassQuality.LITE) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                // Observe only (Initial pass, nothing consumed) so child buttons keep working.
                val down = awaitPointerEventObserve()
                touch = down
                scope.launch { power.animateTo(1f, spring(0.6f, 300f)) }
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull() ?: break
                    if (!c.pressed) break
                    touch = c.position
                }
                scope.launch { power.animateTo(0f, spring(1f, 120f)) }
            }
        }
    } else Modifier

    reactive.drawBehind {
        val r = radius.toPx()
        if (quality != GlassQuality.LITE) drawSoftShadow(r, liquid.isDark)
        val t = if (animated && quality == GlassQuality.ULTRA) clock.value else 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && painter != null) {
            painter.draw(this, r, m, t, touch, power.value, quality == GlassQuality.ULTRA)
        } else {
            drawCanvasGlass(r, m)
        }
    }
}

private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitPointerEventObserve(): Offset {
    while (true) {
        val ev = awaitPointerEvent(PointerEventPass.Initial)
        val c = ev.changes.firstOrNull { it.pressed }
        if (c != null) return c.position
    }
}

/** Soft outer shadow, drawn only outside the glass so it never muddies the translucent fill. */
private fun DrawScope.drawSoftShadow(r: Float, dark: Boolean) {
    val path = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
    val base = if (dark) 0.07f else 0.045f
    clipPath(path, ClipOp.Difference) {
        for (i in 1..5) {
            val g = i * 3.5f
            drawRoundRect(
                color = Color.Black.copy(alpha = base * (6 - i) / 5f),
                topLeft = Offset(-g, -g + 6f),
                size = Size(size.width + 2 * g, size.height + 2 * g),
                cornerRadius = CornerRadius(r + g),
            )
        }
    }
}

/** Canvas implementation of the same material: gradient fill, lit rim, top sheen. */
private fun DrawScope.drawCanvasGlass(r: Float, m: GlassMaterial) {
    val corner = CornerRadius(r)
    val h = m.highlight * (0.4f + 0.6f * m.intensity)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(m.tint.copy(alpha = (m.tintAlpha * 1.1f).coerceAtMost(1f)), m.tint.copy(alpha = m.tintAlpha * 0.8f))),
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f * h), Color.Transparent), endY = size.height * 0.5f),
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.60f * h), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.22f * h)),
            start = Offset.Zero, end = Offset(size.width, size.height),
        ),
        cornerRadius = corner,
        style = Stroke(width = 1.2.dp.toPx()),
    )
}

