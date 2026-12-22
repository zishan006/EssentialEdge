package com.zishan.essentialedge.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.annotation.ColorInt
import com.zishan.essentialedge.model.EdgeIconType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class EdgeGlowView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val bezelBarWidthPx = 3f * d
    private val bezelBarHalfHeightPx = 34f * d
    private val bloomRadiusPx = 56f * d

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF090909.toInt()
    }
    private val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0xFF222222.toInt()
    }
    private val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFEAEAEA.toInt()
        pathEffect = CornerPathEffect(1.2f * d)
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.7f * d
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFFEAEAEA.toInt()
    }
    private val accentStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * d
        strokeCap = Paint.Cap.ROUND
    }
    private val maskStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.8f * d
        strokeCap = Paint.Cap.ROUND
        color = 0xFF090909.toInt()
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEAEAEA.toInt()
        textSize = 11f * d
        typeface = Typeface.MONOSPACE
        letterSpacing = 0.12f
    }

    private val barRect = RectF()
    private val pillRect = RectF()
    private val iconRect = RectF()
    private val speakerPath = Path()

    private var accentColor: Int = 0xFFEAEAEA.toInt()
    private var buttonYFraction: Float = 0.54f
    private var iconType: EdgeIconType = EdgeIconType.NONE
    private var statusLabel: String? = null
    private var t: Float = 0f

    private var animator: ValueAnimator? = null
    private val easeOut = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    fun trigger(
        @ColorInt color: Int,
        yFraction: Float,
        icon: EdgeIconType = EdgeIconType.NONE,
        label: String? = null,
        onFinished: () -> Unit
    ) {
        animator?.cancel()
        accentColor = color
        buttonYFraction = yFraction.coerceIn(0.08f, 0.92f)
        iconType = icon
        statusLabel = label

        val hasHud = icon != EdgeIconType.NONE && !label.isNullOrEmpty()
        val durationMs = if (hasHud) 1150L else 520L

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                t = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }
                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) onFinished()
                }
            })
            start()
        }
    }

    fun cancelAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        val hasHud = iconType != EdgeIconType.NONE && !statusLabel.isNullOrEmpty()
        val envelope = if (hasHud) {
            when {
                t < 0.18f -> easeOut.getInterpolation(t / 0.18f)
                t <= 0.80f -> 1f
                else -> 1f - easeOut.getInterpolation((t - 0.80f) / 0.20f)
            }
        } else {
            val tri = if (t < 0.5f) t * 2f else (1f - t) * 2f
            easeOut.getInterpolation(tri.coerceIn(0f, 1f))
        }

        if (envelope <= 0.001f) return

        val marginY = 48f * d
        val centerY = (height * buttonYFraction).coerceIn(marginY, height - marginY)
        val rightEdge = width.toFloat()

        // 1. Right-bezel radial light bloom
        val currentRadius = bloomRadiusPx * (0.65f + 0.35f * envelope)
        val bloomAlpha = (envelope * 110).toInt().coerceIn(0, 255)
        bloomPaint.shader = RadialGradient(
            rightEdge,
            centerY,
            currentRadius,
            intArrayOf(
                Color.argb(bloomAlpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                Color.argb(0, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(rightEdge, centerY, currentRadius, bloomPaint)

        // 2. Narrow right-bezel hardware bar
        val halfH = bezelBarHalfHeightPx * (0.55f + 0.45f * envelope)
        barPaint.color = accentColor
        barPaint.alpha = (envelope * 255).toInt().coerceIn(0, 255)
        barRect.set(rightEdge - bezelBarWidthPx, centerY - halfH, rightEdge, centerY + halfH)
        canvas.drawRoundRect(barRect, bezelBarWidthPx, bezelBarWidthPx, barPaint)

        // 3. Dedicated Vibrate / Silent / Ring hardware HUD capsule
        if (hasHud) {
            drawModeCapsule(canvas, rightEdge, centerY, envelope)
        }
    }

    private fun drawModeCapsule(canvas: Canvas, rightEdge: Float, centerY: Float, envelope: Float) {
        val pillW = 122f * d
        val pillH = 42f * d
        val slideOffset = (1f - envelope) * (22f * d)
        val alphaInt = (envelope * 255).toInt().coerceIn(0, 255)

        val right = rightEdge - (12f * d) + slideOffset
        val left = right - pillW
        val top = centerY - pillH / 2f
        val bottom = centerY + pillH / 2f
        val corner = 2f * d

        pillBgPaint.alpha = (envelope * 245).toInt().coerceIn(0, 255)
        pillBorderPaint.alpha = alphaInt
        pillRect.set(left, top, right, bottom)
        canvas.drawRoundRect(pillRect, corner, corner, pillBgPaint)
        canvas.drawRoundRect(pillRect, corner, corner, pillBorderPaint)

        barPaint.color = accentColor
        barPaint.alpha = alphaInt
        canvas.drawRect(left, top + 1f, left + (2f * d), bottom - 1f, barPaint)

        val iconCx = left + (24f * d)
        when (iconType) {
            EdgeIconType.VIBRATE -> drawVibrateIcon(canvas, iconCx, centerY, alphaInt)
            EdgeIconType.SILENT -> drawSilentIcon(canvas, iconCx, centerY, alphaInt)
            EdgeIconType.RING -> drawRingIcon(canvas, iconCx, centerY, alphaInt)
            EdgeIconType.NONE -> Unit
        }

        val text = statusLabel ?: return
        labelPaint.alpha = alphaInt
        val fm = labelPaint.fontMetrics
        val baseline = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, left + (44f * d), baseline, labelPaint)
    }

    private fun drawVibrateIcon(canvas: Canvas, cx: Float, cy: Float, alphaInt: Int) {
        val p = ((t - 0.10f) / 0.56f).coerceIn(0f, 1f)
        val damped = (1f - p)
        val shake = sin(p * 6.0 * PI).toFloat() * damped * (2.6f * d)

        iconPaint.color = 0xFFEAEAEA.toInt()
        iconPaint.alpha = alphaInt
        iconRect.set(
            cx + shake - 4.2f * d,
            cy - 7.2f * d,
            cx + shake + 4.2f * d,
            cy + 7.2f * d
        )
        canvas.drawRoundRect(iconRect, 1.4f * d, 1.4f * d, iconPaint)
        canvas.drawLine(
            cx + shake - 1.4f * d,
            cy + 4.8f * d,
            cx + shake + 1.4f * d,
            cy + 4.8f * d,
            iconPaint
        )

        val wavePulse = 0.45f + 0.55f * abs(sin(p * 6.0 * PI)).toFloat()
        accentStrokePaint.color = accentColor
        accentStrokePaint.alpha = (alphaInt * wavePulse).toInt().coerceIn(0, 255)

        canvas.drawLine(cx - 7.5f * d, cy - 4f * d, cx - 7.5f * d, cy + 4f * d, accentStrokePaint)
        canvas.drawLine(cx + 7.5f * d, cy - 4f * d, cx + 7.5f * d, cy + 4f * d, accentStrokePaint)
        canvas.drawLine(cx - 10.2f * d, cy - 2f * d, cx - 10.2f * d, cy + 2f * d, accentStrokePaint)
        canvas.drawLine(cx + 10.2f * d, cy - 2f * d, cx + 10.2f * d, cy + 2f * d, accentStrokePaint)
    }

    private fun drawSilentIcon(canvas: Canvas, cx: Float, cy: Float, alphaInt: Int) {
        val slashP = easeOut.getInterpolation(((t - 0.12f) / 0.32f).coerceIn(0f, 1f))

        // Default-style filled speaker centered cleanly behind the mute slash
        speakerPaint.color = 0xFFCFCFCF.toInt()
        speakerPaint.alpha = alphaInt
        drawSpeakerBody(canvas, cx + 1.8f * d, cy)

        if (slashP > 0.01f) {
            val x0 = cx - 7.0f * d
            val y0 = cy - 7.0f * d
            val x1 = x0 + 14.0f * d * slashP
            val y1 = y0 + 14.0f * d * slashP

            maskStrokePaint.alpha = alphaInt
            canvas.drawLine(x0, y0, x1, y1, maskStrokePaint)

            accentStrokePaint.color = accentColor
            accentStrokePaint.alpha = alphaInt
            canvas.drawLine(x0, y0, x1, y1, accentStrokePaint)
        }
    }

    private fun drawRingIcon(canvas: Canvas, cx: Float, cy: Float, alphaInt: Int) {
        val popP = easeOut.getInterpolation(((t - 0.06f) / 0.24f).coerceIn(0f, 1f))
        val wave1P = easeOut.getInterpolation(((t - 0.12f) / 0.26f).coerceIn(0f, 1f))
        val wave2P = easeOut.getInterpolation(((t - 0.20f) / 0.28f).coerceIn(0f, 1f))

        val scale = 0.90f + 0.10f * popP
        canvas.save()
        canvas.scale(scale, scale, cx - 2.5f * d, cy)

        speakerPaint.color = 0xFFEAEAEA.toInt()
        speakerPaint.alpha = alphaInt
        drawSpeakerBody(canvas, cx, cy)
        canvas.restore()

        val originX = cx + 0.6f * d
        accentStrokePaint.color = accentColor

        // Inner volume wave
        if (wave1P > 0.01f) {
            val r1 = (3.4f + 0.6f * wave1P) * d
            accentStrokePaint.alpha = (alphaInt * wave1P).toInt().coerceIn(0, 255)
            iconRect.set(originX - r1, cy - r1, originX + r1, cy + r1)
            canvas.drawArc(iconRect, -42f, 84f, false, accentStrokePaint)
        }

        // Outer volume wave
        if (wave2P > 0.01f) {
            val r2 = (6.2f + 0.9f * wave2P) * d
            accentStrokePaint.alpha = (alphaInt * wave2P).toInt().coerceIn(0, 255)
            iconRect.set(originX - r2, cy - r2, originX + r2, cy + r2)
            canvas.drawArc(iconRect, -46f, 92f, false, accentStrokePaint)
        }
    }

    private fun drawSpeakerBody(canvas: Canvas, cx: Float, cy: Float) {
        speakerPath.reset()
        speakerPath.moveTo(cx - 7.5f * d, cy - 2.5f * d)
        speakerPath.lineTo(cx - 3.6f * d, cy - 2.5f * d)
        speakerPath.lineTo(cx + 0.8f * d, cy - 6.0f * d)
        speakerPath.lineTo(cx + 0.8f * d, cy + 6.0f * d)
        speakerPath.lineTo(cx - 3.6f * d, cy + 2.5f * d)
        speakerPath.lineTo(cx - 7.5f * d, cy + 2.5f * d)
        speakerPath.close()
        canvas.drawPath(speakerPath, speakerPaint)
    }
}