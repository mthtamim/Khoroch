package com.mthtamim.khoroch

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class TxEditorActivity : AppCompatActivity() {

    private var editId: String? = null
    private var dateMillis: Long = System.currentTimeMillis()

    private lateinit var rgType: RadioGroup
    private lateinit var rbExpense: RadioButton
    private lateinit var rbIncome: RadioButton
    private lateinit var etAmount: EditText
    private lateinit var spCategory: Spinner
    private lateinit var spMethod: Spinner
    private lateinit var tvDate: TextView
    private lateinit var etTags: EditText
    private lateinit var etNote: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        Store.init(applicationContext)
        if (Store.theme() == "light") {
            setTheme(R.style.Theme_Khoroch_Light)
        } else {
            setTheme(R.style.Theme_Khoroch)
        }
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tx_editor)

        rgType = findViewById(R.id.rgType)
        rbExpense = findViewById(R.id.rbExpense)
        rbIncome = findViewById(R.id.rbIncome)
        etAmount = findViewById(R.id.etAmount)
        spCategory = findViewById(R.id.spCategory)
        spMethod = findViewById(R.id.spMethod)
        tvDate = findViewById(R.id.tvDate)
        etTags = findViewById(R.id.etTags)
        etNote = findViewById(R.id.etNote)

        editId = intent.getStringExtra("tx_id")
        val existing = editId?.let { id -> Store.transactions().firstOrNull { it.id == id } }

        spMethod.adapter = makeSpinnerAdapter(this, PAYMENT_METHODS)
        refreshCategorySpinner(null)

        val quickChips = listOf(
            R.id.chip100 to 100L,
            R.id.chip200 to 200L,
            R.id.chip500 to 500L,
            R.id.chip1000 to 1000L
        )
        for ((id, value) in quickChips) {
            findViewById<Button>(id).setOnClickListener {
                val current = etAmount.text.toString().toLongOrNull() ?: 0L
                etAmount.setText((current + value).toString())
            }
        }

        findViewById<Button>(R.id.btnNewCategory).setOnClickListener {
            Dialogs.input(
                this,
                getString(R.string.custom_category),
                getString(R.string.custom_category_hint),
                "",
                android.text.InputType.TYPE_CLASS_TEXT
            ) { name ->
                val list = Store.customCategories()
                if (!list.contains(name) && !DEFAULT_CATEGORIES.contains(name)) {
                    list.add(name)
                    Store.saveCustomCategories(list)
                }
                refreshCategorySpinner(name)
            }
        }

        tvDate.setOnClickListener {
            val cal = Dates.cal(dateMillis)
            val picker = DatePickerDialog(
                this,
                { _, y, m, d ->
                    val c = Calendar.getInstance()
                    c.set(y, m, d, 0, 0, 0)
                    c.set(Calendar.MILLISECOND, 0)
                    dateMillis = c.timeInMillis
                    updateDateText()
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
            picker.show()
        }

        if (existing != null) {
            findViewById<TextView>(R.id.tvEditorTitle).setText(R.string.edit_transaction)
            if (existing.type == "income") {
                rbIncome.isChecked = true
            } else {
                rbExpense.isChecked = true
            }
            etAmount.setText(existing.amount.toString())
            refreshCategorySpinner(existing.category)
            val methodIdx = PAYMENT_METHODS.indexOf(existing.method)
            if (methodIdx >= 0) {
                spMethod.setSelection(methodIdx)
            }
            dateMillis = existing.date
            etTags.setText(existing.tags.joinToString(", "))
            etNote.setText(existing.note)
            val btnDuplicate = findViewById<Button>(R.id.btnDuplicate)
            btnDuplicate.visibility = View.VISIBLE
            btnDuplicate.setOnClickListener {
                val copy = existing.copy(id = newId(), date = System.currentTimeMillis())
                val list = Store.transactions()
                list.add(copy)
                Store.saveTransactions(list)
                Toast.makeText(this, R.string.duplicated, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
        updateDateText()

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            save()
        }
    }

    private fun refreshCategorySpinner(select: String?) {
        val categories = Store.allCategories()
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCategory.adapter = adapter
        if (select != null) {
            val idx = categories.indexOf(select)
            if (idx >= 0) {
                spCategory.setSelection(idx)
            }
        }
    }

    private fun updateDateText() {
        tvDate.text = Dates.dateTitle(dateMillis)
    }

    private fun save() {
        val amount = etAmount.text.toString().toLongOrNull()
        if (amount == null || amount <= 0L) {
            Toast.makeText(this, R.string.amount_required, Toast.LENGTH_SHORT).show()
            return
        }
        val type = if (rbIncome.isChecked) "income" else "expense"
        val category = spCategory.selectedItem?.toString() ?: "অন্যান্য"
        val method = spMethod.selectedItem?.toString() ?: "ক্যাশ"
        val tags = etTags.text.toString().split(",")
            .map { it.trim() }.filter { it.isNotBlank() }
        val note = etNote.text.toString().trim()
        val list = Store.transactions()
        val id = editId
        if (id != null) {
            val idx = list.indexOfFirst { it.id == id }
            if (idx >= 0) {
                list[idx] = list[idx].copy(
                    type = type, amount = amount, category = category,
                    method = method, tags = tags, date = dateMillis, note = note
                )
            }
        } else {
            list.add(
                Transaction(
                    id = newId(), type = type, amount = amount, category = category,
                    method = method, tags = tags, date = dateMillis, note = note
                )
            )
        }
        Store.saveTransactions(list)
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        finish()
    }
}
