package com.example.mytpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GradeConversionTest {
    @Test
    fun examAndCreditScalesMatchTheSite() {
        assertEquals("5", convertGrade("Экзамен", 90)?.label)
        assertEquals("4", convertGrade("Экзамен", 70)?.label)
        assertEquals("3", convertGrade("Экзамен", 55)?.label)
        assertEquals("Не аттестован", convertGrade("Экзамен", 54)?.label)
        assertEquals("Зачёт", convertGrade("Зачёт", 55)?.label)
        assertEquals("Не зачтено", convertGrade("Зачёт", 54)?.label)
        assertEquals("5", convertGrade("Дифференцированный зачёт", 95)?.label)
        assertNull(convertGrade("Лекция", 95))
        assertNull(convertGrade(null, 95))
    }

    @Test
    fun shortKindHidesLongDiffCreditAndPercentIsClamped() {
        assertEquals("Диф. зачёт", shortKind("Дифференцированный зачёт"))
        assertEquals("Экзамен", shortKind("Экзамен"))
        assertEquals(70, percentOf(14, 20))
        assertEquals(100, percentOf(30, 20))
        assertEquals(0, percentOf(0, 0))
    }
}
