package com.danrey.liquidos.design.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.danrey.liquidos.core.profilemanager.GlassQuality
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid
import com.danrey.liquidos.engine.glassrenderer.LocalGlassAnimated
import com.danrey.liquidos.engine.glassrenderer.LocalGlassClock
import com.danrey.liquidos.engine.glassrenderer.LocalGlassQuality
import com.danrey.liquidos.engine.glassrenderer.liquidGlass
import com.danrey.liquidos.engine.material.GlassMaterial
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    material: GlassMaterial? = null,
    touchReactive: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.liquidGlass(radius, material, touchReactive), content = content)
}

/** Soft ambient light behind everything. Gives the glass something to sit on. */
@Composable
fun LiquidBackdrop() {
    val c = LocalLiquid.current
    val q = LocalGlassQuality.current
    val clock = LocalGlassClock.current
    val animated = LocalGlassAnimated.current && q == GlassQuality.ULTRA
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.bg0, c.bg1)))) {
        Blob(c.blobs[0], Alignment.TopStart, 360.dp, -90.dp, -70.dp, 0f, q, animated, clock)
        Blob(c.blobs[1], Alignment.CenterEnd, 320.dp, 110.dp, 40.dp, 2f, q, animated, clock)
        Blob(c.blobs[2], Alignment.BottomStart, 340.dp, -100.dp, 80.dp, 4f, q, animated, clock)
    }
}

@Composable
private fun BoxScope.Blob(
    color: Color, align: Alignment, size: Dp, dx: Dp, dy: Dp, phase: Float,
    q: GlassQuality, animated: Boolean, clock: State<Float>,
) {
    val blurred = q != GlassQuality.LITE && Build.VERSION.SDK_INT >= 31
    var m = Modifier.align(align).offset(dx, dy).graphicsLayer {
        if (animated) {
            translationX = sin(clock.value * 0.25f + phase) * 40f
            translationY = cos(clock.value * 0.21f + phase) * 30f
        }
    }.size(size)
    m = if (blurred) m.blur(if (q == GlassQuality.ULTRA) 70.dp else 50.dp, BlurredEdgeTreatment.Unbounded).background(color, CircleShape)
    else m.background(Brush.radialGradient(listOf(color, Color.Transparent)), CircleShape)
    Box(m)
}

@Composable
fun GlassButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = false, enabled: Boolean = true, subtitle: String? = null,
) {
    val c = LocalLiquid.current
    val scale = remember { Animatable(1f) }
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    LaunchedEffect(pressed) { scale.animateTo(if (pressed) 0.97f else 1f, spring(0.55f, Spring.StiffnessMedium)) }
    GlassSurface(
        modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = if (enabled) 1f else 0.45f }
            .clickable(src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        radius = 22.dp,
        material = if (primary) c.selection.copy(tint = c.accent, tintAlpha = if (c.isDark) 0.42f else 0.55f) else c.strong,
        touchReactive = true,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = LiquidType.bodyStrong, color = if (primary && !c.isDark) Color.White else c.text, textAlign = TextAlign.Center)
            if (subtitle != null) Text(subtitle, style = LiquidType.caption, color = if (primary && !c.isDark) Color.White.copy(0.8f) else c.textDim)
        }
    }
}

@Composable
fun GlassSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalLiquid.current
    GlassSurface(modifier.fillMaxWidth().height(46.dp), radius = 23.dp) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
            val itemW = maxWidth / options.size
            val itemPx = with(LocalDensity.current) { itemW.toPx() }
            val x = remember { Animatable(selected * itemPx) }
            LaunchedEffect(selected, itemPx) { x.animateTo(selected * itemPx, spring(0.75f, 420f)) }
            Box(Modifier.offset { IntOffset(x.value.roundToInt(), 0) }.width(itemW).fillMaxHeight().liquidGlass(19.dp, c.selection))
            Row(Modifier.fillMaxSize()) {
                options.forEachIndexed { i, label ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().selectable(
                            selected = i == selected, interactionSource = remember { MutableInteractionSource() },
                            indication = null, role = Role.Tab, onClick = { onSelect(i) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, style = LiquidType.bodyStrong.copy(fontSize = 13.5.sp), color = if (i == selected) c.text else c.textDim)
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = LiquidType.label, color = LocalLiquid.current.textDim, modifier = modifier.padding(start = 6.dp, bottom = 8.dp, top = 22.dp))
}

@Composable
fun StatusDot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).background(color, CircleShape))
}

/** LiquidOS mark: a glass droplet on graphite. Drawn, not an image, so it scales cleanly. */
@Composable
fun LiquidMark(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF23262E), Color(0xFF0E0F12)), Offset.Zero, Offset(w, w)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.26f),
        )
        val drop = Path().apply {
            moveTo(w * .5f, w * .14f)
            cubicTo(w * .5f, w * .14f, w * .80f, w * .46f, w * .80f, w * .62f)
            cubicTo(w * .80f, w * .80f, w * .66f, w * .88f, w * .5f, w * .88f)
            cubicTo(w * .34f, w * .88f, w * .20f, w * .80f, w * .20f, w * .62f)
            cubicTo(w * .20f, w * .46f, w * .5f, w * .14f, w * .5f, w * .14f)
            close()
        }
        drawPath(drop, Brush.verticalGradient(listOf(Color(0xFFB8D2FF), Color(0xFF5E8FE8)), startY = w * .14f, endY = w * .88f), alpha = 0.95f)
        drawPath(drop, Color.White.copy(alpha = 0.5f), style = Stroke(w * 0.012f))
        val shine = Path().apply {
            moveTo(w * .36f, w * .60f)
            cubicTo(w * .36f, w * .52f, w * .42f, w * .45f, w * .47f, w * .40f)
            cubicTo(w * .44f, w * .50f, w * .45f, w * .60f, w * .50f, w * .68f)
            cubicTo(w * .41f, w * .68f, w * .36f, w * .66f, w * .36f, w * .60f)
            close()
        }
        drawPath(shine, Color.White.copy(alpha = 0.7f))
    }
}

@Composable
fun NavGlyph(kind: Int, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        val s = size.width; val sw = s * 0.085f
        val st = Stroke(sw, cap = StrokeCap.Round)
        when (kind) {
            0 -> { // home
                val p = Path().apply {
                    moveTo(s * .15f, s * .48f); lineTo(s * .5f, s * .17f); lineTo(s * .85f, s * .48f)
                    moveTo(s * .25f, s * .42f); lineTo(s * .25f, s * .82f); lineTo(s * .75f, s * .82f); lineTo(s * .75f, s * .42f)
                }
                drawPath(p, color, style = st)
            }
            1 -> { // apps grid
                val g = s * 0.27f
                listOf(.16f, .57f).forEach { x -> listOf(.16f, .57f).forEach { y ->
                    drawRoundRect(color, Offset(s * x, s * y), androidx.compose.ui.geometry.Size(g, g), androidx.compose.ui.geometry.CornerRadius(g * .3f), style = st)
                } }
            }
            else -> { // settings sliders
                listOf(.25f to .35f, .5f to .65f, .75f to .45f).forEach { (y, k) ->
                    drawLine(color, Offset(s * .15f, s * y), Offset(s * .85f, s * y), sw, StrokeCap.Round)
                    drawCircle(color, s * 0.075f, Offset(s * (0.15f + 0.7f * k), s * y))
                }
            }
        }
    }
}
