package com.mani.maniwidget

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = Prefs(this)

        val tvDateTime = findViewById<TextView>(R.id.tvDateTime)
        val sdf = SimpleDateFormat("dd-MMM-yyyy  hh:mm a", Locale.getDefault())
        tvDateTime.text = sdf.format(Date())

        val switchAutoAccept = findViewById<Switch>(R.id.switchAutoAccept)
        val tvActiveLabel = findViewById<TextView>(R.id.tvActiveLabel)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)
        val etMinFare = findViewById<EditText>(R.id.etMinFare)
        val etMaxFare = findViewById<EditText>(R.id.etMaxFare)
        val switchDistance = findViewById<Switch>(R.id.switchDistance)
        val etMaxPickup = findViewById<EditText>(R.id.etMaxPickup)
        val etMaxDrop = findViewById<EditText>(R.id.etMaxDrop)
        val switchNightMode = findViewById<Switch>(R.id.switchNightMode)
        val btnSave = findViewById<Button>(R.id.btnSave)

        // சேமித்த மதிப்புகளை திரையில் காட்டுதல்
        val isAutoOn = Prefs.isOn(this)
        switchAutoAccept.isChecked = isAutoOn
        updateActiveLabel(tvActiveLabel, isAutoOn)

        etMinFare.setText(prefs.minFare.toString())
        etMaxFare.setText(prefs.maxFare.toString())
        switchDistance.isChecked = prefs.isDistanceFilterOn
        etMaxPickup.setText(prefs.maxPickupKm.toString())
        etMaxDrop.setText(prefs.maxDropKm.toString())
        switchNightMode.isChecked = prefs.isNightModeOn

        // Auto Accept Switch
        switchAutoAccept.setOnCheckedChangeListener { _, isChecked ->
            Prefs.setOn(this, isChecked)
            updateActiveLabel(tvActiveLabel, isChecked)
        }

        // Night Mode Switch
        switchNightMode.setOnCheckedChangeListener { _, isChecked ->
            prefs.isNightModeOn = isChecked
        }

        // Save Filters
        btnSave.setOnClickListener {
            val minF = etMinFare.text.toString().toIntOrNull() ?: 150
            val maxF = etMaxFare.text.toString().toIntOrNull() ?: 1000
            val maxP = etMaxPickup.text.toString().toFloatOrNull() ?: 1.0f
            val maxD = etMaxDrop.text.toString().toFloatOrNull() ?: 50.0f

            prefs.minFare = minF
            prefs.maxFare = maxF
            prefs.isDistanceFilterOn = switchDistance.isChecked
            prefs.maxPickupKm = maxP
            prefs.maxDropKm = maxD
            Prefs.setMinAmount(this, minF)

            Toast.makeText(this, "Filters Saved!", Toast.LENGTH_SHORT).show()
        }

        // Setup Buttons
        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnFloatPerm).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Floating permission already granted", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnShowFloat).setOnClickListener {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, FloatService::class.java))
            } else {
                Toast.makeText(this, "Please allow floating button first", Toast.LENGTH_SHORT).show()
            }
        }

        // Ride Logs - Today's summary மற்றும் முழு விவரம்
        findViewById<Button>(R.id.btnShowLog).setOnClickListener {
            val (totalRides, totalEarned) = RideLog.getTodaySummary(this)
            val rides = RideLog.getTodayRides(this)

            val msg = if (rides.isEmpty()) {
                "Today's summary\nTotal rides: 0 | Total earned: ₹0\n\nNo rides accepted today."
            } else {
                val header = "Today's summary\nTotal rides: $totalRides   |   Total earned: ₹$totalEarned\n\n"
                val body = rides.joinToString("\n\n--------------------\n\n") { r ->
                    "${r.date}   ${r.time}\n" +
                    "Source: ${r.source}\n" +
                    "Fare: ₹${r.fare}\n" +
                    "Pickup: ${r.pickupKm}\n${r.pickupAddress}\n" +
                    "Drop: ${r.dropKm}\n${r.dropAddress}"
                }
                header + body
            }

            AlertDialog.Builder(this)
                .setTitle("Ride Logs")
                .setMessage(msg)
                .setPositiveButton("CLOSE", null)
                .show()
        }

        // Setup Wizard-ஐத் திறக்க
        tvStatus.setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }
    }

    private fun updateActiveLabel(tv: TextView, isActive: Boolean) {
        if (isActive) {
            tv.text = "● Active "
            tv.setTextColor(Color.parseColor("#16A34A"))
        } else {
            tv.text = "● Inactive "
            tv.setTextColor(Color.parseColor("#DC2626"))
        }
    }
}
