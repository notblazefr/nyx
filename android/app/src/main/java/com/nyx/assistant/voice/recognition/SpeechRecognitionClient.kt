package com.nyx.assistant.voice.recognition

import kotlinx.coroutines.flow.Flow

/**
 * Platform-independent contract for speech-to-text.
 *
 * Android SpeechRecognizer will be one implementation. Keeping it behind this
 * interface allows an on-device engine to be evaluated later.
 */
interface SpeechRecognitionClient {
    val events: Flow<SpeechRecognitionEvent>

    suspend fun startListening()
    fun stopListening()
    fun release()
}

sealed interface SpeechRecognitionEvent {
    data class PartialResult(val text: String) : SpeechRecognitionEvent
    data class FinalResult(val text: String) : SpeechRecognitionEvent
    data object ListeningStarted : SpeechRecognitionEvent
    data object ListeningStopped : SpeechRecognitionEvent
    data class Error(
        val code: SpeechRecognitionError,
        val message: String
    ) : SpeechRecognitionEvent
}

enum class SpeechRecognitionError {
    PERMISSION_DENIED,
    SERVICE_UNAVAILABLE,
    NETWORK,
    NO_MATCH,
    TIMEOUT,
    BUSY,
    CLIENT,
    UNKNOWN
}
