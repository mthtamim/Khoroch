package com.mthtamim.khoroch

import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class SettingsActivity : AppCompatActivity() {

    private lateinit var tvThemeValue: TextView
    private lateinit var tvRoleValue: TextView
    private lateinit var tvMealChargeValue: TextView
    private lateinit var tvCutoffValue: TextView
    private lateinit var tvVersionValue: TextView

    private var backupContent = ""

    private val createBackupDoc =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use {
                        it.write(backupContent.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(this, R.string.export_done, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }

    private val openBackupDoc =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    val text = contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: ""
                    val ok = Store.importJson(JSONObject(text))
                    if (ok) {
                        Toast.makeText(this, R.string.import_done, Toast.LENGTH_SHORT).show()
                        refreshValues()
                    } else {
                        Toast.makeText(this, R.string.import_failed, Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, R.string.import_failed, Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        Store.init(applicationContext)
        if (Store.theme() == "light") {
            setTheme(R.style.Theme_Khoroch_Light)
        } else {
            setTheme(R.style.Theme_Khoroch)
        }
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        tvThemeValue = findViewById(R.id.tvThemeValue)
        tvRoleValue = findViewById(R.id.tvRoleValue)
        tvMealChargeValue = findViewById(R.id.tvMealChargeValue)
        tvCutoffValue = findViewById(R.id.tvCutoffValue)
        tvVersionValue = findViewById(R.id.tvVersionValue)

        findViewById<LinearLayout>(R.id.rowTheme).setOnClickListener { showThemePicker() }
        findViewById<LinearLayout>(R.id.rowLanguage).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_language), getString(R.string.info_language))
        }
        findViewById<LinearLayout>(R.id.rowRole).setOnClickListener { showRolePicker() }
        findViewById<LinearLayout>(R.id.rowMealCharge).setOnClickListener { editMealCharge() }
        findViewById<LinearLayout>(R.id.rowCutoff).setOnClickListener { editCutoff() }
        findViewById<LinearLayout>(R.id.rowBackup).setOnClickListener {
            backupContent = Store.exportJson().toString(2)
            createBackupDoc.launch("khoroch-backup.json")
        }
        findViewById<LinearLayout>(R.id.rowImport).setOnClickListener {
            openBackupDoc.launch(arrayOf("application/json"))
        }
        findViewById<LinearLayout>(R.id.rowReset).setOnClickListener {
            Dialogs.confirm(
                this,
                getString(R.string.reset_all),
                getString(R.string.confirm_reset)
            ) {
                Store.resetAll()
                Toast.makeText(this, R.string.deleted, Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<ImageButton>(R.id.btnInfoTheme).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_theme), getString(R.string.info_theme))
        }
        findViewById<ImageButton>(R.id.btnInfoLanguage).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_language), getString(R.string.info_language))
        }
        findViewById<ImageButton>(R.id.btnInfoRole).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_my_role), getString(R.string.info_role))
        }
        findViewById<ImageButton>(R.id.btnInfoMealCharge).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_meal_charge), getString(R.string.info_meal_charge))
        }
        findViewById<ImageButton>(R.id.btnInfoCutoff).setOnClickListener {
            Dialogs.info(this, getString(R.string.settings_cutoff), getString(R.string.info_cutoff))
        }
        findViewById<ImageButton>(R.id.btnInfoBackup).setOnClickListener {
            Dialogs.info(this, getString(R.string.backup_export), getString(R.string.info_backup))
        }
        findViewById<ImageButton>(R.id.btnInfoImport).setOnClickListener {
            Dialogs.info(this, getString(R.string.backup_import), getString(R.string.info_backup))
        }
        findViewById<ImageButton>(R.id.btnInfoReset).setOnClickListener {
            Dialogs.info(this, getString(R.string.reset_all), getString(R.string.info_reset))
        }
        findViewById<ImageButton>(R.id.btnInfoVersion).setOnClickListener {
            Dialogs.info(this, getString(R.string.version), getString(R.string.info_version))
        }

        refreshValues()
    }

    private fun refreshValues() {
        tvThemeValue.text = if (Store.theme() == "light") {
            getString(R.string.theme_light)
        } else {
            getString(R.string.theme_dark)
        }
        tvRoleValue.text = when (Store.role()) {
            "super" -> getString(R.string.role_super)
            "manager" -> getString(R.string.role_manager)
            else -> getString(R.string.role_member)
        }
        tvMealChargeValue.text = money(Store.mealCharge())
        tvCutoffValue.text = Store.cutoffText()
        tvVersionValue.text = appVersion()
    }

    private fun appVersion(): String {
        return try {
            val info = packageManager.getPackageInfo(packageName, 0)
            info.versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
    }

    private fun showThemePicker() {
        val items = arrayOf(getString(R.string.theme_dark), getString(R.string.theme_light))
        val checked = if (Store.theme() == "light") 1 else 0
        Dialogs.singleChoice(this, getString(R.string.settings_theme), items, checked) { which ->
            val theme = if (which == 1) "light" else "dark"
            if (theme != Store.theme()) {
                Store.setTheme(theme)
                Toast.makeText(this, R.string.theme_changed, Toast.LENGTH_SHORT).show()
                recreate()
            }
        }
    }

    private fun showRolePicker() {
        val items = arrayOf(
            getString(R.string.role_super),
            getString(R.string.role_manager),
            getString(R.string.role_member)
        )
        val keys = listOf("super", "manager", "member")
        val checked = keys.indexOf(Store.role()).let { if (it < 0) 0 else it }
        Dialogs.singleChoice(this, getString(R.string.settings_my_role), items, checked) { which ->
            Store.setRole(keys[which])
            refreshValues()
        }
    }

    private fun editMealCharge() {
        if (!Store.isSuper()) {
            Toast.makeText(this, R.string.need_super, Toast.LENGTH_SHORT).show()
            Dialogs.info(this, getString(R.string.settings_meal_charge), getString(R.string.info_meal_charge))
            return
        }
        Dialogs.input(
            this,
            getString(R.string.settings_meal_charge),
            getString(R.string.amount),
            Store.mealCharge().toString(),
            android.text.InputType.TYPE_CLASS_NUMBER
        ) { text ->
            val value = text.toLongOrNull()
            if (value != null && value > 0L) {
                Store.setMealCharge(value)
                Toast.makeText(this, R.string.meal_charge_saved, Toast.LENGTH_SHORT).show()
                refreshValues()
            }
        }
    }

    private fun editCutoff() {
        val picker = TimePickerDialog(
            this,
            { _, hour, minute ->
                Store.setCutoff(hour, minute)
                Toast.makeText(this, R.string.cutoff_saved, Toast.LENGTH_SHORT).show()
                refreshValues()
            },
            Store.cutoffHour(),
            Store.cutoffMinute(),
            true
        )
        picker.show()
    }
}
