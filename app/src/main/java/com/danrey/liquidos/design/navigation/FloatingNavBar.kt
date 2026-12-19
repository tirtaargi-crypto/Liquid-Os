package com.danrey.liquidos.design.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.danrey.liquidos.design.components.GlassSurface
import com.danrey.liquidos.design.components.NavGlyph
import com.danrey.liquidos.design.theme.LiquidType
import com.danrey.liquidos.design.theme.LocalLiquid
import com.danrey.liquidos.engine.glassrenderer.liquidGlass
import kotlin.math.roundToInt

enum class Tab(val label: String) { HOME("Home"), APPS("Apps"), SETTINGS("Settings") }

@Composable
fun FloatingNavBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalLiquid.current
    GlassSurface(modifier.fillMaxWidth().height(68.dp), radius = 34.dp, material = c.strong) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val itemW = maxWidth / Tab.entries.size
            val itemPx = with(LocalDensity.current) { itemW.toPx() }
            val x = remember { Animatable(selected.ordinal * itemPx) }
            LaunchedEffect(selected, itemPx) { x.animateTo(selected.ordinal * itemPx, spring(0.72f, 380f)) }
            Box(Modifier.offset { IntOffset(x.value.roundToInt(), 0) }.width(itemW).fillMaxHeight().liquidGlass(28.dp, c.selection))
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { tab ->
                    val active = tab == selected
                    Column(
                        Modifier.weight(1f).fillMaxHeight().selectable(
                            selected = active, interactionSource = remember { MutableInteractionSource() },
                            indication = null, role = Role.Tab, onClick = { onSelect(tab) }),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        NavGlyph(tab.ordinal, if (active) c.text else c.textDim)
                        Spacer(Modifier.height(2.dp))
                        Text(tab.label, style = LiquidType.caption, color = if (active) c.text else c.textDim)
                    }
                }
            }
        }
    }
}
