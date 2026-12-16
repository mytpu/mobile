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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
internal fun HomeScreen(profile: UserProfile, onSchedule: () -> Unit, onAssistant: () -> Unit, onAcademic: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("board", Context.MODE_PRIVATE) }
    var hidden by remember { mutableStateOf(prefs.getStringSet("hidden", emptySet()) ?: emptySet()) }
    var configure by remember { mutableStateOf(false) }

    fun setHidden(id: String, hide: Boolean) {
        hidden = if (hide) hidden + id else hidden - id
        prefs.edit().putStringSet("hidden", hidden).apply()
    }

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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(date, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(greeting, profile.name), style = MaterialTheme.typography.headlineLarge)
            }
            DemoChip()
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Доска", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { configure = true }) {
                Text("Настроить доску")
            }
        }

        val visible = BOARD_WIDGETS.filter { it.id !in hidden }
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
                when (widget.id) {
                    "today" -> TodayWidget(widget)
                    "deadlines" -> DeadlinesWidget(widget)
                    "inbox" -> InboxWidget(widget)
                    "marks" -> MarksWidget(widget)
                    "requests" -> RequestsWidget(widget)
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
        if (BuildConfig.DEBUG) {
            TextButton(onClick = onAcademic) { Text(stringResource(R.string.academic_title)) }
        }
    }

    if (configure) {
        AlertDialog(
            onDismissRequest = { configure = false },
            title = { Text("Настроить доску") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BOARD_WIDGETS.forEach { widget ->
                        Row(
                            Modifier.fillMaxWidth().clickable { setHidden(widget.id, widget.id !in hidden) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = widget.id !in hidden,
                                onCheckedChange = { checked -> setHidden(widget.id, !checked) }
                            )
                            Column {
                                Text(widget.title, style = MaterialTheme.typography.titleSmall)
                                Text(widget.service, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { configure = false }) { Text("Готово") } },
            dismissButton = {
                TextButton(onClick = {
                    hidden = emptySet()
                    prefs.edit().putStringSet("hidden", emptySet()).apply()
                }) { Text("Сбросить") }
            }
        )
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
private fun WidgetCard(widget: BoardWidget, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(widget.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(widget.service, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun TodayWidget(widget: BoardWidget) {
    val pairs = remember { SiteDemoData.todayPairs() }
    WidgetCard(widget) {
        if (pairs.isEmpty()) {
            Text("Пар нет", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            pairs.take(4).forEach { pair ->
                Column {
                    Row {
                        Text("${pair.start} – ${pair.end}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(96.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pair.subject, style = MaterialTheme.typography.titleSmall)
                            val teacher = pair.teacher?.let { " · $it" } ?: ""
                            Text("${pair.kind} · ауд. ${pair.room} · корп. ${pair.building}$teacher",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun DeadlinesWidget(widget: BoardWidget) {
    WidgetCard(widget) {
        SiteDemoData.deadlines.take(3).forEachIndexed { index, item ->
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
private fun InboxWidget(widget: BoardWidget) {
    WidgetCard(widget) {
        SiteDemoData.inbox.take(3).forEachIndexed { index, item ->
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
private fun MarksWidget(widget: BoardWidget) {
    WidgetCard(widget) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("4,6", style = MaterialTheme.typography.headlineMedium)
            Text("средний балл", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp))
        }
        SiteDemoData.marks.take(3).forEach { mark ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(mark.subject, style = MaterialTheme.typography.titleSmall)
                    Text("${mark.form} · ${mark.whenText}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(mark.value.toString(), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun RequestsWidget(widget: BoardWidget) {
    WidgetCard(widget) {
        SiteDemoData.requests.take(3).forEachIndexed { index, item ->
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
