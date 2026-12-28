package com.nyx.assistant.core

import com.nyx.assistant.core.model.AssistantUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Presentation-facing contract implemented by the assistant runtime controller.
 *
 * The UI owns runtime microphone permission requests before calling startListening().
 */
interface AssistantController {
    val state: StateFlow<AssistantUiState>

    fun startListening()
    fun stopListening()
    fun stopSpeaking()
    fun submitText(text: String)
    fun confirmPendingAction()
    fun cancelPendingAction()
}
