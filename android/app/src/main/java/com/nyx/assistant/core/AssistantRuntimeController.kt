package com.nyx.assistant.core

import com.nyx.assistant.command.CommandEngine
import com.nyx.assistant.core.model.AssistantPhase
import com.nyx.assistant.core.model.AssistantUiState
import com.nyx.assistant.core.model.CoreResult
import com.nyx.assistant.voice.recognition.SpeechRecognitionClient
import com.nyx.assistant.voice.recognition.SpeechRecognitionEvent
import com.nyx.assistant.voice.speech.SpeechOutputClient
import com.nyx.assistant.voice.speech.SpeechOutputEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/**
 * Coordinates speech input, command execution and spoken responses.
 *
 * The caller owns the parent CoroutineScope and must call release() when this
 * controller's lifecycle ends. Runtime microphone permission requests remain
 * the Activity/UI owner's responsibility.
 */
class AssistantRuntimeController(
    scope: CoroutineScope,
    private val speechRecognition: SpeechRecognitionClient,
    private val speechOutput: SpeechOutputClient,
    private val commandEngine: CommandEngine
) : AssistantController {
    private val controllerJob = SupervisorJob(scope.coroutineContext[Job])
    private val controllerScope = CoroutineScope(scope.coroutineContext + controllerJob)
    private val mutableState = MutableStateFlow(AssistantUiState())
    override val state: StateFlow<AssistantUiState> = mutableState.asStateFlow()

    private val processingMutex = Mutex()
    private val recognitionJob: Job
    private val speechJob: Job
    @Volatile
    private var released = false

    init {
        recognitionJob = controllerScope.launch {
            speechRecognition.events.collect { event ->
                when (event) {
                    is SpeechRecognitionEvent.PartialResult -> {
                        mutableState.value = mutableState.value.copy(
                            phase = AssistantPhase.LISTENING,
                            transcript = event.text,
                            errorMessage = null
                        )
                    }
                    is SpeechRecognitionEvent.FinalResult -> {
                        mutableState.value = mutableState.value.copy(
                            transcript = event.text,
                            phase = AssistantPhase.PROCESSING,
                            errorMessage = null
                        )
                        processInput(event.text)
                    }
                    SpeechRecognitionEvent.ListeningStarted -> {
                        mutableState.value = mutableState.value.copy(
                            phase = AssistantPhase.LISTENING,
                            errorMessage = null
                        )
                    }
                    SpeechRecognitionEvent.ListeningStopped -> {
                        if (mutableState.value.phase == AssistantPhase.LISTENING) {
                            mutableState.value = mutableState.value.copy(phase = AssistantPhase.PROCESSING)
                        }
                    }
                    is SpeechRecognitionEvent.Error -> {
                        mutableState.value = mutableState.value.copy(
                            phase = AssistantPhase.ERROR,
                            errorMessage = event.message
                        )
                    }
                }
            }
        }

        speechJob = controllerScope.launch {
            speechOutput.events.collect { event ->
                when (event) {
                    SpeechOutputEvent.Started -> {
                        mutableState.value = mutableState.value.copy(phase = AssistantPhase.SPEAKING)
                    }
                    SpeechOutputEvent.Completed,
                    SpeechOutputEvent.Stopped -> {
                        mutableState.value = mutableState.value.copy(phase = AssistantPhase.IDLE)
                    }
                    is SpeechOutputEvent.Error -> {
                        mutableState.value = mutableState.value.copy(
                            phase = AssistantPhase.ERROR,
                            errorMessage = event.message
                        )
                    }
                }
            }
        }
    }

    override fun startListening() {
        if (released) return
        controllerScope.launch {
            try {
                speechRecognition.startListening()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                setError(exception.message ?: "Unable to start listening.")
            }
        }
    }

    override fun stopListening() {
        if (released) return
        speechRecognition.stopListening()
    }

    override fun stopSpeaking() {
        if (released) return
        speechOutput.stop()
    }

    override fun submitText(text: String) {
        if (released) return
        controllerScope.launch { processInput(text) }
    }

    override fun confirmPendingAction() {
        if (released) return
        controllerScope.launch {
            processingMutex.lock()
            try {
                val token = mutableState.value.pendingConfirmationToken
                if (token == null) {
                    setError("There is no action waiting for confirmation.")
                    return@launch
                }
                mutableState.value = mutableState.value.copy(
                    phase = AssistantPhase.PROCESSING,
                    pendingConfirmationToken = null,
                    errorMessage = null
                )
                applyResult(commandEngine.confirm(token))
            } finally {
                processingMutex.unlock()
            }
        }
    }

    override fun cancelPendingAction() {
        if (released) return
        controllerScope.launch {
            processingMutex.lock()
            try {
                val token = mutableState.value.pendingConfirmationToken
                if (token == null) {
                    setError("There is no action waiting for cancellation.")
                    return@launch
                }
                applyResult(commandEngine.cancel(token))
            } finally {
                processingMutex.unlock()
            }
        }
    }

    /** Stop adapters and collectors when the owning lifecycle is destroyed. */
    fun release() {
        if (released) return
        released = true
        controllerJob.cancel()
        speechRecognition.release()
        speechOutput.release()
    }

    private suspend fun processInput(input: String) {
        processingMutex.lock()
        try {
            if (released) return
            val previousToken = mutableState.value.pendingConfirmationToken
            if (previousToken != null) commandEngine.cancel(previousToken)
            mutableState.value = mutableState.value.copy(
                phase = AssistantPhase.PROCESSING,
                transcript = input.trim(),
                errorMessage = null,
                pendingConfirmationToken = null
            )
            applyResult(commandEngine.execute(input))
        } finally {
            processingMutex.unlock()
        }
    }

    private suspend fun applyResult(result: CoreResult) {
        when (result) {
            is CoreResult.Success -> presentResponse(result.message)
            is CoreResult.NeedsConfirmation -> {
                mutableState.value = mutableState.value.copy(
                    phase = AssistantPhase.IDLE,
                    response = result.message,
                    errorMessage = null,
                    pendingConfirmationToken = result.confirmationToken
                )
            }
            is CoreResult.PermissionRequired -> setError(result.message)
            is CoreResult.Unsupported -> presentResponse(result.message)
            is CoreResult.Failure -> setError(result.message)
        }
    }

    private suspend fun presentResponse(message: String) {
        mutableState.value = mutableState.value.copy(
            phase = AssistantPhase.PROCESSING,
            response = message,
            errorMessage = null,
            pendingConfirmationToken = null
        )
        try {
            speechOutput.speak(message)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            setError(exception.message ?: "Unable to speak the response.")
        }
    }

    private fun setError(message: String) {
        mutableState.value = mutableState.value.copy(
            phase = AssistantPhase.ERROR,
            errorMessage = message
        )
    }
}
