package com.jarvis.advanced

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.Executors

data class JarvisAction(val name: String, val args: JSONObject)
data class JarvisResponse(val reply: String, val action: JarvisAction? = null)

/**
 * Calls the private JARVIS gateway. Provider API keys must never be stored in the APK.
 * POST { "session_id": "...", "message": "..." }
 * Response { "reply": "...", "action": { "name": "...", "args": {} } }
 */
object ChatBackend {
    private const val PREFS = "jarvis_ai_settings"
    private const val ENDPOINT = "chat_endpoint"
    private const val DEFAULT_ENDPOINT = "https://jarvis-ai-ma0s.onrender.com/chat"
    private const val SESSION = "chat_session_id"
    private val executor = Executors.newSingleThreadExecutor()

    fun saveEndpoint(context: Context, endpoint: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(ENDPOINT, endpoint.trim()).apply()
    }

    fun getEndpoint(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(ENDPOINT, DEFAULT_ENDPOINT).orEmpty()

    private fun sessionId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = prefs.getString(SESSION, null)
        if (current != null) return current
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(SESSION, created).apply()
        return created
    }

    fun send(context: Context, message: String, callback: (JarvisResponse) -> Unit) {
        val endpoint = getEndpoint(context)
        if (endpoint.isBlank()) {
            callback(JarvisResponse("AI razgovor još nije povezan. Potrebna je adresa privatnog AI poslužitelja."))
            return
        }
        executor.execute {
            var connection: HttpURLConnection? = null
            val result = try {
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
                    JarvisResponse("AI poslužitelj je vratio grešku (HTTP $code). Provjeri poslužitelj i API ključ.")
                } else {
                    val json = JSONObject(body)
                    val actionJson = json.optJSONObject("action")
                    val action = actionJson?.let {
                        val name = it.optString("name")
                        val args = it.optJSONObject("args") ?: JSONObject()
                        if (name.isNotBlank()) JarvisAction(name, args) else null
                    }
                    JarvisResponse(
                        json.optString("reply").ifBlank { "Nisam dobio odgovor od AI-ja." },
                        action
                    )
                }
            } catch (e: Exception) {
                JarvisResponse("Ne mogu se spojiti na AI poslužitelj. Provjeri internetsku vezu i adresu.")
            } finally {
                connection?.disconnect()
            }
            callback(result)
        }
    }
}
