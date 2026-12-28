package com.nyx.assistant.core.model

/**
 * Immutable state contract for the Compose presentation layer.
 *
 * Keep this model platform- and UI-widget-independent.
 */
data class AssistantUiState(
    val phase: AssistantPhase = AssistantPhase.IDLE,
    val transcript: String = "",
    val response: String = "",
    val errorMessage: String? = null,
    val isOnline: Boolean = false,
    val pendingConfirmationToken: String? = null
)
