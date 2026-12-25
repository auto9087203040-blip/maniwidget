package com.mani.maniwidget

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

data class SetupStepItem(
    val number: Int,
    val title: String,
    val description: String,
    val buttonLabel: String,
    val action: () -> Unit
)

class SetupActivity : AppCompatActivity() {

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var checklistContainer: LinearLayout
    private lateinit var tvProgressSummary: TextView
    private lateinit var tvSetupHelperStatus: TextView
    private lateinit var btnMarkReadyRestart: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        prefs = getSharedPreferences("mani_widget_setup_prefs", Context.MODE_PRIVATE)

        checklistContainer = findViewById(R.id.checklistContainer)
        tvProgressSummary = findViewById(R.id.tvProgressSummary)
        tvSetupHelperStatus = findViewById(R.id.tvSetupHelperStatus)
        btnMarkReadyRestart = findViewById(R.id.btnMarkReadyRestart)

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }

        btnMarkReadyRestart.setOnClickListener {
            val isReady = prefs.getBoolean("helper_ready", false)
            if (!isReady) {
                prefs.edit().putBoolean("helper_ready", true).putBoolean("step_10", true).apply()
                Toast.makeText(this, "Helper marked as Ready / Running!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Restarting Helper Service...", Toast.LENGTH_SHORT).show()
            }
            renderChecklist()
            updateHelperStatusUI()
        }

        renderChecklist()
        updateHelperStatusUI()
    }

    override fun onResume() {
        super.onResume()
        renderChecklist()
        updateHelperStatusUI()
    }

    private fun renderChecklist() {
        checklistContainer.removeAllViews()

        val steps = listOf(
            SetupStepItem(
                1,
                "Connect to Wi-Fi",
                "Wireless Debugging pairing requires an active Wi-Fi connection.",
                "Wi-Fi"
            ) {
                safeStartActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
            },
            SetupStepItem(
                2,
                "Turn on Developer options",
                "Go to About phone → Tap 'Build number' 7 times.",
                "About Phone"
            ) {
                safeStartActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
            },
            SetupStepItem(
                3,
                "Turn on USB debugging",
                "Enable USB debugging inside Developer options.",
                "Dev Options"
            ) {
                safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            },
            SetupStepItem(
                4,
                "Turn on Wireless debugging",
                "Enable Wireless debugging & tap 'Allow on this network'.",
                "Dev Options"
            ) {
                safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            },
            SetupStepItem(
                5,
                "Disable adb authorisation timeout (Optional)",
                "Prevents ADB pairing from disconnecting after 7 days.",
                "Dev Options"
            ) {
                safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            },
            SetupStepItem(
                6,
                "Disable child process restrictions (Optional)",
                "Keeps helper alive on Android 13+ even when Wi-Fi is off.",
                "Dev Options"
            ) {
                safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            },
            SetupStepItem(
                7,
                "Allow the pairing notification",
                "Allow notifications so the 6-digit pairing code can be read.",
                "Notifications"
            ) {
                if (needsNotificationPermission()) askNotificationPermission()
                else openNotificationSettings()
            },
            SetupStepItem(
                8,
                "Enable Accessibility",
                "App info → ⋮ → Allow restricted settings → Turn ON Accessibility.",
                "Accessibility"
            ) {
                safeStartActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            SetupStepItem(
                9,
                "Pair with pairing code",
                "Open Wireless debugging → 'Pair device with pairing code'.",
                "Pair Now"
            ) {
                startPairing()
            },
            SetupStepItem(
                10,
                "Helper started (Ready / Running)",
                "Once paired, tap 'Mark Helper Ready' below to finish setup.",
                "App Info"
            ) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                safeStartActivity(intent)
            }
        )

        var completedCount = 0

        for (step in steps) {
            val isDone = prefs.getBoolean("step_${step.number}", false)
            if (isDone) completedCount++

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(if (isDone) Color.parseColor("#F0FDF4") else Color.WHITE)
                setPadding(28, 24, 28, 24)
                elevation = 3f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 18) }
            }

            val cb = CheckBox(this).apply {
                isChecked = isDone
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean("step_${step.number}", checked).apply()
                    renderChecklist()
                }
            }
            card.addView(cb)

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(16, 0, 16, 0)
                }
            }

            textCol.addView(TextView(this).apply {
                text = "${step.number}. ${step.title}"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isDone) Color.parseColor("#166534") else Color.parseColor("#111827"))
            })

            textCol.addView(TextView(this).apply {
                text = step.description
                textSize = 12f
                setTextColor(Color.parseColor("#4B5563"))
                setPadding(0, 4, 0, 0)
            })

            card.addView(textCol)

            val actionBtn = Button(this).apply {
                text = step.buttonLabel
                textSize = 11f
                setBackgroundColor(Color.parseColor("#1E293B"))
                setTextColor(Color.WHITE)
                setPadding(20, 8, 20, 8)
                setOnClickListener { step.action() }
            }
            card.addView(actionBtn)

            checklistContainer.addView(card)
        }

        tvProgressSummary.text = "$completedCount / 10 steps completed"
    }

    private fun updateHelperStatusUI() {
        val isReady = prefs.getBoolean("helper_ready", false)
        if (isReady) {
            tvSetupHelperStatus.text = "Helper status: Ready / Running"
            tvSetupHelperStatus.setTextColor(Color.parseColor("#16A34A"))
            btnMarkReadyRestart.text = "Restart Helper"
            btnMarkReadyRestart.setBackgroundColor(Color.parseColor("#1D4ED8"))
        } else {
            tvSetupHelperStatus.text = "Helper status: Not Ready"
            tvSetupHelperStatus.setTextColor(Color.parseColor("#DC2626"))
            btnMarkReadyRestart.text = "Mark Helper Ready"
            btnMarkReadyRestart.setBackgroundColor(Color.parseColor("#16A34A"))
        }
    }

    private fun needsNotificationPermission() =
        Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    private fun askNotificationPermission() =
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)

    private fun openNotificationSettings() {
        safeStartActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        })
    }

    private fun startPairing() {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Wireless pairing needs Android 11 or newer.", Toast.LENGTH_LONG).show()
        } else if (needsNotificationPermission()) {
            askNotificationPermission()
        } else {
            startForegroundService(Intent(this, PairingService::class.java))
            safeStartActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        // Denied earlier: Android shows no popup, so open the settings page
        if (code == 10 && results.firstOrNull() == PackageManager.PERMISSION_DENIED) openNotificationSettings()
    }

    private fun safeStartActivity(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open this setting directly on this phone.", Toast.LENGTH_SHORT).show()
        }
    }
}
