package com.nyx.assistant.data.remote

import com.nyx.assistant.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class NyxChatClient private constructor(
    private val repository: ChatRepository
) : ChatRepository by repository {
    companion object {
        fun createConfigured(): NyxChatClient {
            return create(BuildConfig.NYX_API_BASE_URL)
        }

        fun create(baseUrl: String): NyxChatClient {
            return build(baseUrl, allowLoopbackHttp = false)
        }

        internal fun createForTests(baseUrl: String): NyxChatClient {
            return build(baseUrl, allowLoopbackHttp = true)
        }

        private fun build(baseUrl: String, allowLoopbackHttp: Boolean): NyxChatClient {
            val parsed = baseUrl.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("NYX API base URL is missing or invalid.")
            require(parsed.username.isEmpty() && parsed.password.isEmpty()) {
                "NYX API base URL must not contain credentials."
            }
            require(parsed.query == null && parsed.fragment == null) {
                "NYX API base URL must not contain a query or fragment."
            }
            require(parsed.encodedPath.endsWith("/")) {
                "NYX API base URL must end with '/'."
            }
            val secure = parsed.isHttps
            val loopbackTestHost = parsed.host == "localhost" ||
                parsed.host == "127.0.0.1" ||
                parsed.host == "::1"
            require(secure || (allowLoopbackHttp && loopbackTestHost)) {
                "NYX API must use HTTPS outside local tests."
            }

            val httpClient = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(35, TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(parsed)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            val service = retrofit.create(ChatApiService::class.java)
            return NyxChatClient(DefaultChatRepository(service))
        }
    }
}
