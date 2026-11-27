package com.mthtamim.khoroch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

data class PieSlice(val label: String, val value: Long, val color: Int)

class PieChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var slices: List<PieSlice> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var centerText: String = ""
        set(value) {
            field = value
            invalidate()
        }

    private val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.attrColor(R.attr.colorOnSurface)
        textSize = 40f
        textAlign = Paint.Align.CENTER
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val total = slices.sumOf { it.value }
        if (total <= 0L) {
            canvas.drawText("কোনো তথ্য নেই", width / 2f, height / 2f, emptyPaint)
            return
        }
        val pad = 12f
        val size = minOf(width, height) - pad * 2
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        val rect = RectF(left, top, left + size, top + size)
        var start = -90f
        for (slice in slices) {
            val sweep = slice.value.toFloat() / total.toFloat() * 360f
            slicePaint.color = slice.color
            canvas.drawArc(rect, start, sweep, true, slicePaint)
            start += sweep
        }
        if (centerText.isNotEmpty()) {
            canvas.drawText(centerText, width / 2f, height / 2f + 14f, centerPaint)
        }
    }
}
