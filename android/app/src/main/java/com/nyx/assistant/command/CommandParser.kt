package com.nyx.assistant.command

import java.util.Locale

/**
 * Converts user text into a stable command identifier.
 * Keep this deterministic and side-effect free; handlers own execution.
 */
interface CommandParser {
    fun parse(input: String): CommandParseResult
}

class DefaultCommandParser : CommandParser {
    private val aliases = mapOf(
        "help" to "help",
        "what can you do" to "help",
        "show commands" to "help",
        "list commands" to "help",
        "time" to "time",
        "tell time" to "time",
        "tell me the time" to "time",
        "what time is it" to "time",
        "whats the time" to "time",
        "current time" to "time",
        "battery" to "battery",
        "battery level" to "battery",
        "battery percentage" to "battery",
        "whats my battery" to "battery",
        "how much battery" to "battery",
        "how much battery is left" to "battery"
    )

    override fun parse(input: String): CommandParseResult {
        val normalized = input
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[’']"), "")
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isEmpty()) return CommandParseResult.Empty

        val commandId = aliases[normalized]
            ?: return CommandParseResult.Unknown(normalized)

        return CommandParseResult.Matched(
            ParsedCommand(
                id = commandId,
                originalText = input.trim(),
                normalizedText = normalized
            )
        )
    }
}
