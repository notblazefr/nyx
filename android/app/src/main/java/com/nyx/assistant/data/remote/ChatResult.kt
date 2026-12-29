package com.nyx.assistant.data.remote

sealed class ChatResult {
    data class Success(
        val conversationId: String,
        val content: String,
        val provider: String,
        val model: String,
        val requestId: String
    ) : ChatResult()

    data class InvalidRequest(
        val message: String
    ) : ChatResult()

    data class HttpFailure(
        val statusCode: Int,
        val code: String,
        val message: String
    ) : ChatResult()

    data class NetworkFailure(
        val message: String = "Unable to reach the NYX service. Check your connection and try again."
    ) : ChatResult()

    data class InvalidResponse(
        val message: String = "The NYX service returned an invalid response."
    ) : ChatResult()
}
