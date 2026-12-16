package com.example.mytpu

import com.google.gson.JsonParseException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

internal enum class AcademicResource(val title: Int) {
    SCHEDULE(R.string.schedule_title), ATTENDANCE(R.string.academic_attendance), GRADES(R.string.academic_grades)
}

internal enum class AcademicWeekday(val label: Int) {
    MONDAY(R.string.academic_monday), TUESDAY(R.string.academic_tuesday),
    WEDNESDAY(R.string.academic_wednesday), THURSDAY(R.string.academic_thursday),
    FRIDAY(R.string.academic_friday), SATURDAY(R.string.academic_saturday), SUNDAY(R.string.academic_sunday);

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.name == value }
    }
}

internal data class AcademicLesson(
    val dayOfWeek: String?, val start: String?, val end: String?, val subject: String?, val room: String?,
    val teacher: String? = null, val building: String? = null, val kind: String? = null
)

internal data class AttendanceRecord(val date: String?, val subject: String?, val status: String?)
internal data class AcademicGrade(val subject: String?, val score: Int?, val maxScore: Int?)
internal data class AcademicEnvelope<T>(val source: String?, val items: List<T?>?)

internal interface AcademicApi {
    @GET("api/ai/academic/schedule")
    suspend fun schedule(@Header("Authorization") session: String): Response<AcademicEnvelope<AcademicLesson>>

    @GET("api/ai/academic/attendance")
    suspend fun attendance(@Header("Authorization") session: String): Response<AcademicEnvelope<AttendanceRecord>>

    @GET("api/ai/academic/grades")
    suspend fun grades(@Header("Authorization") session: String): Response<AcademicEnvelope<AcademicGrade>>
}

internal sealed interface AcademicState {
    data object Loading : AcademicState
    data object SignInRequired : AcademicState
    data class Failure(val message: Int, val retry: Boolean) : AcademicState
    data class Schedule(val rows: List<AcademicLesson>, val source: String? = null) : AcademicState
    data class Attendance(val rows: List<AttendanceRecord>, val source: String? = null) : AcademicState
    data class Grades(val rows: List<AcademicGrade>, val source: String? = null) : AcademicState
}

internal class AcademicReader(private val api: AcademicApi) {
    private val clockTime = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    suspend fun read(resource: AcademicResource, token: String): AcademicState {
        val session = "Bearer $token"
        return try {
            when (resource) {
                AcademicResource.SCHEDULE -> api.schedule(session).decode(
                    valid = { !it.subject.isNullOrBlank() && AcademicWeekday.from(it.dayOfWeek) != null &&
                        it.start?.matches(clockTime) == true && it.end?.matches(clockTime) == true &&
                        it.room != null && requireNotNull(it.start) < requireNotNull(it.end) },
                    ready = { rows, source -> AcademicState.Schedule(rows, source) }
                )
                AcademicResource.ATTENDANCE -> api.attendance(session).decode(
                    valid = { !it.subject.isNullOrBlank() && validDate(it.date) &&
                        (it.status == "present" || it.status == "absent") },
                    ready = { rows, source -> AcademicState.Attendance(rows, source) }
                )
                AcademicResource.GRADES -> api.grades(session).decode(
                    valid = { !it.subject.isNullOrBlank() && it.score != null && it.maxScore != null &&
                        it.maxScore > 0 && it.score in 0..it.maxScore },
                    ready = { rows, source -> AcademicState.Grades(rows, source) }
                )
            }
        } catch (_: IOException) {
            unavailable()
        } catch (_: JsonParseException) {
            unavailable()
        }
    }

    private fun <T : Any> Response<AcademicEnvelope<T>>.decode(
        valid: (T) -> Boolean,
        ready: (List<T>, String?) -> AcademicState
    ): AcademicState {
        if (!isSuccessful) {
            errorBody()?.close()
            return when (code()) {
                401 -> AcademicState.SignInRequired
                403 -> AcademicState.Failure(R.string.academic_forbidden, retry = false)
                404 -> AcademicState.Failure(R.string.academic_unconfigured, retry = false)
                429 -> AcademicState.Failure(R.string.schedule_rate_limit, retry = true)
                504 -> AcademicState.Failure(R.string.academic_timeout, retry = true)
                else -> unavailable()
            }
        }
        val envelope = body()?.takeIf { it.source == "mock" || it.source == "tpu" } ?: return unavailable()
        val rows = envelope.items ?: return unavailable()
        val validRows = rows.filterNotNull()
        return if (validRows.size == rows.size && validRows.all(valid)) ready(validRows, envelope.source) else unavailable()
    }

    private fun unavailable() = AcademicState.Failure(R.string.academic_error, retry = true)

    private fun validDate(value: String?): Boolean {
        if (value == null || !value.matches(datePattern)) return false
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        return format.parse(value, java.text.ParsePosition(0)) != null
    }
}
