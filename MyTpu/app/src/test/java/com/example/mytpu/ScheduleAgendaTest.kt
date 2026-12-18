package com.example.mytpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleAgendaTest {
    private fun lesson(start: String, end: String, subject: String, room: String = "1", day: String = "TUESDAY") =
        AcademicLesson(day, start, end, subject, room)

    @Test
    fun pairsAtSameTimeBecomeDoubleSlotAndBreakIsNotNegative() {
        val groups = groupSchedule(
            listOf(
                lesson("12:40", "14:15", "Программирование", "105"),
                lesson("12:40", "14:15", "Математика", "536"),
                lesson("14:35", "16:10", "Физика", "117А")
            )
        )

        assertEquals(2, groups.size)
        assertEquals(3, groups[0].number)
        assertEquals(2, groups[0].pairs.size)
        assertEquals(4, pairNumberFor("14:35"))
        assertEquals(ScheduleGap.Break(20), gapBetweenGroups(groups[0], groups[1]))
    }

    @Test
    fun missedPairNumbersAreShownAsWindow() {
        val groups = groupSchedule(
            listOf(
                lesson("08:30", "10:05", "Физика"),
                lesson("12:40", "14:15", "Математика")
            )
        )
        assertEquals(ScheduleGap.Window(listOf(2), 155), gapBetweenGroups(groups[0], groups[1]))
    }

    @Test
    fun latePairWithShiftedTimeStillGetsItsNumber() {
        val groups = groupSchedule(
            listOf(
                lesson("14:35", "16:10", "Физика"),
                lesson("16:10", "17:45", "Физкультура", room = "")
            )
        )
        assertEquals(4, groups[0].number)
        assertEquals(5, groups[1].number)
        assertNull(pairNumberFor("16:10"))
        assertNull(gapBetweenGroups(groups[0], groups[1]))
        assertEquals(4, groupPairNumberFor("14:30"))
        assertNull(groupPairNumberFor("21:30"))
    }

    @Test
    fun weekBuildsMondayToSundayAndCountsOffset() {
        val monday = "2026-12-14"
        val items = listOf(lesson("08:30", "10:05", "Физика", day = "MONDAY"))
        val week = academicWeek(items, monday, "2026-12-15")

        assertEquals(7, week.days.size)
        assertEquals("понедельник", week.days[0].weekdayName)
        assertEquals("14 декабря", week.days[0].dateLabel)
        assertEquals(false, week.days[0].isToday)
        assertEquals(true, week.days[1].isToday)
        assertEquals(1, week.days[0].pairs.size)
        assertEquals("14–20 декабря", week.weekLabel)
        assertEquals(0, weekOffsetOf("2026-12-16", "2026-12-15"))
        assertEquals(1, weekOffsetOf("2026-12-21", "2026-12-15"))
        assertEquals(-1, weekOffsetOf("2026-12-07", "2026-12-15"))
    }

    @Test
    fun monthGridStartsOnMondayAndHasSixWeeks() {
        val grid = monthGrid(2026, 11)
        assertEquals(42, grid.size)
        assertEquals("2026-11-30", grid[0].iso)
        assertEquals(false, grid[0].inMonth)
        assertEquals("2026-11-30", grid[1].weekStartIso)
        assertEquals("Декабрь 2026", monthTitle(2026, 11))
    }
}
