package com.nyx.assistant.command

/** A command recognized from user-provided text. */
data class ParsedCommand(
    val id: String,
    val originalText: String,
    val normalizedText: String
)

/** Result of converting free-form input into a command. */
sealed interface CommandParseResult {
    data class Matched(val command: ParsedCommand) : CommandParseResult
    data object Empty : CommandParseResult
    data class Unknown(val normalizedText: String) : CommandParseResult
}
