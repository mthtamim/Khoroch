package com.mthtamim.khoroch

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import org.json.JSONObject

class PlanFragment : Fragment() {

    private lateinit var listBudgets: LinearLayout
    private lateinit var listRecurring: LinearLayout
    private lateinit var listGoals: LinearLayout
    private lateinit var listDebts: LinearLayout

    private var backupContent = ""

    private val createBackupDoc =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                try {
                    requireContext().contentResolver.openOutputStream(uri)?.use {
                        it.write(backupContent.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(requireContext(), R.string.export_done, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), R.string.export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }

    private val openBackupDoc =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    val text = requireContext().contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: ""
                    val ok = Store.importJson(JSONObject(text))
                    if (ok) {
                        Toast.makeText(requireContext(), R.string.import_done, Toast.LENGTH_SHORT).show()
                        refresh()
                    } else {
                        Toast.makeText(requireContext(), R.string.import_failed, Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), R.string.import_failed, Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_plan, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        listBudgets = view.findViewById(R.id.listBudgets)
        listRecurring = view.findViewById(R.id.listRecurring)
        listGoals = view.findViewById(R.id.listGoals)
        listDebts = view.findViewById(R.id.listDebts)

        view.findViewById<Button>(R.id.btnSetBudget).setOnClickListener { showBudgetDialog() }
        view.findViewById<Button>(R.id.btnCopyBudget).setOnClickListener { copyLastMonthBudgets() }
        view.findViewById<Button>(R.id.btnAddRecurring).setOnClickListener { showRecurringDialog(null) }
        view.findViewById<Button>(R.id.btnAddGoal).setOnClickListener { showGoalDialog() }
        view.findViewById<Button>(R.id.btnAddDebt).setOnClickListener { showDebtDialog() }
        view.findViewById<Button>(R.id.btnBackupExport).setOnClickListener {
            backupContent = Store.exportJson().toString(2)
            createBackupDoc.launch("khoroch-backup.json")
        }
        view.findViewById<Button>(R.id.btnBackupImport).setOnClickListener {
            openBackupDoc.launch(arrayOf("application/json"))
        }
        view.findViewById<Button>(R.id.btnResetAll).setOnClickListener {
            Dialogs.confirm(
                requireContext(),
                getString(R.string.reset_all),
                getString(R.string.confirm_reset)
            ) {
                Store.resetAll()
                refresh()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        refreshBudgets()
        refreshRecurring()
        refreshGoals()
        refreshDebts()
    }

    // ---- Budgets ----

    private fun refreshBudgets() {
        val ctx = requireContext()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        val budgets = Store.budgets().filter { it.month == monthKey }
        val spentByCat = Store.categoryExpenseMap(monthKey)
        val totalExpense = Store.monthSum(monthKey).expense
        listBudgets.removeAllViews()
        if (budgets.isEmpty()) {
            listBudgets.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        val inflater = LayoutInflater.from(ctx)
        val sorted = budgets.sortedWith(
            compareBy<Budget> { it.category != OVERALL_BUDGET_CATEGORY }.thenBy { it.category }
        )
        for (b in sorted) {
            val row = inflater.inflate(R.layout.item_budget, listBudgets, false)
            val spent = if (b.category == OVERALL_BUDGET_CATEGORY) {
                totalExpense
            } else {
                spentByCat[b.category] ?: 0L
            }
            row.findViewById<TextView>(R.id.tvTitle).text = b.category
            val sub = if (spent > b.amount) {
                getString(R.string.over_by, money(spent - b.amount))
            } else {
                getString(R.string.remaining, money(b.amount - spent))
            }
            row.findViewById<TextView>(R.id.tvSub).text =
                getString(R.string.spent_of, money(spent), money(b.amount)) + " • " + sub
            val pct = if (b.amount > 0L) (spent * 100 / b.amount).toInt() else 0
            val bar = row.findViewById<ProgressBar>(R.id.pbBar)
            bar.progress = pct.coerceAtMost(100)
            if (spent > b.amount) {
                bar.progressTintList =
                    android.content.res.ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(ctx, R.color.error)
                    )
            }
            row.setOnClickListener { showBudgetDialog(b) }
            listBudgets.addView(row)
        }
    }

    private fun showBudgetDialog(existing: Budget? = null) {
        val ctx = requireContext()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        val categories = listOf(OVERALL_BUDGET_CATEGORY) + Store.allCategories()
        val selected = if (existing != null) {
            categories.indexOf(existing.category).let { if (it < 0) 0 else it }
        } else {
            0
        }
        FormBuilder(ctx)
            .addSpinner("category", getString(R.string.category), categories, selected)
            .addNumber("amount", getString(R.string.amount), existing?.amount?.toString() ?: "")
            .show(getString(R.string.set_budget), getString(R.string.save)) { values, _ ->
                val category = values["category"] ?: OVERALL_BUDGET_CATEGORY
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (amount == null || amount < 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val list = Store.budgets()
                val old = list.firstOrNull { it.month == monthKey && it.category == category }
                if (old != null) {
                    list.remove(old)
                }
                list.add(Budget(existing?.id ?: newId(), category, amount, monthKey))
                Store.saveBudgets(list)
                refreshBudgets()
                true
            }
    }

    private fun copyLastMonthBudgets() {
        val ctx = requireContext()
        val now = System.currentTimeMillis()
        val thisKey = Dates.monthKey(now)
        val lastKey = Dates.monthKey(Dates.addMonths(now, -1))
        val last = Store.budgets().filter { it.month == lastKey }
        if (last.isEmpty()) {
            Toast.makeText(ctx, R.string.no_data, Toast.LENGTH_SHORT).show()
            return
        }
        val list = Store.budgets().toMutableList()
        list.removeAll { it.month == thisKey }
        for (b in last) {
            list.add(Budget(newId(), b.category, b.amount, thisKey))
        }
        Store.saveBudgets(list)
        Toast.makeText(ctx, R.string.copied, Toast.LENGTH_SHORT).show()
        refreshBudgets()
    }

    // ---- Recurring ----

    private fun refreshRecurring() {
        val ctx = requireContext()
        listRecurring.removeAllViews()
        val list = Store.recurring().sortedBy { it.nextDue }
        if (list.isEmpty()) {
            listRecurring.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        for (r in list) {
            val periodText = when (r.period) {
                "daily" -> getString(R.string.period_daily)
                "weekly" -> getString(R.string.period_weekly)
                else -> getString(R.string.period_monthly)
            }
            val line1 = r.title + " • " + periodText + if (r.active) "" else " • " + getString(R.string.inactive)
            val line2 = money(r.amount) + " • " + getString(R.string.next_due) + ": " + Dates.dateTitle(r.nextDue)
            val row = Rows.simple(ctx, listRecurring, line1, line2) {
                showRecurringOptions(r)
            }
            listRecurring.addView(row)
        }
    }

    private fun showRecurringOptions(r: Recurring) {
        val ctx = requireContext()
        val items = arrayOf(
            if (r.active) getString(R.string.pause) else getString(R.string.resume),
            getString(R.string.delete),
            getString(R.string.cancel)
        )
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle(r.title)
            .setItems(items) { dialog, which ->
                when (which) {
                    0 -> {
                        val list = Store.recurring()
                        val idx = list.indexOfFirst { it.id == r.id }
                        if (idx >= 0) {
                            list[idx] = r.copy(active = !r.active)
                            Store.saveRecurring(list)
                            refreshRecurring()
                        }
                        dialog.dismiss()
                    }
                    1 -> {
                        Dialogs.confirm(ctx, getString(R.string.delete), r.title) {
                            val list = Store.recurring().toMutableList()
                            list.removeAll { it.id == r.id }
                            Store.saveRecurring(list)
                            refreshRecurring()
                        }
                    }
                    else -> dialog.dismiss()
                }
            }
            .show()
    }

    private fun showRecurringDialog(existing: Recurring?) {
        val ctx = requireContext()
        val typeItems = listOf(getString(R.string.expense), getString(R.string.income))
        val periodItems = listOf(
            getString(R.string.period_daily),
            getString(R.string.period_weekly),
            getString(R.string.period_monthly)
        )
        val periodKeys = listOf("daily", "weekly", "monthly")
        val categories = Store.allCategories()
        FormBuilder(ctx)
            .addText("title", getString(R.string.title), existing?.title ?: "")
            .addSpinner("type", getString(R.string.type), typeItems, if (existing?.type == "income") 1 else 0)
            .addNumber("amount", getString(R.string.amount), existing?.amount?.toString() ?: "")
            .addSpinner("category", getString(R.string.category), categories, categories.indexOf(existing?.category).let { if (it < 0) 0 else it })
            .addSpinner("method", getString(R.string.method), PAYMENT_METHODS, PAYMENT_METHODS.indexOf(existing?.method).let { if (it < 0) 0 else it })
            .addSpinner("period", getString(R.string.period), periodItems, periodKeys.indexOf(existing?.period).let { if (it < 0) 2 else it })
            .addDate("nextDue", getString(R.string.next_due), existing?.nextDue ?: System.currentTimeMillis())
            .show(getString(R.string.new_recurring), getString(R.string.save)) { values, _ ->
                val title = values["title"] ?: ""
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (title.isBlank() || amount == null || amount < 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val type = if (values["type"] == getString(R.string.income)) "income" else "expense"
                val period = periodKeys[periodItems.indexOf(values["period"] ?: periodItems[2]).let { if (it < 0) 2 else it }]
                val nextDue = (values["nextDue"] ?: "").toLongOrNull() ?: System.currentTimeMillis()
                val list = Store.recurring()
                if (existing != null) {
                    val idx = list.indexOfFirst { it.id == existing.id }
                    if (idx >= 0) {
                        list[idx] = existing.copy(
                            title = title, type = type, amount = amount,
                            category = values["category"] ?: "অন্যান্য",
                            method = values["method"] ?: "ক্যাশ",
                            period = period, nextDue = nextDue
                        )
                    }
                } else {
                    list.add(
                        Recurring(
                            id = newId(), title = title, type = type, amount = amount,
                            category = values["category"] ?: "অন্যান্য",
                            method = values["method"] ?: "ক্যাশ",
                            period = period, nextDue = nextDue, active = true
                        )
                    )
                }
                Store.saveRecurring(list)
                refreshRecurring()
                true
            }
    }

    // ---- Goals ----

    private fun refreshGoals() {
        val ctx = requireContext()
        listGoals.removeAllViews()
        val list = Store.goals()
        if (list.isEmpty()) {
            listGoals.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        val inflater = LayoutInflater.from(ctx)
        for (g in list) {
            val row = inflater.inflate(R.layout.item_budget, listGoals, false)
            row.findViewById<TextView>(R.id.tvTitle).text = g.name
            row.findViewById<TextView>(R.id.tvSub).text =
                getString(R.string.saved_amount) + ": " + money(g.saved) + " / " +
                    getString(R.string.target) + ": " + money(g.target)
            val pct = if (g.target > 0L) (g.saved * 100 / g.target).toInt() else 0
            row.findViewById<ProgressBar>(R.id.pbBar).progress = pct.coerceAtMost(100)
            row.setOnClickListener { showGoalOptions(g) }
            listGoals.addView(row)
        }
    }

    private fun showGoalDialog() {
        val ctx = requireContext()
        FormBuilder(ctx)
            .addText("name", getString(R.string.title), "")
            .addNumber("target", getString(R.string.target), "")
            .show(getString(R.string.new_goal), getString(R.string.save)) { values, _ ->
                val name = values["name"] ?: ""
                val target = (values["target"] ?: "").toLongOrNull()
                if (name.isBlank() || target == null || target <= 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val list = Store.goals()
                list.add(Goal(newId(), name, target, 0L))
                Store.saveGoals(list)
                refreshGoals()
                true
            }
    }

    private fun showGoalOptions(g: Goal) {
        val ctx = requireContext()
        val items = arrayOf(getString(R.string.deposit), getString(R.string.withdraw), getString(R.string.delete))
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle(g.name)
            .setItems(items) { dialog, which ->
                when (which) {
                    0, 1 -> {
                        val isDeposit = which == 0
                        Dialogs.input(
                            ctx,
                            if (isDeposit) getString(R.string.deposit) else getString(R.string.withdraw),
                            getString(R.string.amount),
                            "",
                            android.text.InputType.TYPE_CLASS_NUMBER
                        ) { text ->
                            val amount = text.toLongOrNull() ?: 0L
                            if (amount <= 0L) {
                                return@input
                            }
                            val list = Store.goals()
                            val idx = list.indexOfFirst { it.id == g.id }
                            if (idx >= 0) {
                                val saved = if (isDeposit) {
                                    list[idx].saved + amount
                                } else {
                                    (list[idx].saved - amount).coerceAtLeast(0L)
                                }
                                list[idx] = list[idx].copy(saved = saved)
                                Store.saveGoals(list)
                                refreshGoals()
                            }
                        }
                        dialog.dismiss()
                    }
                    2 -> {
                        Dialogs.confirm(ctx, getString(R.string.delete), g.name) {
                            val list = Store.goals().toMutableList()
                            list.removeAll { it.id == g.id }
                            Store.saveGoals(list)
                            refreshGoals()
                        }
                    }
                }
            }
            .show()
    }

    // ---- Debts ----

    private fun refreshDebts() {
        val ctx = requireContext()
        listDebts.removeAllViews()
        val list = Store.debts().sortedByDescending { it.date }
        if (list.isEmpty()) {
            listDebts.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        for (d in list) {
            val dir = if (d.direction == "owes_me") getString(R.string.owes_me) else getString(R.string.i_owe)
            val status = if (d.settled) " • " + getString(R.string.settled) else ""
            val line1 = d.person + " • " + dir + status
            val line2 = money(d.amount) + " • " + Dates.dateTitle(d.date) +
                if (d.note.isNotBlank()) " • " + d.note else ""
            listDebts.addView(
                Rows.simple(ctx, listDebts, line1, line2) { showDebtOptions(d) }
            )
        }
    }

    private fun showDebtDialog() {
        val ctx = requireContext()
        val dirItems = listOf(getString(R.string.owes_me), getString(R.string.i_owe))
        FormBuilder(ctx)
            .addText("person", getString(R.string.person_hint), "")
            .addNumber("amount", getString(R.string.amount), "")
            .addSpinner("direction", getString(R.string.type), dirItems, 0)
            .addText("note", getString(R.string.note), "")
            .addDate("date", getString(R.string.date), System.currentTimeMillis())
            .show(getString(R.string.new_debt), getString(R.string.save)) { values, _ ->
                val person = values["person"] ?: ""
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (person.isBlank() || amount == null || amount <= 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val direction = if (values["direction"] == getString(R.string.i_owe)) "i_owe" else "owes_me"
                val date = (values["date"] ?: "").toLongOrNull() ?: System.currentTimeMillis()
                val list = Store.debts()
                list.add(
                    Debt(
                        id = newId(), person = person, amount = amount, direction = direction,
                        note = values["note"] ?: "", date = date, settled = false
                    )
                )
                Store.saveDebts(list)
                refreshDebts()
                true
            }
    }

    private fun showDebtOptions(d: Debt) {
        val ctx = requireContext()
        val items = arrayOf(getString(R.string.mark_settled), getString(R.string.delete))
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle(d.person)
            .setItems(items) { dialog, which ->
                when (which) {
                    0 -> {
                        val list = Store.debts()
                        val idx = list.indexOfFirst { it.id == d.id }
                        if (idx >= 0) {
                            list[idx] = list[idx].copy(settled = !list[idx].settled)
                            Store.saveDebts(list)
                            refreshDebts()
                        }
                        dialog.dismiss()
                    }
                    1 -> {
                        Dialogs.confirm(ctx, getString(R.string.delete), d.person) {
                            val list = Store.debts().toMutableList()
                            list.removeAll { it.id == d.id }
                            Store.saveDebts(list)
                            refreshDebts()
                        }
                    }
                }
            }
            .show()
    }
}
