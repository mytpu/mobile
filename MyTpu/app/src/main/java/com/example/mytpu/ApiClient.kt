package com.example.mytpu

import java.util.concurrent.TimeUnit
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

    private val retrofit = retrofit(BuildConfig.WEB_ORIGIN, http)
    val auth: AuthApi = retrofit.create(AuthApi::class.java)
    val assistant: MLApi = retrofit.create(MLApi::class.java)
    val schedule: ScheduleApi = scheduleApi(BuildConfig.WEB_ORIGIN)

    internal fun scheduleApi(baseUrl: String): ScheduleApi {
        val client = http.newBuilder()
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
        return retrofit(baseUrl, client).create(ScheduleApi::class.java)
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}
