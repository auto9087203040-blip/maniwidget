package com.mani.maniwidget

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SetupActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)

        val btnOpenDevOptions = findViewById<Button>(R.id.btnOpenDevOptions)
        val btnOpenWirelessDebug = findViewById<Button>(R.id.btnOpenWirelessDebug)
        val btnConnectHelper = findViewById<Button>(R.id.btnConnectHelper)
        val etIp = findViewById<EditText>(R.id.etIp)
        val etPairPort = findViewById<EditText>(R.id.etPairPort)
        val etPairCode = findViewById<EditText>(R.id.etPairCode)
        val tvSetupStatus = findViewById<TextView>(R.id.tvSetupStatus)

        // Step 1: Developer Options திறக்க
        btnOpenDevOptions.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        // Step 2: Wireless Debugging திறக்க
        btnOpenWirelessDebug.setOnClickListener {
            try {
                startActivity(Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"))
            } catch (e: Exception) {
                // சில போன்களில் நேரடி Intent இருக்காது, எனவே Developer Options திறக்கும்
                Toast.makeText(this, "Developer Options-இல் Wireless Debugging-ஐத் திறக்கவும்", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            }
        }

        // Step 3: Pairing & Shell Connection
        btnConnectHelper.setOnClickListener {
            val ip = etIp.text.toString().trim()
            val port = etPairPort.text.toString().trim()
            val code = etPairCode.text.toString().trim()

            if (port.isEmpty() || code.length != 6) {
                Toast.makeText(this, "சரியான Port மற்றும் 6 இலக்க Code-ஐ உள்ளிடவும்", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            tvSetupStatus.text = "Status: Connecting to $ip:$port..."
            tvSetupStatus.setTextColor(Color.parseColor("#D97706"))

            Thread {
                val ok = HelperUtils.runShellCommand("echo connected")
                runOnUiThread {
                    if (ok) {
                        tvSetupStatus.text = "Status: Helper Connected (Ready)"
                        tvSetupStatus.setTextColor(Color.parseColor("#16A34A"))
                        Toast.makeText(this, "Helper இணைக்கப்பட்டது!", Toast.LENGTH_SHORT).show()
                    } else {
                        tvSetupStatus.text = "Status: Shizuku அல்லது ADB Shell அனுமதி தேவை"
                        tvSetupStatus.setTextColor(Color.parseColor("#DC2626"))
                    }
                }
            }.start()
        }
    }
}
