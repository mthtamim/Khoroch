package com.mthtamim.khoroch

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import org.json.JSONArray

class HistoryFragment : Fragment() {

    private sealed class Row {
        data class Header(val title: String) : Row()
        data class Tx(val tx: Transaction) : Row()
    }

    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var barSelect: LinearLayout
    private lateinit var tvSelectedCount: TextView

    private var query = ""
    private var typeFilter = 0 // 0 all, 1 expense, 2 income
    private var categoryFilter = ""
    private var methodFilter = ""
    private var tagFilter = ""
    private var rangeFilter = 0 // 0 all, 1 today, 2 this week, 3 this month, 4 last month
    private var minAmt: Long? = null
    private var maxAmt: Long? = null
    private var sortIndex = 0 // 0 newest, 1 oldest, 2 amount desc, 3 amount asc

    private val selectedIds = mutableSetOf<String>()
    private var rows: List<Row> = emptyList()
    private val adapter = TxAdapter()

    private var exportContent = ""

    private val createJsonDoc = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.openOutputStream(uri)?.use {
                    it.write(exportContent.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(requireContext(), R.string.export_done, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), R.string.export_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val createCsvDoc = registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.openOutputStream(uri)?.use {
                    it.write(exportContent.toByteArray(Charsets.UTF_8))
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
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rvHistory = view.findViewById(R.id.rvHistory)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        barSelect = view.findViewById(R.id.barSelect)
        tvSelectedCount = view.findViewById(R.id.tvSelectedCount)

        rvHistory.layoutManager = LinearLayoutManager(requireContext())
        rvHistory.adapter = adapter

        val etSearch = view.findViewById<EditText>(R.id.etSearch)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s.toString().trim()
                rebuild()
            }
        })

        view.findViewById<ImageButton>(R.id.btnFilter).setOnClickListener {
            showFilterDialog()
        }
        view.findViewById<ImageButton>(R.id.btnExport).setOnClickListener {
            showExportDialog()
        }

        val spSort = view.findViewById<Spinner>(R.id.spSort)
        val sortLabels = listOf(
            getString(R.string.sort_newest),
            getString(R.string.sort_oldest),
            getString(R.string.sort_amount_high),
            getString(R.string.sort_amount_low)
        )
        spSort.adapter = makeSpinnerAdapter(requireContext(), sortLabels)
        spSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                sortIndex = position
                rebuild()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        view.findViewById<Button>(R.id.btnSelectAll).setOnClickListener {
            val all = filtered()
            if (selectedIds.size == all.size) {
                selectedIds.clear()
            } else {
                selectedIds.clear()
                for (tx in all) {
                    selectedIds.add(tx.id)
                }
            }
            refreshSelectionBar()
            adapter.notifyDataSetChanged()
        }
        view.findViewById<Button>(R.id.btnDeleteSelected).setOnClickListener {
            if (selectedIds.isEmpty()) {
                return@setOnClickListener
            }
            val count = selectedIds.size
            Dialogs.confirm(
                requireContext(),
                getString(R.string.delete),
                getString(R.string.confirm_delete_many, count)
            ) {
                deleteSelected()
            }
        }
        view.findViewById<ImageButton>(R.id.btnCancelSelect).setOnClickListener {
            selectedIds.clear()
            refreshSelectionBar()
            adapter.notifyDataSetChanged()
        }
    }

    override fun onResume() {
        super.onResume()
        rebuild()
    }

    private fun filtered(): List<Transaction> {
        val now = System.currentTimeMillis()
        var list = Store.transactions()
        if (query.isNotBlank()) {
            list = list.filter { tx ->
                tx.note.contains(query, ignoreCase = true) ||
                    tx.category.contains(query, ignoreCase = true) ||
                    tx.tags.any { it.contains(query, ignoreCase = true) }
            }.toMutableList()
        }
        when (typeFilter) {
            1 -> list = list.filter { it.type == "expense" }.toMutableList()
            2 -> list = list.filter { it.type == "income" }.toMutableList()
        }
        if (categoryFilter.isNotBlank()) {
            list = list.filter { it.category == categoryFilter }.toMutableList()
        }
        if (methodFilter.isNotBlank()) {
            list = list.filter { it.method == methodFilter }.toMutableList()
        }
        if (tagFilter.isNotBlank()) {
            list = list.filter { tx -> tx.tags.any { it.contains(tagFilter, ignoreCase = true) } }.toMutableList()
        }
        when (rangeFilter) {
            1 -> {
                val start = Dates.startOfDay(now)
                list = list.filter { it.date in start..now }.toMutableList()
            }
            2 -> {
                val start = Dates.startOfWeek(now)
                list = list.filter { it.date in start..now }.toMutableList()
            }
            3 -> {
                val key = Dates.monthKey(now)
                list = list.filter { Dates.monthKey(it.date) == key }.toMutableList()
            }
            4 -> {
                val key = Dates.monthKey(Dates.addMonths(now, -1))
                list = list.filter { Dates.monthKey(it.date) == key }.toMutableList()
            }
        }
        val min = minAmt
        if (min != null) {
            list = list.filter { it.amount >= min }.toMutableList()
        }
        val max = maxAmt
        if (max != null) {
            list = list.filter { it.amount <= max }.toMutableList()
        }
        when (sortIndex) {
            0 -> list = list.sortedByDescending { it.date }.toMutableList()
            1 -> list = list.sortedBy { it.date }.toMutableList()
            2 -> list = list.sortedByDescending { it.amount }.toMutableList()
            3 -> list = list.sortedBy { it.amount }.toMutableList()
        }
        return list
    }

    private fun rebuild() {
        val list = filtered()
        val built = mutableListOf<Row>()
        var lastDay = ""
        for (tx in list) {
            val day = Dates.dayKey(tx.date)
            if (day != lastDay) {
                built.add(Row.Header(Dates.dayTitle(tx.date)))
                lastDay = day
            }
            built.add(Row.Tx(tx))
        }
        rows = built
        adapter.notifyDataSetChanged()
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        refreshSelectionBar()
    }

    private fun refreshSelectionBar() {
        if (selectedIds.isEmpty()) {
            barSelect.visibility = View.GONE
        } else {
            barSelect.visibility = View.VISIBLE
            tvSelectedCount.text = getString(R.string.selected_count, selectedIds.size)
        }
    }

    private fun deleteSelected() {
        val all = Store.transactions()
        val deleted = all.filter { selectedIds.contains(it.id) }
        val kept = all.filter { !selectedIds.contains(it.id) }
        Store.saveTransactions(kept)
        selectedIds.clear()
        rebuild()
        val rootView = view ?: return
        Snackbar.make(rootView, getString(R.string.deleted), Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) {
                val restored = Store.transactions().toMutableList()
                restored.addAll(deleted)
                Store.saveTransactions(restored)
                rebuild()
            }
            .show()
    }

    private fun showFilterDialog() {
        val ctx = requireContext()
        val typeItems = listOf(getString(R.string.all), getString(R.string.expense), getString(R.string.income))
        val catItems = listOf(getString(R.string.all)) + Store.allCategories()
        val methodItems = listOf(getString(R.string.all)) + PAYMENT_METHODS
        val rangeItems = listOf(
            getString(R.string.all),
            getString(R.string.today),
            getString(R.string.this_week),
            Dates.monthTitle(System.currentTimeMillis()),
            Dates.monthTitle(Dates.addMonths(System.currentTimeMillis(), -1))
        )
        FormBuilder(ctx)
            .addSpinner("type", getString(R.string.type), typeItems, typeFilter)
            .addSpinner("category", getString(R.string.category), catItems, catItems.indexOf(categoryFilter).let { if (it < 0) 0 else it })
            .addSpinner("method", getString(R.string.method), methodItems, methodItems.indexOf(methodFilter).let { if (it < 0) 0 else it })
            .addSpinner("range", getString(R.string.date), rangeItems, rangeFilter)
            .addText("tag", getString(R.string.tags), tagFilter)
            .addNumber("min", getString(R.string.amount_min), minAmt?.toString() ?: "")
            .addNumber("max", getString(R.string.amount_max), maxAmt?.toString() ?: "")
            .show(
                getString(R.string.filter_title),
                getString(R.string.apply_filter),
                neutralLabel = getString(R.string.clear_filter),
                onNeutral = {
                    typeFilter = 0
                    categoryFilter = ""
                    methodFilter = ""
                    tagFilter = ""
                    rangeFilter = 0
                    minAmt = null
                    maxAmt = null
                    rebuild()
                }
            ) { values, _ ->
                typeFilter = typeItems.indexOf(values["type"] ?: getString(R.string.all)).coerceAtLeast(0)
                val cat = values["category"] ?: ""
                categoryFilter = if (cat == getString(R.string.all)) "" else cat
                val method = values["method"] ?: ""
                methodFilter = if (method == getString(R.string.all)) "" else method
                rangeFilter = rangeItems.indexOf(values["range"] ?: getString(R.string.all)).coerceAtLeast(0)
                tagFilter = values["tag"] ?: ""
                minAmt = (values["min"] ?: "").toLongOrNull()
                maxAmt = (values["max"] ?: "").toLongOrNull()
                rebuild()
                true
            }
    }

    private fun showExportDialog() {
        val ctx = requireContext()
        Dialogs.singleChoice(
            ctx,
            getString(R.string.export),
            arrayOf(getString(R.string.export_json), getString(R.string.export_csv)),
            0
        ) { which ->
            val list = filtered()
            if (which == 0) {
                val arr = JSONArray()
                for (tx in list) {
                    arr.put(tx.toJson())
                }
                exportContent = arr.toString(2)
                createJsonDoc.launch("khoroch-transactions.json")
            } else {
                val sb = StringBuilder()
                sb.append("date,type,amount,category,method,tags,note\n")
                for (tx in list) {
                    val note = tx.note.replace("\"", "\"\"")
                    val tags = tx.tags.joinToString(";").replace("\"", "\"\"")
                    sb.append(Dates.dayKey(tx.date)).append(",")
                        .append(tx.type).append(",")
                        .append(tx.amount).append(",")
                        .append(tx.category).append(",")
                        .append(tx.method).append(",")
                        .append("\"").append(tags).append("\",")
                        .append("\"").append(note).append("\"\n")
                }
                exportContent = sb.toString()
                createCsvDoc.launch("khoroch-transactions.csv")
            }
        }
    }

    private inner class TxAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int {
            return when (rows[position]) {
                is Row.Header -> 0
                is Row.Tx -> 1
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == 0) {
                val tv = TextView(parent.context)
                tv.setPadding(8, 20, 8, 8)
                tv.textSize = 14f
                tv.setTextColor(ContextCompat.getColor(parent.context, R.color.text_secondary))
                tv.setTypeface(null, android.graphics.Typeface.BOLD)
                HeaderHolder(tv)
            } else {
                val v = inflater.inflate(R.layout.item_transaction, parent, false)
                TxHolder(v)
            }
        }

        override fun getItemCount(): Int {
            return rows.size
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val row = rows[position]
            if (row is Row.Header && holder is HeaderHolder) {
                (holder.itemView as TextView).text = row.title
            } else if (row is Row.Tx && holder is TxHolder) {
                holder.bind(row.tx)
            }
        }

        private inner class HeaderHolder(view: View) : RecyclerView.ViewHolder(view)

        private inner class TxHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val tvSign: TextView = view.findViewById(R.id.tvTxSign)
            private val tvTitle: TextView = view.findViewById(R.id.tvTxTitle)
            private val tvSub: TextView = view.findViewById(R.id.tvTxSub)
            private val tvAmount: TextView = view.findViewById(R.id.tvTxAmount)
            private val cbSelect: CheckBox = view.findViewById(R.id.cbSelect)

            fun bind(tx: Transaction) {
                val ctx = itemView.context
                tvSign.text = if (tx.type == "income") "+" else "−"
                tvSign.setTextColor(
                    if (tx.type == "income") {
                        ContextCompat.getColor(ctx, R.color.mint)
                    } else {
                        ContextCompat.getColor(ctx, R.color.error)
                    }
                )
                val title = if (tx.note.isNotBlank()) {
                    tx.category + " • " + tx.note
                } else {
                    tx.category
                }
                tvTitle.text = title
                val subParts = mutableListOf<String>()
                subParts.add(tx.method)
                if (tx.tags.isNotEmpty()) {
                    subParts.add(tx.tags.joinToString(", "))
                }
                subParts.add(Dates.dateTitle(tx.date))
                tvSub.text = subParts.joinToString(" • ")
                tvAmount.text = money(tx.amount)
                tvAmount.setTextColor(
                    if (tx.type == "income") {
                        ContextCompat.getColor(ctx, R.color.mint)
                    } else {
                        ContextCompat.getColor(ctx, R.color.text)
                    }
                )
                val inSelection = selectedIds.isNotEmpty()
                cbSelect.visibility = if (inSelection) View.VISIBLE else View.GONE
                cbSelect.isChecked = selectedIds.contains(tx.id)
                itemView.setOnClickListener {
                    if (selectedIds.isNotEmpty()) {
                        toggleSelect(tx.id)
                    } else {
                        val intent = Intent(ctx, TxEditorActivity::class.java)
                        intent.putExtra("tx_id", tx.id)
                        ctx.startActivity(intent)
                    }
                }
                itemView.setOnLongClickListener {
                    toggleSelect(tx.id)
                    true
                }
                cbSelect.setOnClickListener {
                    toggleSelect(tx.id)
                }
            }

            private fun toggleSelect(id: String) {
                if (selectedIds.contains(id)) {
                    selectedIds.remove(id)
                } else {
                    selectedIds.add(id)
                }
                refreshSelectionBar()
                notifyDataSetChanged()
            }
        }
    }
}
