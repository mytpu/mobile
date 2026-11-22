package com.example.mytpu

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

private const val CALENDAR_PATH = "api/ai/schedule/calendar"

internal data class DemoGroup(val demoGroup: String)
internal data class CalendarQuery(val group: String, val view: String, val date: String? = null)
internal data class Lesson(
    val start: String, val end: String, val subject: String, val kind: String?,
    val teacher: String?, val building: String?, val room: String?
)
internal data class CalendarDay(val date: String, val lessons: List<Lesson>)
internal data class CalendarResult(
    val group: String, val source: String, val timeZone: String, val selectedDate: String,
    val weekStart: String, val minDate: String, val maxDate: String, val days: List<CalendarDay>
)

internal interface CalendarApi {
    @GET(CALENDAR_PATH)
    suspend fun availability(@Header("Authorization") authorization: String): Response<DemoGroup>

    @POST(CALENDAR_PATH)
    suspend fun read(
        @Header("Authorization") authorization: String, @Body selection: CalendarQuery
    ): Response<CalendarResult>
}

internal object CalendarDates {
    private val utc = TimeZone.getTimeZone("UTC")
    private fun format(pattern: String, locale: Locale) = SimpleDateFormat(pattern, locale).apply {
        timeZone = utc
        isLenient = false
    }

    private fun parse(iso: String): Calendar {
        val date = requireNotNull(format("yyyy-MM-dd", Locale.ROOT).parse(iso))
        return Calendar.getInstance(utc, Locale.ROOT).apply { time = date }
    }

    fun shift(iso: String, days: Int): String {
        val date = parse(iso).apply { add(Calendar.DATE, days) }
        return format("yyyy-MM-dd", Locale.ROOT).format(date.time)
    }

    fun monday(iso: String): String {
        val offset = (parse(iso).get(Calendar.DAY_OF_WEEK) + 5) % 7
        return shift(iso, -offset)
    }

    fun label(iso: String, short: Boolean = false): String =
        format(if (short) "EE d" else "EEEE, d MMMM", Locale.forLanguageTag("ru"))
            .format(parse(iso).time)
}
