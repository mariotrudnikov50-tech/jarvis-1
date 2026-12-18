package com.jarvis.advanced

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 32)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        layout.addView(TextView(this).apply {
            text = "J.A.R.V.I.S."
            textSize = 34f
            setTextColor(0xFF55D6FF.toInt())
            gravity = Gravity.CENTER
        })
        layout.addView(TextView(this).apply {
            text = "ADVANCED VOICE CONTROL"
            textSize = 13f
            setTextColor(0xFFB7C7D9.toInt())
            gravity = Gravity.CENTER
        })
        status = TextView(this).apply {
            text = "Spreman. Dopusti mikrofon i pokreni JARVIS."
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 24)
        }
        layout.addView(status)
        addButton(layout, "POKRENI JARVIS") { startJarvis() }
        addButton(layout, "ZAUSTAVI JARVIS") {
            stopService(Intent(this, VoiceService::class.java))
            status.text = "JARVIS je zaustavljen."
        }
        addButton(layout, "UKLJUČI UPRAVLJANJE EKRANOM") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        addButton(layout, "DOZVOLE APLIKACIJE") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            })
        }
        val helpLines = listOf(
            "PRIMJERI NAREDBI",
            "• Jarvis, otvori Wolt / Glovo / Bolt Food",
            "• Jarvis, otvori Revolut / Google Maps",
            "• Jarvis, otvori WhatsApp / YouTube / Spotify",
            "• Jarvis, natrag",
            "• Jarvis, početni zaslon",
            "• Jarvis, skrolaj dolje",
            "• Jarvis, pojačaj glasnoću",
            "• Jarvis, otvori Wi-Fi postavke",
            "",
            "Za narudžbe i plaćanja JARVIS otvara službenu aplikaciju.",
            "Provjeri košaricu, adresu, iznos i način plaćanja te sam potvrdi završnu radnju."
        )
        layout.addView(TextView(this).apply {
            text = helpLines.joinToString("\n")
            textSize = 14f
            setTextColor(0xFFD8E3F0.toInt())
            setPadding(4, 28, 4, 12)
        })
        scroll.addView(layout)
        setContentView(scroll)
        requestNeededPermissions()
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 100)
    }

    private fun startJarvis() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Dopusti pristup mikrofonu.", Toast.LENGTH_LONG).show()
            requestNeededPermissions()
            return
        }
        try {
            val intent = Intent(this, VoiceService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            status.text = "JARVIS je pokrenut. Reci: Jarvis, otvori YouTube."
        } catch (e: Exception) {
            status.text = "Pokretanje nije uspjelo: ${e.localizedMessage}"
        }
    }
}
