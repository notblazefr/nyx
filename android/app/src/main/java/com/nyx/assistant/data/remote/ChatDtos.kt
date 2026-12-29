package com.nyx.assistant.data.remote

import com.google.gson.annotations.SerializedName

data class ChatRequestDto(
    val message: String,
    @SerializedName("conversation_id")
    val conversationId: String? = null
)

data class AssistantMessageDto(
    val role: String? = null,
    val content: String? = null
)

data class ChatResponseDto(
    @SerializedName("conversation_id")
    val conversationId: String? = null,
    val message: AssistantMessageDto? = null,
    val provider: String? = null,
    val model: String? = null,
    @SerializedName("request_id")
    val requestId: String? = null
)

data class ErrorEnvelopeDto(
    val error: ErrorDetailDto? = null
)

data class ErrorDetailDto(
    val code: String? = null,
    val message: String? = null
)
