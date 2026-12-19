package com.danrey.liquidos.engine.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.profilemanager.GlassQuality

/**
 * Owns the two overlay windows (frame + dock) and nothing else. Main-thread only.
 *  - Frame: FLAG_NOT_TOUCHABLE, so every touch reaches the app underneath.
 *  - Dock: small, draggable; real cross-window blur behind it where the OS supports it.
 */
class OverlayController(context: Context) {
    private val ctx = context.applicationContext
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val d = ctx.resources.displayMetrics.density

    private var frame: GlassFrameView? = null
    private var dock: GlassDockView? = null
    private var dockParams: WindowManager.LayoutParams? = null

    var shownPackage: String? = null
        private set
    val isShowing get() = frame != null

    /** Returns false if Android refused to add the windows (e.g. permission revoked). */
    fun show(
        pkg: String, label: String, profile: AppProfile, quality: GlassQuality,
        windowBlur: Boolean, animate: Boolean, onStop: () -> Unit,
    ): Boolean {
        if (shownPackage == pkg && frame != null) {
            frame?.apply(profile, quality)
            dock?.setTint(profile.tint)
            dockParams?.let { applyBlur(it, profile, quality, windowBlur); runCatching { wm.updateViewLayout(dock, it) } }
            return true
        }
        hide(animate = false)
        return runCatching {
            val f = GlassFrameView(ctx).also { it.apply(profile, quality) }
            val fp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                title = "LiquidOS frame"
                if (Build.VERSION.SDK_INT >= 30) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            lateinit var dp: WindowManager.LayoutParams
            val dk = GlassDockView(ctx, label, onStop) { dx, dy -> moveDock(dp, dx, dy) }
            dk.setTint(profile.tint)
            dk.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            val screenW = ctx.resources.displayMetrics.widthPixels
            dp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                title = "LiquidOS dock"
                gravity = Gravity.TOP or Gravity.START
                x = ((screenW - dk.measuredWidth) / 2).coerceAtLeast(0)
                y = (56 * d).toInt()
            }
            applyBlur(dp, profile, quality, windowBlur)

            if (animate) { f.alpha = 0f; dk.alpha = 0f }
            wm.addView(f, fp)
            wm.addView(dk, dp)
            if (animate) {
                f.animate().alpha(1f).setDuration(220).start()
                dk.animate().alpha(1f).setDuration(220).start()
            }
            frame = f; dock = dk; dockParams = dp; shownPackage = pkg
        }.isSuccess
    }

    fun hide(animate: Boolean = true) {
        val f = frame; val dk = dock
        frame = null; dock = null; dockParams = null; shownPackage = null
        if (f == null && dk == null) return
        if (animate) {
            f?.animate()?.alpha(0f)?.setDuration(160)?.withEndAction { remove(f) }?.start()
            dk?.animate()?.alpha(0f)?.setDuration(160)?.withEndAction { remove(dk) }?.start()
        } else { remove(f); remove(dk) }
    }

    private fun remove(v: View?) { if (v != null) runCatching { wm.removeViewImmediate(v) } }

    private fun moveDock(lp: WindowManager.LayoutParams, dx: Int, dy: Int) {
        val dk = dock ?: return
        val m = ctx.resources.displayMetrics
        lp.x = (lp.x + dx).coerceIn(0, (m.widthPixels - dk.width).coerceAtLeast(0))
        lp.y = (lp.y + dy).coerceIn(0, (m.heightPixels - dk.height).coerceAtLeast(0))
        runCatching { wm.updateViewLayout(dk, lp) }
    }

    private fun applyBlur(lp: WindowManager.LayoutParams, p: AppProfile, q: GlassQuality, supported: Boolean) {
        if (Build.VERSION.SDK_INT >= 31) {
            if (supported && q != GlassQuality.LITE && p.blur > 0.02f) {
                lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = (p.blur * 45f).toInt()
            } else {
                lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                lp.blurBehindRadius = 0
            }
        }
    }
}
