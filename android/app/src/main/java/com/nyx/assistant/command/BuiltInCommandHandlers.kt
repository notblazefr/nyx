package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult

/** Initial safe built-in command; platform actions will be registered separately. */
class HelpCommandHandler : CommandHandler {
    override suspend fun handle(command: ParsedCommand): CoreResult = CoreResult.Success(
        "I can currently show this help message. More commands will be added as their " +
            "Android capabilities are implemented."
    )
}

/** Registry used by the initial Android core wiring. */
fun createDefaultCommandRegistry(): CommandRegistry = CommandRegistry(
    listOf("help" to HelpCommandHandler())
)
