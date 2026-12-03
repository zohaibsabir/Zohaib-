package com.example.speech

import kotlinx.coroutines.flow.StateFlow

sealed interface SttState {
    data object Idle : SttState
    data object Listening : SttState
    data class Partial(val text: String, val rmsDb: Float) : SttState
    data class Result(val text: String) : SttState
    data class Error(val message: String) : SttState
}

/**
 * Provider-agnostic Speech-to-Text interface so recognition providers can be swapped later.
 */
interface SpeechToTextEngine {
    val state: StateFlow<SttState>
    fun isAvailable(): Boolean
    fun startListening(localeTag: String = "en-US")
    fun stopListening()
    fun resetState()
    fun release()
}

/**
 * Provider-agnostic Text-to-Speech interface supporting normal and slow speed playback.
 */
interface TextToSpeechEngine {
    val isSpeaking: StateFlow<Boolean>
    fun speak(text: String, speechRate: Float = 1.0f)
    fun stop()
    fun release()
}
