package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult

/** Supplies the current battery percentage without exposing Android APIs to command logic. */
fun interface BatteryLevelProvider {
    fun currentBatteryPercentage(): Int?
}

/** Reports the current battery percentage when the platform can provide it. */
class BatteryCommandHandler(
    private val batteryLevelProvider: BatteryLevelProvider
) : CommandHandler {
    override suspend fun handle(command: ParsedCommand): CoreResult {
        val percentage = batteryLevelProvider.currentBatteryPercentage()
            ?.takeIf { it in 0..100 }
            ?: return CoreResult.Failure("The battery level is not available right now.")

        return CoreResult.Success("Your battery is at $percentage percent.")
    }
}
