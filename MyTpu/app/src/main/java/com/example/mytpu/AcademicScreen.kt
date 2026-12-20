package com.example.mytpu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.mytpu.ui.theme.DemoSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AcademicScreen(viewModel: AuthViewModel, onBack: () -> Unit) {
    var resource by rememberSaveable { mutableStateOf(AcademicResource.SCHEDULE) }
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.schedule_back)) }
        Text(stringResource(R.string.academic_title), style = MaterialTheme.typography.headlineMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            AcademicResource.entries.forEach { option ->
                FilterChip(
                    selected = resource == option,
                    onClick = { resource = option },
                    label = { Text(stringResource(option.title)) }
                )
            }
        }
        key(resource) { AcademicSection(resource, viewModel::readAcademic) }
    }
}

@Composable
private fun AcademicSection(resource: AcademicResource, load: suspend (AcademicResource) -> AcademicState) {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }
    LaunchedEffect(attempt) { state = load(resource) }
    val demo = when (val result = state) {
        is AcademicState.Schedule -> result.demo
        is AcademicState.Attendance -> result.demo
        is AcademicState.Grades -> result.demo
        else -> false
    }
    if (demo) Text(stringResource(R.string.calendar_demo), style = MaterialTheme.typography.labelLarge)
    when (val result = state) {
        AcademicState.Loading -> Text(stringResource(R.string.academic_loading))
        AcademicState.SignInRequired -> Unit
        is AcademicState.Failure -> {
            Text(stringResource(result.message), color = MaterialTheme.colorScheme.error)
            if (result.retry) TextButton(onClick = {
                state = AcademicState.Loading
                attempt++
            }) {
                Text(stringResource(R.string.schedule_retry))
            }
        }
        is AcademicState.Schedule -> AcademicList(result.rows) { lesson ->
            val weekday = AcademicWeekday.from(lesson.dayOfWeek)?.let { stringResource(it.label) }
            val time = if (lesson.start != null && lesson.end != null) {
                stringResource(R.string.calendar_time, lesson.start, lesson.end)
            } else null
            val room = lesson.room?.takeIf(String::isNotBlank)?.let { stringResource(R.string.calendar_room, it) }
            AcademicRow(lesson.subject, weekday, time, room)
        }
        is AcademicState.Attendance -> AcademicList(result.rows) { record ->
            val status = when (record.status) {
                "present" -> stringResource(R.string.academic_present)
                "absent" -> stringResource(R.string.academic_absent)
                else -> null
            }
            AcademicRow(record.subject, record.date, status)
        }
        is AcademicState.Grades -> AcademicList(result.rows) { grade ->
            val score = if (grade.score != null && grade.maxScore != null) {
                stringResource(R.string.academic_score, grade.score, grade.maxScore)
            } else null
            AcademicRow(grade.subject, score)
        }
    }
}

@Composable
private fun <T> AcademicList(rows: List<T>, display: @Composable (T) -> Unit) {
    if (rows.isEmpty()) {
        Text(stringResource(R.string.academic_empty))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
        items(rows) { display(it) }
    }
}

@Composable
private fun AcademicRow(subject: String?, vararg details: String?) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            Text(subject.orEmpty(), style = MaterialTheme.typography.titleMedium)
            val summary = details.filterNotNull().joinToString(" · ")
            if (summary.isNotBlank()) Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
