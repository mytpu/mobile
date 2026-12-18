package com.example.mytpu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.example.mytpu.ui.theme.DemoSpacing

@Composable
internal fun CalendarScreen(state: CalendarState, onSelect: (String, String?) -> Unit, onBack: () -> Unit) {
    val date = state.query.date ?: state.result?.selectedDate?.takeIf { !state.loading && state.error == null }
    val previous = date?.let { CalendarDates.shift(it, -7) }
    val next = date?.let { CalendarDates.shift(it, 7) }
    val monday = date?.let(CalendarDates::monday)
    var pickDate by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DemoSpacing.page)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.calendar_close)) }
        Text(stringResource(R.string.calendar_group, state.query.group), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.calendar_demo), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedIconButton(
                onClick = { onSelect(state.query.view, previous) },
                enabled = previous != null && state.result?.minDate?.let { previous >= it } == true
            ) { Icon(painterResource(R.drawable.ic_demo_chevron_left), stringResource(R.string.calendar_previous)) }
            TextButton(onClick = { onSelect("day", null) }) { Text(stringResource(R.string.calendar_today)) }
            OutlinedIconButton(
                onClick = { onSelect(state.query.view, next) },
                enabled = next != null && state.result?.maxDate?.let { next <= it } == true
            ) { Icon(painterResource(R.drawable.ic_demo_chevron_right), stringResource(R.string.calendar_next)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.query.view == "day", onClick = { onSelect("day", date) },
                label = { Text(stringResource(R.string.calendar_day)) })
            FilterChip(selected = state.query.view == "week", onClick = { onSelect("week", date) },
                label = { Text(stringResource(R.string.calendar_week)) })
            TextButton(onClick = { pickDate = true }, enabled = state.result != null) {
                Text("Выбрать дату")
            }
        }
        if (monday != null) CalendarDayPicker(monday, date) { onSelect("day", it) }
        when {
            state.loading -> Text(stringResource(R.string.calendar_loading))
            state.error != null -> {
                Text(stringResource(state.error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { onSelect(state.query.view, state.query.date) }) {
                    Text(stringResource(R.string.schedule_retry))
                }
            }
            else -> state.result?.days?.forEach { day -> DayCard(day) }
        }
    }
    if (pickDate) {
        val minDate = state.result?.minDate
        val maxDate = state.result?.maxDate
        val days = if (minDate != null && maxDate != null) {
            generateSequence(minDate) { current ->
                CalendarDates.shift(current, 1).takeIf { it <= maxDate }
            }.take(180).toList()
        } else emptyList()
        AlertDialog(
            onDismissRequest = { pickDate = false },
            title = { Text("Дата") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    days.forEach { day ->
                        TextButton(onClick = {
                            pickDate = false
                            onSelect("day", day)
                        }) {
                            Text(
                                CalendarDates.label(day) + if (day == date) " · выбрано" else "",
                                color = if (day == date) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickDate = false }) { Text("Закрыть") } }
        )
    }
}

@Composable
private fun CalendarDayPicker(monday: String, selected: String?, onSelect: (String) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gutter = 2.dp
        val columns = if (maxWidth >= DemoSpacing.touch * 7 + gutter * 6 && fontScale <= 1.15f) 7 else 4
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            (0..6).chunked(columns).forEach { offsets ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gutter)) {
                    offsets.forEach { offset ->
                        val day = CalendarDates.shift(monday, offset)
                        val active = day == selected
                        val label = CalendarDates.label(day)
                        Surface(
                            modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.small,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(
                                Modifier.sizeIn(minHeight = DemoSpacing.touch).semantics { contentDescription = label }
                                    .selectable(active, role = Role.RadioButton) { onSelect(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(CalendarDates.label(day, short = true), textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(day: CalendarDay) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            Text(CalendarDates.label(day.date), style = MaterialTheme.typography.titleMedium)
            if (day.lessons.isEmpty()) Text(stringResource(R.string.calendar_empty))
            day.lessons.forEach { lesson ->
                Text(stringResource(R.string.calendar_time, lesson.start, lesson.end), style = MaterialTheme.typography.labelMedium)
                Text(lesson.subject, style = MaterialTheme.typography.titleSmall)
                val location = lesson.room?.let { stringResource(R.string.calendar_room, it) }
                val details = listOfNotNull(lesson.kind, lesson.teacher, lesson.building, location)
                if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
