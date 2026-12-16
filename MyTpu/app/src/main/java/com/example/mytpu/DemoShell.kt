package com.example.mytpu

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.mytpu.ui.theme.DemoTheme

private enum class DemoTab(val label: Int, val icon: Int) {
    HOME(R.string.demo_home, R.drawable.ic_demo_home),
    SCHEDULE(R.string.schedule_title, R.drawable.ic_demo_calendar),
    SERVICES(R.string.demo_services, R.drawable.ic_demo_services),
    CHAT(R.string.chat_title, R.drawable.ic_demo_chat),
    PROFILE(R.string.profile_title, R.drawable.ic_demo_user)
}

@Composable
internal fun DemoShell(
    profile: UserProfile,
    viewModel: AuthViewModel,
    theme: DemoTheme,
    onTheme: (DemoTheme) -> Unit,
    openBrowser: (Uri) -> Boolean
) {
    var tab by rememberSaveable(profile.id) { mutableStateOf(DemoTab.HOME) }
    var academicOpen by rememberSaveable(profile.id) { mutableStateOf(false) }
    var scheduleQuery by remember(profile.id) { mutableStateOf("") }
    val closeSchedule = {
        viewModel.closeSchedule()
        scheduleQuery = ""
        tab = DemoTab.HOME
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            if (BuildConfig.DEBUG && academicOpen) {
                AcademicScreen(viewModel) { academicOpen = false }
            } else if (tab == DemoTab.SCHEDULE) {
                LaunchedEffect(Unit) { viewModel.discoverCalendar() }
                val calendar = viewModel.calendarState
                if (calendar != null) {
                    CalendarScreen(calendar, viewModel::selectCalendar, viewModel::closeCalendar)
                } else {
                    ScheduleScreen(
                        state = viewModel.scheduleState,
                        availability = viewModel.calendarAvailability,
                        query = scheduleQuery,
                        onQuery = { scheduleQuery = it },
                        onDiscover = viewModel::discoverCalendar,
                        onDemo = { viewModel.selectCalendar("day", null) },
                        onSearch = viewModel::searchSchedule,
                        onBack = closeSchedule,
                        openCalendar = { openBrowser(Uri.parse(it)) }
                    )
                }
            } else {
                when (tab) {
                    DemoTab.HOME -> HomeScreen(profile, { tab = DemoTab.SCHEDULE }, { tab = DemoTab.CHAT }, { academicOpen = true })
                    DemoTab.SERVICES -> ServicesScreen(
                        { tab = DemoTab.SCHEDULE }, { tab = DemoTab.PROFILE }, { tab = DemoTab.CHAT }, { academicOpen = true }
                    )
                    DemoTab.CHAT -> AssistantScreen(viewModel, openBrowser)
                    DemoTab.PROFILE -> ProfileScreen(profile, theme, onTheme, viewModel.isLoggingOut, viewModel.logoutError) {
                        viewModel.logout { openBrowser(it) }
                    }
                    DemoTab.SCHEDULE -> Unit
                }
            }
        }
        if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0, 0, 0, 0)) {
                DemoTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = item == tab,
                        onClick = {
                            if (tab == DemoTab.SCHEDULE && item != DemoTab.SCHEDULE) {
                                viewModel.closeCalendar()
                                viewModel.closeSchedule()
                                scheduleQuery = ""
                            }
                            academicOpen = false
                            tab = item
                        },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(stringResource(item.label), style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}
