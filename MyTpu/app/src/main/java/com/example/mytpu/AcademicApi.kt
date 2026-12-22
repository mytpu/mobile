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

/** Вкладка «Оценки»: дисциплина с деталями из get-discipline-detail (как на сайте). */
internal data class DisciplineAssessment(
    val score: Double? = null, val maxScore: Double? = null, val minScore: Double? = null
)

internal data class GradedActivity(
    val type: String? = null, val number: Int? = null, val name: String? = null, val required: Boolean = false,
    val dueDate: String? = null, val minScore: Double? = null, val maxScore: Double? = null,
    val score: Double? = null, val assessmentDate: String? = null
)

internal data class DisciplineDetail(
    val continuousAssessment: DisciplineAssessment? = null,
    val midtermAssessment: DisciplineAssessment? = null,
    val finalAssessment: DisciplineAssessment? = null,
    val missedContactHours: Int? = null,
    val gradedActivities: List<GradedActivity> = emptyList()
)

internal data class DisciplineRow(
    val disciplineId: Int, val name: String, val assessmentTypeId: Int, val kind: String? = null,
    val totalHours: Int = 0, val classroomHours: Int = 0, val credits: Int = 0,
    val score: Double? = null, val gradeTitle: String? = null, val literaTitle: String? = null,
    val assessmentDate: String? = null, val detail: DisciplineDetail? = null
)

internal data class AcademicEnvelope<T>(val source: String?, val items: List<T?>?)

internal data class DisciplineEnvelope(val source: String?, val items: List<DisciplineRow?>?)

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

    @GET("api/ai/academic/disciplines")
    suspend fun disciplines(@Header("Authorization") session: String): Response<DisciplineEnvelope>

    @GET("api/ai/academic/discipline")
    suspend fun disciplineDetail(
        @Header("Authorization") session: String,
        @Query("disciplineId") disciplineId: Int,
        @Query("assessmentTypeId") assessmentTypeId: Int,
    ): Response<AcademicEnvelope<DisciplineDetail>>
}

internal sealed interface AcademicState {
    data object Loading : AcademicState
    data object SignInRequired : AcademicState
    data class Failure(val message: Int, val retry: Boolean) : AcademicState
    data class Schedule(val rows: List<AcademicLesson>, val source: String? = null) : AcademicState
    data class Grades(val rows: List<AcademicGrade>, val source: String? = null) : AcademicState
    data class Absences(val rows: List<AcademicAbsence>, val source: String? = null) : AcademicState
    /** Новый источник: список дисциплин с деталями; used on «Учёба» and «Оценки» widget. */
    data class Disciplines(val rows: List<DisciplineRow>, val source: String? = null) : AcademicState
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
                AcademicResource.GRADES -> readDisciplines(session) ?: readGradesFallback(session)
                AcademicResource.ABSENCES -> readAbsences(session)
            }
        } catch (_: IOException) {
            unavailable()
        } catch (_: JsonParseException) {
            unavailable()
        }
    }

    private suspend fun readGradesFallback(session: String): AcademicState =
        api.grades(session).decode(
            valid = { grade ->
                !grade.subject.isNullOrBlank() &&
                    ((grade.score == null && grade.maxScore == null) ||
                        (grade.score != null && grade.maxScore != null &&
                            grade.maxScore > 0 && grade.score in 0..grade.maxScore))
            },
            ready = { rows, source -> AcademicState.Grades(rows, source) }
        )

    private suspend fun readAbsences(session: String): AcademicState {
        val disciplines = try {
            readDisciplines(session)
        } catch (_: IOException) {
            return unavailable()
        } catch (_: JsonParseException) {
            return unavailable()
        }
        if (disciplines is AcademicState.Disciplines && disciplines.rows.isNotEmpty()) {
            return AcademicState.Absences(disciplines.rows.map { row ->
                AcademicAbsence(
                    subject = row.name,
                    absence = row.detail?.missedContactHours,
                    absenceAll = row.classroomHours,
                    kind = row.kind,
                )
            }, disciplines.source)
        }
        if (disciplines != null) {
            if (disciplines is AcademicState.Disciplines) return disciplines
            if (disciplines !is AcademicState.Failure || !disciplines.retry || disciplines.message == R.string.academic_error) {
                return disciplines
            }
            // 403/429/504 новых disciplines — не маскируем старым маршрутом.
            return disciplines
        }
        return readDisciplinesFallback(session)
    }

    private suspend fun readDisciplinesFallback(session: String): AcademicState =
        api.absences(session).decode(
            valid = { absence ->
                !absence.subject.isNullOrBlank() && absence.absence != null && absence.absenceAll != null &&
                    absence.absence >= 0 && absence.absenceAll >= 0
            },
            ready = { rows, source -> AcademicState.Absences(rows, source) }
        )

    /** Читает `/disciplines` (список + детали). null — старый бэк без маршрута (404) или битый ответ. */
    private suspend fun readDisciplines(session: String): AcademicState? {
        val response = api.disciplines(session)
        if (response.code() == 404) return null
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            return failureFor(response.code())
        }
        val envelope = response.body()?.takeIf { it.source == "mock" || it.source == "tpu" } ?: return unavailable()
        val rows = envelope.items ?: return unavailable()
        if (rows.any { it == null }) return unavailable()
        val valid = rows.filterNotNull()
        if (valid.any { it.disciplineId <= 0 || it.assessmentTypeId <= 0 || it.name.isBlank() }) return unavailable()
        return AcademicState.Disciplines(valid, envelope.source)
    }

    private fun <T : Any> Response<AcademicEnvelope<T>>.decode(
        valid: (T) -> Boolean,
        ready: (List<T>, String?) -> AcademicState
    ): AcademicState {
        if (!isSuccessful) {
            errorBody()?.close()
            return failureFor(code())
        }
        val envelope = body()?.takeIf { it.source == "mock" || it.source == "tpu" } ?: return unavailable()
        val rows = envelope.items ?: return unavailable()
        if (rows.any { it == null }) return unavailable()
        val validRows = rows.filterNotNull()
        return if (validRows.all(valid)) ready(validRows, envelope.source) else unavailable()
    }

    private fun failureFor(code: Int): AcademicState = when (code) {
        401 -> AcademicState.SignInRequired
        403 -> AcademicState.Failure(R.string.academic_forbidden, retry = false)
        404 -> AcademicState.Failure(R.string.academic_unconfigured, retry = false)
        429 -> AcademicState.Failure(R.string.schedule_rate_limit, retry = true)
        504 -> AcademicState.Failure(R.string.academic_timeout, retry = true)
        else -> unavailable()
    }

    private fun unavailable() = AcademicState.Failure(R.string.academic_error, retry = true)
}
