package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class BatteryCommandHandlerTest {
    @Test
    fun reportsAvailableBatteryPercentage() = runBlocking {
        val handler = BatteryCommandHandler(BatteryLevelProvider { 74 })

        val result = handler.handle(
            ParsedCommand("battery", "battery level", "battery level")
        )

        assertEquals(CoreResult.Success("Your battery is at 74 percent."), result)
    }

    @Test
    fun reportsUnavailableBatteryPercentage() = runBlocking {
        val handler = BatteryCommandHandler(BatteryLevelProvider { null })

        val result = handler.handle(
            ParsedCommand("battery", "battery level", "battery level")
        )

        assertEquals(
            CoreResult.Failure("The battery level is not available right now."),
            result
        )
    }

    @Test
    fun rejectsOutOfRangeBatteryPercentage() = runBlocking {
        val handler = BatteryCommandHandler(BatteryLevelProvider { 140 })

        val result = handler.handle(
            ParsedCommand("battery", "battery level", "battery level")
        )

        assertEquals(
            CoreResult.Failure("The battery level is not available right now."),
            result
        )
    }
}
