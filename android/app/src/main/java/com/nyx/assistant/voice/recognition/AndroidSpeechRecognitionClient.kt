package com.nyx.assistant.voice.recognition

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Android SpeechRecognizer adapter.
 * Permission requests belong to the Activity/UI layer; this class reports
 * PERMISSION_DENIED when microphone permission has not been granted.
 * SpeechRecognizer operations are dispatched to the main thread.
 */
class AndroidSpeechRecognitionClient(context: Context) : SpeechRecognitionClient {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mutableEvents = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 16)

    override val events: Flow<SpeechRecognitionEvent> = mutableEvents

    private var speechRecognizer: SpeechRecognizer? = null
    private var released = false

    override suspend fun startListening() = withContext(Dispatchers.Main.immediate) {
        if (released) {
            emitError(SpeechRecognitionError.CLIENT, "Speech recognizer has been released.")
            return@withContext
        }

        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            emitError(
                SpeechRecognitionError.PERMISSION_DENIED,
                "Microphone permission is required. Grant it from the app UI and try again."
            )
            return@withContext
        }

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            emitError(
                SpeechRecognitionError.SERVICE_UNAVAILABLE,
                "No speech recognition service is available on this device."
            )
            return@withContext
        }

        try {
            val recognizer = speechRecognizer ?: SpeechRecognizer
                .createSpeechRecognizer(appContext)
                .also { speechRecognizer = it }

            recognizer.setRecognitionListener(createRecognitionListener())
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            recognizer.startListening(intent)
        } catch (securityException: SecurityException) {
            emitError(SpeechRecognitionError.PERMISSION_DENIED, securityException.message)
        } catch (exception: RuntimeException) {
            emitError(
                SpeechRecognitionError.SERVICE_UNAVAILABLE,
                exception.message ?: "Unable to start speech recognition."
            )
        }
    }

    override fun stopListening() {
        mainHandler.post { speechRecognizer?.stopListening() }
    }

    override fun release() {
        mainHandler.post {
            if (released) return@post
            released = true
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
    }

    private fun createRecognitionListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            mutableEvents.tryEmit(SpeechRecognitionEvent.ListeningStarted)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            mutableEvents.tryEmit(SpeechRecognitionEvent.ListeningStopped)
        }

        override fun onError(error: Int) {
            val mapped = mapError(error)
            mutableEvents.tryEmit(
                SpeechRecognitionEvent.Error(
                    mapped,
                    "Speech recognition failed (" + mapped.name.lowercase(Locale.ROOT) + ")."
                )
            )
            mutableEvents.tryEmit(SpeechRecognitionEvent.ListeningStopped)
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()

            if (text.isEmpty()) {
                emitError(SpeechRecognitionError.NO_MATCH, "No speech was recognized.")
            } else {
                mutableEvents.tryEmit(SpeechRecognitionEvent.FinalResult(text))
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (text.isNotEmpty()) {
                mutableEvents.tryEmit(SpeechRecognitionEvent.PartialResult(text))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun mapError(error: Int): SpeechRecognitionError = when (error) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechRecognitionError.PERMISSION_DENIED
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechRecognitionError.NETWORK
        SpeechRecognizer.ERROR_NO_MATCH -> SpeechRecognitionError.NO_MATCH
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechRecognitionError.TIMEOUT
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechRecognitionError.BUSY
        SpeechRecognizer.ERROR_CLIENT -> SpeechRecognitionError.CLIENT
        SpeechRecognizer.ERROR_AUDIO,
        SpeechRecognizer.ERROR_SERVER,
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> SpeechRecognitionError.SERVICE_UNAVAILABLE
        else -> SpeechRecognitionError.UNKNOWN
    }

    private fun emitError(code: SpeechRecognitionError, message: String?) {
        mutableEvents.tryEmit(
            SpeechRecognitionEvent.Error(
                code = code,
                message = message?.takeIf(String::isNotBlank)
                    ?: "Speech recognition failed (" + code.name.lowercase(Locale.ROOT) + ")."
            )
        )
    }
}
