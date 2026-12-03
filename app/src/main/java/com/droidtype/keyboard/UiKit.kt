package com.droidtype.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

fun rounded(
    color: Int,
    radius: Float,
    strokeColor: Int? = null,
    strokeWidth: Int = 1
): GradientDrawable = GradientDrawable().apply {
    setColor(color)
    cornerRadius = radius
    if (strokeColor != null) setStroke(strokeWidth, strokeColor)
}

fun TextView.setTextAppearanceLite(size: Float, color: Int, bold: Boolean = false) {
    textSize = size
    setTextColor(color)
    if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
}

fun textView(context: Context, value: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false): TextView =
    TextView(context).apply {
        text = value
        setTextAppearanceLite(size, color, bold)
        includeFontPadding = false
    }

fun View.setPressScale() {
    setOnTouchListener { view, event ->
        when (event.action) {
            android.view.MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start()
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
        }
        false
    }
}
