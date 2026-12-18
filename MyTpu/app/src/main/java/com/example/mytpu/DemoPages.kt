package com.example.mytpu

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
internal fun HomeScreen(
    profile: UserProfile,
    onSchedule: () -> Unit,
    onAssistant: () -> Unit,
    onAcademics: () -> Unit,
    onOpenBuilding: (String) -> Unit,
    readAcademic: suspend (AcademicResource) -> AcademicState
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("board", Context.MODE_PRIVATE) }
    var items by remember {
        mutableStateOf(
            if (prefs.contains(BoardModel.STORAGE_KEY)) {
                BoardModel.read(prefs.getString(BoardModel.STORAGE_KEY, null))
            } else {
                val sizes = prefs.getString(BoardModel.LEGACY_SIZES, null)?.split(";")?.mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) parts[0] to parts[1] else null
                }?.toMap() ?: emptyMap()
                BoardModel.fromLegacy(
                    hidden = prefs.getStringSet(BoardModel.LEGACY_HIDDEN, emptySet()),
                    order = prefs.getString(BoardModel.LEGACY_ORDER, null),
                    sizes = sizes,
                ).also { migrated ->
                    prefs.edit().putString(BoardModel.STORAGE_KEY, BoardModel.write(migrated)).apply()
                }
            }
        )
    }
    var configure by remember { mutableStateOf(false) }

    fun update(next: List<BoardItem>) {
        items = next
        prefs.edit().putString(BoardModel.STORAGE_KEY, BoardModel.write(next)).apply()
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        val now = remember { Calendar.getInstance() }
        val locale = Locale.forLanguageTag("ru")
        val date = remember {
            SimpleDateFormat("EEEE, d MMMM", locale).format(now.time)
                .replaceFirstChar { it.titlecase(locale) }
        }
        val greeting = when (now.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.greeting_morning
            in 12..17 -> R.string.greeting_day
            in 18..22 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
        Text(date, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(greeting, profile.name), style = MaterialTheme.typography.headlineLarge)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DemoChip()
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { configure = true }) {
                Text("Настроить доску")
            }
        }

        val visible = items.filter { it.visible }
        if (visible.isEmpty()) {
            OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("На доске пусто", style = MaterialTheme.typography.titleMedium)
                    Text("Верните расписание и дедлайны или соберите доску заново.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { configure = true }) { Text("Выбрать виджеты") }
                }
            }
        } else {
            BoardGrid(
                items = visible,
                onReorder = { from, to -> update(BoardModel.reorder(items, from, to)) },
                onGrid = { id, cols, rows -> update(BoardModel.setGrid(items, id, cols, rows)) },
                onHide = { id -> update(BoardModel.toggle(items, id)) },
            ) { item, tools ->
                val meta = BoardModel.widget(item.id)
                when (item.id) {
                    "today" -> TodayWidget(meta, item, readAcademic, tools, onSchedule, onOpenBuilding)
                    "deadlines" -> DeadlinesWidget(meta, item, tools)
                    "inbox" -> InboxWidget(meta, item, tools)
                    "marks" -> MarksWidget(meta, item, readAcademic, tools, onAcademics)
                    "requests" -> RequestsWidget(meta, item, tools)
                }
            }
        }

        Text("Быстрые действия", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            OutlinedButton(onClick = onSchedule, modifier = Modifier.weight(1f)) {
                Text("Расписание")
            }
            OutlinedButton(onClick = onAssistant, modifier = Modifier.weight(1f)) {
                Text("Помощник")
            }
        }
    }

    if (configure) {
        AppDialog(
            title = "Настроить доску",
            onDismiss = { configure = false },
            actions = {
                AppDialogSecondaryButton("Сбросить", onClick = {
                    update(BoardModel.reset())
                })
                AppDialogPrimaryButton("Готово", onClick = { configure = false })
            }
        ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Отметьте виджеты, которые показывать на доске. Размер и настройка — на обороте карточки.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    items.forEachIndexed { index, item ->
                        val widget = BoardModel.widget(item.id)
                        Column {
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    update(BoardModel.toggle(items, item.id))
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.visible,
                                    onCheckedChange = { checked ->
                                        update(
                                            items.map {
                                                if (it.id == item.id) it.copy(visible = checked) else it
                                            }
                                        )
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(widget.title, style = MaterialTheme.typography.titleSmall)
                                    Text(widget.service, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { update(BoardModel.move(items, item.id, -1)) },
                                    enabled = index > 0) { Text("↑") }
                                TextButton(onClick = { update(BoardModel.move(items, item.id, 1)) },
                                    enabled = index < items.size - 1) { Text("↓") }
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun DemoChip() {
    Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text("демо", Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WidgetCard(
    widget: BoardWidgetInfo,
    badge: String? = null,
    tools: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(widget.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (badge != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(badge, Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(widget.service, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                tools()
            }
            content()
        }
    }
}

@Composable
private fun TodayWidget(
    widget: BoardWidgetInfo,
    item: BoardItem,
    readAcademic: suspend (AcademicResource) -> AcademicState,
    tools: @Composable RowScope.() -> Unit,
    onSchedule: () -> Unit,
    onOpenBuilding: (String) -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    LaunchedEffect(attempt) { state = readAcademic(AcademicResource.SCHEDULE) }
    val source = (state as? AcademicState.Schedule)?.source
    WidgetCard(widget, badge = if (source == "mock") "демо" else null, tools = tools) {
        when (val current = state) {
            AcademicState.Loading -> Text("Загружаем…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            AcademicState.SignInRequired -> Text("Войдите через ТПУ, чтобы увидеть расписание.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            is AcademicState.Failure -> AcademicFailure(current) { attempt++ }
            is AcademicState.Schedule -> {
                val weekday = todayWeekday()
                val rows = current.rows.filter { it.dayOfWeek == weekday }.sortedBy { it.start ?: "" }
                val minutes = nowMinutes()
                val running = rows.firstOrNull { lesson ->
                    val start = clockMinutes(lesson.start)
                    val end = clockMinutes(lesson.end)
                    start != null && end != null && minutes >= start && minutes < end
                }
                if (rows.isEmpty()) {
                    Text("Сегодня пар нет", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    if (running != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Сейчас · ${running.start}–${running.end}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f))
                                Text("ещё ${(clockMinutes(running.end) ?: minutes) - minutes} мин",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                            Text(running.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
                            if (!running.room.isNullOrBlank()) {
                                RoomLinkText(running.room, running.building, onOpenBuilding)
                            }
                        }
                    }
                    val groups = groupSchedule(rows)
                    val limit = BoardModel.rowsFor(item.cols, item.rows)
                    groups.take(limit).forEachIndexed { index, group ->
                        val previous = groups.getOrNull(index - 1)
                        val gap = previous?.let { gapBetweenGroups(it, group) }
                        if (gap is ScheduleGap.Window) {
                            Text(
                                "Окно · " + if (gap.numbers.size == 1) "Свободна пара № ${gap.numbers.first()}"
                                else "Свободны пары № ${gap.numbers.first()}–${gap.numbers.last()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (gap is ScheduleGap.Break) {
                            Text("перемена ${gap.minutes} мин", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val isRunning = running != null && group.pairs.any { it == running }
                        val isPast = minutes >= (clockMinutes(group.end) ?: Int.MAX_VALUE)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (group.number != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            "${group.number} пара",
                                            Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    "${group.start}–${group.end}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRunning) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isRunning) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text("идёт", Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if (group.pairs.size > 1) {
                                Text(
                                    if (group.pairs.size == 2) "сдвоенная пара"
                                    else "${group.pairs.size} пары одновременно",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            group.pairs.forEach { pair ->
                                Text(
                                    pair.subject.orEmpty(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                val meta = listOfNotNull(
                                    pair.kind?.takeIf { it.isNotBlank() },
                                    pair.teacher?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                Row {
                                    if (meta.isNotBlank()) {
                                        Text("$meta · ", style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    RoomLinkText(pair.room, pair.building, onOpenBuilding)
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = onSchedule) { Text("Открыть раздел") }
            }
            else -> Unit
        }
    }
}

@Composable
private fun DeadlinesWidget(
    widget: BoardWidgetInfo,
    item: BoardItem,
    tools: @Composable RowScope.() -> Unit
) {
    WidgetCard(widget, tools = tools) {
        SiteDemoData.deadlines.take(
            BoardModel.rowsFor(item.cols, item.rows).coerceAtMost(SiteDemoData.deadlines.size)
        )
            .forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                Text("${item.subject} · ${item.due} · ${item.source}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InboxWidget(
    widget: BoardWidgetInfo,
    item: BoardItem,
    tools: @Composable RowScope.() -> Unit
) {
    WidgetCard(widget, tools = tools) {
        SiteDemoData.inbox.take(
            BoardModel.rowsFor(item.cols, item.rows).coerceAtMost(SiteDemoData.inbox.size)
        )
            .forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small),
                verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (item.unread) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(
                                when (item.source) {
                                    "mail" -> R.drawable.ic_demo_mail
                                    "help" -> R.drawable.ic_demo_help
                                    else -> R.drawable.ic_demo_book
                                }
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (item.unread) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(item.who, style = MaterialTheme.typography.titleSmall)
                    Text(item.text, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(item.time, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MarksWidget(
    widget: BoardWidgetInfo,
    item: BoardItem,
    readAcademic: suspend (AcademicResource) -> AcademicState,
    tools: @Composable RowScope.() -> Unit,
    onAcademics: () -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    LaunchedEffect(attempt) { state = readAcademic(AcademicResource.GRADES) }
    val source = (state as? AcademicState.Grades)?.source
    WidgetCard(widget, badge = if (source == "mock") "демо" else null, tools = tools) {
        when (val current = state) {
            AcademicState.Loading -> Text("Загружаем…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            AcademicState.SignInRequired -> Unit
            is AcademicState.Failure -> AcademicFailure(current) { attempt++ }
            is AcademicState.Grades -> {
                val scored = current.rows.filter { row ->
                    row.score != null && row.maxScore != null && row.maxScore > 0 && row.score in 0..row.maxScore
                }
                if (scored.isEmpty()) {
                    Text("Оценок пока нет", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val average = Math.round(scored.map { percentOf(it.score!!, it.maxScore!!) }.average()).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$average%", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(8.dp))
                        Text("средний результат", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val limit = BoardModel.rowsFor(item.cols, item.rows)
                    scored.take(limit).forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val percent = percentOf(row.score!!, row.maxScore!!)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(row.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
                                Box(
                                    Modifier.fillMaxWidth().height(6.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth(percent / 100f).height(6.dp)
                                            .background(
                                                when {
                                                    percent >= 70 -> MaterialTheme.colorScheme.primary
                                                    percent >= 50 -> Color(0xFFB26A00)
                                                    else -> MaterialTheme.colorScheme.error
                                                },
                                                RoundedCornerShape(4.dp)
                                            )
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text("${row.score} / ${row.maxScore}", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                TextButton(onClick = onAcademics) { Text("Открыть раздел") }
            }
            else -> Unit
        }
    }
}

@Composable
private fun RoomLinkText(room: String?, building: String?, onOpenBuilding: (String) -> Unit) {
    val id = buildingIdFromRoom(room, building)
    val title = CAMPUS_BUILDINGS_3D.firstOrNull { it.id == id }?.title ?: building?.takeIf { it.isNotBlank() }
    val label = listOfNotNull(
        room?.takeIf { it.isNotBlank() }?.let { "ауд. $it" + (title?.let { t -> " ($t)" } ?: "") },
        if (room.isNullOrBlank()) title else null
    ).joinToString("")
    if (label.isBlank()) return
    Text(
        label,
        style = MaterialTheme.typography.bodySmall,
        color = if (id != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = if (id != null) Modifier.clickable { onOpenBuilding(id) } else Modifier
    )
}

private fun nowMinutes(): Int {
    val now = Calendar.getInstance()
    return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
}

@Composable
private fun AcademicFailure(failure: AcademicState.Failure, onRetry: () -> Unit) {
    Text(stringResource(failure.message), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error)
    if (failure.retry) {
        TextButton(onClick = onRetry) { Text("Повторить") }
    }
}

private fun todayWeekday(): String {
    val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return when (day) {
        Calendar.MONDAY -> "MONDAY"
        Calendar.TUESDAY -> "TUESDAY"
        Calendar.WEDNESDAY -> "WEDNESDAY"
        Calendar.THURSDAY -> "THURSDAY"
        Calendar.FRIDAY -> "FRIDAY"
        Calendar.SATURDAY -> "SATURDAY"
        else -> "SUNDAY"
    }
}

@Composable
private fun RequestsWidget(
    widget: BoardWidgetInfo,
    item: BoardItem,
    tools: @Composable RowScope.() -> Unit
) {
    WidgetCard(widget, tools = tools) {
        SiteDemoData.requests.take(
            BoardModel.rowsFor(item.cols, item.rows).coerceAtMost(SiteDemoData.requests.size)
        )
            .forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column {
                Text("№ ${item.number} · ${item.title}", style = MaterialTheme.typography.titleSmall)
                Text("${item.place} · ${item.status} · ${item.updated}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
