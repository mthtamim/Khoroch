package com.mthtamim.khoroch

import android.app.DatePickerDialog
import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import java.util.Calendar

fun Context.attrColor(attr: Int): Int {
    val tv = TypedValue()
    theme.resolveAttribute(attr, tv, true)
    return tv.data
}

fun makeSpinnerAdapter(ctx: Context, items: List<String>): ArrayAdapter<String> {
    val adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_item, items)
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
    return adapter
}

object Dialogs {
    fun info(ctx: Context, title: String, msg: String) {
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    fun confirm(ctx: Context, title: String, msg: String, onYes: () -> Unit) {
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton(R.string.yes) { _, _ -> onYes() }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    fun input(
        ctx: Context,
        title: String,
        hint: String,
        initial: String,
        inputType: Int,
        onOk: (String) -> Unit
    ) {
        val et = EditText(ctx)
        et.hint = hint
        et.setText(initial)
        et.inputType = inputType
        et.setPadding(32, 24, 32, 24)
        val dialog = AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(et)
            .setPositiveButton(R.string.ok, null)
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val v = et.text.toString().trim()
                if (v.isNotEmpty()) {
                    onOk(v)
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }

    fun singleChoice(
        ctx: Context,
        title: String,
        items: Array<String>,
        checked: Int,
        onPick: (Int) -> Unit
    ) {
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setSingleChoiceItems(items, checked) { dialog, which ->
                onPick(which)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}

object Rows {
    fun simple(ctx: Context, parent: ViewGroup, line1: String, line2: String, onClick: (() -> Unit)? = null): View {
        val v = LayoutInflater.from(ctx).inflate(R.layout.item_simple, parent, false)
        val tv1 = v.findViewById<TextView>(R.id.tvLine1)
        val tv2 = v.findViewById<TextView>(R.id.tvLine2)
        tv1.text = line1
        tv2.text = line2
        if (onClick != null) {
            v.setOnClickListener { onClick() }
        }
        return v
    }

    fun empty(ctx: Context, text: String): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        tv.textSize = 14f
        tv.setPadding(0, 8, 0, 8)
        return tv
    }
}

class FormBuilder(private val ctx: Context) {
    companion object {
        const val KIND_TEXT = 0
        const val KIND_NUMBER = 1
        const val KIND_SPINNER = 2
        const val KIND_DATE = 3
        const val KIND_CHECK = 4
    }

    private data class Field(
        val key: String,
        val label: String,
        val kind: Int,
        val initial: String,
        val options: List<String>,
        val initialMillis: Long
    )

    private val fields = mutableListOf<Field>()
    private val values = mutableMapOf<String, String>()
    private val checkValues = mutableMapOf<String, Boolean>()
    private val dateValues = mutableMapOf<String, Long>()

    fun addText(key: String, label: String, initial: String = ""): FormBuilder {
        fields.add(Field(key, label, KIND_TEXT, initial, emptyList(), 0L))
        values[key] = initial
        return this
    }

    fun addNumber(key: String, label: String, initial: String = ""): FormBuilder {
        fields.add(Field(key, label, KIND_NUMBER, initial, emptyList(), 0L))
        values[key] = initial
        return this
    }

    fun addSpinner(key: String, label: String, options: List<String>, selected: Int = 0): FormBuilder {
        fields.add(Field(key, label, KIND_SPINNER, "", options, 0L))
        val safe = if (selected in options.indices) selected else 0
        values[key] = options.getOrElse(safe) { "" }
        return this
    }

    fun addDate(key: String, label: String, initialMillis: Long): FormBuilder {
        fields.add(Field(key, label, KIND_DATE, "", emptyList(), initialMillis))
        dateValues[key] = initialMillis
        values[key] = initialMillis.toString()
        return this
    }

    fun addCheck(key: String, label: String, initial: Boolean): FormBuilder {
        fields.add(Field(key, label, KIND_CHECK, "", emptyList(), 0L))
        checkValues[key] = initial
        return this
    }

    // onOk is the LAST parameter on purpose: Kotlin binds a trailing lambda
    // to the last parameter, so every call site's trailing { values, _ -> }
    // lambda must land on onOk, not on onNeutral.
    fun show(
        title: String,
        okLabel: String,
        neutralLabel: String? = null,
        onNeutral: (() -> Unit)? = null,
        onOk: (Map<String, String>, Map<String, Boolean>) -> Boolean
    ) {
        val container = LinearLayout(ctx)
        container.orientation = LinearLayout.VERTICAL
        container.setPadding(48, 16, 48, 16)
        val labelColor = ctx.attrColor(android.R.attr.textColorSecondary)

        for (field in fields) {
            val label = TextView(ctx)
            label.text = field.label
            label.setTextColor(labelColor)
            label.textSize = 13f
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 20
            container.addView(label, lp)

            when (field.kind) {
                KIND_TEXT, KIND_NUMBER -> {
                    val et = EditText(ctx)
                    et.setText(field.initial)
                    et.inputType = if (field.kind == KIND_NUMBER) {
                        InputType.TYPE_CLASS_NUMBER
                    } else {
                        InputType.TYPE_CLASS_TEXT
                    }
                    et.setBackgroundResource(R.drawable.bg_input)
                    et.setPadding(24, 20, 24, 20)
                    et.setTextColor(ctx.attrColor(android.R.attr.textColorPrimary))
                    val etLp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    etLp.topMargin = 8
                    container.addView(et, etLp)
                    et.setOnFocusChangeListener { _, _ ->
                        values[field.key] = et.text.toString().trim()
                    }
                    et.addTextChangedListener(object : android.text.TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                        override fun afterTextChanged(s: android.text.Editable?) {
                            values[field.key] = s.toString().trim()
                        }
                    })
                }
                KIND_SPINNER -> {
                    val sp = Spinner(ctx)
                    sp.adapter = makeSpinnerAdapter(ctx, field.options)
                    val sel = field.options.indexOf(values[field.key])
                    if (sel >= 0) {
                        sp.setSelection(sel)
                    }
                    sp.setBackgroundResource(R.drawable.bg_input)
                    sp.setPadding(12, 8, 12, 8)
                    val spLp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    spLp.topMargin = 8
                    container.addView(sp, spLp)
                    sp.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parent: android.widget.AdapterView<*>?,
                            view: View?,
                            position: Int,
                            id: Long
                        ) {
                            values[field.key] = field.options[position]
                        }

                        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                    }
                }
                KIND_DATE -> {
                    val btn = Button(ctx)
                    btn.text = Dates.dateTitle(field.initialMillis)
                    btn.setBackgroundResource(R.drawable.bg_input)
                    btn.setTextColor(ctx.attrColor(android.R.attr.textColorPrimary))
                    val btnLp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    btnLp.topMargin = 8
                    container.addView(btn, btnLp)
                    btn.setOnClickListener {
                        val cal = Dates.cal(dateValues[field.key] ?: System.currentTimeMillis())
                        val picker = DatePickerDialog(
                            ctx,
                            { _, y, m, d ->
                                val c = Calendar.getInstance()
                                c.set(y, m, d, 0, 0, 0)
                                c.set(Calendar.MILLISECOND, 0)
                                dateValues[field.key] = c.timeInMillis
                                values[field.key] = c.timeInMillis.toString()
                                btn.text = Dates.dateTitle(c.timeInMillis)
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        )
                        picker.show()
                    }
                }
                KIND_CHECK -> {
                    val cb = CheckBox(ctx)
                    cb.text = field.label
                    cb.isChecked = checkValues[field.key] ?: false
                    cb.setTextColor(ctx.attrColor(android.R.attr.textColorPrimary))
                    label.visibility = View.GONE
                    val cbLp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    cbLp.topMargin = 8
                    container.addView(cb, cbLp)
                    cb.setOnCheckedChangeListener { _, checked ->
                        checkValues[field.key] = checked
                    }
                }
            }
        }

        val scroll = android.widget.ScrollView(ctx)
        scroll.addView(container)
        val builder = AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(okLabel, null)
            .setNegativeButton(R.string.cancel, null)
        if (neutralLabel != null) {
            builder.setNeutralButton(neutralLabel, null)
        }
        val dialog = builder.create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (onOk(values, checkValues)) {
                    dialog.dismiss()
                }
            }
            if (neutralLabel != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                    onNeutral?.invoke()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }
}
