package com.example.mytpu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Calendar

private data class LoadedWeek(
    val offset: Int,
    val mondayIso: String,
    val source: String?,
    val week: ScheduleWeek
)

@Composable
internal fun ScheduleScreen(
    viewModel: AuthViewModel,
    onOpenBuilding: (String) -> Unit,
    openUrl: (String) -> Boolean,
    onAsk: (String) -> Unit
) {
    val now = remember { Calendar.getInstance() }
    val todayIso = remember { localTodayIso(now) }
    val todayIndex = remember { weekdayIndexOf(todayIso) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var selectedDay by rememberSaveable { mutableIntStateOf(todayIndex) }
    var attempt by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf<LoadedWeek?>(null) }
    var failure by remember { mutableStateOf<AcademicState.Failure?>(null) }
    var loading by remember { mutableStateOf(false) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf("week") }

    LaunchedEffect(Unit) { viewModel.discoverCalendar() }

    LaunchedEffect(offset, attempt) {
        loading = true
        failure = null
        val monday = weekMondayIso(offset, todayIso)
        val result = viewModel.readAcademic(AcademicResource.SCHEDULE, monday)
        when (result) {
            is AcademicState.Schedule -> {
                loaded = LoadedWeek(offset, monday, result.source, academicWeek(result.rows, monday, todayIso))
                failure = null
            }
            is AcademicState.Failure -> {
                failure = result
                if (loaded == null || loaded?.offset != offset) {
                    val demo = demoWeek(monday, todayIso)
                    if (demo != null) loaded = LoadedWeek(offset, monday, "demo", demo)
                }
            }
            else -> Unit
        }
        loading = false
    }

    if (calendarOpen) {
        val state = viewModel.calendarState
        if (state != null) {
            CalendarScreen(
                state = state,
                onSelect = viewModel::selectCalendar,
                onBack = {
                    calendarOpen = false
                    viewModel.closeCalendar()
                }
            )
        } else {
            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                Text("Загружаем календарь…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = {
                    calendarOpen = false
                    viewModel.closeCalendar()
                }) { Text("Назад") }
            }
        }
        return
    }

    BackHandler(enabled = offset != 0 || selectedDay != todayIndex) {
        offset = 0
        selectedDay = todayIndex
    }

    val week = loaded?.let { it.week }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(com.example.mytpu.ui.theme.DemoSpacing.page).padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(com.example.mytpu.ui.theme.DemoSpacing.gap)
    ) {
        ScheduleSearchBar(
            query = query,
            onQuery = {
                query = it
                scope = "week"
            },
            onClear = { query = "" }
        )

        if (week != null) {
            if (query.isNotBlank()) {
                WeekMatches(
                    days = week.days,
                    query = query,
                    scope = scope,
                    onScope = { scope = it },
                    onPick = { dayIndex ->
                        selectedDay = dayIndex.coerceIn(0, 6)
                        query = ""
                        scope = "week"
                    },
                    onAsk = onAsk
                )
            }

            WeekBar(
                weekLabel = week.weekLabel,
                showToday = offset != 0 || selectedDay != todayIndex,
                demo = loaded?.source != "tpu",
                selectedIso = week.days[selectedDay.coerceIn(0, 6)].iso,
                onPrev = { offset -= 1 },
                onNext = { offset += 1 },
                onToday = {
                    offset = 0
                    selectedDay = todayIndex
                },
                onPickDate = { iso ->
                    offset = weekOffsetOf(iso, todayIso)
                    selectedDay = weekdayIndexOf(iso)
                }
            )

            if (failure != null) {
                Text(
                    stringResource(failure!!.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                if (failure!!.retry) TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.schedule_retry)) }
            }

            DayTabs(week.days, selectedDay) { selectedDay = it }

            val day = week.days[selectedDay.coerceIn(0, 6)]
            val running = if (day.isToday) runningLesson(day.pairs, minutesNow()) else null
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${day.weekdayName}, ${day.dateLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (running != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "идёт",
                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (day.pairs.isEmpty()) {
                Text("Пар нет", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                DayAgenda(day, running, onOpenBuilding, openUrl, onTeacher = { query = it })
            }
            if (loading) {
                Text("Загружаем неделю…", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (loading) {
            Text("Загружаем расписание…", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (failure != null) {
            Text(stringResource(failure!!.message), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error)
            if (failure!!.retry) TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.schedule_retry)) }
        }

        Spacer(Modifier.height(4.dp))
        CalendarEntry(
            viewModel = viewModel,
            onOpen = {
                viewModel.selectCalendar("day", null)
                calendarOpen = true
            }
        )
    }
}

@Composable
private fun ScheduleSearchBar(query: String, onQuery: (String) -> Unit, onClear: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text("Аудитория, группа, преподаватель") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_demo_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotBlank()) {
                TextButton(onClick = onClear) { Text("Очистить") }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun WeekMatches(
    days: List<ScheduleWeekDay>,
    query: String,
    scope: String,
    onScope: (String) -> Unit,
    onPick: (Int) -> Unit,
    onAsk: (String) -> Unit
) {
    val needle = query.trim().lowercase()
    val matches = days.flatMapIndexed { dayIndex, day ->
        day.pairs.filter { pair ->
            listOf(pair.subject, pair.room, pair.building, pair.teacher, pair.kind)
                .any { it?.lowercase()?.contains(needle) == true }
        }.map { dayIndex to (day to it) }
    }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ScopeButton("Эта неделя", scope == "week") { onScope("week") }
            ScopeButton("По всему ТПУ", scope == "tpu") { onScope("tpu") }
        }
        if (scope == "week") {
            if (matches.isEmpty()) {
                Text("На этой неделе совпадений нет.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onScope("tpu") }) { Text("Искать по всему ТПУ") }
            } else {
                matches.forEach { (dayIndex, dayPair) ->
                    val (day, pair) = dayPair
                    val buildingId = buildingIdFromRoom(pair.room, pair.building)
                    val building = CAMPUS_BUILDINGS_3D.firstOrNull { it.id == buildingId }
                    val place = building?.title ?: pair.building?.takeIf { it.isNotBlank() }?.let { "корп. $it" }
                    Column(
                        Modifier.fillMaxWidth().clickable { onPick(dayIndex) }.padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            "${day.weekdayName.replaceFirstChar { it.titlecase() }}, ${day.dateLabel.substringBefore(" ")} · ${pair.start}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(pair.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
                        val what = listOfNotNull(
                            pair.kind,
                            pair.room?.takeIf { it.isNotBlank() }?.let { "ауд. $it" + (place?.let { p -> ", $p" } ?: "") } ?: place,
                            building?.address?.takeIf { it.isNotBlank() },
                            pair.teacher
                        ).joinToString(" · ")
                        if (what.isNotBlank()) {
                            Text(what, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        } else {
            Text("Всё расписание ТПУ видит помощник: он ищет по rasp.tpu.ru и отвечает со ссылкой на источник.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                onClick = { onAsk("Найди в расписании ${query.trim()}") },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text("Продолжить в Помощнике", Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ScopeButton(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeekBar(
    weekLabel: String,
    showToday: Boolean,
    demo: Boolean,
    selectedIso: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onPickDate: (String) -> Unit
) {
    var calendarVisible by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(painterResource(R.drawable.ic_demo_chevron_left), contentDescription = "Предыдущая неделя")
        }
        Surface(
            onClick = { calendarVisible = true },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_demo_calendar), contentDescription = null,
                    modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(weekLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
        IconButton(onClick = onNext) {
            Icon(painterResource(R.drawable.ic_demo_chevron_right), contentDescription = "Следующая неделя")
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (showToday) {
            TextButton(onClick = onToday) { Text("Сегодня") }
        }
        if (demo) {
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
    if (calendarVisible) {
        WeekCalendarDialog(
            selectedIso = selectedIso,
            onPick = { iso ->
                onPickDate(iso)
                calendarVisible = false
            },
            onToday = {
                onToday()
                calendarVisible = false
            },
            onDismiss = { calendarVisible = false }
        )
    }
}

@Composable
private fun WeekCalendarDialog(
    selectedIso: String,
    onPick: (String) -> Unit,
    onToday: () -> Unit,
    onDismiss: () -> Unit
) {
    val anchor = remember { selectedIso }
    val anchorCal = remember {
        Calendar.getInstance().apply {
            time = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).parse(anchor)!!
        }
    }
    var year by remember { mutableIntStateOf(anchorCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(anchorCal.get(Calendar.MONTH)) }
    val cells = remember(year, month) { monthGrid(year, month) }
    val activeWeek = remember(selectedIso) { mondayIso(selectedIso) }
    val todayIso = remember { localTodayIso() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (month == 0) { month = 11; year -= 1 } else month -= 1
                }) { Icon(painterResource(R.drawable.ic_demo_chevron_left), contentDescription = "Предыдущий месяц") }
                Text(monthTitle(year, month), Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = {
                    if (month == 11) { month = 0; year += 1 } else month += 1
                }) { Icon(painterResource(R.drawable.ic_demo_chevron_right), contentDescription = "Следующий месяц") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day ->
                        Text(day, Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                cells.chunked(7).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { cell ->
                            val selected = cell.iso == selectedIso
                            val inActiveWeek = cell.weekStartIso == activeWeek
                            val isToday = cell.iso == todayIso
                            Box(
                                Modifier.weight(1f).height(38.dp)
                                    .clickable { onPick(cell.iso) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.primary
                                        inActiveWeek -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.Transparent
                                    }
                                ) {
                                    Text(
                                        cell.day.toString(),
                                        Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.onPrimary
                                            !cell.inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onToday) { Text("Сегодня") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun DayTabs(days: List<ScheduleWeekDay>, selectedDay: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        days.forEachIndexed { index, day ->
            val active = index == selectedDay
            Surface(
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    Modifier.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(day.weekdayShort, style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(day.dateLabel.substringBefore(" "), style = MaterialTheme.typography.titleSmall,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(5) { tick ->
                            Surface(
                                modifier = Modifier.size(width = 3.dp, height = 8.dp),
                                shape = RoundedCornerShape(2.dp),
                                color = if (tick < day.pairs.size.coerceAtMost(5)) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayAgenda(
    day: ScheduleWeekDay,
    running: AcademicLesson?,
    onOpenBuilding: (String) -> Unit,
    openUrl: (String) -> Boolean,
    onTeacher: (String) -> Unit
) {
    val groups = groupSchedule(day.pairs)
    Column(Modifier.fillMaxWidth()) {
        groups.forEachIndexed { index, group ->
            val previous = groups.getOrNull(index - 1)
            val gap = previous?.let { gapBetweenGroups(it, group) }
            if (gap is ScheduleGap.Window) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                    Text(
                        "Окно",
                        Modifier.width(84.dp).padding(end = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (gap.numbers.size == 1) "Свободна пара № ${gap.numbers.first()}"
                        else "Свободны пары № ${gap.numbers.first()}–${gap.numbers.last()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (gap is ScheduleGap.Break) {
                BreakRow(previous!!, group, gap.minutes, onOpenBuilding, openUrl)
            }
            val isRunning = running != null && group.pairs.any { it == running }
            Surface(
                color = if (isRunning) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Column(Modifier.width(84.dp).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (group.number != null) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(
                                    "${group.number} пара",
                                    Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            "${group.start} – ${group.end}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (group.pairs.size > 1) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    if (group.pairs.size == 2) "сдвоенная пара"
                                    else "${group.pairs.size} пары одновременно",
                                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        group.pairs.forEachIndexed { pairIndex, pair ->
                            if (pairIndex > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            PairEntry(pair, onOpenBuilding, openUrl, onTeacher)
                        }
                    }
                }
            }
            if (index < groups.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakRow(
    previous: ScheduleGroup,
    next: ScheduleGroup,
    minutes: Int,
    onOpenBuilding: (String) -> Unit,
    openUrl: (String) -> Boolean
) {
    val previousBuilding = previous.pairs.lastOrNull()?.let { buildingIdFromRoom(it.room, it.building) }
    val nextBuilding = next.pairs.firstOrNull()?.let { buildingIdFromRoom(it.room, it.building) }
    val route = if (previousBuilding != null && nextBuilding != null && previousBuilding != nextBuilding) {
        routeBetween(previousBuilding, nextBuilding)
    } else null
    val tgis = if (previousBuilding != null && nextBuilding != null && previousBuilding != nextBuilding) {
        twoGisRouteBetween(previousBuilding, nextBuilding)
    } else null
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("перемена $minutes мин", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            if (nextBuilding != null) {
                TextButton(onClick = { onOpenBuilding(nextBuilding) }) { Text("На карте →") }
            }
        }
        if (route != null || tgis != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (route != null) {
                    TextButton(onClick = { openUrl(route) }) { Text("Маршрут Яндекс ↗") }
                }
                if (tgis != null) {
                    TextButton(onClick = { openUrl(tgis) }) { Text("Маршрут 2ГИС ↗") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PairEntry(
    pair: AcademicLesson,
    onOpenBuilding: (String) -> Unit,
    openUrl: (String) -> Boolean,
    onTeacher: (String) -> Unit
) {
    val buildingId = buildingIdFromRoom(pair.room, pair.building)
    val building = CAMPUS_BUILDINGS_3D.firstOrNull { it.id == buildingId }
    val place = building?.title ?: pair.building?.takeIf { it.isNotBlank() }?.let { "корп. $it" }
    val room = pair.room?.takeIf { it.isNotBlank() }
    val where = listOfNotNull(place, room?.let { "ауд. $it" }).joinToString(" · ")
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(pair.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
        val kind = pair.kind?.takeIf { it.isNotBlank() }
        val teacher = pair.teacher?.takeIf { it.isNotBlank() }
        if (kind != null || teacher != null) {
            Row {
                if (kind != null) {
                    Text("$kind · ", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (teacher != null) {
                    Text(
                        teacher,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onTeacher(teacher) }
                    )
                }
            }
        }
        if (where.isNotBlank()) {
            Text(
                where,
                style = MaterialTheme.typography.bodySmall,
                color = if (buildingId != null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (buildingId != null) Modifier.clickable { onOpenBuilding(buildingId) } else Modifier
            )
        }
        if (buildingId != null) {
            val links = mapLinks(buildingId)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!building?.address.isNullOrBlank()) {
                    Text(
                        building!!.address!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PlaceLink("3D-карта", primary = true) { onOpenBuilding(buildingId) }
                if (links != null) {
                    PlaceLink("2ГИС") { openUrl(links.tgis) }
                    PlaceLink("Яндекс Карты") { openUrl(links.yandex) }
                }
            }
        }
    }
}

@Composable
private fun PlaceLink(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (primary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (primary) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalendarEntry(viewModel: AuthViewModel, onOpen: () -> Unit) {
    val availability = viewModel.calendarAvailability
    when (availability) {
        CalendarAvailability.Unknown, CalendarAvailability.Loading -> OutlinedCard(Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Календарь занятий", style = MaterialTheme.typography.titleMedium)
                Text("Загружаем…", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        is CalendarAvailability.Enabled -> OutlinedCard(Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Календарь занятий", style = MaterialTheme.typography.titleMedium)
                Text("Группа ${availability.group}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onOpen) { Text("Открыть демо-расписание") }
            }
        }
        CalendarAvailability.Failed -> {
            Text("Не удалось проверить доступность демо-расписания.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { viewModel.discoverCalendar() }) { Text("Повторить") }
        }
        CalendarAvailability.Hidden -> Unit
    }
}

private fun runningLesson(pairs: List<AcademicLesson>, minutes: Int): AcademicLesson? =
    pairs.firstOrNull { pair ->
        val start = clockMinutes(pair.start)
        val end = clockMinutes(pair.end)
        start != null && end != null && minutes >= start && minutes < end
    }

private fun minutesNow(): Int {
    val now = Calendar.getInstance()
    return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
}

/** Демо-неделя из данных сайта: нужна только когда учебный API недоступен, как на сайте. */
private fun demoWeek(mondayIso: String, todayIso: String): ScheduleWeek? {
    if (SiteDemoData.timetable.isEmpty()) return null
    val days = listOf(
        "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"
    )
    val lessons = SiteDemoData.timetable.flatMapIndexed { index, pairs ->
        pairs.map { pair ->
            AcademicLesson(
                dayOfWeek = days.getOrNull(index),
                start = pair.start, end = pair.end, subject = pair.subject, room = pair.room,
                teacher = pair.teacher, building = pair.building, kind = pair.kind
            )
        }
    }
    return academicWeek(lessons, mondayIso, todayIso)
}
