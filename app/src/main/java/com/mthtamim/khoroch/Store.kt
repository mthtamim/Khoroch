package com.mthtamim.khoroch

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

object Store {
    private const val PREFS = "khoroch_data"
    private lateinit var prefs: SharedPreferences

    fun init(ctx: Context) {
        if (!::prefs.isInitialized) {
            prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    private fun getArr(key: String): JSONArray {
        val raw = prefs.getString(key, null) ?: return JSONArray()
        return try {
            JSONArray(raw)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun putArr(key: String, arr: JSONArray) {
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun <T> loadList(key: String, parse: (JSONObject) -> T): MutableList<T> {
        val arr = getArr(key)
        val out = mutableListOf<T>()
        for (i in 0 until arr.length()) {
            try {
                out.add(parse(arr.getJSONObject(i)))
            } catch (e: Exception) {
                // Skip one bad row instead of losing the whole list.
            }
        }
        return out
    }

    private fun <T> saveList(key: String, list: List<T>, toJson: (T) -> JSONObject) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(toJson(item))
        }
        putArr(key, arr)
    }

    // ---- Collections ----

    fun transactions(): MutableList<Transaction> {
        return loadList("transactions") { Transaction.fromJson(it) }
    }

    fun saveTransactions(list: List<Transaction>) {
        saveList("transactions", list) { it.toJson() }
    }

    fun budgets(): MutableList<Budget> {
        return loadList("budgets") { Budget.fromJson(it) }
    }

    fun saveBudgets(list: List<Budget>) {
        saveList("budgets", list) { it.toJson() }
    }

    fun customCategories(): MutableList<String> {
        val arr = getArr("custom_categories")
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            out.add(arr.optString(i, ""))
        }
        return out.filter { it.isNotBlank() }.toMutableList()
    }

    fun saveCustomCategories(list: List<String>) {
        putArr("custom_categories", stringListToJson(list))
    }

    fun allCategories(): List<String> {
        val out = DEFAULT_CATEGORIES.toMutableList()
        for (c in customCategories()) {
            if (!out.contains(c)) {
                out.add(c)
            }
        }
        return out
    }

    fun goals(): MutableList<Goal> {
        return loadList("goals") { Goal.fromJson(it) }
    }

    fun saveGoals(list: List<Goal>) {
        saveList("goals", list) { it.toJson() }
    }

    fun debts(): MutableList<Debt> {
        return loadList("debts") { Debt.fromJson(it) }
    }

    fun saveDebts(list: List<Debt>) {
        saveList("debts", list) { it.toJson() }
    }

    fun recurring(): MutableList<Recurring> {
        return loadList("recurring") { Recurring.fromJson(it) }
    }

    fun saveRecurring(list: List<Recurring>) {
        saveList("recurring", list) { it.toJson() }
    }

    fun members(): MutableList<Member> {
        return loadList("members") { Member.fromJson(it) }
    }

    fun saveMembers(list: List<Member>) {
        saveList("members", list) { it.toJson() }
    }

    fun memberById(id: String): Member? {
        return members().firstOrNull { it.id == id }
    }

    fun memberName(id: String): String {
        return memberById(id)?.name ?: "—"
    }

    fun meals(): MutableList<MealRecord> {
        return loadList("meals") { MealRecord.fromJson(it) }
    }

    fun saveMeals(list: List<MealRecord>) {
        saveList("meals", list) { it.toJson() }
    }

    fun mealFor(memberId: String, dayKey: String): MealRecord? {
        return meals().firstOrNull { it.memberId == memberId && it.date == dayKey }
    }

    fun bazar(): MutableList<BazarRecord> {
        return loadList("bazar") { BazarRecord.fromJson(it) }
    }

    fun saveBazar(list: List<BazarRecord>) {
        saveList("bazar", list) { it.toJson() }
    }

    fun deposits(): MutableList<Deposit> {
        return loadList("deposits") { Deposit.fromJson(it) }
    }

    fun saveDeposits(list: List<Deposit>) {
        saveList("deposits", list) { it.toJson() }
    }

    fun utilityBills(): MutableList<UtilityBill> {
        return loadList("utility") { UtilityBill.fromJson(it) }
    }

    fun saveUtilityBills(list: List<UtilityBill>) {
        saveList("utility", list) { it.toJson() }
    }

    fun duties(): MutableList<DutyRecord> {
        return loadList("duty") { DutyRecord.fromJson(it) }
    }

    fun saveDuties(list: List<DutyRecord>) {
        saveList("duty", list) { it.toJson() }
    }

    fun swaps(): MutableList<SwapRequest> {
        return loadList("swaps") { SwapRequest.fromJson(it) }
    }

    fun saveSwaps(list: List<SwapRequest>) {
        saveList("swaps", list) { it.toJson() }
    }

    fun polls(): MutableList<Poll> {
        return loadList("polls") { Poll.fromJson(it) }
    }

    fun savePolls(list: List<Poll>) {
        saveList("polls", list) { it.toJson() }
    }

    fun complaints(): MutableList<Complaint> {
        return loadList("complaints") { Complaint.fromJson(it) }
    }

    fun saveComplaints(list: List<Complaint>) {
        saveList("complaints", list) { it.toJson() }
    }

    fun notices(): MutableList<Notice> {
        return loadList("notices") { Notice.fromJson(it) }
    }

    fun saveNotices(list: List<Notice>) {
        saveList("notices", list) { it.toJson() }
    }

    fun contacts(): MutableList<EmergencyContact> {
        return loadList("contacts") { EmergencyContact.fromJson(it) }
    }

    fun saveContacts(list: List<EmergencyContact>) {
        saveList("contacts", list) { it.toJson() }
    }

    fun closes(): MutableList<MonthClose> {
        return loadList("closes") { MonthClose.fromJson(it) }
    }

    fun saveCloses(list: List<MonthClose>) {
        saveList("closes", list) { it.toJson() }
    }

    fun audit(): MutableList<AuditEntry> {
        return loadList("audit") { AuditEntry.fromJson(it) }
    }

    fun addAudit(text: String) {
        val list = audit()
        list.add(0, AuditEntry(newId(), System.currentTimeMillis(), text))
        if (list.size > 200) {
            while (list.size > 200) {
                list.removeAt(list.size - 1)
            }
        }
        saveList("audit", list) { it.toJson() }
    }

    // ---- Carry-forward opening balances (memberId -> amount) ----

    fun carryBalances(): Map<String, Long> {
        val raw = prefs.getString("carry", null) ?: return emptyMap()
        return try {
            jsonToLongMap(JSONObject(raw))
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun setCarryBalances(map: Map<String, Long>) {
        prefs.edit().putString("carry", longMapToJson(map).toString()).apply()
    }

    fun openingBalanceOf(member: Member): Long {
        val carry = carryBalances()
        if (carry.containsKey(member.id)) {
            return carry[member.id] ?: member.openingBalance
        }
        return member.openingBalance
    }

    // ---- Settings ----

    fun theme(): String {
        return prefs.getString("theme", "dark") ?: "dark"
    }

    fun setTheme(value: String) {
        prefs.edit().putString("theme", value).apply()
    }

    fun role(): String {
        return prefs.getString("role", "super") ?: "super"
    }

    fun setRole(value: String) {
        prefs.edit().putString("role", value).apply()
    }

    fun isSuper(): Boolean {
        return role() == "super"
    }

    fun isManagerOrAbove(): Boolean {
        return role() == "super" || role() == "manager"
    }

    fun mealCharge(): Long {
        return prefs.getLong("meal_charge", 110L)
    }

    fun setMealCharge(value: Long) {
        prefs.edit().putLong("meal_charge", value).apply()
    }

    fun cutoffHour(): Int {
        return prefs.getInt("cutoff_hour", 22)
    }

    fun cutoffMinute(): Int {
        return prefs.getInt("cutoff_min", 0)
    }

    fun setCutoff(hour: Int, minute: Int) {
        prefs.edit().putInt("cutoff_hour", hour).putInt("cutoff_min", minute).apply()
    }

    fun cutoffText(): String {
        return String.format("%02d:%02d", cutoffHour(), cutoffMinute())
    }

    fun generateAccessCode(): String {
        val existing = members().map { it.code }.toSet()
        var code = ""
        var tries = 0
        while (tries < 20) {
            val n = 100000 + Random.nextInt(900000)
            code = "MM-$n"
            if (!existing.contains(code)) {
                return code
            }
            tries++
        }
        return code
    }

    // ---- Personal summaries ----

    data class MonthSum(val income: Long, val expense: Long, val count: Int)

    fun monthSum(monthKey: String): MonthSum {
        var income = 0L
        var expense = 0L
        var count = 0
        for (tx in transactions()) {
            if (Dates.monthKey(tx.date) == monthKey) {
                count++
                if (tx.type == "income") {
                    income += tx.amount
                } else {
                    expense += tx.amount
                }
            }
        }
        return MonthSum(income, expense, count)
    }

    fun monthSumForRange(from: Long, to: Long): MonthSum {
        var income = 0L
        var expense = 0L
        var count = 0
        for (tx in transactions()) {
            if (tx.date in from..to) {
                count++
                if (tx.type == "income") {
                    income += tx.amount
                } else {
                    expense += tx.amount
                }
            }
        }
        return MonthSum(income, expense, count)
    }

    fun dailyExpenseMap(monthKey: String): Map<String, Long> {
        val out = mutableMapOf<String, Long>()
        for (tx in transactions()) {
            if (tx.type == "expense" && Dates.monthKey(tx.date) == monthKey) {
                val day = Dates.dayKey(tx.date)
                out[day] = (out[day] ?: 0L) + tx.amount
            }
        }
        return out
    }

    fun categoryExpenseMap(monthKey: String): Map<String, Long> {
        val out = mutableMapOf<String, Long>()
        for (tx in transactions()) {
            if (tx.type == "expense" && Dates.monthKey(tx.date) == monthKey) {
                out[tx.category] = (out[tx.category] ?: 0L) + tx.amount
            }
        }
        return out
    }

    // ---- Mess math ----

    fun totalMealsInMonth(monthKey: String): Double {
        var total = 0.0
        for (m in meals()) {
            if (m.date.startsWith(monthKey)) {
                total += m.mealValue()
            }
        }
        return total
    }

    fun memberMealsInMonth(memberId: String, monthKey: String): Double {
        var total = 0.0
        for (m in meals()) {
            if (m.memberId == memberId && m.date.startsWith(monthKey)) {
                total += m.mealValue()
            }
        }
        return total
    }

    fun approvedBazarInMonth(monthKey: String): Long {
        var total = 0L
        for (b in bazar()) {
            if (b.status == "approved" && Dates.monthKey(b.date) == monthKey) {
                total += b.amount
            }
        }
        return total
    }

    fun liveMealRate(monthKey: String): Long {
        val meals = totalMealsInMonth(monthKey)
        if (meals <= 0.0) {
            return 0L
        }
        return (approvedBazarInMonth(monthKey).toDouble() / meals).toLong()
    }

    fun depositsInMonth(monthKey: String): Long {
        var total = 0L
        for (d in deposits()) {
            if (Dates.monthKey(d.date) == monthKey) {
                total += d.amount
            }
        }
        return total
    }

    fun memberDepositsInMonth(memberId: String, monthKey: String): Long {
        var total = 0L
        for (d in deposits()) {
            if (d.memberId == memberId && Dates.monthKey(d.date) == monthKey) {
                total += d.amount
            }
        }
        return total
    }

    fun memberUtilityShareInMonth(memberId: String, monthKey: String): Long {
        var total = 0L
        for (b in utilityBills()) {
            if (Dates.monthKey(b.date) == monthKey) {
                total += b.shares[memberId] ?: 0L
            }
        }
        return total
    }

    fun memberBalance(member: Member, monthKey: String): Long {
        val meals = memberMealsInMonth(member.id, monthKey)
        val mealCost = (meals * mealCharge()).toLong()
        val utility = memberUtilityShareInMonth(member.id, monthKey)
        val deposits = memberDepositsInMonth(member.id, monthKey)
        return openingBalanceOf(member) + deposits - mealCost - utility
    }

    fun cashInHand(): Long {
        var deposits = 0L
        for (d in deposits()) {
            deposits += d.amount
        }
        var bazar = 0L
        for (b in bazar()) {
            if (b.status == "approved") {
                bazar += b.amount
            }
        }
        var utility = 0L
        for (u in utilityBills()) {
            utility += u.amount
        }
        return deposits - bazar - utility
    }

    fun isTrxIdUsed(trxId: String): Boolean {
        if (trxId.isBlank()) {
            return false
        }
        val norm = trxId.trim().uppercase()
        for (d in deposits()) {
            if (d.trxId.trim().uppercase() == norm) {
                return true
            }
        }
        return false
    }

    // ---- Recurring auto-add ----

    fun applyDueRecurring(now: Long): Int {
        val list = recurring()
        var added = 0
        var changed = false
        val txs = transactions()
        for (i in list.indices) {
            val r = list[i]
            if (!r.active) {
                continue
            }
            var due = r.nextDue
            var guard = 0
            while (due <= now && guard < 366) {
                txs.add(
                    Transaction(
                        id = newId(),
                        type = r.type,
                        amount = r.amount,
                        category = r.category,
                        method = r.method,
                        tags = listOf("নিয়মিত"),
                        date = due,
                        note = r.title
                    )
                )
                added++
                changed = true
                due = when (r.period) {
                    "daily" -> Dates.addDays(due, 1)
                    "weekly" -> Dates.addDays(due, 7)
                    else -> Dates.addMonths(due, 1)
                }
                guard++
            }
            if (due != r.nextDue) {
                list[i] = r.copy(nextDue = due)
            }
        }
        if (changed) {
            saveTransactions(txs)
            saveRecurring(list)
        }
        return added
    }

    // ---- Backup / import / reset ----

    fun exportJson(): JSONObject {
        val root = JSONObject()
        fun putList(key: String, list: List<JSONObject>) {
            val arr = JSONArray()
            for (o in list) {
                arr.put(o)
            }
            root.put(key, arr)
        }
        putList("transactions", transactions().map { it.toJson() })
        putList("budgets", budgets().map { it.toJson() })
        putList("goals", goals().map { it.toJson() })
        putList("debts", debts().map { it.toJson() })
        putList("recurring", recurring().map { it.toJson() })
        putList("members", members().map { it.toJson() })
        putList("meals", meals().map { it.toJson() })
        putList("bazar", bazar().map { it.toJson() })
        putList("deposits", deposits().map { it.toJson() })
        putList("utility", utilityBills().map { it.toJson() })
        putList("duty", duties().map { it.toJson() })
        putList("swaps", swaps().map { it.toJson() })
        putList("polls", polls().map { it.toJson() })
        putList("complaints", complaints().map { it.toJson() })
        putList("notices", notices().map { it.toJson() })
        putList("contacts", contacts().map { it.toJson() })
        putList("closes", closes().map { it.toJson() })
        putList("audit", audit().map { it.toJson() })
        root.put("custom_categories", stringListToJson(customCategories()))
        root.put("carry", longMapToJson(carryBalances()))
        val settings = JSONObject()
        settings.put("meal_charge", mealCharge())
        settings.put("cutoff_hour", cutoffHour())
        settings.put("cutoff_min", cutoffMinute())
        root.put("settings", settings)
        root.put("app", "khoroch")
        root.put("version", 1)
        return root
    }

    fun importJson(root: JSONObject): Boolean {
        return try {
            if (root.optString("app", "") != "khoroch") {
                return false
            }
            fun <T> readList(key: String, parse: (JSONObject) -> T): List<T> {
                val arr = root.optJSONArray(key) ?: return emptyList()
                val out = mutableListOf<T>()
                for (i in 0 until arr.length()) {
                    try {
                        out.add(parse(arr.getJSONObject(i)))
                    } catch (e: Exception) {
                        // Skip one bad row.
                    }
                }
                return out
            }
            saveTransactions(readList("transactions") { Transaction.fromJson(it) })
            saveBudgets(readList("budgets") { Budget.fromJson(it) })
            saveGoals(readList("goals") { Goal.fromJson(it) })
            saveDebts(readList("debts") { Debt.fromJson(it) })
            saveRecurring(readList("recurring") { Recurring.fromJson(it) })
            saveMembers(readList("members") { Member.fromJson(it) })
            saveMeals(readList("meals") { MealRecord.fromJson(it) })
            saveBazar(readList("bazar") { BazarRecord.fromJson(it) })
            saveDeposits(readList("deposits") { Deposit.fromJson(it) })
            saveUtilityBills(readList("utility") { UtilityBill.fromJson(it) })
            saveDuties(readList("duty") { DutyRecord.fromJson(it) })
            saveSwaps(readList("swaps") { SwapRequest.fromJson(it) })
            savePolls(readList("polls") { Poll.fromJson(it) })
            saveComplaints(readList("complaints") { Complaint.fromJson(it) })
            saveNotices(readList("notices") { Notice.fromJson(it) })
            saveContacts(readList("contacts") { EmergencyContact.fromJson(it) })
            saveCloses(readList("closes") { MonthClose.fromJson(it) })
            saveList("audit", readList("audit") { AuditEntry.fromJson(it) }) { it.toJson() }
            saveCustomCategories(jsonToStringList(root.optJSONArray("custom_categories")))
            setCarryBalances(jsonToLongMap(root.optJSONObject("carry")))
            val settings = root.optJSONObject("settings")
            if (settings != null) {
                setMealCharge(settings.optLong("meal_charge", mealCharge()))
                setCutoff(settings.optInt("cutoff_hour", cutoffHour()), settings.optInt("cutoff_min", cutoffMinute()))
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun resetAll() {
        val keys = listOf(
            "transactions", "budgets", "custom_categories", "goals", "debts",
            "recurring", "members", "meals", "bazar", "deposits", "utility",
            "duty", "swaps", "polls", "complaints", "notices", "contacts",
            "closes", "audit", "carry"
        )
        val edit = prefs.edit()
        for (k in keys) {
            edit.remove(k)
        }
        edit.apply()
    }
}
