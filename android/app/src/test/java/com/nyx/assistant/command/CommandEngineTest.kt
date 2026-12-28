package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandEngineTest {
    @Test
    fun dispatchesRegisteredCommand() = runBlocking {
        val engine = CommandEngine(
            DefaultCommandParser(),
            CommandRegistry(listOf("help" to HelpCommandHandler()))
        )

        val result = engine.execute("help")

        assertTrue(result is CoreResult.Success)
    }

    @Test
    fun helpReflectsRegisteredCapabilities() = runBlocking {
        val withoutBattery = CommandEngine(
            DefaultCommandParser(),
            createDefaultCommandRegistry()
        )
        val withBattery = CommandEngine(
            DefaultCommandParser(),
            createDefaultCommandRegistry(BatteryLevelProvider { 74 })
        )

        assertEquals(
            CoreResult.Success("I can currently tell you the local time or show this help message."),
            withoutBattery.execute("help")
        )
        assertEquals(
            CoreResult.Success(
                "I can currently tell you the local time, check the battery level, or show this help message."
            ),
            withBattery.execute("help")
        )
    }

    @Test
    fun defaultRegistryDispatchesBatteryWhenProviderIsSupplied() = runBlocking {
        val engine = CommandEngine(
            DefaultCommandParser(),
            createDefaultCommandRegistry(BatteryLevelProvider { 74 })
        )

        val result = engine.execute("battery level")

        assertEquals(CoreResult.Success("Your battery is at 74 percent."), result)
    }

    @Test
    fun rejectsUnknownCommand() = runBlocking {
        val engine = CommandEngine(DefaultCommandParser(), CommandRegistry(emptyList()))

        val result = engine.execute("launch something")

        assertTrue(result is CoreResult.Unsupported)
    }

    @Test
    fun confirmationIsRequiredAndTokenCanOnlyBeUsedOnce() = runBlocking {
        var executions = 0
        val handler = object : CommandHandler {
            override val requiresConfirmation = true
            override suspend fun handle(command: ParsedCommand): CoreResult {
                executions += 1
                return CoreResult.Success("Executed.")
            }
        }
        val parser = object : CommandParser {
            override fun parse(input: String) = CommandParseResult.Matched(
                ParsedCommand("sensitive", input, input)
            )
        }
        val engine = CommandEngine(parser, CommandRegistry(listOf("sensitive" to handler)))

        val request = engine.execute("do sensitive thing")
        assertTrue(request is CoreResult.NeedsConfirmation)
        request as CoreResult.NeedsConfirmation
        assertEquals(0, executions)

        assertEquals(CoreResult.Success("Executed."), engine.confirm(request.confirmationToken))
        assertEquals(1, executions)
        assertTrue(engine.confirm(request.confirmationToken) is CoreResult.Failure)
        assertEquals(1, executions)
    }

    @Test
    fun cancellationPreventsExecution() = runBlocking {
        var executions = 0
        val handler = object : CommandHandler {
            override val requiresConfirmation = true
            override suspend fun handle(command: ParsedCommand): CoreResult {
                executions += 1
                return CoreResult.Success("Executed.")
            }
        }
        val parser = object : CommandParser {
            override fun parse(input: String) = CommandParseResult.Matched(
                ParsedCommand("sensitive", input, input)
            )
        }
        val engine = CommandEngine(parser, CommandRegistry(listOf("sensitive" to handler)))
        val request = engine.execute("do it") as CoreResult.NeedsConfirmation

        assertEquals(CoreResult.Success("Action cancelled."), engine.cancel(request.confirmationToken))
        assertFalse(executions > 0)
    }
}
