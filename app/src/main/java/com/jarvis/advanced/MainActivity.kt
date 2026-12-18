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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var endpointInput: EditText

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
            text = "ADVANCED AI 2.0"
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

        layout.addView(TextView(this).apply {
            text = "AI POSLUŽITELJ"
            textSize = 14f
            setTextColor(0xFF55D6FF.toInt())
            setPadding(0, 18, 0, 6)
        })
        endpointInput = EditText(this).apply {
            hint = "https://tvoj-posluzitelj.example/chat"
            setSingleLine(true)
            setText(ChatBackend.getEndpoint(this@MainActivity))
            textSize = 14f
        }
        layout.addView(endpointInput, LinearLayout.LayoutParams(-1, -2))
        addButton(layout, "SPREMI AI ADRESU") {
            val value = endpointInput.text.toString().trim()
            if (value.isNotEmpty() && !value.startsWith("https://")) {
                Toast.makeText(this, "Unesi sigurnu HTTPS adresu.", Toast.LENGTH_LONG).show()
            } else {
                ChatBackend.saveEndpoint(this, value)
                Toast.makeText(this, "AI adresa spremljena na uređaju.", Toast.LENGTH_SHORT).show()
            }
        }
        layout.addView(TextView(this).apply {
            text = "AI ključ se čuva na privatnom poslužitelju, ne u aplikaciji. Bez postavljene adrese AI razgovor neće raditi."
            textSize = 12f
            setTextColor(0xFFB7C7D9.toInt())
            setPadding(0, 4, 0, 18)
        })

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
            "PRIMJERI",
            "• Pričaj normalno na hrvatskom kada je AI poslužitelj povezan",
            "• Jarvis, otvori Wolt / Glovo / Bolt Food",
            "• Jarvis, otvori Revolut / Google Maps",
            "• Jarvis, otvori WhatsApp / YouTube / Spotify",
            "• Jarvis, natrag / početni zaslon / skrolaj dolje",
            "• Jarvis, pojačaj glasnoću",
            "",
            "Narudžbe i plaćanja potvrđuješ u službenoj aplikaciji."
        )
        layout.addView(TextView(this).apply {
            text = helpLines.joinToString("\n")
            textSize = 14f
            setTextColor(0xFFD8E3F0.toInt())
            setPadding(4, 24, 4, 12)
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
            status.text = "JARVIS je pokrenut. Govori normalno ili zadaj naredbu."
        } catch (e: Exception) {
            status.text = "Pokretanje nije uspjelo: ${e.localizedMessage}"
        }
    }
}