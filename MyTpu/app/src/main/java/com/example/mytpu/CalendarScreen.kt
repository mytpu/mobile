package com.example.mytpu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun CalendarScreen(state: CalendarState, onSelect: (String, String?) -> Unit, onBack: () -> Unit) {
    val date = state.query.date ?: state.result?.selectedDate?.takeIf { !state.loading && state.error == null }
    val previous = date?.let { CalendarDates.shift(it, -7) }
    val next = date?.let { CalendarDates.shift(it, 7) }
    val monday = date?.let(CalendarDates::monday)

    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.calendar_close)) }
        Text(stringResource(R.string.calendar_group, state.query.group), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.calendar_demo), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSelect(state.query.view, previous) },
                enabled = previous != null && state.result?.minDate?.let { previous >= it } == true
            ) { Text(stringResource(R.string.calendar_previous)) }
            TextButton(onClick = { onSelect("day", null) }) { Text(stringResource(R.string.calendar_today)) }
            OutlinedButton(
                onClick = { onSelect(state.query.view, next) },
                enabled = next != null && state.result?.maxDate?.let { next <= it } == true
            ) { Text(stringResource(R.string.calendar_next)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.query.view == "day", onClick = { onSelect("day", date) },
                label = { Text(stringResource(R.string.calendar_day)) })
            FilterChip(selected = state.query.view == "week", onClick = { onSelect("week", date) },
                label = { Text(stringResource(R.string.calendar_week)) })
        }
        if (monday != null) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(7) { offset ->
                    val day = CalendarDates.shift(monday, offset)
                    val dayLabel = CalendarDates.label(day)
                    FilterChip(
                        selected = day == date,
                        onClick = { onSelect("day", day) },
                        label = { Text(CalendarDates.label(day, short = true)) },
                        modifier = Modifier.semantics { contentDescription = dayLabel }
                    )
                }
            }
        }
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
}

@Composable
private fun DayCard(day: CalendarDay) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
