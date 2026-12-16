package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
internal fun HomeScreen(profile: UserProfile, onSchedule: () -> Unit, onAssistant: () -> Unit, onAcademic: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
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
        val colors = MaterialTheme.colorScheme
        val light = colors.background.luminance() > 0.5f
        Surface(
            onClick = onSchedule, modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = if (light) colors.primary else colors.primaryContainer,
            contentColor = if (light) colors.onPrimary else colors.onPrimaryContainer
        ) {
            Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                Text(stringResource(R.string.demo_board), style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.schedule_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.demo_schedule_hint))
            }
        }
        if (BuildConfig.DEBUG) {
            DemoAction(R.drawable.ic_demo_calendar, R.string.academic_title, R.string.calendar_demo, onAcademic)
        }
        DemoAction(R.drawable.ic_demo_chat, R.string.chat_title, R.string.demo_assistant_hint, onAssistant)
    }
}

@Composable
internal fun ServicesScreen(
    onSchedule: () -> Unit, onProfile: () -> Unit, onAssistant: () -> Unit, onAcademic: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text(stringResource(R.string.demo_services), style = MaterialTheme.typography.headlineLarge)
        val services = listOf(
            Service(R.drawable.ic_demo_user, R.string.demo_personal_account, R.string.demo_profile_hint, onProfile),
            Service(R.drawable.ic_demo_calendar, R.string.schedule_title, R.string.demo_schedule_hint, onSchedule),
            Service(R.drawable.ic_demo_chat, R.string.chat_title, R.string.demo_assistant_hint, onAssistant)
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 350.dp && LocalDensity.current.fontScale <= 1.15f) {
                Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    services.forEach { service -> ServiceTile(service, Modifier.weight(1f)) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    services.forEach { service -> DemoAction(service.icon, service.name, service.hint, service.open) }
                }
            }
        }
        if (BuildConfig.DEBUG) {
            DemoAction(R.drawable.ic_demo_calendar, R.string.academic_title, R.string.calendar_demo, onAcademic)
        }
    }
}

private data class Service(val icon: Int, val name: Int, val hint: Int, val open: () -> Unit)

@Composable
private fun ServiceTile(service: Service, modifier: Modifier) {
    OutlinedCard(onClick = service.open, modifier = modifier,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(DemoSpacing.gap), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                Icon(painterResource(service.icon), null, Modifier.padding(DemoSpacing.small),
                    tint = MaterialTheme.colorScheme.primary)
            }
            Text(stringResource(service.name), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(service.hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DemoAction(icon: Int, title: Int, subtitle: Int, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(DemoSpacing.page),
            horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap), verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                Box(Modifier.padding(DemoSpacing.small)) {
                    Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_demo_chevron_right), null)
        }
    }
}
