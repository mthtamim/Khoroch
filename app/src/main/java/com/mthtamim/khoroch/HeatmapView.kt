package com.mthtamim.khoroch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import java.util.Calendar
import kotlin.math.max

class HeatmapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Week starts on Saturday in Bangladesh.
    private val dayHeads = arrayOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র")

    var year: Int = Calendar.getInstance().get(Calendar.YEAR)
    var month0: Int = Calendar.getInstance().get(Calendar.MONTH)
    var data: Map<Int, Long> = emptyMap()

    fun setMonth(y: Int, m: Int, values: Map<Int, Long>) {
        year = y
        month0 = m
        data = values
        invalidate()
    }

    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.outline)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text)
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    private val mintColor = ContextCompat.getColor(context, R.color.mint)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val days = Dates.daysInMonth(year, month0)
        val first = Calendar.getInstance()
        first.set(year, month0, 1)
        // Offset from Saturday: Saturday=7 -> 0, Sunday=1 -> 1, ... Friday=6 -> 6.
        val dow = first.get(Calendar.DAY_OF_WEEK)
        // Saturday -> 0, Sunday -> 1, ... Friday -> 6.
        val offset = dow % 7
        val rows = (offset + days + 6) / 7
        val cellW = width / 7f
        val headH = 44f
        val cellH = (height - headH) / max(rows, 1)

        for (i in 0 until 7) {
            canvas.drawText(dayHeads[i], cellW * i + cellW / 2f, 32f, headPaint)
        }

        var maxV = 0L
        for ((_, v) in data) {
            maxV = max(maxV, v)
        }
        if (maxV <= 0L) {
            maxV = 1L
        }

        for (day in 1..days) {
            val pos = offset + day - 1
            val row = pos / 7
            val col = pos % 7
            val left = col * cellW + 4f
            val top = headH + row * cellH + 4f
            val right = (col + 1) * cellW - 4f
            val bottom = headH + (row + 1) * cellH - 4f
            val rect = RectF(left, top, right, bottom)
            val value = data[day] ?: 0L
            if (value > 0L) {
                val ratio = value.toFloat() / maxV.toFloat()
                val alpha = (70 + (ratio * 185f)).toInt().coerceIn(70, 255)
                cellPaint.color = mintColor
                cellPaint.alpha = alpha
                canvas.drawRoundRect(rect, 10f, 10f, cellPaint)
            } else {
                canvas.drawRoundRect(rect, 10f, 10f, outlinePaint)
            }
            val cy = top + (bottom - top) / 2f + 10f
            canvas.drawText(day.toString(), (left + right) / 2f, cy, textPaint)
        }
    }
}
