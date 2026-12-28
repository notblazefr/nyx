package com.nyx.assistant.command

import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultCommandParserTest {
    private val parser = DefaultCommandParser()

    @Test
    fun parsesHelpAliasesIgnoringCaseAndPunctuation() {
        val result = parser.parse("  WHAT can you do?!  ")

        assertEquals(
            CommandParseResult.Matched(
                ParsedCommand("help", "WHAT can you do?!", "what can you do")
            ),
            result
        )
    }

    @Test
    fun parsesLocalTimeAliases() {
        val phrases = listOf(
            "time",
            "tell time",
            "tell me the time",
            "what time is it",
            "what's the time",
            "current time"
        )

        phrases.forEach { phrase ->
            val result = parser.parse(phrase)
            assertEquals(
                CommandParseResult.Matched(
                    ParsedCommand(
                        id = "time",
                        originalText = phrase,
                        normalizedText = phrase.replace("'", "")
                    )
                ),
                result
            )
        }
    }

    @Test
    fun parsesBatteryAliases() {
        val phrases = listOf(
            "battery",
            "battery level",
            "battery percentage",
            "what's my battery",
            "how much battery",
            "how much battery is left"
        )

        phrases.forEach { phrase ->
            val result = parser.parse(phrase)
            assertEquals(
                CommandParseResult.Matched(
                    ParsedCommand(
                        id = "battery",
                        originalText = phrase,
                        normalizedText = phrase.replace("'", "")
                    )
                ),
                result
            )
        }
    }

    @Test
    fun reportsEmptyInput() {
        assertEquals(CommandParseResult.Empty, parser.parse("   "))
    }

    @Test
    fun preservesUnknownNormalizedText() {
        assertEquals(
            CommandParseResult.Unknown("open settings"),
            parser.parse("Open   Settings!")
        )
    }
}
