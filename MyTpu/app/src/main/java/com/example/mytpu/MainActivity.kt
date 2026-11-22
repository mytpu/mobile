package com.example.mytpu

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.MyTpuTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        acceptReturn(intent)
        setContent {
            MyTpuTheme {
                when (val state = viewModel.uiState) {
                    UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.SignIn -> LoginScreen(state.error) {
                        if (!openBrowser(viewModel.loginUrl())) viewModel.browserUnavailable()
                    }
                    is UiState.SignedIn -> SignedInScreen(state.profile, viewModel, ::openBrowser)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        acceptReturn(intent)
    }

    private fun acceptReturn(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) intent.data?.let(viewModel::finishLogin)
        intent.data = null
    }

    private fun openBrowser(uri: Uri): Boolean {
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

@Composable
private fun SignedInScreen(profile: UserProfile, viewModel: AuthViewModel, openBrowser: (Uri) -> Boolean) {
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    if (showSchedule) {
        LaunchedEffect(Unit) { viewModel.discoverCalendar() }
        val calendar = viewModel.calendarState
        if (calendar != null) {
            CalendarScreen(calendar, viewModel::selectCalendar, viewModel::closeCalendar)
        } else {
            ScheduleScreen(
                state = viewModel.scheduleState,
                availability = viewModel.calendarAvailability,
                onDiscover = viewModel::discoverCalendar,
                onDemo = { viewModel.selectCalendar("day", null) },
                onSearch = viewModel::searchSchedule,
                onBack = {
                    viewModel.closeSchedule()
                    showSchedule = false
                },
                openCalendar = { openBrowser(Uri.parse(it)) }
            )
        }
    } else {
        MainScreen(profile, viewModel, onSchedule = { showSchedule = true }) {
            viewModel.logout { openBrowser(it) }
        }
    }
}

@Composable
private fun MainScreen(profile: UserProfile, viewModel: AuthViewModel, onSchedule: () -> Unit, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                if (profile.email.isNotBlank()) Text(profile.email)
            }
        }
        Button(onClick = onLogout, enabled = !viewModel.isLoggingOut) {
            Text(stringResource(R.string.auth_logout))
        }
        if (viewModel.logoutError) {
            Text(stringResource(R.string.auth_logout_error), color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = onSchedule, enabled = !viewModel.isLoggingOut) {
            Text(stringResource(R.string.schedule_title))
        }

        HorizontalDivider()
        Text(stringResource(R.string.chat_title), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = viewModel.mlUserInput,
            onValueChange = viewModel::updateMLInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.chat_placeholder)) },
            enabled = !viewModel.isMLProcessing && !viewModel.isLoggingOut
        )
        Button(
            onClick = viewModel::sendToNeuralNetwork,
            enabled = !viewModel.isMLProcessing && !viewModel.isLoggingOut && viewModel.mlUserInput.isNotBlank()
        ) {
            Text(stringResource(if (viewModel.isMLProcessing) R.string.chat_loading else R.string.chat_send))
        }
        viewModel.chatError?.let { error ->
            Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        }
        if (viewModel.mlResponse.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(viewModel.mlResponse, modifier = Modifier.padding(16.dp))
            }
        }
    }
}
