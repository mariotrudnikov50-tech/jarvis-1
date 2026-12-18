package com.jarvis.advanced

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

/**
 * Sends natural-language turns to the user's private AI gateway.
 * The provider API key must live on that server, never in this APK.
 * Expected contract: POST {"message":"..."} -> {"reply":"..."}.
 */
object ChatBackend {
    private const val PREFS = "jarvis_ai_settings"
    private const val ENDPOINT = "chat_endpoint"
    private val executor = Executors.newSingleThreadExecutor()

    fun saveEndpoint(context: Context, endpoint: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(ENDPOINT, endpoint.trim()).apply()
    }

    fun getEndpoint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(ENDPOINT, "").orEmpty()

    fun send(context: Context, message: String, callback: (String) -> Unit) {
        val endpoint = getEndpoint(context)
        if (endpoint.isBlank()) {
            callback("AI razgovor još nije povezan. U postavkama JARVIS-a treba upisati adresu privatnog AI poslužitelja.")
            return
        }
        executor.execute {
            var connection: HttpURLConnection? = null
            val answer = try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val payload = JSONObject().put("message", message).toString()
                connection.outputStream.use { it.write(payload.toByteArray(StandardCharsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    "AI poslužitelj je vratio grešku. Provjeri njegovu konfiguraciju."
                } else {
                    JSONObject(body).optString("reply").takeIf { it.isNotBlank() }
                        ?: "AI poslužitelj nije vratio tekstualni odgovor."
                }
            } catch (e: Exception) {
                "Ne mogu se spojiti na AI poslužitelj. Provjeri internetsku vezu i adresu poslužitelja."
            } finally {
                connection?.disconnect()
            }
            callback(answer)
        }
    }
}