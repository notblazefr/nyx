package com.nyx.assistant.voice.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

/** Android TextToSpeech adapter with asynchronous engine initialization. */
class AndroidSpeechOutputClient(context: Context) : SpeechOutputClient {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mutableEvents = MutableSharedFlow<SpeechOutputEvent>(extraBufferCapacity = 16)
    override val events: Flow<SpeechOutputEvent> = mutableEvents

    private var textToSpeech: TextToSpeech? = null
    private var initialization: CompletableDeferred<Boolean>? = null
    private var released = false

    override suspend fun speak(text: String) {
        val phrase = text.trim()
        if (phrase.isEmpty()) {
            emitError("Cannot speak an empty message.")
            return
        }

        val pendingInitialization = withContext(Dispatchers.Main.immediate) {
            if (released) {
                CompletableDeferred(false)
            } else {
                initialization ?: CompletableDeferred<Boolean>().also { deferred ->
                    initialization = deferred
                    textToSpeech = TextToSpeech(appContext) { status ->
                        deferred.complete(status == TextToSpeech.SUCCESS)
                    }
                }
            }
        }
        val initialized = pendingInitialization.await()

        if (!initialized) {
            emitError("Android text-to-speech could not initialize.")
            return
        }

        withContext(Dispatchers.Main.immediate) {
            if (released) {
                emitError("Text-to-speech has been released.")
                return@withContext
            }

            val engine = textToSpeech
            if (engine == null) {
                emitError("Text-to-speech engine is unavailable.")
                return@withContext
            }

            val languageResult = engine.setLanguage(Locale.getDefault())
            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                languageResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                emitError("The device text-to-speech engine does not support the current language.")
                return@withContext
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mutableEvents.tryEmit(SpeechOutputEvent.Started)
                }

                override fun onDone(utteranceId: String?) {
                    mutableEvents.tryEmit(SpeechOutputEvent.Completed)
                }

                override fun onError(utteranceId: String?) {
                    emitError("Android text-to-speech encountered an error.")
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    emitError("Android text-to-speech failed (code " + errorCode + ").")
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    mutableEvents.tryEmit(SpeechOutputEvent.Stopped)
                }
            })

            val utteranceId = UUID.randomUUID().toString()
            val result = engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR) {
                emitError("Android text-to-speech could not queue the message.")
            }
        }
    }

    override fun stop() {
        mainHandler.post { textToSpeech?.stop() }
    }

    override fun release() {
        mainHandler.post {
            if (released) return@post
            released = true
            initialization?.takeIf { !it.isCompleted }?.complete(false)
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
    }

    private fun emitError(message: String) {
        mutableEvents.tryEmit(SpeechOutputEvent.Error(message))
    }
}
