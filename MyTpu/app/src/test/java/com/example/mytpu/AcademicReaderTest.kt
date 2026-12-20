package com.example.mytpu

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class AcademicReaderTest {
    @Test
    fun keepsSourceOnValidatedGrades() = runBlocking {
        val grade = AcademicGrade("Физика", 72, 100)
        var source = "tpu"
        val api = object : AcademicApi {
            override suspend fun schedule(session: String): Response<AcademicEnvelope<AcademicLesson>> =
                error("В тесте читаются только оценки")

            override suspend fun attendance(session: String): Response<AcademicEnvelope<AttendanceRecord>> =
                error("В тесте читаются только оценки")

            override suspend fun grades(session: String): Response<AcademicEnvelope<AcademicGrade>> =
                Response.success(AcademicEnvelope(source, listOf(grade)))
        }
        val reader = AcademicReader(api)
        assertEquals(AcademicState.Grades(listOf(grade), demo = false), reader.read(AcademicResource.GRADES, "test"))
        source = "mock"
        assertEquals(AcademicState.Grades(listOf(grade), demo = true), reader.read(AcademicResource.GRADES, "test"))
        source = "unknown"
        assertEquals(AcademicState.Failure(R.string.academic_error, retry = true),
            reader.read(AcademicResource.GRADES, "test"))
    }
}
