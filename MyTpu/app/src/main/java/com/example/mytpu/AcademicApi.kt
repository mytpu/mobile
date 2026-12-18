package com.example.mytpu

import com.google.gson.JsonParseException
import java.io.IOException
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

internal enum class AcademicResource(val title: Int) {
    SCHEDULE(R.string.schedule_title), GRADES(R.string.academic_grades), ABSENCES(R.string.academic_absences)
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

internal data class AcademicGrade(
    val subject: String?, val score: Int? = null, val maxScore: Int? = null, val kind: String? = null
)

internal data class AcademicAbsence(
    val subject: String?, val absence: Int? = null, val absenceAll: Int? = null, val kind: String? = null
)

internal data class AcademicEnvelope<T>(val source: String?, val items: List<T?>?)

internal interface AcademicApi {
    @GET("api/ai/academic/schedule")
    suspend fun schedule(
        @Header("Authorization") session: String,
        @Query("date") date: String?
    ): Response<AcademicEnvelope<AcademicLesson>>

    @GET("api/ai/academic/grades")
    suspend fun grades(@Header("Authorization") session: String): Response<AcademicEnvelope<AcademicGrade>>

    @GET("api/ai/academic/absences")
    suspend fun absences(@Header("Authorization") session: String): Response<AcademicEnvelope<AcademicAbsence>>
}

internal sealed interface AcademicState {
    data object Loading : AcademicState
    data object SignInRequired : AcademicState
    data class Failure(val message: Int, val retry: Boolean) : AcademicState
    data class Schedule(val rows: List<AcademicLesson>, val source: String? = null) : AcademicState
    data class Grades(val rows: List<AcademicGrade>, val source: String? = null) : AcademicState
    data class Absences(val rows: List<AcademicAbsence>, val source: String? = null) : AcademicState
}

internal class AcademicReader(private val api: AcademicApi) {
    private val clockTime = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")

    suspend fun read(resource: AcademicResource, token: String, date: String? = null): AcademicState {
        val session = "Bearer $token"
        return try {
            when (resource) {
                AcademicResource.SCHEDULE -> api.schedule(session, date).decode(
                    valid = { lesson ->
                        !lesson.subject.isNullOrBlank() && AcademicWeekday.from(lesson.dayOfWeek) != null &&
                            lesson.start?.matches(clockTime) == true && lesson.end?.matches(clockTime) == true &&
                            lesson.start < lesson.end && lesson.room != null
                    },
                    ready = { rows, source -> AcademicState.Schedule(rows, source) }
                )
                AcademicResource.GRADES -> api.grades(session).decode(
                    valid = { grade ->
                        !grade.subject.isNullOrBlank() &&
                            ((grade.score == null && grade.maxScore == null) ||
                                (grade.score != null && grade.maxScore != null &&
                                    grade.maxScore > 0 && grade.score in 0..grade.maxScore))
                    },
                    ready = { rows, source -> AcademicState.Grades(rows, source) }
                )
                AcademicResource.ABSENCES -> api.absences(session).decode(
                    valid = { absence ->
                        !absence.subject.isNullOrBlank() && absence.absence != null && absence.absenceAll != null &&
                            absence.absence >= 0 && absence.absenceAll >= 0
                    },
                    ready = { rows, source -> AcademicState.Absences(rows, source) }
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
        if (rows.any { it == null }) return unavailable()
        val validRows = rows.filterNotNull()
        return if (validRows.all(valid)) ready(validRows, envelope.source) else unavailable()
    }

    private fun unavailable() = AcademicState.Failure(R.string.academic_error, retry = true)
}
