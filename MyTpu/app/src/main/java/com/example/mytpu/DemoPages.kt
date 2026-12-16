package com.example.mytpu

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class BoardWidget(val id: String, val title: String, val service: String)

private val BOARD_WIDGETS = listOf(
    BoardWidget("today", "Сегодня", "Расписание"),
    BoardWidget("deadlines", "Дедлайны", "Moodle"),
    BoardWidget("inbox", "Почта и курсы", "Почта"),
    BoardWidget("marks", "Оценки", "Личный кабинет"),
    BoardWidget("requests", "Заявки", "help.tpu.ru"),
)

@Composable
internal fun HomeScreen(
    profile: UserProfile,
    onSchedule: () -> Unit,
    onAssistant: () -> Unit,
    readAcademic: suspend (AcademicResource) -> AcademicState
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("board", Context.MODE_PRIVATE) }
    var hidden by remember { mutableStateOf(prefs.getStringSet("hidden", emptySet()) ?: emptySet()) }
    var order by remember {
        mutableStateOf(
            prefs.getString("order", null)?.split(",")?.filter { it in BOARD_WIDGETS.map { w -> w.id } }
                ?.takeIf { it.isNotEmpty() } ?: BOARD_WIDGETS.map { it.id }
        )
    }
    var sizes by remember {
        mutableStateOf(
            (prefs.getString("sizes", null)?.split(";")?.mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }?.toMap()) ?: emptyMap<String, String>()
        )
    }
    var configure by remember { mutableStateOf(false) }

    fun defaultSize(id: String) = if (id == "today") "L" else "M"

    fun setHidden(id: String, hide: Boolean) {
        hidden = if (hide) hidden + id else hidden - id
        prefs.edit().putStringSet("hidden", hidden).apply()
    }

    fun move(id: String, direction: Int) {
        val index = order.indexOf(id)
        val target = index + direction
        if (index < 0 || target !in order.indices) return
        order = order.toMutableList().also {
            val saved = it[index]
            it[index] = it[target]
            it[target] = saved
        }
        prefs.edit().putString("order", order.joinToString(",")).apply()
    }

    fun setSize(id: String, size: String) {
        sizes = sizes + (id to size)
        prefs.edit().putString("sizes", sizes.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
    }

    val orderedWidgets = order.mapNotNull { id -> BOARD_WIDGETS.firstOrNull { it.id == id } }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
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

        val visible = orderedWidgets.filter { it.id !in hidden }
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
            visible.forEach { widget ->
                val size = sizes[widget.id] ?: defaultSize(widget.id)
                val onSize = { newSize: String -> setSize(widget.id, newSize) }
                when (widget.id) {
                    "today" -> TodayWidget(widget, size, readAcademic, onSize)
                    "deadlines" -> DeadlinesWidget(widget, size, onSize)
                    "inbox" -> InboxWidget(widget, size, onSize)
                    "marks" -> MarksWidget(widget, size, readAcademic, onSize)
                    "requests" -> RequestsWidget(widget, size, onSize)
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
                    hidden = emptySet()
                    order = BOARD_WIDGETS.map { it.id }
                    sizes = emptyMap<String, String>()
                    prefs.edit().putStringSet("hidden", emptySet())
                        .putString("order", order.joinToString(","))
                        .putString("sizes", "").apply()
                })
                AppDialogPrimaryButton("Готово", onClick = { configure = false })
            }
        ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Отметьте виджеты, которые показывать на доске. Размер каждого виджета — под его карточкой.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    orderedWidgets.forEachIndexed { index, widget ->
                        Column {
                            Row(
                                Modifier.fillMaxWidth().clickable { setHidden(widget.id, widget.id !in hidden) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = widget.id !in hidden,
                                    onCheckedChange = { checked -> setHidden(widget.id, !checked) }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(widget.title, style = MaterialTheme.typography.titleSmall)
                                    Text(widget.service, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { move(widget.id, -1) }, enabled = index > 0) { Text("↑") }
                                TextButton(onClick = { move(widget.id, 1) },
                                    enabled = index < orderedWidgets.size - 1) { Text("↓") }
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
    widget: BoardWidget,
    badge: String? = null,
    size: String? = null,
    onSize: ((String) -> Unit)? = null,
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
            }
            content()
            if (size != null && onSize != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Размер", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf("S", "M", "L").forEach { option ->
                        Surface(
                            onClick = { onSize(option) },
                            shape = MaterialTheme.shapes.small,
                            color = if (option == size) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (option == size) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                option,
                                Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (option == size) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayWidget(
    widget: BoardWidget,
    size: String,
    readAcademic: suspend (AcademicResource) -> AcademicState,
    onSize: (String) -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    LaunchedEffect(attempt) { state = readAcademic(AcademicResource.SCHEDULE) }
    val source = (state as? AcademicState.Schedule)?.source
    WidgetCard(widget, badge = if (source == "mock") "демо" else null, size = size, onSize = onSize) {
        when (val current = state) {
            AcademicState.Loading -> Text("Загружаем…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            AcademicState.SignInRequired -> Unit
            is AcademicState.Failure -> AcademicFailure(current) { attempt++ }
            is AcademicState.Schedule -> {
                val weekday = todayWeekday()
                val rows = current.rows.filter { it.dayOfWeek == weekday }.sortedBy { it.start ?: "" }
                if (rows.isEmpty()) {
                    Text("Сегодня пар нет", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    rows.take(when (size) { "S" -> 2; "M" -> 4; else -> 6 }).forEachIndexed { index, lesson ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column {
                            Text(lesson.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
                            val room = lesson.room?.let { " · ауд. $it" } ?: ""
                            Text(
                                "${lesson.start.orEmpty()}–${lesson.end.orEmpty()}$room",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun DeadlinesWidget(widget: BoardWidget, size: String, onSize: (String) -> Unit) {
    WidgetCard(widget, size = size, onSize = onSize) {
        SiteDemoData.deadlines.take(when (size) { "S" -> 1; "M" -> 3; else -> SiteDemoData.deadlines.size })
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
private fun InboxWidget(widget: BoardWidget, size: String, onSize: (String) -> Unit) {
    WidgetCard(widget, size = size, onSize = onSize) {
        SiteDemoData.inbox.take(when (size) { "S" -> 1; "M" -> 3; else -> SiteDemoData.inbox.size })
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
    widget: BoardWidget,
    size: String,
    readAcademic: suspend (AcademicResource) -> AcademicState,
    onSize: (String) -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    LaunchedEffect(attempt) { state = readAcademic(AcademicResource.GRADES) }
    val source = (state as? AcademicState.Grades)?.source
    WidgetCard(widget, badge = if (source == "mock") "демо" else null, size = size, onSize = onSize) {
        when (val current = state) {
            AcademicState.Loading -> Text("Загружаем…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            AcademicState.SignInRequired -> Unit
            is AcademicState.Failure -> AcademicFailure(current) { attempt++ }
            is AcademicState.Grades -> {
                val rows = current.rows
                if (rows.isEmpty()) {
                    Text("Оценок пока нет", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val percent = rows.mapNotNull { row ->
                        val max = row.maxScore
                        val score = row.score
                        if (max != null && max > 0 && score != null) score * 100 / max else null
                    }
                    val average = if (percent.isEmpty()) 0 else percent.sum() / percent.size
                    Text("$average%", style = MaterialTheme.typography.headlineMedium)
                    Text("средний результат", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rows.take(when (size) { "S" -> 1; "M" -> 3; else -> 6 }).forEach { row ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row.subject.orEmpty(), style = MaterialTheme.typography.titleSmall)
                                Text("${row.score ?: "—"} / ${row.maxScore ?: "—"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${row.score ?: "—"}", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            else -> Unit
        }
    }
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
private fun RequestsWidget(widget: BoardWidget, size: String, onSize: (String) -> Unit) {
    WidgetCard(widget, size = size, onSize = onSize) {
        SiteDemoData.requests.take(when (size) { "S" -> 1; "M" -> 3; else -> SiteDemoData.requests.size })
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
