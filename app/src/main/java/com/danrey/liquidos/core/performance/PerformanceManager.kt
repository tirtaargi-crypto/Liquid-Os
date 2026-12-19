package com.danrey.liquidos.core.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.view.WindowManager
import com.danrey.liquidos.core.profilemanager.GlassQuality

data class PerfSnapshot(
    val sdk: Int,
    val lowRam: Boolean,
    val memoryClassMb: Int,
    val powerSave: Boolean,
    val agsl: Boolean,
    val windowBlur: Boolean,
    val cap: GlassQuality,
    val capReason: String,
)

/** Decides how much rendering this device can afford right now, and automatically falls back. */
class PerformanceManager(context: Context) {
    private val ctx = context.applicationContext

    fun snapshot(): PerfSnapshot {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val sdk = Build.VERSION.SDK_INT
        val lowRam = am.isLowRamDevice
        val mem = am.memoryClass
        val save = pm.isPowerSaveMode
        val blur = sdk >= 31 && runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)
        val (cap, why) = when {
            sdk < 31 -> GlassQuality.LITE to "Android 12 or newer is needed for blur and shaders"
            sdk < 33 -> GlassQuality.BALANCED to "AGSL shaders need Android 13 or newer"
            lowRam -> GlassQuality.LITE to "Low-RAM device"
            save -> GlassQuality.LITE to "Battery saver is on"
            mem < 256 -> GlassQuality.BALANCED to "Limited memory class ($mem MB)"
            else -> GlassQuality.ULTRA to "Device supports every effect"
        }
        return PerfSnapshot(sdk, lowRam, mem, save, sdk >= 33, blur, cap, why)
    }

    companion object {
        /** The more restrictive of what was asked for and what the device allows. Null = Auto. */
        fun resolve(requested: GlassQuality?, snap: PerfSnapshot): GlassQuality =
            if (requested == null || requested.ordinal < snap.cap.ordinal) snap.cap else requested
    }
}
