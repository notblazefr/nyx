package com.nyx.assistant.voice.speech

import kotlinx.coroutines.flow.Flow

/**
 * Platform-independent contract for text-to-speech.
 */
interface SpeechOutputClient {
    val events: Flow<SpeechOutputEvent>

    suspend fun speak(text: String)
    fun stop()
    fun release()
}

sealed interface SpeechOutputEvent {
    data object Started : SpeechOutputEvent
    data object Completed : SpeechOutputEvent
    data object Stopped : SpeechOutputEvent
    data class Error(val message: String) : SpeechOutputEvent
}
