package com.example.maya.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MayaVoiceEngine(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingCallbacks = ConcurrentHashMap<String, Pair<() -> Unit, () -> Unit>>()

    @Volatile
    private var ttsReady = false
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val hindiLocale = Locale("hi", "IN")
                    val langResult = tts?.setLanguage(hindiLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts?.setLanguage(Locale.US)
                    } else {
                        selectNaturalHindiFemaleVoice()
                    }
                    tts?.setPitch(1.12f)
                    tts?.setSpeechRate(0.96f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            val pair = utteranceId?.let { pendingCallbacks[it] } ?: return
                            mainHandler.post { pair.first.invoke() }
                        }

                        override fun onDone(utteranceId: String?) {
                            val pair = utteranceId?.let { pendingCallbacks.remove(it) } ?: return
                            mainHandler.post { pair.second.invoke() }
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            val pair = utteranceId?.let { pendingCallbacks.remove(it) } ?: return
                            mainHandler.post { pair.second.invoke() }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            val pair = utteranceId?.let { pendingCallbacks.remove(it) } ?: return
                            mainHandler.post { pair.second.invoke() }
                        }
                    })
                    ttsReady = true
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun selectNaturalHindiFemaleVoice() {
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        val hindiVoices = voices.filter { v ->
            v.locale.language.equals("hi", ignoreCase = true)
        }
        if (hindiVoices.isEmpty()) return

        // Prefer high-quality female Hindi voice (Google TTS hi-in-x-hia / hid / hie are female voices)
        val preferred = hindiVoices.sortedByDescending { voice -> scoreFemaleHindiVoice(voice) }
            .firstOrNull()
        if (preferred != null) {
            try {
                engine.voice = preferred
            } catch (_: Exception) {
                // Keep default Hindi voice
            }
        }
    }

    private fun scoreFemaleHindiVoice(voice: Voice): Int {
        val name = voice.name.lowercase(Locale.ENGLISH)
        var score = voice.quality
        if (name.contains("female")) score += 500
        if (name.contains("hia") || name.contains("hid") || name.contains("hie")) score += 350
        if (name.contains("male") || name.contains("hib") || name.contains("hic")) score -= 300
        if (!voice.isNetworkConnectionRequired) score += 120 // Offline-first reliability
        return score
    }

    fun speak(
        text: String,
        pitch: Float = 1.12f,
        rate: Float = 0.96f,
        onStart: () -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        val cleanText = text.replace(Regex("""[📞🚀⚙️📦🔥✨]"""), "").trim()
        if (cleanText.isBlank()) {
            mainHandler.post { onComplete() }
            return
        }

        val engine = tts
        if (!ttsReady || engine == null) {
            // Fallback timing when TTS engine is unavailable (e.g., minimal emulator image)
            mainHandler.post { onStart() }
            mainHandler.postDelayed({ onComplete() }, 900L)
            return
        }

        val utteranceId = "maya_${UUID.randomUUID()}"
        pendingCallbacks[utteranceId] = onStart to onComplete

        try {
            engine.setPitch(pitch.coerceIn(0.7f, 1.5f))
            engine.setSpeechRate(rate.coerceIn(0.7f, 1.4f))
            // Convert "..." into gentle conversational pause
            val conversational = cleanText.replace("...", ", ")
            val res = engine.speak(conversational, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (res == TextToSpeech.ERROR) {
                pendingCallbacks.remove(utteranceId)
                mainHandler.post {
                    onStart()
                    mainHandler.postDelayed({ onComplete() }, 650L)
                }
            }
        } catch (_: Exception) {
            pendingCallbacks.remove(utteranceId)
            mainHandler.post { onComplete() }
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
            // Ignore
        }
        pendingCallbacks.clear()
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }

    fun startListening(
        onReady: () -> Unit,
        onRmsChanged: (Float) -> Unit,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            stopSpeaking()
            stopListening()

            if (!isSpeechRecognitionAvailable()) {
                onError("इस डिवाइस पर Speech Recognition सर्विस उपलब्ध नहीं है — नीचे कमांड टाइप करें।")
                return@post
            }

            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onReady()
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        onRmsChanged(normalized)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        onRmsChanged(0f)
                    }

                    override fun onError(error: Int) {
                        onRmsChanged(0f)
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "आवाज़ साफ नहीं सुनाई दी, फिर से बोलें।"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "कोई आवाज़ नहीं मिली, माइक दबाकर फिर बोलें।"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "माइक्रोफ़ोन परमिशन आवश्यक है।"
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "ऑफ़लाइन स्पीच पैक उपलब्ध नहीं है — आप नीचे कमांड टाइप कर सकते हैं।"
                            else -> "वॉइस इनपुट रुक गया (कोड $error)।"
                        }
                        onError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        onRmsChanged(0f)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            onFinalResult(text)
                        } else {
                            onError("कुछ सुनाई नहीं दिया, दोबारा कोशिश करें।")
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches =
                            partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val partial = matches?.firstOrNull()?.trim().orEmpty()
                        if (partial.isNotEmpty()) {
                            onPartialResult(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                onError("माइक शुरू नहीं हो सका: ${e.localizedMessage ?: "अज्ञात त्रुटि"}")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {
                // Ignore
            }
            speechRecognizer = null
        }
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
            // Ignore
        }
        tts = null
        ttsReady = false
    }
}
