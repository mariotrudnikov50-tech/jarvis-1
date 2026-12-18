package com.jarvis.advanced

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Calls the private JARVIS gateway. Never store provider API keys in the APK.
 * Gateway contract: POST {"session_id":"...","message":"..."} -> {"reply":"..."}.
 */
object ChatBackend {
    private const val PREFS = "jarvis_ai_settings"
    private const val ENDPOINT = "chat_endpoint"
    private const val SESSION = "chat_session_id"
    private val executor = Executors.newSingleThreadExecutor()

    fun saveEndpoint(context: Context, endpoint: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(ENDPOINT, endpoint.trim()).apply()
    }

    fun getEndpoint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(ENDPOINT, "").orEmpty()

    private fun sessionId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getString(SESSION, null)
        if (current != null) return current
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(SESSION, created).apply()
        return created
    }

    fun send(context: Context, message: String, callback: (String) -> Unit) {
        val endpoint = getEndpoint(context)
        if (endpoint.isBlank()) {
            callback("AI razgovor još nije povezan. Potrebna je adresa privatnog AI poslužitelja.")
            return
        }
        executor.execute {
            var connection: HttpURLConnection? = null
            val answer = try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15000
                    readTimeout = 45000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val payload = JSONObject()
                    .put("session_id", sessionId(context))
                    .put("message", message)
                    .toString()
                connection.outputStream.use { it.write(payload.toByteArray(StandardCharsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    "AI poslužitelj je vratio grešku. Provjeri konfiguraciju."
                } else {
                    JSONObject(body).optString("reply").takeIf { it.isNotBlank() }
                        ?: "AI poslužitelj nije vratio tekstualni odgovor."
                }
            } catch (e: Exception) {
                "Ne mogu se spojiti na AI poslužitelj. Provjeri internetsku vezu i adresu."
            } finally {
                connection?.disconnect()
            }
            callback(answer)
        }
    }
}