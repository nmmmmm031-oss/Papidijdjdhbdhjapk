package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sin

private const val TAG = "VoiceController"

class VoiceController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var lipSyncJob: Job? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                configureLocale(isArabic = true)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startLipSyncLoop()
                    }
                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopLipSyncLoop()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        stopLipSyncLoop()
                    }
                })
            } else {
                Log.w(TAG, "TextToSpeech init failed with status=$status")
            }
        }
    }

    private fun configureLocale(isArabic: Boolean) {
        val engine = tts ?: return
        val targets = if (isArabic) {
            listOf(Locale.forLanguageTag("ar-EG"), Locale.forLanguageTag("ar"))
        } else {
            listOf(Locale.US, Locale.ENGLISH)
        }
        for (locale in targets) {
            val res = engine.setLanguage(locale)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return
            }
        }
    }

    private fun startLipSyncLoop() {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var t = 0f
            while (_isSpeaking.value) {
                t += 0.45f
                val pulse = (abs(sin(t)) * 0.65f + abs(sin(t * 2.3f)) * 0.35f).coerceIn(0.15f, 1f)
                _amplitude.value = pulse
                delay(60L)
            }
            _amplitude.value = 0f
        }
    }

    private fun stopLipSyncLoop() {
        lipSyncJob?.cancel()
        _amplitude.value = 0f
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        if (_isMuted.value) stopSpeaking()
    }

    fun speak(text: String, isArabic: Boolean = true) {
        if (_isMuted.value || text.isBlank()) return
        val clean = text
            .replace(Regex("[*_#`]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(900)
        if (!ttsReady) return
        configureLocale(isArabic)
        tts?.setPitch(1.08f)
        tts?.setSpeechRate(if (isArabic) 0.96f else 1.0f)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
        stopLipSyncLoop()
    }

    fun startListening(
        isArabic: Boolean,
        requireWakePhrase: Boolean = false,
        onFinalResult: (String) -> Unit,
    ) {
        _voiceError.value = null
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _voiceError.value = if (isArabic) {
                "التعرف على الصوت مش متاح حالياً على الجهاز ده."
            } else {
                "Speech recognition is not available on this device."
            }
            return
        }
        stopSpeaking()
        stopListening()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
                _partialTranscript.value = ""
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) {
                _amplitude.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                _isListening.value = false
                _amplitude.value = 0f
            }
            override fun onError(error: Int) {
                _isListening.value = false
                _amplitude.value = 0f
                _voiceError.value = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> if (isArabic) "مسمعتش كلام واضح، جرّب تاني." else "Didn't catch that, try again."
                    SpeechRecognizer.ERROR_AUDIO -> if (isArabic) "مشكلة في المايكروفون." else "Microphone error."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (isArabic) "لازم إذن المايكروفون الأول." else "Microphone permission required."
                    else -> if (isArabic) "حصل خطأ في الاستماع ($error)." else "Listening error ($error)."
                }
            }
            override fun onResults(results: Bundle?) {
                _isListening.value = false
                _amplitude.value = 0f
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isEmpty()) return
                if (requireWakePhrase) {
                    val lower = spoken.lowercase()
                    if ("مشمش" in spoken || "mishmish" in lower) {
                        val cleaned = spoken.replace("يا مشمش", "").replace("مشمش", "").trim()
                        onFinalResult(cleaned.ifBlank { spoken })
                    } else {
                        _voiceError.value = if (isArabic) {
                            "قول «يا مشمش» في بداية الجملة عشان أرد عليك."
                        } else {
                            "Say 'Mishmish' first so I know you're calling me."
                        }
                    }
                } else {
                    onFinalResult(spoken)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                _partialTranscript.value = p
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar-EG" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer.startListening(intent) }.onFailure {
            _isListening.value = false
            _voiceError.value = it.localizedMessage
        }
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        _isListening.value = false
        _amplitude.value = 0f
    }

    fun clearError() {
        _voiceError.value = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }
}
