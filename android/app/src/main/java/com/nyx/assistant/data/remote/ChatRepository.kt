package com.nyx.assistant.data.remote

interface ChatRepository {
    suspend fun sendMessage(
        message: String,
        conversationId: String? = null
    ): ChatResult
}

internal class DefaultChatRepository(
    private val service: ChatApiService
) : ChatRepository {
    override suspend fun sendMessage(
        message: String,
        conversationId: String?
    ): ChatResult {
        val normalizedMessage = message.trim()
        if (normalizedMessage.isEmpty() || normalizedMessage.length > MAX_MESSAGE_LENGTH) {
            return ChatResult.HttpFailure(
                statusCode = 422,
                code = "validation_error",
                message = "Message must contain between 1 and 8000 characters."
            )
        }

        if (conversationId != null &&
            (conversationId.isBlank() || conversationId.length > MAX_CONVERSATION_ID_LENGTH)
        ) {
            return ChatResult.HttpFailure(
                statusCode = 422,
                code = "validation_error",
                message = "Conversation ID is invalid."
            )
        }

        return try {
            val response = service.sendMessage(
                ChatRequestDto(
                    message = normalizedMessage,
                    conversationId = conversationId
                )
            )

            if (!response.isSuccessful) {
                return response.errorBody()?.use { body ->
                    parseHttpFailure(response.code(), body.string())
                } ?: httpFailure(response.code(), null)
            }

            val body = response.body() ?: return ChatResult.InvalidResponse()
            val assistantMessage = body.message
            val content = assistantMessage?.content?.trim()
            if (body.conversationId.isNullOrBlank() ||
                assistantMessage?.role != "assistant" ||
                content.isNullOrEmpty() ||
                body.provider.isNullOrBlank() ||
                body.model.isNullOrBlank() ||
                body.requestId.isNullOrBlank()
            ) {
                ChatResult.InvalidResponse()
            } else {
                ChatResult.Success(
                    conversationId = body.conversationId,
                    content = content,
                    provider = body.provider,
                    model = body.model,
                    requestId = body.requestId
                )
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: java.io.IOException) {
            ChatResult.NetworkFailure()
        } catch (_: Exception) {
            ChatResult.InvalidResponse()
        }
    }

    private fun parseHttpFailure(statusCode: Int, rawBody: String): ChatResult.HttpFailure {
        val detail = try {
            com.google.gson.Gson().fromJson(rawBody, ErrorEnvelopeDto::class.java)?.error
        } catch (_: Exception) {
            null
        }
        return httpFailure(statusCode, detail?.code)
    }

    private fun httpFailure(statusCode: Int, candidateCode: String?): ChatResult.HttpFailure {
        val safe = when {
            statusCode == 422 -> "validation_error" to "Request validation failed."
            statusCode == 502 && candidateCode == "provider_error" ->
                "provider_error" to "The AI service returned an invalid response."
            statusCode == 503 && candidateCode == "provider_unavailable" ->
                "provider_unavailable" to "The AI service is temporarily unavailable."
            else -> "http_error" to "The request could not be completed."
        }
        return ChatResult.HttpFailure(statusCode, safe.first, safe.second)
    }

    private companion object {
        const val MAX_MESSAGE_LENGTH = 8000
        const val MAX_CONVERSATION_ID_LENGTH = 128
    }
}
