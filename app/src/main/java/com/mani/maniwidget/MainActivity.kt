package com.mani.maniwidget

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val pkgRapido = "com.rapido.rider"
    private val pkgRedTaxi = "com.ind.redtaxi.driverapp"
    private val pkgOla = "com.olacabs.oladriver"
    private val pkgUber = "com.ubercab.driver"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val amount = findViewById<EditText>(R.id.amountInput)
        val cbRapido = findViewById<CheckBox>(R.id.cbRapido)
        val cbRed = findViewById<CheckBox>(R.id.cbRedTaxi)
        val cbOla = findViewById<CheckBox>(R.id.cbOla)
        val cbUber = findViewById<CheckBox>(R.id.cbUber)
        val cbOther = findViewById<CheckBox>(R.id.cbOther)
        val otherPkg = findViewById<EditText>(R.id.otherPkg)
        val words = findViewById<EditText>(R.id.wordsInput)

        amount.setText(Prefs.getMinAmount(this).toString())
        words.setText(Prefs.getButtonWords(this).joinToString(", "))

        val saved = Prefs.getApps(this)
        cbRapido.isChecked = pkgRapido in saved
        cbRed.isChecked = pkgRedTaxi in saved
        cbOla.isChecked = pkgOla in saved
        cbUber.isChecked = pkgUber in saved

        // Anything saved that is not one of the four tick boxes goes in the Other box.
        val known = setOf(pkgRapido, pkgRedTaxi, pkgOla, pkgUber, "com.rapido.passenger")
        val extras = saved.filter { it !in known }
        if (extras.isNotEmpty()) {
            cbOther.isChecked = true
            otherPkg.setText(extras.joinToString(","))
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val v = amount.text.toString().toIntOrNull() ?: 0
            Prefs.setMinAmount(this, v)
            Prefs.setButtonWords(this, words.text.toString())

            val apps = mutableSetOf<String>()
            if (cbRapido.isChecked) apps.add(pkgRapido)
            if (cbRed.isChecked) apps.add(pkgRedTaxi)
            if (cbOla.isChecked) apps.add(pkgOla)
            if (cbUber.isChecked) apps.add(pkgUber)
            if (cbOther.isChecked) {
                otherPkg.text.toString().split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { apps.add(it) }
            }
            Prefs.setApps(this, apps)

            Toast.makeText(this, "Saved " + apps.size + " apps", Toast.LENGTH_SHORT).show()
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
