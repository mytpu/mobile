package com.example.mytpu

import java.net.URI
import java.net.URISyntaxException
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Streaming

data class MLRequest(val message: String, val conversationId: String?)
data class MLResponse(val message: String, val conversationId: String?, val sources: List<ChatSource?>? = null)

data class ChatSource(val title: String?, val url: String?) {
    internal fun safeUrl(): String? {
        val value = url ?: return null
        if (title.isNullOrBlank()) return null
        val uri = try {
            URI(value)
        } catch (_: URISyntaxException) {
            return null
        }
        return value.takeIf {
            uri.scheme.equals("https", ignoreCase = true) && uri.host != null && uri.rawUserInfo == null
        }
    }
}

data class ChatCardItem(val title: String, val meta: String?, val url: String?, val excerpt: String?)
data class AssistantCard(val tool: String, val title: String, val summary: String, val hint: String?, val items: List<ChatCardItem>)

interface MLApi {
    @POST("api/ai/chat")
    suspend fun sendMessage(
        @Header("Authorization") authorization: String,
        @Body request: MLRequest
    ): Response<MLResponse>

    @Streaming
    @POST("api/ai/chat/stream")
    suspend fun streamMessage(
        @Header("Authorization") authorization: String,
        @Body request: MLRequest
    ): Response<ResponseBody>
}
