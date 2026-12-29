package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult
import java.time.Clock
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Reports the device's current local time without requiring Android permissions.
 *
 * Clock and locale are injectable so the result can be tested deterministically.
 */
class TimeCommandHandler(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val locale: Locale = Locale.getDefault()
) : CommandHandler {
    override suspend fun handle(command: ParsedCommand): CoreResult {
        val formatter = DateTimeFormatter.ofPattern("h:mm a", locale)
        val localTime = LocalTime.now(clock).format(formatter)
        return CoreResult.Success("It's $localTime.")
    }
}
