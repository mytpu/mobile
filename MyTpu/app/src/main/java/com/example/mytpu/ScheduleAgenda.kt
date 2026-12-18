package com.example.mytpu

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/** Звонковая сетка ТПУ: номер пары определяется по времени начала. */
internal data class PairSlot(val number: Int, val start: String, val end: String)

internal val PAIR_SLOTS = listOf(
    PairSlot(1, "08:30", "10:05"),
    PairSlot(2, "10:25", "12:00"),
    PairSlot(3, "12:40", "14:15"),
    PairSlot(4, "14:35", "16:10"),
    PairSlot(5, "16:30", "18:05"),
    PairSlot(6, "18:25", "20:00"),
    PairSlot(7, "20:20", "21:55")
)

/** Точное совпадение со звонковой сеткой; у нестандартного времени номера нет. */
internal fun pairNumberFor(start: String?): Int? =
    PAIR_SLOTS.firstOrNull { it.start == start }?.number

/**
 * Номер пары слота: точное совпадение, иначе ближайшая пара в пределах часа.
 * В живом расписании ТПУ 5-я пара бывает 16:10–17:45 вместо 16:30–18:05 — это всё ещё 5-я пара.
 */
internal fun groupPairNumberFor(start: String?): Int? {
    pairNumberFor(start)?.let { return it }
    val at = clockMinutes(start) ?: return null
    return PAIR_SLOTS.map { slot -> slot to abs((clockMinutes(slot.start) ?: 0) - at) }
        .filter { (_, distance) -> distance <= 60 }
        .minByOrNull { (_, distance) -> distance }
        ?.first?.number
}

internal data class ScheduleGroup(
    val id: String,
    val start: String,
    val end: String,
    val number: Int?,
    val pairs: List<AcademicLesson>
)

/** Собирает пары в слоты по времени: несколько дисциплин в один слот — сдвоенная пара. */
internal fun groupSchedule(lessons: List<AcademicLesson>): List<ScheduleGroup> {
    val groups = mutableListOf<ScheduleGroup>()
    val sorted = lessons.sortedWith(compareBy({ it.start.orEmpty() }, { it.end.orEmpty() }))
    for (lesson in sorted) {
        val start = lesson.start.orEmpty()
        val end = lesson.end.orEmpty()
        val last = groups.lastOrNull()
        if (last != null && last.start == start && last.end == end) {
            groups[groups.lastIndex] = last.copy(pairs = last.pairs + lesson)
            continue
        }
        groups += ScheduleGroup(
            id = "$start-$end",
            start = start,
            end = end,
            number = groupPairNumberFor(start),
            pairs = listOf(lesson)
        )
    }
    return groups
}

internal sealed interface ScheduleGap {
    data class Break(val minutes: Int) : ScheduleGap
    data class Window(val numbers: List<Int>, val minutes: Int) : ScheduleGap
}

/** Перемена или окно между соседними слотами. Перерыв никогда не бывает отрицательным. */
internal fun gapBetweenGroups(previous: ScheduleGroup, next: ScheduleGroup): ScheduleGap? {
    val minutes = maxOf(0, (clockMinutes(next.start) ?: 0) - (clockMinutes(previous.end) ?: 0))
    val from = previous.number
    val to = next.number
    val numbers = if (from != null && to != null) {
        PAIR_SLOTS.filter { it.number > from && it.number < to }.map { it.number }
    } else emptyList()
    if (numbers.isNotEmpty()) return ScheduleGap.Window(numbers, minutes)
    if (minutes > 0) return ScheduleGap.Break(minutes)
    return null
}

internal fun clockMinutes(value: String?): Int? {
    val parts = value?.split(":") ?: return null
    if (parts.size != 2) return null
    val hours = parts[0].toIntOrNull() ?: return null
    val minutes = parts[1].toIntOrNull() ?: return null
    if (hours !in 0..23 || minutes !in 0..59) return null
    return hours * 60 + minutes
}

/** День недели в интерфейсе: 0 — понедельник, 6 — воскресенье. */
internal fun weekdayIndexOf(iso: String): Int {
    val calendar = parseIsoUtc(iso) ?: return 0
    return (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
}

internal fun mondayIso(iso: String): String {
    val offset = weekdayIndexOf(iso)
    return CalendarDates.shift(iso, -offset)
}

private val ISO_FORMAT = "yyyy-MM-dd"
private val MONTHS_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)
private val WEEKDAYS_SHORT = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
private val WEEKDAYS_LONG = listOf(
    "понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье"
)
private val WEEKDAYS_ACADEMIC = listOf(
    "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"
)

private fun utcFormat(pattern: String) = SimpleDateFormat(pattern, Locale.ROOT).apply {
    timeZone = TimeZone.getTimeZone("UTC")
    isLenient = false
}

private fun parseIsoUtc(iso: String): Calendar? = runCatching {
    val date = requireNotNull(utcFormat(ISO_FORMAT).parse(iso))
    Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply { time = date }
}.getOrNull()

internal fun localTodayIso(now: Calendar = Calendar.getInstance()): String =
    SimpleDateFormat(ISO_FORMAT, Locale.ROOT).format(now.time)

/** Понедельник выбранной недели относительно текущей: offset 0 — эта неделя. */
internal fun weekMondayIso(offset: Int = 0, nowIso: String = localTodayIso()): String =
    CalendarDates.shift(mondayIso(nowIso), offset * 7)

/** Номер недели относительно текущей, к которой относится дата `iso`. */
internal fun weekOffsetOf(iso: String, nowIso: String = localTodayIso()): Int {
    val target = requireNotNull(parseIsoUtc(mondayIso(iso)))
    val current = requireNotNull(parseIsoUtc(mondayIso(nowIso)))
    return Math.round((target.timeInMillis - current.timeInMillis) / (7.0 * 86_400_000)).toInt()
}

internal data class ScheduleWeekDay(
    val iso: String,
    val weekdayAcademic: String,
    val weekdayShort: String,
    val weekdayName: String,
    val dateLabel: String,
    val isToday: Boolean,
    val pairs: List<AcademicLesson>
)

internal data class ScheduleWeek(
    val mondayIso: String,
    val weekLabel: String,
    val days: List<ScheduleWeekDay>
)

/** Плоский список учебных пар → неделя ПН–ВС для выбранного понедельника. */
internal fun academicWeek(
    items: List<AcademicLesson>,
    mondayIso: String,
    nowIso: String = localTodayIso()
): ScheduleWeek {
    val byDay = items.groupBy { it.dayOfWeek }
    val days = (0..6).map { index ->
        val iso = CalendarDates.shift(mondayIso, index)
        val calendar = parseIsoUtc(iso)!!
        val weekday = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = MONTHS_GENITIVE[calendar.get(Calendar.MONTH)]
        val pairs = (byDay[WEEKDAYS_ACADEMIC[index]] ?: emptyList()).sortedBy { it.start.orEmpty() }
        ScheduleWeekDay(
            iso = iso,
            weekdayAcademic = WEEKDAYS_ACADEMIC[index],
            weekdayShort = WEEKDAYS_SHORT[index],
            weekdayName = WEEKDAYS_LONG[index],
            dateLabel = "$day $month",
            isToday = iso == nowIso,
            pairs = pairs
        )
    }
    val sunday = parseIsoUtc(CalendarDates.shift(mondayIso, 6))!!
    val monday = parseIsoUtc(mondayIso)!!
    val label = if (monday.get(Calendar.MONTH) == sunday.get(Calendar.MONTH)) {
        "${monday.get(Calendar.DAY_OF_MONTH)}–${sunday.get(Calendar.DAY_OF_MONTH)} ${MONTHS_GENITIVE[sunday.get(Calendar.MONTH)]}"
    } else {
        "${monday.get(Calendar.DAY_OF_MONTH)} ${MONTHS_GENITIVE[monday.get(Calendar.MONTH)]} – " +
            "${sunday.get(Calendar.DAY_OF_MONTH)} ${MONTHS_GENITIVE[sunday.get(Calendar.MONTH)]}"
    }
    return ScheduleWeek(mondayIso, label, days)
}

internal data class MonthCell(val iso: String, val day: Int, val inMonth: Boolean, val weekStartIso: String)

/** Сетка месяца с понедельника: всегда 6 недель, чтобы высота календаря не прыгала. */
internal fun monthGrid(year: Int, month: Int): List<MonthCell> {
    val start = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
        clear()
        set(year, month, 1)
    }
    val mondayOffset = (start.get(Calendar.DAY_OF_WEEK) + 5) % 7
    start.add(Calendar.DAY_OF_MONTH, -mondayOffset)
    return (0 until 42).map { index ->
        val day = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, index) }
        val iso = utcFormat(ISO_FORMAT).format(day.time)
        MonthCell(iso, day.get(Calendar.DAY_OF_MONTH), day.get(Calendar.MONTH) == month, mondayIso(iso))
    }
}

internal fun monthTitle(year: Int, month: Int): String {
    val names = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )
    return "${names[month]} $year"
}
