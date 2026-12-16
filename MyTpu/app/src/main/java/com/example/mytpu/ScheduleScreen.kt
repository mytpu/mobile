package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class WeekDay(
    val weekday: String,
    val short: String,
    val dateShort: String,
    val title: String
)

@Composable
internal fun ScheduleScreen(
    readAcademic: suspend (AcademicResource) -> AcademicState,
    onOpenBuilding: (String) -> Unit
) {
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    var attempt by remember { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val now = remember { Calendar.getInstance() }
    val week = remember { weekDays(now) }
    val todayIndex = remember { ((now.get(Calendar.DAY_OF_WEEK) + 5) % 7).coerceIn(0, 6) }
    var selectedDay by rememberSaveable { mutableIntStateOf(todayIndex) }

    LaunchedEffect(attempt) { state = readAcademic(AcademicResource.SCHEDULE) }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Поиск: предмет, преподаватель, аудитория") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_demo_search), contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        when (val current = state) {
            AcademicState.Loading -> Text("Загружаем расписание…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AcademicState.SignInRequired -> Text("Войдите через ТПУ, чтобы увидеть расписание.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            is AcademicState.Failure -> {
                Text("Не удалось загрузить расписание.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error)
                if (current.retry) {
                    TextButton(onClick = { attempt++ }) { Text("Повторить") }
                }
            }
            is AcademicState.Schedule -> {
                val rows = current.rows
                val byDay = rows.groupBy { AcademicWeekday.from(it.dayOfWeek) }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEachIndexed { index, day ->
                        val count = byDay[AcademicWeekday.entries[index]]?.size ?: 0
                        val selected = index == selectedDay && query.isBlank()
                        Surface(
                            onClick = {
                                selectedDay = index
                                query = ""
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                Modifier.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(day.short, style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(day.dateShort, style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) { tick ->
                                        Surface(
                                            modifier = Modifier.size(width = 3.dp, height = 8.dp),
                                            shape = RoundedCornerShape(2.dp),
                                            color = if (tick < count.coerceAtMost(3)) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ) {}
                                    }
                                }
                            }
                        }
                    }
                }

                if (query.isBlank()) {
                    val day = week[selectedDay]
                    val lessons = (byDay[AcademicWeekday.entries[selectedDay]] ?: emptyList())
                        .sortedBy { it.start ?: "" }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(day.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (current.source == "mock") {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text("демо", Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (lessons.isEmpty()) {
                        Text("Пар нет", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        lessons.forEachIndexed { index, lesson ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            LessonRow(
                                lesson = lesson,
                                onOpenBuilding = { buildingId -> onOpenBuilding(buildingId) },
                                onTeacher = { teacher -> query = teacher }
                            )
                        }
                    }
                } else {
                    val q = query.trim().lowercase()
                    val matches = rows.filter { lesson ->
                        listOf(lesson.subject, lesson.room, lesson.building, lesson.teacher, lesson.kind)
                            .any { it?.lowercase()?.contains(q) == true }
                    }
                    Text("Результаты поиска", style = MaterialTheme.typography.titleMedium)
                    if (matches.isEmpty()) {
                        Text("Ничего не найдено", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        AcademicWeekday.entries.forEach { weekday ->
                            val dayRows = matches.filter { AcademicWeekday.from(it.dayOfWeek) == weekday }
                                .sortedBy { it.start ?: "" }
                            if (dayRows.isNotEmpty()) {
                                Text(week[weekday.ordinal].title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary)
                                dayRows.forEach { lesson ->
                                    LessonRow(
                                        lesson = lesson,
                                        onOpenBuilding = { onOpenBuilding(it) },
                                        onTeacher = { query = it }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun LessonRow(
    lesson: AcademicLesson,
    onOpenBuilding: (String) -> Unit,
    onTeacher: (String) -> Unit
) {
    val buildingId = buildingIdFromRoom(lesson.room, lesson.building)
    val buildingTitle = buildingId?.let { id -> CAMPUS_BUILDINGS_3D.firstOrNull { it.id == id }?.title }
    val place = buildingTitle ?: lesson.building?.takeIf { it.isNotBlank() }
    val room = lesson.room?.takeIf { it.isNotBlank() }
    val roomLabel = listOfNotNull(room?.let { "ауд. $it" }, place).joinToString(", ")
    val kind = lesson.kind?.takeIf { it.isNotBlank() }

    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.Top) {
        Text(
            "${lesson.start.orEmpty()}–${lesson.end.orEmpty()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 12.dp).width(92.dp)
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(lesson.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.Top) {
                if (kind != null) {
                    Text("$kind · ", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (roomLabel.isNotBlank()) {
                    Text(
                        roomLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (buildingId != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = if (buildingId != null) Modifier.clickable { onOpenBuilding(buildingId) }
                        else Modifier
                    )
                }
            }
            if (!lesson.teacher.isNullOrBlank()) {
                Text(
                    lesson.teacher,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onTeacher(lesson.teacher) }
                )
            }
        }
    }
}

private fun weekDays(now: Calendar): List<WeekDay> {
    val locale = Locale.forLanguageTag("ru")
    val monday = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }
    val short = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
    val dayOfMonth = SimpleDateFormat("d", locale)
    val title = SimpleDateFormat("EEEE, d MMMM", locale)
    return (0..6).map { index ->
        val day = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, index) }
        WeekDay(
            weekday = AcademicWeekday.entries[index].name,
            short = short[index],
            dateShort = dayOfMonth.format(day.time),
            title = title.format(day.time).replaceFirstChar { it.titlecase(locale) }
        )
    }
}
