package com.mani.maniwidget

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TargetAppConfig(
    val name: String,
    val hasPriority: Boolean = false,
    val hasExtraFare: Boolean = false,
    val hasParcel: Boolean = false,
    val hasOverrideHome: Boolean = false
)

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var filterPrefs: RideFilterPrefs
    private lateinit var tabHome: View
    private lateinit var tabApps: View
    private lateinit var navHome: Button
    private lateinit var navApps: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = Prefs(this)
        filterPrefs = RideFilterPrefs(this)

        findViewById<TextView>(R.id.tvDateTime).text =
            SimpleDateFormat("dd-MMM-yyyy  hh:mm a", Locale.getDefault()).format(Date())

        tabHome = findViewById(R.id.tabHome)
        tabApps = findViewById(R.id.tabApps)
        navHome = findViewById(R.id.navHome)
        navApps = findViewById(R.id.navApps)

        setupHomeTab()
        setupAppsTab()

        navHome.setOnClickListener { switchTab("home") }
        navApps.setOnClickListener {
            updatePermissionsStatus()
            switchTab("apps")
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionsStatus()
    }

    private fun switchTab(tab: String) {
        tabHome.visibility = if (tab == "home") View.VISIBLE else View.GONE
        tabApps.visibility = if (tab == "apps") View.VISIBLE else View.GONE

        val activeBg = Color.parseColor("#1E293B")
        val inactiveBg = Color.parseColor("#0F172A")

        navHome.setBackgroundColor(if (tab == "home") activeBg else inactiveBg)
        navHome.setTextColor(if (tab == "home") Color.WHITE else Color.parseColor("#94A3B8"))

        navApps.setBackgroundColor(if (tab == "apps") activeBg else inactiveBg)
        navApps.setTextColor(if (tab == "apps") Color.WHITE else Color.parseColor("#94A3B8"))

        findViewById<TextView>(R.id.tvHeaderTitle).text =
            if (tab == "apps") "Target Apps" else "Mani Widget"
    }

    private fun setupHomeTab() {
        val switchAutoAccept = findViewById<Switch>(R.id.switchAutoAccept)
        val tvActiveLabel = findViewById<TextView>(R.id.tvActiveLabel)
        val etMinFare = findViewById<EditText>(R.id.etMinFare)
        val etMaxFare = findViewById<EditText>(R.id.etMaxFare)
        val switchDistance = findViewById<Switch>(R.id.switchDistance)
        val etMaxPickup = findViewById<EditText>(R.id.etMaxPickup)
        val etMaxDrop = findViewById<EditText>(R.id.etMaxDrop)
        val switchNightMode = findViewById<Switch>(R.id.switchNightMode)
        val switchHomeArea = findViewById<Switch>(R.id.switchHomeArea)
        val switchNoGoArea = findViewById<Switch>(R.id.switchNoGoArea)

        val isAutoOn = Prefs.isOn(this)
        switchAutoAccept.isChecked = isAutoOn
        updateActiveLabel(tvActiveLabel, isAutoOn)

        etMinFare.setText(prefs.minFare.toString())
        etMaxFare.setText(prefs.maxFare.toString())
        switchDistance.isChecked = prefs.isDistanceFilterOn
        etMaxPickup.setText(prefs.maxPickupKm.toString())
        etMaxDrop.setText(prefs.maxDropKm.toString())
        switchNightMode.isChecked = prefs.isNightModeOn
        switchHomeArea.isChecked = prefs.isHomeAreaOn
        switchNoGoArea.isChecked = prefs.isNoGoAreaOn

        switchAutoAccept.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setOn(this, isChecked)
            filterPrefs.autoAcceptEnabled = isChecked
            updateActiveLabel(tvActiveLabel, isChecked)
        }

        switchNightMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.isNightModeOn = isChecked
        }

        switchHomeArea.setOnCheckedChangeListener { _, isChecked ->
            prefs.isHomeAreaOn = isChecked
        }

        switchNoGoArea.setOnCheckedChangeListener { _, isChecked ->
            prefs.isNoGoAreaOn = isChecked
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val minF = etMinFare.text.toString().toIntOrNull() ?: 150
            val maxF = etMaxFare.text.toString().toIntOrNull() ?: 1000
            val maxP = etMaxPickup.text.toString().toFloatOrNull() ?: 2.0f
            val minD = etMaxDrop.text.toString().toFloatOrNull() ?: 5.0f

            prefs.minFare = minF
            prefs.maxFare = maxF
            prefs.isDistanceFilterOn = switchDistance.isChecked
            prefs.maxPickupKm = maxP
            prefs.maxDropKm = minD
            Prefs.setMinAmount(this, minF)

            // Sync with RideFilterPrefs used by ClickService
            filterPrefs.minFare = minF.toFloat()
            filterPrefs.minDropKm = minD

            Toast.makeText(this, "Filters Saved!", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.cardHelperStatus).setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }
    }

    private fun setupAppsTab() {
        val container = findViewById<LinearLayout>(R.id.appsContainer)
        container.removeAllViews()

        val appsList = listOf(
            TargetAppConfig("Rapido Captain", hasPriority = true, hasExtraFare = true),
            TargetAppConfig("Ola Driver", hasExtraFare = true),
            TargetAppConfig("Uber Driver", hasParcel = true),
            TargetAppConfig("Vaigai Rider"),
            TargetAppConfig("Porter Driver", hasOverrideHome = true),
            TargetAppConfig("Bharat Taxi"),
            TargetAppConfig("Namma Yatri"),
            TargetAppConfig("Red Taxi"),
            TargetAppConfig("Jugnoo Drivers")
        )

        for (app in appsList) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(36, 28, 36, 28)
                elevation = 4f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 22) }
            }

            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            headerRow.addView(TextView(this).apply {
                text = app.name
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#111827"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            headerRow.addView(Switch(this).apply {
                isChecked = if (app.name == "Vaigai Rider") {
                    filterPrefs.vaigaiRiderEnabled
                } else {
                    prefs.isAppEnabled(app.name)
                }
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.setAppEnabled(app.name, isChecked)
                    if (app.name == "Vaigai Rider") {
                        filterPrefs.vaigaiRiderEnabled = isChecked
                    }
                }
            })
            card.addView(headerRow)

            if (app.hasPriority) {
                card.addView(makeOptionSwitchRow("Priority rides", app.name, "priority"))
            }

            if (app.hasParcel) {
                card.addView(makeOptionSwitchRow("Accept Parcel", app.name, "parcel"))
            }

            if (app.hasOverrideHome) {
                card.addView(makeOptionSwitchRow("Override Home filters", app.name, "override_home"))
            }

            if (app.hasExtraFare) {
                val fareRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, 12, 0, 4)
                }
                fareRow.addView(TextView(this).apply {
                    text = "Additional Fare (₹)"
                    textSize = 13f
                    setTextColor(Color.parseColor("#4B5563"))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                val etExtra = EditText(this).apply {
                    inputType = InputType.TYPE_CLASS_NUMBER
                    setText(prefs.getAppExtraFare(app.name).toString())
                    textSize = 14f
                    layoutParams = LinearLayout.LayoutParams(180, LinearLayout.LayoutParams.WRAP_CONTENT)
                }
                val btnOk = Button(this).apply {
                    text = "OK"
                    textSize = 11f
                    setOnClickListener {
                        val valInt = etExtra.text.toString().toIntOrNull() ?: 0
                        prefs.setAppExtraFare(app.name, valInt)
                        Toast.makeText(this@MainActivity, "${app.name} extra fare saved: ₹$valInt", Toast.LENGTH_SHORT).show()
                    }
                }
                fareRow.addView(etExtra)
                fareRow.addView(btnOk)
                card.addView(fareRow)
            }

            container.addView(card)
        }

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun makeOptionSwitchRow(label: String, appName: String, key: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 10, 0, 0)
            addView(TextView(this@MainActivity).apply {
                text = label
                textSize = 13f
                setTextColor(Color.parseColor("#4B5563"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(Switch(this@MainActivity).apply {
                isChecked = prefs.isAppOptionOn(appName, key)
                setOnCheckedChangeListener { _, isChecked ->
                    prefs.setAppOptionOn(appName, key, isChecked)
                }
            })
        }
    }

    private fun updatePermissionsStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        val tvPerm = findViewById<TextView>(R.id.tvPermStatus)
        if (overlayOk) {
            tvPerm.text = "Permissions are granted"
            tvPerm.setTextColor(Color.parseColor("#16A34A"))
        } else {
            tvPerm.text = "Floating overlay permission required"
            tvPerm.setTextColor(Color.parseColor("#DC2626"))
        }
    }

    private fun updateActiveLabel(tv: TextView, isActive: Boolean) {
        if (isActive) {
            tv.text = "● Active"
            tv.setTextColor(Color.parseColor("#16A34A"))
        } else {
            tv.text = "● Inactive"
            tv.setTextColor(Color.parseColor("#DC2626"))
        }
    }
}
