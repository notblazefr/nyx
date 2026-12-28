package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Routes parsed input to registered handlers.
 *
 * Confirmation tokens are one-time and are consumed before a handler runs,
 * preventing accidental replay of a confirmed operation.
 */
class CommandEngine(
    private val parser: CommandParser,
    private val registry: CommandRegistry
) {
    private data class PendingConfirmation(
        val command: ParsedCommand,
        val handler: CommandHandler
    )

    private val confirmationMutex = Mutex()
    private val pendingConfirmations = mutableMapOf<String, PendingConfirmation>()

    suspend fun execute(input: String): CoreResult {
        val command = when (val parsed = parser.parse(input)) {
            CommandParseResult.Empty ->
                return CoreResult.Failure("Please enter a command first.")
            is CommandParseResult.Unknown ->
                return CoreResult.Unsupported(
                    "I don't recognize that command yet: ${parsed.normalizedText}"
                )
            is CommandParseResult.Matched -> parsed.command
        }

        val handler = registry.find(command.id)
            ?: return CoreResult.Unsupported("That command is not available.")

        if (!handler.requiresConfirmation) return safelyHandle(handler, command)

        val token = UUID.randomUUID().toString()
        confirmationMutex.withLock {
            pendingConfirmations[token] = PendingConfirmation(command, handler)
        }
        return CoreResult.NeedsConfirmation(
            message = "This action needs your confirmation before it can continue.",
            confirmationToken = token
        )
    }

    suspend fun confirm(confirmationToken: String): CoreResult {
        val pending = confirmationMutex.withLock {
            pendingConfirmations.remove(confirmationToken)
        } ?: return CoreResult.Failure("This confirmation is invalid or has already been used.")

        return safelyHandle(pending.handler, pending.command)
    }

    suspend fun cancel(confirmationToken: String): CoreResult {
        val removed = confirmationMutex.withLock {
            pendingConfirmations.remove(confirmationToken) != null
        }
        return if (removed) {
            CoreResult.Success("Action cancelled.")
        } else {
            CoreResult.Failure("This confirmation is invalid, expired, or already used.")
        }
    }

    private suspend fun safelyHandle(
        handler: CommandHandler,
        command: ParsedCommand
    ): CoreResult = try {
        handler.handle(command)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (exception: Exception) {
        CoreResult.Failure(
            message = exception.message ?: "The command could not be completed.",
            cause = exception
        )
    }
}
