package com.leviathan.os

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class LullabyMoonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val silhouettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0A0614")
    }

    private var phase = 0f
    private val particles = List(45) {
        Triple(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 4f + 1.5f)
    }

    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 8000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                Color.parseColor("#090418"),
                Color.parseColor("#1A0B3B"),
                Color.parseColor("#2B124C")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val moonX = w * 0.72f + sin(phase) * 12f
        val moonY = h * 0.22f + cos(phase) * 8f
        val moonR = w * 0.17f

        glowPaint.shader = RadialGradient(
            moonX, moonY, moonR * 2.4f,
            intArrayOf(Color.parseColor("#66D8B4FF"), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(moonX, moonY, moonR * 2.4f, glowPaint)

        moonPaint.shader = RadialGradient(
            moonX - moonR * 0.2f, moonY - moonR * 0.2f, moonR * 1.2f,
            intArrayOf(Color.parseColor("#FFF8FF"), Color.parseColor("#C792EA")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(moonX, moonY, moonR, moonPaint)

        particles.forEachIndexed { idx, (px, py, radius) ->
            val drawX = (px * w + sin(phase + idx) * 18f) % w
            val drawY = ((py * h - phase * 25f) % h + h) % h
            particlePaint.color = if (idx % 3 == 0) Color.parseColor("#80FFEA") else Color.parseColor("#E0AAFF")
            particlePaint.alpha = (130 + 100 * sin(phase + idx)).toInt().coerceIn(40, 240)
            canvas.drawCircle(drawX, drawY, radius, particlePaint)
        }

        // Silhueta do pier e personagem sentado balancando na borda
        val pierY = h * 0.62f
        canvas.drawRect(0f, pierY, w * 0.58f, pierY + 26f, silhouettePaint)
        canvas.drawRect(w * 0.15f, pierY + 26f, w * 0.19f, h, silhouettePaint)
        canvas.drawRect(w * 0.45f, pierY + 26f, w * 0.49f, h, silhouettePaint)

        // Personagem sentado + vara inclinada em direcao a lua
        val charX = w * 0.50f
        canvas.drawCircle(charX, pierY - 38f, 16f, silhouettePaint)
        canvas.drawRoundRect(charX - 16f, pierY - 22f, charX + 16f, pierY + 4f, 10f, 10f, silhouettePaint)

        val legSwing = sin(phase * 2f) * 8f
        val legPaint = Paint(silhouettePaint).apply { strokeWidth = 9f; strokeCap = Paint.Cap.ROUND }
        canvas.drawLine(charX + 10f, pierY + 2f, charX + 18f + legSwing, pierY + 34f, legPaint)

        val rodPaint = Paint().apply {
            color = Color.parseColor("#D8B4FF")
            strokeWidth = 4f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }
        val rodPath = Path().apply {
            moveTo(charX + 8f, pierY - 14f)
            quadTo(w * 0.62f, pierY - 95f, w * 0.72f, pierY - 125f)
        }
        canvas.drawPath(rodPath, rodPaint)
    }
}
