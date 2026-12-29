package com.nyx.assistant.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

internal interface ChatApiService {
    @POST("api/v1/chat")
    suspend fun sendMessage(
        @Body request: ChatRequestDto
    ): Response<ChatResponseDto>
}
