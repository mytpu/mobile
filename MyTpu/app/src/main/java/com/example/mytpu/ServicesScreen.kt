package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing

private data class ServicePreview(val title: String, val text: String, val prompt: String, val url: String? = null)

@Composable
internal fun ServicesScreen(
    onSchedule: () -> Unit,
    onProfile: () -> Unit,
    onAssistant: () -> Unit,
    onAcademic: () -> Unit,
    onAsk: (String) -> Unit,
    openUrl: (String) -> Boolean
) {
    var preview by remember { mutableStateOf<ServicePreview?>(null) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text("Сервисы", style = MaterialTheme.typography.headlineLarge)

        SectionTitle("Спросить помощника")
        DemoActions {
            SiteDemoData.quickActions.forEach { action ->
                DemoAction(
                    title = action.title,
                    subtitle = "Ответ придёт в диалоге",
                    icon = R.drawable.ic_demo_chat,
                    onClick = {
                        preview = ServicePreview(
                            title = action.title,
                            text = "Ответ придёт в диалоге: помощник найдёт пары, документы или статус заявки и даст ссылку на источник.",
                            prompt = action.prompt
                        )
                    }
                )
            }
        }

        SectionTitle("Все сервисы")
        SiteDemoData.services.forEach { service ->
            OutlinedCard(
                Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap),
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (service.gateway) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(serviceIcon(service.id)),
                                    contentDescription = null,
                                    tint = if (service.gateway) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(service.title, style = MaterialTheme.typography.titleMedium)
                            Text(service.subtitle, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (service.gateway) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                if (service.gateway) "через шлюз" else "только ссылка",
                                Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (service.gateway) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(Modifier.weight(1f))
                        TextButton(onClick = {
                            when (service.id) {
                                "rasp" -> onSchedule()
                                "docs" -> preview = ServicePreview(
                                    title = "Инструкции",
                                    text = "Помощник ищет по devdocs.tpu.ru и отвечает со ссылкой на источник — можно уточнять вопрос прямо в диалоге.",
                                    prompt = "Где найти инструкции для сотрудников ТПУ?",
                                    url = "https://devdocs.tpu.ru"
                                )
                                else -> openUrl(service.url)
                            }
                        }) {
                            Text(when (service.id) {
                                "rasp" -> "Открыть расписание"
                                "docs" -> "Показать инструкции"
                                else -> "Открыть сайт"
                            })
                        }
                    }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            TextButton(onClick = onAcademic) { Text(stringResource(R.string.academic_title)) }
        }
        TextButton(onClick = onProfile) { Text("Профиль и настройки") }
        TextButton(onClick = onAssistant) { Text("Открыть помощника") }
    }

    preview?.let { item ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(item.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
                    Text(item.text)
                    Text(item.prompt, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val prompt = item.prompt
                    preview = null
                    onAsk(prompt)
                }) { Text("Спросить помощника") }
            },
            dismissButton = {
                if (item.url != null) {
                    TextButton(onClick = { openUrl(item.url) }) { Text("Открыть сайт") }
                } else {
                    TextButton(onClick = { preview = null }) { Text("Закрыть") }
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun DemoActions(content: @Composable () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(4.dp)) { content() }
    }
}

@Composable
private fun DemoAction(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun serviceIcon(id: String): Int = when (id) {
    "lk" -> R.drawable.ic_demo_user
    "rasp" -> R.drawable.ic_demo_calendar
    "moodle" -> R.drawable.ic_demo_book
    "codelab" -> R.drawable.ic_demo_code
    "mail" -> R.drawable.ic_demo_mail
    "help" -> R.drawable.ic_demo_help
    "docs" -> R.drawable.ic_demo_docs
    else -> R.drawable.ic_demo_services
}
