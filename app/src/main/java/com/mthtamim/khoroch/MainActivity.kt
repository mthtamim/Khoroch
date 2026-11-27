package com.mthtamim.khoroch

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        Store.init(applicationContext)
        if (Store.theme() == "light") {
            setTheme(R.style.Theme_Khoroch_Light)
        } else {
            setTheme(R.style.Theme_Khoroch)
        }
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        bottomNav = findViewById(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> showFragment(DashboardFragment())
                R.id.nav_history -> showFragment(HistoryFragment())
                R.id.nav_stats -> showFragment(StatsFragment())
                R.id.nav_plan -> showFragment(PlanFragment())
                R.id.nav_mess -> showFragment(MessFragment())
                else -> showFragment(DashboardFragment())
            }
            true
        }
        bottomNav.selectedItemId = R.id.nav_dashboard

        val added = Store.applyDueRecurring(System.currentTimeMillis())
        if (added > 0) {
            Toast.makeText(this, getString(R.string.auto_added, added), Toast.LENGTH_LONG).show()
        }
    }

    fun showMessTab() {
        bottomNav.selectedItemId = R.id.nav_mess
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
