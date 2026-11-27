package com.mthtamim.khoroch

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import java.util.Calendar

class StatsFragment : Fragment() {

    private lateinit var listTrend: LinearLayout
    private lateinit var tvHeatMonth: TextView
    private lateinit var heatmap: HeatmapView
    private lateinit var chartWeekday: BarChartView
    private lateinit var listTop5: LinearLayout
    private lateinit var listYear: LinearLayout

    private var heatYear = 0
    private var heatMonth = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_stats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        listTrend = view.findViewById(R.id.listTrend)
        tvHeatMonth = view.findViewById(R.id.tvHeatMonth)
        heatmap = view.findViewById(R.id.heatmap)
        chartWeekday = view.findViewById(R.id.chartWeekday)
        listTop5 = view.findViewById(R.id.listTop5)
        listYear = view.findViewById(R.id.listYear)

        val now = Dates.cal(System.currentTimeMillis())
        heatYear = now.get(Calendar.YEAR)
        heatMonth = now.get(Calendar.MONTH)

        view.findViewById<Button>(R.id.btnHeatPrev).setOnClickListener {
            shiftHeatMonth(-1)
        }
        view.findViewById<Button>(R.id.btnHeatNext).setOnClickListener {
            shiftHeatMonth(1)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun shiftHeatMonth(delta: Int) {
        val cal = Calendar.getInstance()
        cal.set(heatYear, heatMonth, 1)
        cal.add(Calendar.MONTH, delta)
        heatYear = cal.get(Calendar.YEAR)
        heatMonth = cal.get(Calendar.MONTH)
        refreshHeatmap()
    }

    private fun refresh() {
        val ctx = requireContext()
        val inflater = LayoutInflater.from(ctx)
        val now = System.currentTimeMillis()

        // 6-month trend.
        listTrend.removeAllViews()
        val keys = mutableListOf<String>()
        for (i in 5 downTo 0) {
            keys.add(Dates.monthKey(Dates.addMonths(now, -i)))
        }
        var maxSum = 1L
        val sums = mutableMapOf<String, Store.MonthSum>()
        for (key in keys) {
            val s = Store.monthSum(key)
            sums[key] = s
            if (s.income > maxSum) maxSum = s.income
            if (s.expense > maxSum) maxSum = s.expense
        }
        for (key in keys) {
            val s = sums[key] ?: continue
            val row = inflater.inflate(R.layout.item_trend, listTrend, false)
            row.findViewById<TextView>(R.id.tvMonth).text = Dates.monthTitleOfKey(key)
            row.findViewById<TextView>(R.id.tvInc).text =
                getString(R.string.month_income, money(s.income))
            row.findViewById<TextView>(R.id.tvExp).text =
                getString(R.string.month_expense, money(s.expense))
            row.findViewById<ProgressBar>(R.id.pbInc).progress =
                (s.income * 100 / maxSum).toInt()
            row.findViewById<ProgressBar>(R.id.pbExp).progress =
                (s.expense * 100 / maxSum).toInt()
            listTrend.addView(row)
        }

        refreshHeatmap()

        // Weekday spending (Saturday first).
        val weekdayTotals = LongArray(7)
        for (tx in Store.transactions()) {
            if (tx.type == "expense") {
                val dow = Dates.cal(tx.date).get(Calendar.DAY_OF_WEEK)
                val idx = dow % 7
                weekdayTotals[idx] += tx.amount
            }
        }
        val heads = arrayOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র")
        val bars = mutableListOf<Pair<String, Float>>()
        for (i in 0 until 7) {
            bars.add(heads[i] to weekdayTotals[i].toFloat())
        }
        chartWeekday.data = bars

        // Top 5 expenses.
        listTop5.removeAllViews()
        val top = Store.transactions()
            .filter { it.type == "expense" }
            .sortedByDescending { it.amount }
            .take(5)
        if (top.isEmpty()) {
            listTop5.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (tx in top) {
                val title = if (tx.note.isNotBlank()) tx.category + " • " + tx.note else tx.category
                listTop5.addView(
                    Rows.simple(ctx, listTop5, title, money(tx.amount) + " • " + Dates.dateTitle(tx.date))
                )
            }
        }

        // 12-month overview.
        listYear.removeAllViews()
        val yearKeys = mutableListOf<String>()
        for (i in 11 downTo 0) {
            yearKeys.add(Dates.monthKey(Dates.addMonths(now, -i)))
        }
        var maxYear = 1L
        val yearSums = mutableMapOf<String, Store.MonthSum>()
        for (key in yearKeys) {
            val s = Store.monthSum(key)
            yearSums[key] = s
            if (s.income > maxYear) maxYear = s.income
            if (s.expense > maxYear) maxYear = s.expense
        }
        for (key in yearKeys) {
            val s = yearSums[key] ?: continue
            val row = inflater.inflate(R.layout.item_trend, listYear, false)
            row.findViewById<TextView>(R.id.tvMonth).text = Dates.monthTitleOfKey(key)
            row.findViewById<TextView>(R.id.tvInc).text =
                getString(R.string.month_income, money(s.income))
            row.findViewById<TextView>(R.id.tvExp).text =
                getString(R.string.month_expense, money(s.expense))
            row.findViewById<ProgressBar>(R.id.pbInc).progress =
                (s.income * 100 / maxYear).toInt()
            row.findViewById<ProgressBar>(R.id.pbExp).progress =
                (s.expense * 100 / maxYear).toInt()
            listYear.addView(row)
        }
    }

    private fun refreshHeatmap() {
        val key = Dates.monthKey(heatYear, heatMonth)
        val daily = Store.dailyExpenseMap(key)
        val byDay = mutableMapOf<Int, Long>()
        for ((dayKey, amount) in daily) {
            val day = dayKey.substringAfterLast("-").toIntOrNull() ?: continue
            byDay[day] = amount
        }
        heatmap.setMonth(heatYear, heatMonth, byDay)
        val cal = Calendar.getInstance()
        cal.set(heatYear, heatMonth, 1)
        tvHeatMonth.text = Dates.monthTitle(cal.timeInMillis)
    }
}
