package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult

/** Initial safe built-in command; platform actions will be registered separately. */
class HelpCommandHandler : CommandHandler {
    override suspend fun handle(command: ParsedCommand): CoreResult = CoreResult.Success(
        "I can currently tell you the local time or show this help message."
    )
}

/** Registry used by the initial Android core wiring. */
fun createDefaultCommandRegistry(): CommandRegistry = CommandRegistry(
    listOf(
        "help" to HelpCommandHandler(),
        "time" to TimeCommandHandler()
    )
)
