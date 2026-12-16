package com.example.mytpu

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.example.mytpu.ui.theme.DemoTheme

private enum class DemoTab(val label: Int, val icon: Int) {
    HOME(R.string.demo_home, R.drawable.ic_demo_home),
    SCHEDULE(R.string.schedule_title, R.drawable.ic_demo_calendar),
    CAMPUS(R.string.campus_title, R.drawable.ic_demo_map),
    SERVICES(R.string.demo_services, R.drawable.ic_demo_services),
    CHAT(R.string.chat_title, R.drawable.ic_demo_chat)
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
    var profileOpen by rememberSaveable(profile.id) { mutableStateOf(false) }
    var notificationsOpen by remember { mutableStateOf(false) }
    var readIds by remember { mutableStateOf(setOf<String>()) }
    var academicOpen by rememberSaveable(profile.id) { mutableStateOf(false) }
    var scheduleQuery by remember(profile.id) { mutableStateOf("") }
    val closeSchedule = {
        viewModel.closeSchedule()
        scheduleQuery = ""
        tab = DemoTab.HOME
    }

    Box(Modifier.fillMaxSize()) {
        PaperBackdrop(Modifier.matchParentSize())
        Column(Modifier.fillMaxSize()) {
            val unreadCount = SiteDemoData.notifications.count { it.unread && it.id !in readIds }
            ShellTopBar(profile, theme, onTheme, unreadCount, { notificationsOpen = true }) { profileOpen = !profileOpen }
            Box(Modifier.weight(1f)) {
            if (profileOpen) {
                ProfileScreen(
                    profile, theme, onTheme, viewModel.isLoggingOut, viewModel.logoutError,
                    { viewModel.logout { openBrowser(it) } },
                    onBack = { profileOpen = false }
                )
            } else if (BuildConfig.DEBUG && academicOpen) {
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
                    DemoTab.HOME -> HomeScreen(
                        profile, { tab = DemoTab.SCHEDULE }, { tab = DemoTab.CHAT }, { academicOpen = true }
                    )
                    DemoTab.CAMPUS -> CampusScreen { openBrowser(Uri.parse(it)) }
                    DemoTab.SERVICES -> ServicesScreen(
                        onSchedule = { tab = DemoTab.SCHEDULE },
                        onProfile = { profileOpen = true },
                        onAssistant = { tab = DemoTab.CHAT },
                        onAcademic = { academicOpen = true },
                        onAsk = { prompt ->
                            viewModel.updateMLInput(prompt)
                            tab = DemoTab.CHAT
                        },
                        openUrl = { openBrowser(Uri.parse(it)) }
                    )
                    DemoTab.CHAT -> AssistantScreen(viewModel, openBrowser)
                    DemoTab.SCHEDULE -> Unit
                }
            }
            }
            if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    DemoTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = item == tab && !profileOpen,
                            onClick = {
                                if (tab == DemoTab.SCHEDULE && item != DemoTab.SCHEDULE) {
                                    viewModel.closeCalendar()
                                    viewModel.closeSchedule()
                                    scheduleQuery = ""
                                }
                                academicOpen = false
                                profileOpen = false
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
    if (notificationsOpen) {
        AlertDialog(
            onDismissRequest = { notificationsOpen = false },
            title = { Text("Уведомления") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SiteDemoData.notifications.forEach { item ->
                        val unread = item.unread && item.id !in readIds
                        OutlinedCard(
                            Modifier.fillMaxWidth().clickable { readIds = readIds + item.id },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (unread) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f))
                                    Text(item.time, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(item.text, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { readIds = SiteDemoData.notifications.map { it.id }.toSet() }) {
                    Text("Прочитать все")
                }
            },
            dismissButton = { TextButton(onClick = { notificationsOpen = false }) { Text("Закрыть") } }
        )
    }
}

@Composable
private fun ShellTopBar(
    profile: UserProfile,
    theme: DemoTheme,
    onTheme: (DemoTheme) -> Unit,
    unreadCount: Int,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(24.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    onTheme(if (theme == DemoTheme.LIGHT) DemoTheme.GRAPHITE else DemoTheme.LIGHT)
                }) {
                    Text(if (theme == DemoTheme.LIGHT) "Графит" else "Светлая")
                }
                TextButton(onClick = onNotifications) {
                    BadgedBox(badge = {
                        if (unreadCount > 0) {
                            Badge { Text(unreadCount.toString()) }
                        }
                    }) {
                        Icon(painterResource(R.drawable.ic_demo_bell), contentDescription = "Уведомления")
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(32.dp).clickable(onClick = onAvatar)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            profile.name.split(' ').filter(String::isNotBlank).take(2)
                                .joinToString("") { it.take(1).uppercase() },
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
