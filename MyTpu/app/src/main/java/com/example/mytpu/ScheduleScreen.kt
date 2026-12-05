package com.example.mytpu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing

@Composable
internal fun ScheduleScreen(
    state: ScheduleState,
    availability: CalendarAvailability,
    query: String,
    onQuery: (String) -> Unit,
    onDiscover: () -> Unit,
    onDemo: () -> Unit,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    openCalendar: (String) -> Boolean
) {
    var browserError by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val submit = {
        browserError = false
        focus.clearFocus()
        onSearch(query)
    }

    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.schedule_back)) }
        Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineMedium)
        when (availability) {
            is CalendarAvailability.Enabled -> Button(onClick = onDemo) {
                Text(stringResource(R.string.calendar_open))
            }
            CalendarAvailability.Failed -> {
                Text(stringResource(R.string.calendar_discover_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onDiscover) { Text(stringResource(R.string.schedule_retry)) }
            }
            else -> Unit
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.schedule_query)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit() })
        )
        Button(onClick = submit) { Text(stringResource(R.string.schedule_search)) }
        if (browserError) {
            Text(stringResource(R.string.auth_browser_error), color = MaterialTheme.colorScheme.error)
        }
        when (state) {
            ScheduleState.Idle -> Unit
            ScheduleState.Loading -> Text(stringResource(R.string.schedule_loading))
            is ScheduleState.Error -> {
                Text(stringResource(state.message), color = MaterialTheme.colorScheme.error)
                state.retryQuery?.let { retry ->
                    TextButton(onClick = { onSearch(retry) }) { Text(stringResource(R.string.schedule_retry)) }
                }
            }
            is ScheduleState.Ready -> {
                val (total, items) = state.results
                if (items.isEmpty()) Text(stringResource(R.string.schedule_empty))
                if (total > items.size) Text(stringResource(R.string.schedule_summary, items.size, total))
                items.forEach { result ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(result.name, style = MaterialTheme.typography.titleMedium)
                            Text(result.kind)
                            result.hint?.takeIf { it.isNotBlank() }?.let { Text(it) }
                            result.calendarUrl()?.let { url ->
                                TextButton(onClick = { browserError = !openCalendar(url) }) {
                                    Text(stringResource(R.string.schedule_open_calendar))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
