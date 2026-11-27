package com.mthtamim.khoroch

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.util.Calendar
import java.util.Locale

class MessFragment : Fragment() {

    private lateinit var chips: List<Button>
    private lateinit var sections: List<View>

    private lateinit var listMembers: LinearLayout
    private lateinit var tvMealDate: TextView
    private lateinit var tvMealSummary: TextView
    private lateinit var listMeals: LinearLayout
    private lateinit var tvBazarTotal: TextView
    private lateinit var listBazar: LinearLayout
    private lateinit var tvDepositTotal: TextView
    private lateinit var listDeposits: LinearLayout
    private lateinit var listUtility: LinearLayout
    private lateinit var listDuty: LinearLayout
    private lateinit var listSwaps: LinearLayout
    private lateinit var listPolls: LinearLayout
    private lateinit var listComplaints: LinearLayout
    private lateinit var listNotices: LinearLayout
    private lateinit var listContacts: LinearLayout
    private lateinit var tvAuditSummary: TextView
    private lateinit var listAudit: LinearLayout
    private lateinit var listAuditLog: LinearLayout

    private var section = 0
    private var mealDate = Dates.startOfDay(System.currentTimeMillis())
    private var auditCsv = ""

    private val createCsvDoc =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
            if (uri != null) {
                try {
                    requireContext().contentResolver.openOutputStream(uri)?.use {
                        it.write(auditCsv.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(requireContext(), R.string.export_done, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), R.string.export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_mess, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        listMembers = view.findViewById(R.id.listMembers)
        tvMealDate = view.findViewById(R.id.tvMealDate)
        tvMealSummary = view.findViewById(R.id.tvMealSummary)
        listMeals = view.findViewById(R.id.listMeals)
        tvBazarTotal = view.findViewById(R.id.tvBazarTotal)
        listBazar = view.findViewById(R.id.listBazar)
        tvDepositTotal = view.findViewById(R.id.tvDepositTotal)
        listDeposits = view.findViewById(R.id.listDeposits)
        listUtility = view.findViewById(R.id.listUtility)
        listDuty = view.findViewById(R.id.listDuty)
        listSwaps = view.findViewById(R.id.listSwaps)
        listPolls = view.findViewById(R.id.listPolls)
        listComplaints = view.findViewById(R.id.listComplaints)
        listNotices = view.findViewById(R.id.listNotices)
        listContacts = view.findViewById(R.id.listContacts)
        tvAuditSummary = view.findViewById(R.id.tvAuditSummary)
        listAudit = view.findViewById(R.id.listAudit)
        listAuditLog = view.findViewById(R.id.listAuditLog)

        chips = listOf(
            view.findViewById(R.id.chipMembers),
            view.findViewById(R.id.chipMeals),
            view.findViewById(R.id.chipBazar),
            view.findViewById(R.id.chipDeposits),
            view.findViewById(R.id.chipUtility),
            view.findViewById(R.id.chipDuty),
            view.findViewById(R.id.chipCommunity),
            view.findViewById(R.id.chipAudit)
        )
        sections = listOf(
            view.findViewById(R.id.secMembers),
            view.findViewById(R.id.secMeals),
            view.findViewById(R.id.secBazar),
            view.findViewById(R.id.secDeposits),
            view.findViewById(R.id.secUtility),
            view.findViewById(R.id.secDuty),
            view.findViewById(R.id.secCommunity),
            view.findViewById(R.id.secAudit)
        )
        for (i in chips.indices) {
            chips[i].setOnClickListener { selectSection(i) }
        }

        view.findViewById<Button>(R.id.btnAddMember).setOnClickListener { showMemberDialog(null) }
        view.findViewById<Button>(R.id.btnMealPrev).setOnClickListener {
            mealDate = Dates.addDays(mealDate, -1)
            refreshMeals()
        }
        view.findViewById<Button>(R.id.btnMealNext).setOnClickListener {
            mealDate = Dates.addDays(mealDate, 1)
            refreshMeals()
        }
        view.findViewById<Button>(R.id.btnAddBazar).setOnClickListener { showBazarDialog() }
        view.findViewById<Button>(R.id.btnAddDeposit).setOnClickListener { showDepositDialog() }
        view.findViewById<Button>(R.id.btnAddUtility).setOnClickListener { showUtilityDialog() }
        view.findViewById<Button>(R.id.btnMakeSchedule).setOnClickListener { makeDutySchedule() }
        view.findViewById<Button>(R.id.btnAddSwap).setOnClickListener { showSwapDialog() }
        view.findViewById<Button>(R.id.btnAddPoll).setOnClickListener { showPollDialog() }
        view.findViewById<Button>(R.id.btnAddComplaint).setOnClickListener { showComplaintDialog() }
        view.findViewById<Button>(R.id.btnAddNotice).setOnClickListener { showNoticeDialog() }
        view.findViewById<Button>(R.id.btnAddContact).setOnClickListener { showContactDialog() }
        view.findViewById<Button>(R.id.btnCloseMonth).setOnClickListener { closeMonth() }
        view.findViewById<Button>(R.id.btnAuditExport).setOnClickListener {
            createCsvDoc.launch("khoroch-mess-audit.csv")
        }
    }

    override fun onResume() {
        super.onResume()
        selectSection(section)
    }

    private fun selectSection(index: Int) {
        section = index
        val ctx = requireContext()
        for (i in chips.indices) {
            if (i == index) {
                chips[i].setBackgroundResource(R.drawable.bg_chip_selected)
                chips[i].setTextColor(ContextCompat.getColor(ctx, android.R.color.white))
                sections[i].visibility = View.VISIBLE
            } else {
                chips[i].setBackgroundResource(R.drawable.bg_chip)
                chips[i].setTextColor(ctx.attrColor(R.attr.colorOnSurface))
                sections[i].visibility = View.GONE
            }
        }
        when (index) {
            0 -> refreshMembers()
            1 -> refreshMeals()
            2 -> refreshBazar()
            3 -> refreshDeposits()
            4 -> refreshUtility()
            5 -> refreshDuty()
            6 -> refreshCommunity()
            7 -> refreshAudit()
        }
    }

    private fun needMembers(): Boolean {
        if (Store.members().isEmpty()) {
            Toast.makeText(requireContext(), R.string.add_member_first, Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    // ---- Members ----

    private fun refreshMembers() {
        val ctx = requireContext()
        listMembers.removeAllViews()
        val members = Store.members().sortedBy { it.name }
        if (members.isEmpty()) {
            listMembers.addView(Rows.empty(ctx, getString(R.string.no_members)))
            return
        }
        for (m in members) {
            val roleText = when (m.role) {
                "super" -> getString(R.string.role_super)
                "manager" -> getString(R.string.role_manager)
                else -> getString(R.string.role_member)
            }
            val line1 = m.name + " • " + roleText +
                if (m.room.isNotBlank()) " • " + m.room + "/" + m.seat else ""
            val line2 = m.code + " • " + getString(R.string.opening_balance) + ": " +
                money(Store.openingBalanceOf(m)) + if (m.autoOff) " • " + getString(R.string.auto_off) else ""
            listMembers.addView(
                Rows.simple(ctx, listMembers, line1, line2) { showMemberDialog(m) }
            )
        }
    }

    private fun showMemberDialog(existing: Member?) {
        val ctx = requireContext()
        if (!Store.isSuper()) {
            Toast.makeText(ctx, R.string.need_super, Toast.LENGTH_SHORT).show()
            return
        }
        val roleItems = listOf(
            getString(R.string.role_super),
            getString(R.string.role_manager),
            getString(R.string.role_member)
        )
        val roleKeys = listOf("super", "manager", "member")
        val roleIndex = roleKeys.indexOf(existing?.role).let { if (it < 0) 2 else it }
        FormBuilder(ctx)
            .addText("name", getString(R.string.member_name), existing?.name ?: "")
            .addSpinner("role", getString(R.string.role), roleItems, roleIndex)
            .addText("room", getString(R.string.room), existing?.room ?: "")
            .addText("seat", getString(R.string.seat), existing?.seat ?: "")
            .addNumber("opening", getString(R.string.opening_balance), existing?.openingBalance?.toString() ?: "0")
            .addText("phone", getString(R.string.phone), existing?.phone ?: "")
            .addCheck("autoOff", getString(R.string.auto_off), existing?.autoOff ?: false)
            .show(getString(R.string.new_member), getString(R.string.save)) { values, checks ->
                val name = values["name"] ?: ""
                if (name.isBlank()) {
                    Toast.makeText(ctx, R.string.member_name_hint, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val role = roleKeys[roleItems.indexOf(values["role"] ?: roleItems[2]).let { if (it < 0) 2 else it }]
                val opening = (values["opening"] ?: "0").toLongOrNull() ?: 0L
                val list = Store.members()
                if (existing != null) {
                    val idx = list.indexOfFirst { it.id == existing.id }
                    if (idx >= 0) {
                        list[idx] = existing.copy(
                            name = name, role = role,
                            room = values["room"] ?: "", seat = values["seat"] ?: "",
                            openingBalance = opening, phone = values["phone"] ?: "",
                            autoOff = checks["autoOff"] ?: false
                        )
                    }
                } else {
                    list.add(
                        Member(
                            id = newId(), name = name, role = role,
                            room = values["room"] ?: "", seat = values["seat"] ?: "",
                            code = Store.generateAccessCode(), openingBalance = opening,
                            phone = values["phone"] ?: "", autoOff = checks["autoOff"] ?: false
                        )
                    )
                }
                Store.saveMembers(list)
                refreshMembers()
                true
            }
    }

    // ---- Meals ----

    private fun refreshMeals() {
        val ctx = requireContext()
        tvMealDate.text = Dates.dayTitle(mealDate)
        listMeals.removeAllViews()
        val members = Store.members().sortedBy { it.name }
        if (members.isEmpty()) {
            listMeals.addView(Rows.empty(ctx, getString(R.string.no_members)))
            tvMealSummary.text = ""
            return
        }
        val dayKey = Dates.dayKey(mealDate)
        var totalMeals = 0.0
        var cook = 0
        for (m in members) {
            val record = Store.mealFor(m.id, dayKey)
            val value = record?.mealValue() ?: 0.0
            totalMeals += value
            cook += record?.cookCount() ?: 0
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = android.view.Gravity.CENTER_VERTICAL
            row.setPadding(0, 10, 0, 10)

            val nameTv = TextView(ctx)
            nameTv.text = m.name + if (m.autoOff) " (" + getString(R.string.auto_off) + ")" else ""
            nameTv.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
            nameTv.textSize = 14f
            val nameLp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(nameTv, nameLp)

            val labels = listOf(getString(R.string.breakfast), getString(R.string.lunch), getString(R.string.dinner))
            val states = listOf(record?.breakfast ?: false, record?.lunch ?: false, record?.dinner ?: false)
            for (i in 0 until 3) {
                val btn = Button(ctx)
                btn.text = labels[i]
                btn.textSize = 12f
                btn.setPadding(4, 0, 4, 0)
                if (states[i]) {
                    btn.setBackgroundResource(R.drawable.bg_chip_selected)
                    btn.setTextColor(ContextCompat.getColor(ctx, android.R.color.white))
                } else {
                    btn.setBackgroundResource(R.drawable.bg_chip)
                    btn.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
                }
                if (m.autoOff) {
                    btn.alpha = 0.4f
                }
                val btnLp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                btnLp.marginEnd = 6
                row.addView(btn, btnLp)
                btn.setOnClickListener {
                    if (m.autoOff) {
                        return@setOnClickListener
                    }
                    if (!canEditMeals()) {
                        Toast.makeText(ctx, R.string.cutoff_passed, Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    toggleMeal(m, dayKey, i)
                }
            }

            val guests = (record?.guestBreakfast ?: 0) + (record?.guestLunch ?: 0) + (record?.guestDinner ?: 0)
            val guestTv = TextView(ctx)
            guestTv.text = getString(R.string.guest) + ": " + guests
            guestTv.setTextColor(ctx.attrColor(R.attr.colorOnSurfaceVariant))
            guestTv.textSize = 12f
            val guestLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            guestLp.marginEnd = 6
            row.addView(guestTv, guestLp)

            val minusBtn = Button(ctx)
            minusBtn.text = "−"
            minusBtn.setBackgroundResource(R.drawable.bg_chip)
            minusBtn.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
            val minusLp = LinearLayout.LayoutParams(64, LinearLayout.LayoutParams.WRAP_CONTENT)
            minusLp.marginEnd = 4
            row.addView(minusBtn, minusLp)
            minusBtn.setOnClickListener {
                if (m.autoOff || !canEditMeals()) {
                    return@setOnClickListener
                }
                changeGuest(m, dayKey, -1)
            }

            val plusBtn = Button(ctx)
            plusBtn.text = "+"
            plusBtn.setBackgroundResource(R.drawable.bg_chip)
            plusBtn.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
            val plusLp = LinearLayout.LayoutParams(64, LinearLayout.LayoutParams.WRAP_CONTENT)
            row.addView(plusBtn, plusLp)
            plusBtn.setOnClickListener {
                if (m.autoOff || !canEditMeals()) {
                    return@setOnClickListener
                }
                changeGuest(m, dayKey, 1)
            }

            listMeals.addView(row)
        }
        val mealsText = String.format(Locale.US, "%.1f", totalMeals)
        tvMealSummary.text = getString(R.string.meal_value, mealsText) + "  •  " +
            getString(R.string.cook_count, cook.toString()) + "  •  " +
            getString(R.string.meal_charge) + ": " + money(Store.mealCharge())
    }

    private fun canEditMeals(): Boolean {
        val todayKey = Dates.dayKey(System.currentTimeMillis())
        if (Dates.dayKey(mealDate) != todayKey) {
            return true
        }
        val now = Dates.cal(System.currentTimeMillis())
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val cutoffMinutes = Store.cutoffHour() * 60 + Store.cutoffMinute()
        return nowMinutes <= cutoffMinutes
    }

    private fun toggleMeal(member: Member, dayKey: String, slot: Int) {
        val list = Store.meals()
        val idx = list.indexOfFirst { it.memberId == member.id && it.date == dayKey }
        val old = if (idx >= 0) list[idx] else MealRecord(newId(), member.id, dayKey, false, false, false, 0, 0, 0)
        val updated = when (slot) {
            0 -> old.copy(breakfast = !old.breakfast)
            1 -> old.copy(lunch = !old.lunch)
            else -> old.copy(dinner = !old.dinner)
        }
        if (idx >= 0) {
            list[idx] = updated
        } else {
            list.add(updated)
        }
        Store.saveMeals(list)
        refreshMeals()
    }

    private fun changeGuest(member: Member, dayKey: String, delta: Int) {
        val list = Store.meals()
        val idx = list.indexOfFirst { it.memberId == member.id && it.date == dayKey }
        val old = if (idx >= 0) list[idx] else MealRecord(newId(), member.id, dayKey, false, false, false, 0, 0, 0)
        // Guests attach to the first meal that is on: lunch, then dinner, then breakfast.
        var updated = old
        if (delta > 0) {
            updated = when {
                old.lunch -> old.copy(guestLunch = old.guestLunch + 1)
                old.dinner -> old.copy(guestDinner = old.guestDinner + 1)
                old.breakfast -> old.copy(guestBreakfast = old.guestBreakfast + 1)
                else -> old.copy(guestLunch = old.guestLunch + 1)
            }
        } else {
            updated = when {
                old.guestLunch > 0 -> old.copy(guestLunch = old.guestLunch - 1)
                old.guestDinner > 0 -> old.copy(guestDinner = old.guestDinner - 1)
                old.guestBreakfast > 0 -> old.copy(guestBreakfast = old.guestBreakfast - 1)
                else -> old
            }
        }
        if (idx >= 0) {
            list[idx] = updated
        } else if (updated != old) {
            list.add(updated)
        }
        Store.saveMeals(list)
        refreshMeals()
    }

    // ---- Bazar ----

    private fun refreshBazar() {
        val ctx = requireContext()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        tvBazarTotal.text = getString(R.string.total_expense) + ": " +
            money(Store.approvedBazarInMonth(monthKey)) + " • " +
            getString(R.string.live_rate) + ": " + money(Store.liveMealRate(monthKey))
        listBazar.removeAllViews()
        val list = Store.bazar().sortedByDescending { it.date }
        if (list.isEmpty()) {
            listBazar.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        for (b in list) {
            val statusText = when (b.status) {
                "approved" -> getString(R.string.approved)
                "rejected" -> getString(R.string.rejected)
                else -> getString(R.string.pending)
            }
            val line1 = Store.memberName(b.buyerId) + " • " + Dates.dateTitle(b.date) + " • " + statusText
            val line2 = money(b.amount) + if (b.note.isNotBlank()) " • " + b.note else ""
            listBazar.addView(
                Rows.simple(ctx, listBazar, line1, line2) { showBazarOptions(b) }
            )
        }
    }

    private fun showBazarDialog() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        if (!needMembers()) {
            return
        }
        val members = Store.members().sortedBy { it.name }
        val names = members.map { it.name }
        FormBuilder(ctx)
            .addSpinner("buyer", getString(R.string.buyer), names, 0)
            .addNumber("amount", getString(R.string.amount), "")
            .addText("note", getString(R.string.note), "")
            .addDate("date", getString(R.string.date), System.currentTimeMillis())
            .show(getString(R.string.new_bazar), getString(R.string.save)) { values, _ ->
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (amount == null || amount <= 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val buyer = members[names.indexOf(values["buyer"] ?: names[0])]
                val date = (values["date"] ?: "").toLongOrNull() ?: System.currentTimeMillis()
                val list = Store.bazar()
                list.add(
                    BazarRecord(
                        id = newId(), date = date, amount = amount,
                        buyerId = buyer.id, note = values["note"] ?: "", status = "pending"
                    )
                )
                Store.saveBazar(list)
                Store.addAudit("বাজার: " + buyer.name + " " + money(amount))
                refreshBazar()
                true
            }
    }

    private fun showBazarOptions(b: BazarRecord) {
        val ctx = requireContext()
        val items = mutableListOf<String>()
        if (b.status == "pending" && Store.isManagerOrAbove()) {
            items.add(getString(R.string.approve))
            items.add(getString(R.string.reject))
        }
        if (Store.isManagerOrAbove()) {
            items.add(getString(R.string.delete))
        }
        items.add(getString(R.string.cancel))
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle(money(b.amount))
            .setItems(items.toTypedArray()) { dialog, which ->
                val choice = items[which]
                when (choice) {
                    getString(R.string.approve), getString(R.string.reject) -> {
                        val list = Store.bazar()
                        val idx = list.indexOfFirst { it.id == b.id }
                        if (idx >= 0) {
                            list[idx] = list[idx].copy(
                                status = if (choice == getString(R.string.approve)) "approved" else "rejected"
                            )
                            Store.saveBazar(list)
                            refreshBazar()
                        }
                        dialog.dismiss()
                    }
                    getString(R.string.delete) -> {
                        Dialogs.confirm(ctx, getString(R.string.delete), money(b.amount)) {
                            val list = Store.bazar().toMutableList()
                            list.removeAll { it.id == b.id }
                            Store.saveBazar(list)
                            refreshBazar()
                        }
                    }
                    else -> dialog.dismiss()
                }
            }
            .show()
    }

    // ---- Deposits ----

    private fun refreshDeposits() {
        val ctx = requireContext()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        tvDepositTotal.text = getString(R.string.total_income) + ": " + money(Store.depositsInMonth(monthKey))
        listDeposits.removeAllViews()
        val list = Store.deposits().sortedByDescending { it.date }
        if (list.isEmpty()) {
            listDeposits.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        for (d in list) {
            val line1 = Store.memberName(d.memberId) + " • " + d.method + " • " + Dates.dateTitle(d.date)
            val line2 = money(d.amount) + if (d.trxId.isNotBlank()) " • TrxID: " + d.trxId else ""
            listDeposits.addView(
                Rows.simple(ctx, listDeposits, line1, line2) {
                    if (!Store.isManagerOrAbove()) {
                        Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
                        return@simple
                    }
                    Dialogs.confirm(ctx, getString(R.string.delete), money(d.amount)) {
                        val kept = Store.deposits().toMutableList()
                        kept.removeAll { it.id == d.id }
                        Store.saveDeposits(kept)
                        refreshDeposits()
                    }
                }
            )
        }
    }

    private fun showDepositDialog() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        if (!needMembers()) {
            return
        }
        val members = Store.members().sortedBy { it.name }
        val names = members.map { it.name }
        FormBuilder(ctx)
            .addSpinner("member", getString(R.string.mess_members), names, 0)
            .addNumber("amount", getString(R.string.amount), "")
            .addSpinner("method", getString(R.string.method), PAYMENT_METHODS, 0)
            .addText("trxid", getString(R.string.trxid), "")
            .addDate("date", getString(R.string.date), System.currentTimeMillis())
            .show(getString(R.string.new_deposit), getString(R.string.save)) { values, _ ->
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (amount == null || amount <= 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val member = members[names.indexOf(values["member"] ?: names[0])]
                val trxId = (values["trxid"] ?: "").trim().uppercase()
                val date = (values["date"] ?: "").toLongOrNull() ?: System.currentTimeMillis()
                val saveDeposit = {
                    val list = Store.deposits()
                    list.add(
                        Deposit(
                            id = newId(), memberId = member.id, date = date,
                            amount = amount, method = values["method"] ?: "ক্যাশ", trxId = trxId
                        )
                    )
                    Store.saveDeposits(list)
                    refreshDeposits()
                }
                if (trxId.isNotBlank() && Store.isTrxIdUsed(trxId)) {
                    Dialogs.confirm(ctx, getString(R.string.trxid_dup), getString(R.string.trxid_dup)) {
                        saveDeposit()
                    }
                    return@show true
                }
                saveDeposit()
                true
            }
    }

    // ---- Utility ----

    private fun refreshUtility() {
        val ctx = requireContext()
        listUtility.removeAllViews()
        val list = Store.utilityBills().sortedByDescending { it.date }
        if (list.isEmpty()) {
            listUtility.addView(Rows.empty(ctx, getString(R.string.no_data)))
            return
        }
        for (u in list) {
            val splitText = if (u.splitType == "equal") getString(R.string.split_equal) else getString(R.string.split_custom)
            val line1 = u.title + " • " + Dates.dateTitle(u.date)
            val line2 = money(u.amount) + " • " + splitText
            listUtility.addView(
                Rows.simple(ctx, listUtility, line1, line2) {
                    if (!Store.isManagerOrAbove()) {
                        Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
                        return@simple
                    }
                    Dialogs.confirm(ctx, getString(R.string.delete), u.title) {
                        val kept = Store.utilityBills().toMutableList()
                        kept.removeAll { it.id == u.id }
                        Store.saveUtilityBills(kept)
                        refreshUtility()
                    }
                }
            )
        }
    }

    private fun showUtilityDialog() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        if (!needMembers()) {
            return
        }
        val splitItems = listOf(getString(R.string.split_equal), getString(R.string.split_custom))
        FormBuilder(ctx)
            .addText("title", getString(R.string.bill_title), "")
            .addNumber("amount", getString(R.string.amount), "")
            .addSpinner("split", getString(R.string.type), splitItems, 0)
            .addDate("date", getString(R.string.date), System.currentTimeMillis())
            .show(getString(R.string.new_utility), getString(R.string.save)) { values, _ ->
                val title = values["title"] ?: ""
                val amount = (values["amount"] ?: "").toLongOrNull()
                if (title.isBlank() || amount == null || amount <= 0L) {
                    Toast.makeText(ctx, R.string.amount_required, Toast.LENGTH_SHORT).show()
                    return@show false
                }
                val date = (values["date"] ?: "").toLongOrNull() ?: System.currentTimeMillis()
                val members = Store.members()
                if (values["split"] == getString(R.string.split_custom)) {
                    showCustomSplitDialog(title, amount, date, members)
                    return@show true
                }
                val share = amount / members.size
                val shares = mutableMapOf<String, Long>()
                for (m in members) {
                    shares[m.id] = share
                }
                val list = Store.utilityBills()
                list.add(UtilityBill(newId(), title, date, amount, "equal", shares))
                Store.saveUtilityBills(list)
                refreshUtility()
                true
            }
    }

    private fun showCustomSplitDialog(title: String, amount: Long, date: Long, members: List<Member>) {
        val ctx = requireContext()
        val builder = FormBuilder(ctx)
        for (m in members) {
            builder.addNumber("m_" + m.id, m.name, "0")
        }
        builder.show(getString(R.string.split_custom), getString(R.string.save)) { values, _ ->
            val shares = mutableMapOf<String, Long>()
            for (m in members) {
                val v = (values["m_" + m.id] ?: "0").toLongOrNull() ?: 0L
                if (v > 0L) {
                    shares[m.id] = v
                }
            }
            val list = Store.utilityBills()
            list.add(UtilityBill(newId(), title, date, amount, "custom", shares))
            Store.saveUtilityBills(list)
            refreshUtility()
            true
        }
    }

    // ---- Duty ----

    private fun refreshDuty() {
        val ctx = requireContext()
        listDuty.removeAllViews()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        val list = Store.duties()
            .filter { it.date.startsWith(monthKey) }
            .sortedBy { it.date }
        if (list.isEmpty()) {
            listDuty.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (d in list) {
                val line1 = Dates.dayTitle(Dates.dayKeyToTime(d.date)) + " • " + Store.memberName(d.memberId)
                val line2 = if (d.done) getString(R.string.done) else ""
                listDuty.addView(
                    Rows.simple(ctx, listDuty, line1, line2) {
                        val all = Store.duties()
                        val idx = all.indexOfFirst { it.id == d.id }
                        if (idx >= 0) {
                            all[idx] = all[idx].copy(done = !all[idx].done)
                            Store.saveDuties(all)
                            refreshDuty()
                        }
                    }
                )
            }
        }
        listSwaps.removeAllViews()
        val swaps = Store.swaps().sortedByDescending { it.date }
        for (s in swaps) {
            val statusText = when (s.status) {
                "approved" -> getString(R.string.approved)
                "rejected" -> getString(R.string.rejected)
                else -> getString(R.string.pending)
            }
            val line1 = Store.memberName(s.fromMemberId) + " → " + Store.memberName(s.toMemberId)
            val line2 = Dates.dayTitle(Dates.dayKeyToTime(s.date)) + " • " + statusText
            listSwaps.addView(
                Rows.simple(ctx, listSwaps, line1, line2) {
                    if (s.status == "pending" && Store.isManagerOrAbove()) {
                        showSwapOptions(s)
                    }
                }
            )
        }
    }

    private fun makeDutySchedule() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        val members = Store.members().filter { !it.autoOff }.sortedBy { it.name }
        if (members.isEmpty()) {
            Toast.makeText(ctx, R.string.add_member_first, Toast.LENGTH_SHORT).show()
            return
        }
        val now = System.currentTimeMillis()
        val cal = Dates.cal(now)
        val year = cal.get(Calendar.YEAR)
        val month0 = cal.get(Calendar.MONTH)
        val monthKey = Dates.monthKey(now)
        val days = Dates.daysInMonth(year, month0)
        val all = Store.duties().toMutableList()
        all.removeAll { it.date.startsWith(monthKey) }
        for (day in 1..days) {
            val member = members[(day - 1) % members.size]
            val dateKey = monthKey + "-" + String.format(Locale.US, "%02d", day)
            all.add(DutyRecord(newId(), dateKey, member.id, false))
        }
        Store.saveDuties(all)
        Toast.makeText(ctx, R.string.schedule_done, Toast.LENGTH_SHORT).show()
        refreshDuty()
    }

    private fun showSwapDialog() {
        val ctx = requireContext()
        if (!needMembers()) {
            return
        }
        val members = Store.members().sortedBy { it.name }
        val names = members.map { it.name }
        FormBuilder(ctx)
            .addSpinner("from", getString(R.string.swap_from), names, 0)
            .addSpinner("to", getString(R.string.swap_to), names, 0)
            .addDate("date", getString(R.string.date), System.currentTimeMillis())
            .show(getString(R.string.swap_request), getString(R.string.save)) { values, _ ->
                val from = members[names.indexOf(values["from"] ?: names[0])]
                val to = members[names.indexOf(values["to"] ?: names[0])]
                if (from.id == to.id) {
                    return@show false
                }
                val dateKey = Dates.dayKey((values["date"] ?: "").toLongOrNull() ?: System.currentTimeMillis())
                val list = Store.swaps()
                list.add(SwapRequest(newId(), from.id, to.id, dateKey, "pending"))
                Store.saveSwaps(list)
                refreshDuty()
                true
            }
    }

    private fun showSwapOptions(s: SwapRequest) {
        val ctx = requireContext()
        val items = arrayOf(getString(R.string.approve), getString(R.string.reject), getString(R.string.cancel))
        androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setTitle(getString(R.string.swap_request))
            .setItems(items) { dialog, which ->
                when (which) {
                    0 -> {
                        val duties = Store.duties()
                        val idx = duties.indexOfFirst { it.date == s.date && it.memberId == s.fromMemberId }
                        if (idx >= 0) {
                            duties[idx] = duties[idx].copy(memberId = s.toMemberId)
                            Store.saveDuties(duties)
                        }
                        val swaps = Store.swaps()
                        val sIdx = swaps.indexOfFirst { it.id == s.id }
                        if (sIdx >= 0) {
                            swaps[sIdx] = swaps[sIdx].copy(status = "approved")
                            Store.saveSwaps(swaps)
                        }
                        Toast.makeText(ctx, R.string.swap_approved, Toast.LENGTH_SHORT).show()
                        refreshDuty()
                        dialog.dismiss()
                    }
                    1 -> {
                        val swaps = Store.swaps()
                        val sIdx = swaps.indexOfFirst { it.id == s.id }
                        if (sIdx >= 0) {
                            swaps[sIdx] = swaps[sIdx].copy(status = "rejected")
                            Store.saveSwaps(swaps)
                        }
                        refreshDuty()
                        dialog.dismiss()
                    }
                    else -> dialog.dismiss()
                }
            }
            .show()
    }

    // ---- Community ----

    private fun refreshCommunity() {
        val ctx = requireContext()
        listPolls.removeAllViews()
        val polls = Store.polls().sortedByDescending { it.id }
        if (polls.isEmpty()) {
            listPolls.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (p in polls) {
                val container = LinearLayout(ctx)
                container.orientation = LinearLayout.VERTICAL
                container.setPadding(0, 8, 0, 8)
                val q = TextView(ctx)
                q.text = p.question
                q.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
                q.textSize = 15f
                q.setTypeface(null, android.graphics.Typeface.BOLD)
                container.addView(q)
                for (option in p.options) {
                    val count = p.votes[option] ?: 0
                    val btn = Button(ctx)
                    btn.text = option + " (" + count + " " + getString(R.string.votes) + ")"
                    btn.setBackgroundResource(R.drawable.bg_chip)
                    btn.setTextColor(ctx.attrColor(R.attr.colorOnSurface))
                    btn.textSize = 13f
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.topMargin = 6
                    container.addView(btn, lp)
                    btn.setOnClickListener {
                        val list = Store.polls()
                        val idx = list.indexOfFirst { it.id == p.id }
                        if (idx >= 0) {
                            val votes = list[idx].votes.toMutableMap()
                            votes[option] = (votes[option] ?: 0) + 1
                            list[idx] = list[idx].copy(votes = votes)
                            Store.savePolls(list)
                            refreshCommunity()
                        }
                    }
                }
                listPolls.addView(container)
            }
        }

        listComplaints.removeAllViews()
        val complaints = Store.complaints().sortedByDescending { it.date }
        if (complaints.isEmpty()) {
            listComplaints.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (c in complaints) {
                listComplaints.addView(
                    Rows.simple(ctx, listComplaints, c.text, Dates.dateTitle(c.date))
                )
            }
        }

        listNotices.removeAllViews()
        val notices = Store.notices().sortedByDescending { it.date }
        if (notices.isEmpty()) {
            listNotices.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (n in notices) {
                listNotices.addView(
                    Rows.simple(ctx, listNotices, n.title, n.body + " • " + Dates.dateTitle(n.date))
                )
            }
        }

        listContacts.removeAllViews()
        val contacts = Store.contacts().sortedBy { it.name }
        if (contacts.isEmpty()) {
            listContacts.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (c in contacts) {
                listContacts.addView(
                    Rows.simple(ctx, listContacts, c.name + " • " + c.role, c.phone) {
                        if (c.phone.isNotBlank()) {
                            val intent = Intent(Intent.ACTION_DIAL)
                            intent.data = Uri.parse("tel:" + c.phone)
                            startActivity(intent)
                        }
                    }
                )
            }
        }
    }

    private fun showPollDialog() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        FormBuilder(ctx)
            .addText("question", getString(R.string.poll_question), "")
            .addText("options", getString(R.string.poll_options), "")
            .show(getString(R.string.new_poll), getString(R.string.save)) { values, _ ->
                val question = values["question"] ?: ""
                val options = (values["options"] ?: "").split(",")
                    .map { it.trim() }.filter { it.isNotBlank() }
                if (question.isBlank() || options.size < 2) {
                    return@show false
                }
                val list = Store.polls()
                list.add(Poll(newId(), question, options, emptyMap(), true))
                Store.savePolls(list)
                refreshCommunity()
                true
            }
    }

    private fun showComplaintDialog() {
        val ctx = requireContext()
        Dialogs.input(
            ctx,
            getString(R.string.new_complaint),
            getString(R.string.complaint_hint),
            "",
            android.text.InputType.TYPE_CLASS_TEXT
        ) { text ->
            val list = Store.complaints()
            list.add(Complaint(newId(), text, System.currentTimeMillis()))
            Store.saveComplaints(list)
            refreshCommunity()
        }
    }

    private fun showNoticeDialog() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        FormBuilder(ctx)
            .addText("title", getString(R.string.title), "")
            .addText("body", getString(R.string.note), "")
            .show(getString(R.string.new_notice), getString(R.string.save)) { values, _ ->
                val title = values["title"] ?: ""
                if (title.isBlank()) {
                    return@show false
                }
                val list = Store.notices()
                list.add(Notice(newId(), title, values["body"] ?: "", System.currentTimeMillis()))
                Store.saveNotices(list)
                refreshCommunity()
                true
            }
    }

    private fun showContactDialog() {
        val ctx = requireContext()
        FormBuilder(ctx)
            .addText("name", getString(R.string.member_name), "")
            .addText("phone", getString(R.string.phone), "")
            .addText("role", getString(R.string.role), "")
            .show(getString(R.string.new_contact), getString(R.string.save)) { values, _ ->
                val name = values["name"] ?: ""
                val phone = values["phone"] ?: ""
                if (name.isBlank() || phone.isBlank()) {
                    return@show false
                }
                val list = Store.contacts()
                list.add(EmergencyContact(newId(), name, phone, values["role"] ?: ""))
                Store.saveContacts(list)
                refreshCommunity()
                true
            }
    }

    // ---- Audit ----

    private fun refreshAudit() {
        val ctx = requireContext()
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        val totalBazar = Store.approvedBazarInMonth(monthKey)
        val totalMeals = Store.totalMealsInMonth(monthKey)
        val rate = Store.liveMealRate(monthKey)
        val deposits = Store.depositsInMonth(monthKey)
        val cash = Store.cashInHand()
        tvAuditSummary.text = Dates.monthTitleOfKey(monthKey) + "\n" +
            getString(R.string.total_expense) + ": " + money(totalBazar) + " • " +
            getString(R.string.total_meals) + ": " + String.format(Locale.US, "%.1f", totalMeals) + "\n" +
            getString(R.string.live_rate) + ": " + money(rate) + " • " +
            getString(R.string.total_income) + ": " + money(deposits) + " • " +
            getString(R.string.cash_in_hand) + ": " + money(cash)

        listAudit.removeAllViews()
        val members = Store.members().sortedBy { it.name }
        if (members.isEmpty()) {
            listAudit.addView(Rows.empty(ctx, getString(R.string.no_members)))
        } else {
            for (m in members) {
                val meals = Store.memberMealsInMonth(m.id, monthKey)
                val mealCost = (meals * Store.mealCharge()).toLong()
                val dep = Store.memberDepositsInMonth(m.id, monthKey)
                val util = Store.memberUtilityShareInMonth(m.id, monthKey)
                val balance = Store.memberBalance(m, monthKey)
                val line1 = m.name + " • " + getString(R.string.meal_value, String.format(Locale.US, "%.1f", meals))
                val line2 = getString(R.string.final_balance) + ": " + money(balance) +
                    "  (" + getString(R.string.meal_cost) + " " + money(mealCost) +
                    ", " + getString(R.string.mess_deposits) + " " + money(dep) +
                    ", " + getString(R.string.mess_utility) + " " + money(util) + ")"
                listAudit.addView(Rows.simple(ctx, listAudit, line1, line2))
            }
        }

        val sb = StringBuilder()
        sb.append("member,meals,meal_cost,deposits,utility,opening,final_balance\n")
        for (m in members) {
            val meals = Store.memberMealsInMonth(m.id, monthKey)
            val mealCost = (meals * Store.mealCharge()).toLong()
            sb.append("\"").append(m.name.replace("\"", "\"\"")).append("\",")
                .append(String.format(Locale.US, "%.2f", meals)).append(",")
                .append(mealCost).append(",")
                .append(Store.memberDepositsInMonth(m.id, monthKey)).append(",")
                .append(Store.memberUtilityShareInMonth(m.id, monthKey)).append(",")
                .append(Store.openingBalanceOf(m)).append(",")
                .append(Store.memberBalance(m, monthKey)).append("\n")
        }
        auditCsv = sb.toString()

        listAuditLog.removeAllViews()
        val log = Store.audit()
        if (log.isEmpty()) {
            listAuditLog.addView(Rows.empty(ctx, getString(R.string.no_data)))
        } else {
            for (entry in log.take(20)) {
                listAuditLog.addView(
                    Rows.simple(ctx, listAuditLog, entry.text, Dates.dateTitle(entry.date))
                )
            }
        }
    }

    private fun closeMonth() {
        val ctx = requireContext()
        if (!Store.isManagerOrAbove()) {
            Toast.makeText(ctx, R.string.need_manager, Toast.LENGTH_SHORT).show()
            return
        }
        val monthKey = Dates.monthKey(System.currentTimeMillis())
        Dialogs.confirm(
            ctx,
            getString(R.string.close_month),
            getString(R.string.confirm_close)
        ) {
            val balances = mutableMapOf<String, Long>()
            for (m in Store.members()) {
                balances[m.id] = Store.memberBalance(m, monthKey)
            }
            val closes = Store.closes()
            closes.add(
                MonthClose(
                    id = newId(),
                    month = monthKey,
                    closedAt = System.currentTimeMillis(),
                    balances = balances,
                    totalBazar = Store.approvedBazarInMonth(monthKey),
                    totalMeals = Store.totalMealsInMonth(monthKey)
                )
            )
            Store.saveCloses(closes)
            Store.setCarryBalances(balances)
            Store.addAudit("মাস ক্লোজ: " + Dates.monthTitleOfKey(monthKey))
            Toast.makeText(ctx, R.string.month_closed, Toast.LENGTH_SHORT).show()
            refreshAudit()
        }
    }
}
