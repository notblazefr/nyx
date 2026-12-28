package com.nyx.assistant.core.model

/**
 * High-level phase exposed to the presentation layer.
 */
enum class AssistantPhase {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}
