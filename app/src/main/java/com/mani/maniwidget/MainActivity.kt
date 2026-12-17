package com.mani.maniwidget

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val rapidoPkg = "com.rapido.rider"
    private val redTaxiPkg = "com.redtaxi.driver"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val amount = findViewById<EditText>(R.id.amountInput)
        val cbRapido = findViewById<CheckBox>(R.id.cbRapido)
        val cbRed = findViewById<CheckBox>(R.id.cbRedTaxi)
        val cbOther = findViewById<CheckBox>(R.id.cbOther)
        val otherPkg = findViewById<EditText>(R.id.otherPkg)
        val words = findViewById<EditText>(R.id.wordsInput)

        amount.setText(Prefs.getMinAmount(this).toString())
        words.setText(Prefs.getButtonWords(this).joinToString(", "))
        val saved = Prefs.getApps(this)
        cbRapido.isChecked = rapidoPkg in saved
        cbRed.isChecked = redTaxiPkg in saved
        val extra = saved.firstOrNull { it != rapidoPkg && it != redTaxiPkg }
        if (extra != null) {
            cbOther.isChecked = true
            otherPkg.setText(extra)
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val v = amount.text.toString().toIntOrNull() ?: 0
            Prefs.setMinAmount(this, v)
            Prefs.setButtonWords(this, words.text.toString())

            val apps = mutableSetOf<String>()
            if (cbRapido.isChecked) apps.add(rapidoPkg)
            if (cbRed.isChecked) apps.add(redTaxiPkg)
            val o = otherPkg.text.toString().trim()
            if (cbOther.isChecked && o.isNotEmpty()) apps.add(o)
            Prefs.setApps(this, apps)

            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnAccess).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            val i = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(i)
        }

        findViewById<Button>(R.id.btnStartFloat).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Allow floating button first", Toast.LENGTH_LONG).show()
            } else {
                startService(Intent(this, FloatService::class.java))
            }
        }

        findViewById<Button>(R.id.btnLog).setOnClickListener {
            val text = if (ClickService.log.isEmpty())
                "Nothing yet. Open a ride app, wait for a request, then come back."
            else ClickService.log.joinToString("\n\n")
            AlertDialog.Builder(this)
                .setTitle("Service log")
                .setMessage(text)
                .setPositiveButton("Close", null)
                .show()
        }
    }
}
