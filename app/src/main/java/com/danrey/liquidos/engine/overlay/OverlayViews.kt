package com.danrey.liquidos.engine.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextUtils
import android.text.TextPaint
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.graphics.ColorUtils
import com.danrey.liquidos.core.profilemanager.AppProfile
import com.danrey.liquidos.core.profilemanager.GlassQuality
import kotlin.math.hypot

private fun alphaOf(f: Float) = (f.coerceIn(0f, 1f) * 255f).toInt()

/**
 * Full-screen, non-touchable glass frame: a faint tint film plus a lit rim around the display edge.
 * Quality tiers change how many glow passes are drawn; it is static, so it costs no battery
 * while idle.
 */
class GlassFrameView(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private var profile = AppProfile("")
    private var quality = GlassQuality.BALANCED
    private val rect = RectF()
    private var rimShader: Shader? = null
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
    }

    fun apply(p: AppProfile, q: GlassQuality) {
        profile = p; quality = q; rebuild(); invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { rebuild() }

    private fun rebuild() {
        if (width == 0 || height == 0) return
        val inset = 2f * d
        rect.set(inset, inset, width - inset, height - inset)
        val h = profile.highlight
        rimShader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(
                Color.argb(alphaOf(0.85f * h), 255, 255, 255),
                Color.argb(alphaOf(0.10f * h), 255, 255, 255),
                Color.argb(alphaOf(0.04f * h), 255, 255, 255),
                Color.argb(alphaOf(0.45f * h), 255, 255, 255),
            ),
            floatArrayOf(0f, 0.35f, 0.65f, 1f), Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(c: Canvas) {
        val i = profile.intensity
        c.drawColor(ColorUtils.setAlphaComponent(profile.tint, alphaOf(profile.transparency * 0.10f)))
        val r = 38f * d
        val passes = when (quality) { GlassQuality.LITE -> 0; GlassQuality.BALANCED -> 2; GlassQuality.ULTRA -> 4 }
        stroke.shader = null
        for (k in passes downTo 1) {
            stroke.color = ColorUtils.setAlphaComponent(profile.tint, alphaOf(0.10f * i * (1f - k / (passes + 1f))))
            stroke.strokeWidth = (2f + k * 5f) * d
            c.drawRoundRect(rect, r, r, stroke)
        }
        stroke.shader = rimShader
        stroke.color = Color.WHITE
        stroke.strokeWidth = (1.5f + 1.5f * i) * d
        c.drawRoundRect(rect, r, r, stroke)
        if (quality == GlassQuality.ULTRA) {
            val gx = rect.left + r * 0.7f; val gy = rect.top + r * 0.7f
            glint.shader = RadialGradient(gx, gy, 110f * d,
                Color.argb(alphaOf(0.20f * profile.highlight * i), 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(gx, gy, 110f * d, glint)
        }
    }
}

/** Small draggable control pill. The only touchable part of the overlay; always offers Stop. */
class GlassDockView(
    context: Context,
    label: String,
    private val onStop: () -> Unit,
    private val onMove: (dx: Int, dy: Int) -> Unit,
) : View(context) {
    private val d = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val pillH = 44f * d
    private val pad = 16f * d
    private val btn = 30f * d
    private val gap = 10f * d
    private val dot = 4f * d
    private var tint = 0xFF8AB4FF.toInt()

    private val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 13f, resources.displayMetrics)
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val pill = RectF()
    private val stopRect = RectF()
    private val shown: CharSequence = TextUtils.ellipsize("LiquidOS · $label", text, 170f * d, TextUtils.TruncateAt.END)

    private var downX = 0f; private var downY = 0f
    private var lastRawX = 0f; private var lastRawY = 0f
    private var dragging = false
    private var onStopZone = false

    init { contentDescription = "LiquidOS controls for $label. Use the stop button to end the glass overlay." }

    fun setTint(color: Int) { tint = color; invalidate() }

    override fun onMeasure(w: Int, h: Int) {
        val width = (pad + dot * 2 + gap + text.measureText(shown, 0, shown.length) + gap + btn + 7f * d).toInt()
        setMeasuredDimension(width, pillH.toInt())
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        pill.set(1f, 1f, w - 1f, h - 1f)
        val r = h / 2f
        fill.shader = null
        fill.color = Color.argb(96, 12, 14, 18)           // darkening keeps text legible on any app
        c.drawRoundRect(pill, r, r, fill)
        fill.shader = LinearGradient(0f, 0f, 0f, h, Color.argb(52, 255, 255, 255), Color.argb(14, 255, 255, 255), Shader.TileMode.CLAMP)
        c.drawRoundRect(pill, r, r, fill)
        fill.shader = null
        line.strokeWidth = 1.2f * d
        line.shader = LinearGradient(0f, 0f, w, h, Color.argb(190, 255, 255, 255), Color.argb(30, 255, 255, 255), Shader.TileMode.CLAMP)
        c.drawRoundRect(pill, r, r, line)
        line.shader = null

        fill.color = tint
        c.drawCircle(pad, h / 2f, dot, fill)
        val tx = pad + dot * 2 + gap - dot
        val fm = text.fontMetrics
        c.drawText(shown, 0, shown.length, tx + dot, h / 2f - (fm.ascent + fm.descent) / 2f, text)

        val cx = w - 7f * d - btn / 2f; val cy = h / 2f
        stopRect.set(cx - btn / 2f, cy - btn / 2f, cx + btn / 2f, cy + btn / 2f)
        fill.color = Color.argb(60, 255, 255, 255)
        c.drawCircle(cx, cy, btn / 2f, fill)
        line.color = Color.WHITE; line.strokeWidth = 1.8f * d
        val k = 5f * d
        c.drawLine(cx - k, cy - k, cx + k, cy + k, line)
        c.drawLine(cx - k, cy + k, cx + k, cy - k, line)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y; lastRawX = e.rawX; lastRawY = e.rawY
                dragging = false; onStopZone = stopRect.contains(e.x, e.y)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && hypot(e.x - downX, e.y - downY) > slop) dragging = true
                if (dragging) {
                    onMove((e.rawX - lastRawX).toInt(), (e.rawY - lastRawY).toInt())
                    lastRawX = e.rawX; lastRawY = e.rawY
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging && onStopZone && stopRect.contains(e.x, e.y)) { performClick(); onStop() }
            }
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
