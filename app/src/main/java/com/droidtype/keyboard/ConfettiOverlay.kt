package com.droidtype.keyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.random.Random

class ConfettiOverlay(context: Context) : View(context) {
    private data class Particle(val x: Float, val vx: Float, val vy: Float, val size: Float, val color: Int, val rotation: Float)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var particles = emptyList<Particle>()
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private val colors = intArrayOf(0xFFFF69A8.toInt(), 0xFFD36BFF.toInt(), 0xFF79D8FF.toInt(), 0xFFFFD66E.toInt(), 0xFF8AE7B8.toInt())

    init { isClickable = false; isFocusable = false }

    fun burst() {
        if (width <= 0 || height <= 0) return
        animator?.cancel()
        val random = Random(System.nanoTime())
        particles = List(34) {
            Particle(
                x = width * (0.24f + random.nextFloat() * 0.52f),
                vx = (random.nextFloat() - 0.5f) * 2.1f,
                vy = -0.45f - random.nextFloat() * 1.3f,
                size = 3f + random.nextFloat() * 5f,
                color = colors[random.nextInt(colors.size)],
                rotation = random.nextFloat() * 6f
            )
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 760
            addUpdateListener { progress = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (progress >= 1f || particles.isEmpty()) return
        val originY = height * 0.62f
        particles.forEachIndexed { index, p ->
            val t = progress
            val x = p.x + p.vx * t * width * 0.25f
            val y = originY + p.vy * t * height * 0.48f + t * t * height * 0.62f
            paint.color = p.color
            paint.alpha = ((1f - t * 0.72f) * 255).toInt().coerceIn(0, 255)
            val w = p.size * if (index % 2 == 0) 1.5f else 0.85f
            val rect = RectF(x - w, y - p.size, x + w, y + p.size)
            canvas.save()
            canvas.rotate(p.rotation * 90f * t, x, y)
            canvas.drawRoundRect(rect, 2f, 2f, paint)
            canvas.restore()
        }
    }
}
