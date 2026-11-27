package com.mthtamim.khoroch

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment() {

    private lateinit var tvMonthTitle: TextView
    private lateinit var tvBalance: TextView
    private lateinit var tvIncome: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvVsLast: TextView
    private lateinit var tvDailyAvg: TextView
    private lateinit var tvProjected: TextView
    private lateinit var tvSavingsRate: TextView
    private lateinit var tvSafeDaily: TextView
    private lateinit var tvToday: TextView
    private lateinit var tvWeek: TextView
    private lateinit var cardBudgetWarn: LinearLayout
    private lateinit var tvBudgetWarn: TextView
    private lateinit var chartDaily: BarChartView
    private lateinit var chartPie: PieChartView
    private lateinit var legendPie: LinearLayout
    private lateinit var tvMessSummary: TextView

    private val chartColors = intArrayOf(
        R.color.chart_1, R.color.chart_2, R.color.chart_3, R.color.chart_4,
        R.color.chart_5, R.color.chart_6, R.color.chart_7, R.color.chart_8
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvMonthTitle = view.findViewById(R.id.tvMonthTitle)
        tvBalance = view.findViewById(R.id.tvBalance)
        tvIncome = view.findViewById(R.id.tvIncome)
        tvExpense = view.findViewById(R.id.tvExpense)
        tvVsLast = view.findViewById(R.id.tvVsLast)
        tvDailyAvg = view.findViewById(R.id.tvDailyAvg)
        tvProjected = view.findViewById(R.id.tvProjected)
        tvSavingsRate = view.findViewById(R.id.tvSavingsRate)
        tvSafeDaily = view.findViewById(R.id.tvSafeDaily)
        tvToday = view.findViewById(R.id.tvToday)
        tvWeek = view.findViewById(R.id.tvWeek)
        cardBudgetWarn = view.findViewById(R.id.cardBudgetWarn)
        tvBudgetWarn = view.findViewById(R.id.tvBudgetWarn)
        chartDaily = view.findViewById(R.id.chartDaily)
        chartPie = view.findViewById(R.id.chartPie)
        legendPie = view.findViewById(R.id.legendPie)
        tvMessSummary = view.findViewById(R.id.tvMessSummary)

        view.findViewById<Button>(R.id.btnAddTx).setOnClickListener {
            startActivity(Intent(requireContext(), TxEditorActivity::class.java))
        }
        view.findViewById<Button>(R.id.btnGoMess).setOnClickListener {
            (activity as? MainActivity)?.showMessTab()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val ctx = requireContext()
        val now = System.currentTimeMillis()
        val monthKey = Dates.monthKey(now)
        val sum = Store.monthSum(monthKey)
        val lastKey = Dates.monthKey(Dates.addMonths(now, -1))
        val lastSum = Store.monthSum(lastKey)
        val cal = Dates.cal(now)
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = Dates.daysInMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        val daysLeft = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)

        tvMonthTitle.text = Dates.monthTitle(now)
        tvBalance.text = money(sum.income - sum.expense)
        tvIncome.text = money(sum.income)
        tvExpense.text = money(sum.expense)

        val diff = sum.expense - lastSum.expense
        if (lastSum.expense > 0L) {
            val label = if (diff >= 0L) {
                getString(R.string.more_than_last)
            } else {
                getString(R.string.less_than_last)
            }
            tvVsLast.text = getString(R.string.vs_last_month) + ": " + label + " " + money(kotlin.math.abs(diff))
        } else {
            tvVsLast.text = ""
        }

        val dailyAvg = if (dayOfMonth > 0) sum.expense / dayOfMonth else 0L
        tvDailyAvg.text = money(dailyAvg)
        tvProjected.text = money(dailyAvg * daysInMonth)
        val rate = if (sum.income > 0L) {
            ((sum.income - sum.expense) * 100 / sum.income).toInt()
        } else {
            0
        }
        tvSavingsRate.text = "$rate%"

        val budgets = Store.budgets().filter { it.month == monthKey }
        val overall = budgets.firstOrNull { it.category == OVERALL_BUDGET_CATEGORY }
        val base = overall?.amount ?: sum.income
        val safeDaily = ((base - sum.expense).coerceAtLeast(0L) / daysLeft)
        tvSafeDaily.text = money(safeDaily)

        val todayStart = Dates.startOfDay(now)
        val todaySum = Store.monthSumForRange(todayStart, now)
        tvToday.text = money(todaySum.expense)
        val weekStart = Dates.startOfWeek(now)
        val weekSum = Store.monthSumForRange(weekStart, now)
        tvWeek.text = money(weekSum.expense)

        // Budget warning.
        var warnText = ""
        if (overall != null && sum.expense > overall.amount) {
            warnText = getString(R.string.over_budget_warn) + ": " +
                getString(R.string.over_by, money(sum.expense - overall.amount))
        } else {
            val overCats = budgets.filter { b ->
                b.category != OVERALL_BUDGET_CATEGORY &&
                    (Store.categoryExpenseMap(monthKey)[b.category] ?: 0L) > b.amount
            }
            if (overCats.isNotEmpty()) {
                warnText = getString(R.string.over_budget_warn) + ": " +
                    overCats.joinToString(", ") { it.category }
            }
        }
        if (warnText.isNotEmpty()) {
            cardBudgetWarn.visibility = View.VISIBLE
            tvBudgetWarn.text = warnText
        } else {
            cardBudgetWarn.visibility = View.GONE
        }

        // Daily bar chart.
        val daily = Store.dailyExpenseMap(monthKey)
        val bars = mutableListOf<Pair<String, Float>>()
        for (day in 1..daysInMonth) {
            val key = Dates.monthKey(now).substring(0, 7) +
                "-" + String.format(Locale.US, "%02d", day)
            bars.add(day.toString() to (daily[key] ?: 0L).toFloat())
        }
        chartDaily.data = bars

        // Category pie chart.
        val byCat = Store.categoryExpenseMap(monthKey)
        val sorted = byCat.entries.sortedByDescending { it.value }
        val top = sorted.take(7)
        val slices = mutableListOf<PieSlice>()
        for (i in top.indices) {
            val color = ContextCompat.getColor(ctx, chartColors[i % chartColors.size])
            slices.add(PieSlice(top[i].key, top[i].value, color))
        }
        if (sorted.size > 7) {
            val rest = sorted.drop(7).sumOf { it.value }
            val color = ContextCompat.getColor(ctx, chartColors[7])
            slices.add(PieSlice("অন্যান্য", rest, color))
        }
        chartPie.slices = slices
        chartPie.centerText = money(sum.expense)
        legendPie.removeAllViews()
        for (slice in slices) {
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(0, 6, 0, 6)
            val dot = View(ctx)
            val dotLp = LinearLayout.LayoutParams(28, 28)
            dotLp.marginEnd = 16
            dot.background = ContextCompat.getDrawable(ctx, R.drawable.bg_circle)
            dot.backgroundTintList = android.content.res.ColorStateList.valueOf(slice.color)
            row.addView(dot, dotLp)
            val label = TextView(ctx)
            label.text = slice.label
            label.setTextColor(ContextCompat.getColor(ctx, R.color.text))
            label.textSize = 14f
            val labelLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(label, labelLp)
            val amount = TextView(ctx)
            amount.text = money(slice.value)
            amount.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            amount.textSize = 14f
            row.addView(amount)
            legendPie.addView(row)
        }

        // Mess summary.
        val members = Store.members()
        if (members.isEmpty()) {
            tvMessSummary.text = getString(R.string.no_members)
        } else {
            val meals = Store.totalMealsInMonth(monthKey)
            val rate = Store.liveMealRate(monthKey)
            val cash = Store.cashInHand()
            val mealsText = String.format(Locale.US, "%.1f", meals)
            tvMessSummary.text = getString(R.string.total_meals) + ": " + mealsText +
                "  •  " + getString(R.string.live_rate) + ": " + money(rate) +
                "  •  " + getString(R.string.cash_in_hand) + ": " + money(cash)
        }
    }
}
