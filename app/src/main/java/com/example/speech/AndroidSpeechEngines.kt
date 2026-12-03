package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class AndroidSpeechRecognizerEngine(private val context: Context) : SpeechToTextEngine {

    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<SttState>(SttState.Idle)
    override val state: StateFlow<SttState> = _state.asStateFlow()

    override fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    override fun startListening(localeTag: String) {
        if (!isAvailable()) {
            _state.value = SttState.Error("Speech recognition service unavailable on this device. You can type your response below.")
            return
        }
        try {
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = SttState.Listening
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val current = _state.value
                    if (current is SttState.Partial) {
                        _state.value = current.copy(rmsDb = rmsdB)
                    } else if (current is SttState.Listening) {
                        _state.value = SttState.Partial("", rmsdB)
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that clearly. Tap mic again or type your answer."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try speaking closer to the microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice practice."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition needs a network connection, or type below."
                        else -> "Voice input paused (code $error). You can retry or type below."
                    }
                    _state.value = SttState.Error(msg)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()?.trim().orEmpty()
                    if (text.isNotBlank()) {
                        _state.value = SttState.Result(text)
                    } else {
                        _state.value = SttState.Error("No words recognized. Please try again.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (text.isNotBlank()) {
                        val prevRms = (_state.value as? SttState.Partial)?.rmsDb ?: 0f
                        _state.value = SttState.Partial(text, prevRms)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer = sr

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _state.value = SttState.Listening
            sr.startListening(intent)
        } catch (e: Exception) {
            _state.value = SttState.Error(e.localizedMessage ?: "Unable to start microphone recognition.")
        }
    }

    override fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    override fun resetState() {
        _state.value = SttState.Idle
    }

    override fun release() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}

class AndroidTextToSpeechEngine(context: Context) : TextToSpeechEngine {

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var ttsReady = false
    private var pendingText: String? = null
    private var pendingRate: Float = 1.0f

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
            pendingText?.let { text ->
                speak(text, pendingRate)
                pendingText = null
            }
        }
    }

    override fun speak(text: String, speechRate: Float) {
        val clean = text.trim()
        if (clean.isBlank()) return
        if (!ttsReady) {
            pendingText = clean
            pendingRate = speechRate
            return
        }
        tts?.setSpeechRate(speechRate.coerceIn(0.5f, 1.5f))
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    override fun stop() {
        pendingText = null
        tts?.stop()
        _isSpeaking.value = false
    }

    override fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
