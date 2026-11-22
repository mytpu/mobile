package com.example.mytpu

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

data class MLRequest(val message: String, val conversationId: String?)
data class MLResponse(val message: String, val conversationId: String?)

interface MLApi {
    @POST("api/ai/chat")
    suspend fun sendMessage(
        @Header("Authorization") authorization: String,
        @Body request: MLRequest
    ): Response<MLResponse>
}
