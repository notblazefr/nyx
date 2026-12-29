package com.nyx.assistant.command

import com.nyx.assistant.core.model.CoreResult
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeCommandHandlerTest {
    @Test
    fun reportsDeviceLocalTimeUsingInjectedClock() = runBlocking {
        val clock = Clock.fixed(
            Instant.parse("2026-12-28T15:05:00Z"),
            ZoneOffset.UTC
        )
        val handler = TimeCommandHandler(clock, Locale.US)

        val result = handler.handle(
            ParsedCommand("time", "what time is it", "what time is it")
        )

        assertEquals(CoreResult.Success("It's 3:05 PM."), result)
    }
}
