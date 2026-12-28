package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult

/** Executes one command without depending on Android UI classes. */
interface CommandHandler {
    val requiresConfirmation: Boolean
        get() = false

    suspend fun handle(command: ParsedCommand): CoreResult
}

/** Immutable registry; duplicate identifiers are rejected at construction. */
class CommandRegistry(handlers: Collection<Pair<String, CommandHandler>>) {
    private val handlersById: Map<String, CommandHandler>

    init {
        require(handlers.map { it.first }.distinct().size == handlers.size) {
            "Command identifiers must be unique."
        }
        handlersById = handlers.toMap()
    }

    fun find(commandId: String): CommandHandler? = handlersById[commandId]

    fun commandIds(): Set<String> = handlersById.keys
}
