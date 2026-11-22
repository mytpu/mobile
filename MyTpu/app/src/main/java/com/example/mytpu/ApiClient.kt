package com.example.mytpu

import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface AuthApi {
    @POST("api/auth/mobile/exchange")
    suspend fun exchange(@Body data: MobileExchange): Response<MobileSession>

    @POST("api/auth/mobile/logout")
    suspend fun logout(@Header("Authorization") authorization: String): Response<LogoutResult>
}

object ApiClient {
    private val http = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.WEB_ORIGIN)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val auth: AuthApi = retrofit.create(AuthApi::class.java)
    val assistant: MLApi = retrofit.create(MLApi::class.java)
}
