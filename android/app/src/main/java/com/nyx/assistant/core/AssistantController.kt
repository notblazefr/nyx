package com.nyx.assistant.core

import com.nyx.assistant.core.model.AssistantUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Presentation-facing contract implemented by the assistant ViewModel.
 *
 * Developer 1 can depend on this interface without owning speech or Android
 * action implementations.
 */
interface AssistantController {
    val state: StateFlow<AssistantUiState>

    fun startListening()
    fun stopListening()
    fun stopSpeaking()
    fun submitText(text: String)
}
