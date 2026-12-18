package com.example.mytpu

import java.net.URI
import java.net.URISyntaxException
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

data class ScheduleQuery(val query: String)

data class ScheduleResults(val total: Int, val items: List<ScheduleItem>)

data class ScheduleItem(val name: String, val kind: String, val hint: String?, val url: String) {
    fun calendarUrl(): String? {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return null
        }
        return url.takeIf {
            uri.scheme.equals("https", ignoreCase = true) && uri.host.equals("rasp.tpu.ru", ignoreCase = true)
                && uri.userInfo == null && (uri.port == -1 || uri.port == 443)
        }
    }
}

interface ScheduleApi {
    @POST("api/ai/schedule/search")
    suspend fun search(
        @Header("Authorization") authorization: String,
        @Body query: ScheduleQuery
    ): Response<ScheduleResults>
}
