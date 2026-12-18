package com.example.mytpu

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.example.mytpu.ui.theme.DemoTheme

private enum class DemoTab(val label: Int, val icon: Int) {
    HOME(R.string.demo_home, R.drawable.ic_demo_home),
    SCHEDULE(R.string.schedule_title, R.drawable.ic_demo_calendar),
    STUDY(R.string.study_title, R.drawable.ic_demo_docs),
    CAMPUS(R.string.campus_title, R.drawable.ic_demo_map),
    SERVICES(R.string.demo_services, R.drawable.ic_demo_services),
    CHAT(R.string.chat_title, R.drawable.ic_demo_chat)
}

private val BOTTOM_TABS = listOf(
    DemoTab.HOME, DemoTab.SCHEDULE, DemoTab.STUDY, DemoTab.CAMPUS, DemoTab.SERVICES
)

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
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var readIds by remember { mutableStateOf(setOf<String>()) }
    var onlyUnread by remember { mutableStateOf(false) }
    var campusFocusId by remember { mutableStateOf<String?>(null) }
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
            ShellTopBar(profile, theme, onTheme, unreadCount, { searchOpen = true }, { notificationsOpen = true }) {
                profileOpen = !profileOpen
            }
            val showAssistantBall = tab != DemoTab.CHAT
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
            Box(Modifier.fillMaxSize()) {
            if (profileOpen) {
                ProfileScreen(
                    profile, theme, onTheme, viewModel.isLoggingOut, viewModel.logoutError,
                    { viewModel.logout { openBrowser(it) } },
                    onBack = { profileOpen = false }
                )
            } else if (tab == DemoTab.SCHEDULE) {
                ScheduleScreen(
                    viewModel = viewModel,
                    onOpenBuilding = { id ->
                        campusFocusId = id
                        tab = DemoTab.CAMPUS
                    },
                    openUrl = { openBrowser(Uri.parse(it)) },
                    onAsk = { prompt ->
                        viewModel.updateMLInput(prompt)
                        tab = DemoTab.CHAT
                    }
                )
            } else {
                when (tab) {
                    DemoTab.HOME -> HomeScreen(
                        profile, { tab = DemoTab.SCHEDULE }, { tab = DemoTab.CHAT },
                        { tab = DemoTab.STUDY },
                        { id ->
                            campusFocusId = id
                            tab = DemoTab.CAMPUS
                        },
                        { resource -> viewModel.readAcademic(resource) }
                    )
                    DemoTab.STUDY -> AcademicsScreen { resource -> viewModel.readAcademic(resource) }
                    DemoTab.CAMPUS -> CampusScreen(
                        openUrl = { openBrowser(Uri.parse(it)) },
                        focusId = campusFocusId,
                        onFocusConsumed = { campusFocusId = null }
                    )
                    DemoTab.SERVICES -> ServicesScreen(
                        onSchedule = { tab = DemoTab.SCHEDULE },
                        onProfile = { profileOpen = true },
                        onAssistant = { tab = DemoTab.CHAT },
                        onAcademic = { tab = DemoTab.STUDY },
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
            if (showAssistantBall) {
                Surface(
                    onClick = {
                        if (tab == DemoTab.SCHEDULE) closeSchedule()
                        profileOpen = false
                        tab = DemoTab.CHAT
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 10.dp).size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_demo_chat), contentDescription = "Помощник")
                    }
                }
            }
            }
            if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    BOTTOM_TABS.forEach { item ->
                        NavigationBarItem(
                            selected = item == tab && !profileOpen,
                            onClick = {
                                if (tab == DemoTab.SCHEDULE && item != DemoTab.SCHEDULE) {
                                    viewModel.closeCalendar()
                                    viewModel.closeSchedule()
                                    scheduleQuery = ""
                                }
                                profileOpen = false
                                tab = item
                            },
                            icon = { Icon(painterResource(item.icon), contentDescription = null) },
                            label = {
                                Text(
                                    stringResource(item.label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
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
        val unread = SiteDemoData.notifications.filter { it.unread && it.id !in readIds }
        val visible = if (onlyUnread) unread else SiteDemoData.notifications
        AppDialog(title = "Уведомления", onDismiss = { notificationsOpen = false }, side = true) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onlyUnread = !onlyUnread }) {
                    Text(
                        "Только новые" + if (unread.isNotEmpty()) " · ${unread.size}" else "",
                        color = if (onlyUnread) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { readIds = SiteDemoData.notifications.map { it.id }.toSet() },
                    enabled = unread.isNotEmpty()
                ) { Text("Прочитать все") }
            }
            visible.forEach { item ->
                val isUnread = item.unread && item.id !in readIds
                Surface(
                    onClick = { readIds = readIds + item.id },
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = if (isUnread) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ) {
                    Row(Modifier.padding(12.dp)) {
                        Surface(
                            modifier = Modifier.padding(end = 12.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp),
                            color = if (isUnread) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                item.service.take(1).uppercase(),
                                Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isUnread) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f))
                                Text(item.time, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(item.text, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                when (item.service) {
                                    "moodle" -> "LMS"
                                    "mail" -> "Почта"
                                    "help" -> "Заявки"
                                    "rasp" -> "Расписание"
                                    else -> "Сервис"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Text("Уведомления собираются из сервисов ТПУ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (searchOpen) {
        AppDialog(
            title = "Поиск",
            onDismiss = { searchOpen = false },
            actions = {
                AppDialogSecondaryButton("Закрыть", onClick = { searchOpen = false })
            }
        ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Что найти?") },
                        singleLine = true
                    )
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) {
                        Text("Сервисы, подсказки помощника и корпуса кампуса — как быстрый поиск на сайте.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        SiteDemoData.services
                            .filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
                            .forEach { service ->
                                TextButton(onClick = {
                                    searchOpen = false
                                    if (service.id == "rasp") tab = DemoTab.SCHEDULE
                                    else openBrowser(Uri.parse(service.url))
                                }) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(service.title, style = MaterialTheme.typography.titleSmall)
                                        Text(service.subtitle, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        SiteDemoData.quickActions
                            .filter { it.title.lowercase().contains(q) || it.prompt.lowercase().contains(q) }
                            .forEach { action ->
                                TextButton(onClick = {
                                    searchOpen = false
                                    viewModel.updateMLInput(action.prompt)
                                    tab = DemoTab.CHAT
                                }) { Text(action.title) }
                            }
                        SiteDemoData.buildings
                            .filter { it.title.lowercase().contains(q) || it.address.lowercase().contains(q) }
                            .take(5)
                            .forEach { building ->
                                TextButton(onClick = {
                                    searchOpen = false
                                    tab = DemoTab.CAMPUS
                                }) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(building.title, style = MaterialTheme.typography.titleSmall)
                                        Text(building.address, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                    }
                }
        }
    }
}

@Composable
private fun ShellTopBar(
    profile: UserProfile,
    theme: DemoTheme,
    onTheme: (DemoTheme) -> Unit,
    unreadCount: Int,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(24.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    onTheme(if (theme == DemoTheme.LIGHT) DemoTheme.GRAPHITE else DemoTheme.LIGHT)
                }) {
                    Icon(painterResource(R.drawable.ic_demo_theme), contentDescription = "Сменить тему")
                }
                IconButton(onClick = onSearch) {
                    Icon(painterResource(R.drawable.ic_demo_search), contentDescription = "Поиск")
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
                ProfileAvatar(
                    profile = profile,
                    shape = CircleShape,
                    textStyle = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.size(32.dp).clickable(onClick = onAvatar),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
