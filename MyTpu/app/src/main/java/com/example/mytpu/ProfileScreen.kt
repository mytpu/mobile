package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import com.example.mytpu.ui.theme.DemoTheme
import com.example.mytpu.ui.theme.GraphitePalette
import com.example.mytpu.ui.theme.LightPalette

@Composable
internal fun ProfileScreen(
    profile: UserProfile,
    theme: DemoTheme,
    onTheme: (DemoTheme) -> Unit,
    loggingOut: Boolean,
    logoutError: Boolean,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    var confirmExit by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Назад") }
            Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineLarge)
        }
        OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(
                Modifier.fillMaxWidth().padding(DemoSpacing.page),
                horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap), verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(52.dp), shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val initials = profile.name.split(' ').filter(String::isNotBlank).take(2)
                            .joinToString("") { it.take(1).uppercase() }
                        Text(initials, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.demo_signed_in), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (profile.email.isNotBlank()) {
                        Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)) {
                Text(stringResource(R.string.theme_heading), style = MaterialTheme.typography.titleMedium)
                Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    DemoTheme.entries.forEach { option ->
                        ThemeTile(option, theme == option, Modifier.weight(1f)) { onTheme(option) }
                    }
                }
            }
        }
        Text("Приложения с доступом", style = MaterialTheme.typography.titleMedium)
        SiteDemoData.accessApps.forEach { app ->
            OutlinedCard(Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(
                    Modifier.fillMaxWidth().padding(DemoSpacing.page),
                    horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_demo_docs), contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(app.title, style = MaterialTheme.typography.titleSmall)
                        Text(app.scope, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = when (app.status) {
                            "подключено" -> MaterialTheme.colorScheme.primaryContainer
                            "по запросу" -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(app.status, Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (app.status == "подключено") MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text("Сессия", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { confirmExit = true }, enabled = !loggingOut, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.auth_logout))
        }
        if (logoutError) Text(stringResource(R.string.auth_logout_error), color = MaterialTheme.colorScheme.error)
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { if (!loggingOut) confirmExit = false },
            title = { Text("Выход") },
            text = { Text("Завершить текущую сессию?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    onLogout()
                }, enabled = !loggingOut) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { if (!loggingOut) confirmExit = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun ThemeTile(theme: DemoTheme, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val preview = when (theme) {
        DemoTheme.LIGHT -> LightPalette
        DemoTheme.GRAPHITE -> GraphitePalette
    }
    Surface(
        modifier = modifier, shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick).padding(DemoSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)
        ) {
            Surface(color = preview.background, shape = MaterialTheme.shapes.small) {
                Column(Modifier.fillMaxWidth().height(54.dp).padding(DemoSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    Surface(Modifier.fillMaxWidth().height(10.dp), color = preview.primary,
                        shape = MaterialTheme.shapes.small) {}
                    Surface(Modifier.fillMaxWidth().height(14.dp), color = preview.surface,
                        shape = MaterialTheme.shapes.small) {}
                }
            }
            Text(stringResource(theme.label), style = MaterialTheme.typography.labelMedium)
            Text(
                stringResource(if (theme == DemoTheme.LIGHT) R.string.theme_light_hint else R.string.theme_graphite_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
