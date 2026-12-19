package com.danrey.liquidos.engine.material

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.danrey.liquidos.core.profilemanager.AppProfile

/** Physical description of a glass surface, independent of how it gets rendered. */
@Immutable
data class GlassMaterial(
    val tint: Color,
    val tintAlpha: Float,
    val highlight: Float,
    val intensity: Float,
) {
    companion object {
        /** Preview of what an [AppProfile] will look like. */
        fun fromProfile(p: AppProfile, base: Color): GlassMaterial = GlassMaterial(
            tint = lerp(base, Color(p.tint), 0.55f),
            tintAlpha = 0.06f + (1f - p.transparency) * 0.5f,
            highlight = p.highlight,
            intensity = p.intensity,
        )
    }
}
