package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult

/** Initial safe built-in command; platform actions will be registered separately. */
class HelpCommandHandler(
    private val batteryCapabilityAvailable: Boolean = false
) : CommandHandler {
    override suspend fun handle(command: ParsedCommand): CoreResult {
        val message = if (batteryCapabilityAvailable) {
            "I can currently tell you the local time, check the battery level, or show this help message."
        } else {
            "I can currently tell you the local time or show this help message."
        }
        return CoreResult.Success(message)
    }
}

/**
 * Registry used by the Android core wiring.
 *
 * The battery capability is registered only when an Android-backed provider is supplied.
 * This keeps the command module independent of Android Context and platform classes.
 */
fun createDefaultCommandRegistry(
    batteryLevelProvider: BatteryLevelProvider? = null
): CommandRegistry {
    val handlers = mutableListOf<Pair<String, CommandHandler>>(
        "help" to HelpCommandHandler(batteryCapabilityAvailable = batteryLevelProvider != null),
        "time" to TimeCommandHandler()
    )

    if (batteryLevelProvider != null) {
        handlers += "battery" to BatteryCommandHandler(batteryLevelProvider)
    }

    return CommandRegistry(handlers)
}
