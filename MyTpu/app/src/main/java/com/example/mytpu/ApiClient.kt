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
    @POST("api/auth/mobile/start")
    suspend fun prepare(@Body data: MobilePrepare): Response<MobileStart>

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
    private val scheduleRetrofit = scheduleRetrofit(BuildConfig.WEB_ORIGIN)
    val auth: AuthApi = retrofit(BuildConfig.WEB_ORIGIN, http.newBuilder().callTimeout(15, TimeUnit.SECONDS).build())
        .create(AuthApi::class.java)
    val assistant: MLApi = retrofit.create(MLApi::class.java)
    val schedule: ScheduleApi = scheduleRetrofit.create(ScheduleApi::class.java)
    internal val calendar: CalendarApi = scheduleRetrofit.create(CalendarApi::class.java)
    internal val academic: AcademicApi = scheduleRetrofit.create(AcademicApi::class.java)

    internal fun scheduleApi(baseUrl: String): ScheduleApi = scheduleRetrofit(baseUrl).create(ScheduleApi::class.java)
    internal fun calendarApi(baseUrl: String): CalendarApi = scheduleRetrofit(baseUrl).create(CalendarApi::class.java)

    private fun scheduleRetrofit(baseUrl: String): Retrofit {
        val client = http.newBuilder()
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
        return retrofit(baseUrl, client)
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}
