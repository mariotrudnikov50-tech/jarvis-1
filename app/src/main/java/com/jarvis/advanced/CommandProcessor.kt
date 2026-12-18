package com.jarvis.advanced

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import java.text.Normalizer
import java.util.Locale

object CommandProcessor {
    private fun clean(value: String): String =
        Normalizer.normalize(value.lowercase(Locale("hr", "HR")), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "").replace("đ", "d").trim()

    fun handle(context: Context, raw: String): String? {
        val text = clean(raw)
        if (!text.contains("jarvis")) return null
        val command = text.substringAfter("jarvis").trim().trim(',', '.', '!', '?')
        if (command.isBlank()) return "Slušam."

        when {
            command.startsWith("zapamti da ") ->
                return PreferenceMemory.remember(context, command.removePrefix("zapamti da "))
            command.contains("sto pamtis") || command.contains("cega se sjecas") ->
                return PreferenceMemory.recall(context).let { items ->
                    if (items.isEmpty()) "Još nemam spremljenih preferencija."
                    else "Zapamtio sam: " + items.joinToString("; ")
                }
            command.contains("obrisi moje preference") || command.contains("zaboravi moje preference") -> {
                PreferenceMemory.clear(context)
                return "Obrisao sam spremljene lokalne preferencije."
            }
            command.contains("whatsapp") && (command.contains("poruka") || command.contains("napisi")) -> {
                val message = when {
                    command.contains("poruka") -> command.substringAfter("poruka").trim()
                    else -> command.substringAfter("napisi").trim()
                }
                if (message.isBlank()) return "Reci: Jarvis, WhatsApp poruka, pa izgovori tekst."
                return try {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                        setPackage("com.whatsapp")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(Intent.createChooser(share, "Odaberi WhatsApp razgovor")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Poruka je pripremljena u WhatsAppu. Odaberi kontakt, provjeri tekst i sam pritisni Pošalji."
                } catch (e: Exception) {
                    "WhatsApp nije dostupan. Provjeri je li aplikacija instalirana."
                }
            }
            command.contains("natrag") || command == "nazad" ->
                return if (PhoneControlService.performBack()) "Vraćam se natrag."
                else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            command.contains("pocetni zaslon") || command.contains("pocetna") || command == "home" ->
                return if (PhoneControlService.performHome()) "Otvaram početni zaslon."
                else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            command.contains("skrolaj dolje") || command.contains("pomakni dolje") ->
                return if (PhoneControlService.scrollDown()) "Pomicanje dolje."
                else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            command.contains("skrolaj gore") || command.contains("pomakni gore") ->
                return if (PhoneControlService.scrollUp()) "Pomicanje gore."
                else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            command.contains("pojacaj") || command.contains("glasnije") -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                return "Pojačavam glasnoću."
            }
            command.contains("smanji glasnocu") || command.contains("tise") -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                return "Smanjujem glasnoću."
            }
            command.contains("wifi") -> {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return "Otvaram Wi-Fi postavke."
            }
            command.contains("bluetooth") -> {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return "Otvaram Bluetooth postavke."
            }
            command.contains("otvori") || command.startsWith("pokreni") -> {
                val target = command.removePrefix("otvori").removePrefix("pokreni").trim()
                return openApp(context, target)
            }
            command.contains("naruci") ->
                return "Otvaram aplikaciju za dostavu. Provjeri košaricu, adresu, cijenu i način plaćanja te sam potvrdi narudžbu."
            command.contains("pomoc") || command.contains("sto mozes") ->
                return "Mogu otvoriti podržane aplikacije, upravljati osnovnom navigacijom, glasnoćom i postavkama."
            else -> return "Još ne razumijem tu naredbu. Reci, na primjer, Jarvis otvori Wolt."
        }
    }

    /** Executes only the small, explicit allowlist exposed to Gemini function calling. */
    fun executeAgentAction(context: Context, action: JarvisAction): String {
        val args = action.args
        return when (action.name) {
            "open_app" -> {
                val requested = args.optString("app").trim()
                if (requested.isBlank()) "AI nije naveo aplikaciju." else openApp(context, clean(requested))
            }
            "go_home" -> if (PhoneControlService.performHome()) "Otvaram početni zaslon."
                else "Za ovu radnju uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            "go_back" -> if (PhoneControlService.performBack()) "Vraćam se natrag."
                else "Za ovu radnju uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
            "scroll_screen" -> when (args.optString("direction")) {
                "up" -> if (PhoneControlService.scrollUp()) "Pomicanje prema gore."
                    else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
                "down" -> if (PhoneControlService.scrollDown()) "Pomicanje prema dolje."
                    else "Uključi JARVIS upravljanje ekranom u postavkama pristupačnosti."
                else -> "Nepoznat smjer pomicanja."
            }
            "adjust_volume" -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                when (args.optString("direction")) {
                    "up" -> audio.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    "down" -> audio.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    else -> return "Nepoznat smjer glasnoće."
                }
                if (args.optString("direction") == "up") "Pojačavam glasnoću." else "Smanjujem glasnoću."
            }
            "open_settings" -> when (args.optString("panel")) {
                "wifi" -> {
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Otvaram Wi-Fi postavke."
                }
                "bluetooth" -> {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Otvaram Bluetooth postavke."
                }
                else -> "Nepoznata postavka."
            }
            else -> "Ta AI radnja nije dopuštena."
        }
    }

    private fun openApp(context: Context, requested: String): String {
        val apps = listOf(
            Triple(listOf("wolt"), "com.wolt.android", "Wolt"),
            Triple(listOf("glovo"), "com.glovo", "Glovo"),
            Triple(listOf("revolut"), "com.revolut.revolut", "Revolut"),
            Triple(listOf("google maps", "maps", "karte"), "com.google.android.apps.maps", "Google Maps"),
            Triple(listOf("whatsapp"), "com.whatsapp", "WhatsApp"),
            Triple(listOf("youtube", "jutjub"), "com.google.android.youtube", "YouTube"),
            Triple(listOf("bolt food", "bolt"), "com.bolt.android", "Bolt"),
            Triple(listOf("spotify"), "com.spotify.music", "Spotify")
        )
        val match = apps.firstOrNull { entry -> entry.first.any { requested.contains(it) } }
            ?: return "Nisam prepoznao aplikaciju. Pokušaj Wolt, Glovo, Revolut, Maps, WhatsApp, YouTube, Bolt ili Spotify."
        val launch = context.packageManager.getLaunchIntentForPackage(match.second)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            return "Otvaram ${match.third}."
        }
        val url = when (match.third) {
            "Wolt" -> "https://wolt.com/"
            "Glovo" -> "https://glovoapp.com/"
            "Revolut" -> "https://www.revolut.com/"
            "Google Maps" -> "https://maps.google.com/"
            "WhatsApp" -> "https://www.whatsapp.com/"
            "YouTube" -> "https://m.youtube.com/"
            "Bolt" -> "https://bolt.eu/"
            else -> "https://open.spotify.com/"
        }
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return "${match.third} nije pronađen kao instalirana aplikacija. Otvaram web stranicu."
    }
}