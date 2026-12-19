package com.danrey.liquidos.core.profilemanager

import org.json.JSONArray
import org.json.JSONObject

/** Ordered from most to least capable. */
enum class GlassQuality { ULTRA, BALANCED, LITE }

/** Per-app configuration. [quality] == null means "follow the global setting". */
data class AppProfile(
    val packageName: String,
    val enabled: Boolean = false,
    val intensity: Float = 0.7f,
    val transparency: Float = 0.5f,
    val blur: Float = 0.3f,
    val tint: Int = 0xFF8AB4FF.toInt(),
    val highlight: Float = 0.7f,
    val animation: Boolean = true,
    val quality: GlassQuality? = null,
)

object ProfileJson {
    fun encode(profiles: Collection<AppProfile>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("p", p.packageName)
                    .put("e", p.enabled)
                    .put("i", p.intensity.toDouble())
                    .put("t", p.transparency.toDouble())
                    .put("b", p.blur.toDouble())
                    .put("c", p.tint)
                    .put("h", p.highlight.toDouble())
                    .put("a", p.animation)
                    .put("q", p.quality?.name ?: JSONObject.NULL)
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): Map<String, AppProfile> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pkg = o.getString("p")
                    put(
                        pkg,
                        AppProfile(
                            packageName = pkg,
                            enabled = o.optBoolean("e", false),
                            intensity = o.optDouble("i", 0.7).toFloat().coerceIn(0f, 1f),
                            transparency = o.optDouble("t", 0.5).toFloat().coerceIn(0f, 1f),
                            blur = o.optDouble("b", 0.3).toFloat().coerceIn(0f, 1f),
                            tint = o.optInt("c", 0xFF8AB4FF.toInt()),
                            highlight = o.optDouble("h", 0.7).toFloat().coerceIn(0f, 1f),
                            animation = o.optBoolean("a", true),
                            quality = if (o.isNull("q")) null
                            else runCatching { GlassQuality.valueOf(o.getString("q")) }.getOrNull(),
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }
}
