package com.danrey.liquidos.core.appdetector

import android.content.pm.PackageManager
import android.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class UiAnalysis(val dominantColor: Int, val isGame: Boolean)

/**
 * Reads only what Android exposes about another app without any special access:
 * its launcher icon and its declared category. It never inspects the app's screen.
 */
class UiAnalyzer(private val pm: PackageManager) {

    suspend fun analyze(app: InstalledApp): UiAnalysis = withContext(Dispatchers.Default) {
        val color = runCatching {
            val bmp = pm.getApplicationIcon(app.packageName).toBitmap(32, 32)
            val hsv = FloatArray(3)
            var r = 0.0; var g = 0.0; var b = 0.0; var wSum = 0.0
            for (y in 0 until bmp.height) for (x in 0 until bmp.width) {
                val px = bmp.getPixel(x, y)
                val a = Color.alpha(px) / 255.0
                if (a < 0.5) continue
                Color.colorToHSV(px, hsv)
                val w = a * hsv[1] * (0.3 + hsv[2]) // favour saturated, bright pixels
                r += Color.red(px) * w; g += Color.green(px) * w; b += Color.blue(px) * w; wSum += w
            }
            if (wSum < 1e-3) FALLBACK else Color.rgb((r / wSum).toInt(), (g / wSum).toInt(), (b / wSum).toInt())
        }.getOrDefault(FALLBACK)
        UiAnalysis(lighten(color), app.isGame)
    }

    /** Keeps tints readable as glass: never too dark, never fully saturated. */
    private fun lighten(c: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        hsv[1] = hsv[1].coerceIn(0.25f, 0.75f)
        hsv[2] = hsv[2].coerceIn(0.7f, 1f)
        return Color.HSVToColor(hsv)
    }

    private companion object { val FALLBACK = 0xFF8AB4FF.toInt() }
}
