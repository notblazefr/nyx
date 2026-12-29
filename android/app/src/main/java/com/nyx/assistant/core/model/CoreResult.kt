package com.nyx.assistant.core.model

/**
 * Explicit outcome for local actions and core operations.
 */
sealed interface CoreResult {
    data class Success(
        val message: String
    ) : CoreResult

    data class NeedsConfirmation(
        val message: String,
        val confirmationToken: String
    ) : CoreResult

    data class PermissionRequired(
        val permission: String,
        val message: String
    ) : CoreResult

    data class Unsupported(
        val message: String
    ) : CoreResult

    data class Failure(
        val message: String,
        val cause: Throwable? = null
    ) : CoreResult
}
