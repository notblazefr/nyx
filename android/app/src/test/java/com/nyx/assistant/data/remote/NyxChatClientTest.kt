package com.nyx.assistant.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NyxChatClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: NyxChatClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = NyxChatClient.createForTests(server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun sendsContractRequestAndParsesSuccess() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{
                    "conversation_id":"conversation-1",
                    "message":{"role":"assistant","content":"Hello from NYX"},
                    "provider":"test-provider",
                    "model":"test-model",
                    "request_id":"request-1"
                }"""
            )
        )

        val result = client.sendMessage("  Hello NYX  ", "conversation-1")
        val request = server.takeRequest()

        assertEquals("POST", request.method)
        assertEquals("/api/v1/chat", request.path)
        assertTrue(request.getHeader("Content-Type")!!.startsWith("application/json"))
        assertTrue(request.body.readUtf8().contains("\"message\":\"Hello NYX\""))
        assertTrue(result is ChatResult.Success)
        assertEquals("Hello from NYX", (result as ChatResult.Success).content)
        assertEquals("conversation-1", result.conversationId)
    }

    @Test
    fun mapsProviderUnavailableWithoutLeakingServerMessage() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(503).setBody(
                """{"error":{"code":"provider_unavailable","message":"safe server text"}}"""
            )
        )

        val result = client.sendMessage("Hello")
        assertTrue(result is ChatResult.HttpFailure)
        result as ChatResult.HttpFailure
        assertEquals(503, result.statusCode)
        assertEquals("provider_unavailable", result.code)
        assertEquals("The AI service is temporarily unavailable.", result.message)
    }

    @Test
    fun mapsProviderError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(502).setBody(
                """{"error":{"code":"provider_error","message":"untrusted detail"}}"""
            )
        )

        val result = client.sendMessage("Hello")
        assertTrue(result is ChatResult.HttpFailure)
        result as ChatResult.HttpFailure
        assertEquals(502, result.statusCode)
        assertEquals("provider_error", result.code)
        assertEquals("The AI service returned an invalid response.", result.message)
    }

    @Test
    fun mapsValidationError() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(422).setBody(
                """{"error":{"code":"validation_error","message":"Request validation failed"}}"""
            )
        )

        val result = client.sendMessage("Hello")
        assertTrue(result is ChatResult.HttpFailure)
        assertEquals("validation_error", (result as ChatResult.HttpFailure).code)
    }

    @Test
    fun doesNotReflectUnknownServerErrorDetails() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(500).setBody(
                """{"error":{"code":"internal_error","message":"secret upstream detail"}}"""
            )
        )

        val result = client.sendMessage("Hello")
        assertTrue(result is ChatResult.HttpFailure)
        result as ChatResult.HttpFailure
        assertEquals("http_error", result.code)
        assertEquals("The request could not be completed.", result.message)
    }

    @Test
    fun rejectsMalformedSuccessPayload() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"conversation_id":"conversation-1","message":{"role":"user","content":"wrong"}}"""
            )
        )

        val result = client.sendMessage("Hello")
        assertTrue(result is ChatResult.InvalidResponse)
    }

    @Test
    fun validatesBlankMessageBeforeNetworkCall() = runBlocking {
        val result = client.sendMessage("   ")
        assertTrue(result is ChatResult.InvalidRequest)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun refusesNonHttpsProductionBaseUrl() {
        val error = runCatching {
            NyxChatClient.create("http://example.com/")
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
