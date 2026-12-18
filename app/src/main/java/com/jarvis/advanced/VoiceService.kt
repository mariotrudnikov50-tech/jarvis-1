package com.jarvis.advanced

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class VoiceService : Service(), TextToSpeech.OnInitListener {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var listening = false
    private var ttsReady = false
    private val restart = Runnable { startListening() }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(41, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else startForeground(41, notification)

        tts = TextToSpeech(this, this)
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(listener)
        } else {
            Log.e("JARVIS", "Speech recognition unavailable")
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) tts?.language = Locale("hr", "HR")
        startListening()
    }

    private fun startListening() {
        if (!listening && recognizer != null) {
            try {
                listening = true
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hr-HR")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hr-HR")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                recognizer?.startListening(intent)
            } catch (e: Exception) {
                listening = false
                Log.e("JARVIS", "Speech start failed", e)
                handler.removeCallbacks(restart)
                handler.postDelayed(restart, 1800)
            }
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { listening = false }
        override fun onError(error: Int) {
            listening = false
            handler.removeCallbacks(restart)
            handler.postDelayed(restart, 1200)
        }
        override fun onResults(results: Bundle?) {
            listening = false
            val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                Log.i("JARVIS", "Heard: $spoken")
                val localReply = CommandProcessor.handle(this@VoiceService, spoken)
                if (localReply != null) {
                    speak(localReply)
                } else {
                    ChatBackend.send(this@VoiceService, spoken) { response ->
                        handler.post {
                            val actionReply = response.action?.let { action ->
                                CommandProcessor.executeAgentAction(this@VoiceService, action)
                            }
                            speak(actionReply ?: response.reply)
                        }
                    }
                }
            }
            handler.removeCallbacks(restart)
            handler.postDelayed(restart, 700)
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun speak(message: String) {
        if (ttsReady) tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "jarvis_voice", "JARVIS glasovno upravljanje", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Obavijest dok je JARVIS aktivan i koristi mikrofon." }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
        val builder = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, "jarvis_voice") else Notification.Builder(this)
        return builder.setContentTitle("JARVIS je aktivan")
            .setContentText("Glasovno upravljanje je uključeno.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startListening()
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        listening = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}