package com.example.nutrimate.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.nutrimate.R

/**
 * Ring progres kalori sederhana yang digambar manual dengan Canvas.
 * Dipakai di Beranda dan Pelacak Kalori.
 */
class CalorieRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(10f)
        color = ContextCompat.getColor(context, R.color.light_surface_container)
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(10f)
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.light_primary)
    }

    private val oval = RectF()
    private var consumed = 0
    private var target = 2000

    fun setProgress(consumedCalories: Int, targetCalories: Int) {
        consumed = consumedCalories.coerceAtLeast(0)
        target = targetCalories.coerceAtLeast(1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = dp(10f)
        val padding = stroke / 2f + dp(2f)
        oval.set(padding, padding, width - padding, height - padding)

        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        val ratio = (consumed.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        if (ratio > 0f) {
            canvas.drawArc(oval, -90f, 360f * ratio, false, progressPaint)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
