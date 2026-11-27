package com.mthtamim.khoroch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.max

class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // (label, value)
    var data: List<Pair<String, Float>> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.mint)
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 28f
        textAlign = Paint.Align.CENTER
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) {
            canvas.drawText(
                "কোনো তথ্য নেই",
                width / 2f,
                height / 2f,
                emptyPaint
            )
            return
        }
        var maxV = 0f
        for ((_, v) in data) {
            maxV = max(maxV, v)
        }
        if (maxV <= 0f) {
            maxV = 1f
        }
        val pad = 16f
        val labelH = 44f
        val chartH = height - labelH - pad
        val n = data.size
        val slotW = (width - pad * 2) / n
        val barW = slotW * 0.6f
        for (i in data.indices) {
            val (label, value) = data[i]
            val h = (value / maxV) * chartH
            val left = pad + slotW * i + (slotW - barW) / 2f
            val top = pad + (chartH - h)
            canvas.drawRect(left, top, left + barW, pad + chartH, barPaint)
            val labelText = if (label.length > 4) label.substring(0, 4) else label
            canvas.drawText(
                labelText,
                pad + slotW * i + slotW / 2f,
                height - 10f,
                textPaint
            )
        }
    }
}
