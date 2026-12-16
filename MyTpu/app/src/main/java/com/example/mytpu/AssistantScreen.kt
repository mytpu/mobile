package com.example.mytpu

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing

@Composable
internal fun AssistantScreen(viewModel: AuthViewModel, openBrowser: (Uri) -> Boolean) {
    val scroll = rememberScrollState()
    val focus = LocalFocusManager.current
    val enabled = !viewModel.isMLProcessing && !viewModel.isLoggingOut
    val canSend = enabled && viewModel.mlUserInput.isNotBlank()
    val send = {
        if (canSend) {
            viewModel.sendToNeuralNetwork()
            focus.clearFocus()
        }
    }
    LaunchedEffect(viewModel.mlResponse, viewModel.chatError) {
        if (viewModel.mlResponse.isNotEmpty() || viewModel.chatError != null) scroll.scrollTo(scroll.maxValue)
    }

    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(DemoSpacing.page),
                horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_demo_chat), null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.chat_tpu), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(DemoSpacing.page),
            verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
        ) {
            if (viewModel.mlQuestion.isEmpty() && viewModel.mlResponse.isEmpty() && viewModel.chatError == null) {
                Text("Чем помочь?", style = MaterialTheme.typography.headlineMedium)
                Text("Спросите о расписании, документах или сервисах ТПУ — ответ придёт со ссылками на источники.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                SiteDemoData.quickActions.forEach { action ->
                    Surface(
                        onClick = {
                            viewModel.updateMLInput(action.prompt)
                            viewModel.sendToNeuralNetwork()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(action.title, Modifier.fillMaxWidth().padding(DemoSpacing.gap),
                            style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
            if (viewModel.mlQuestion.isNotEmpty()) {
                TextButton(onClick = viewModel::newConversation, modifier = Modifier.align(Alignment.End),
                    enabled = !viewModel.isLoggingOut) {
                    Text(stringResource(R.string.chat_new_dialog))
                }
            }
            if (viewModel.mlQuestion.isNotEmpty()) {
                Surface(
                    modifier = Modifier.align(Alignment.End).widthIn(max = 300.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(viewModel.mlQuestion, Modifier.padding(DemoSpacing.page))
                }
            }
            if (viewModel.mlResponse.isNotEmpty()) {
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                    Text(viewModel.mlResponse, Modifier.padding(DemoSpacing.page))
                }
            }
            if (viewModel.mlCards.isNotEmpty()) {
                viewModel.mlCards.forEach { card -> AssistantCardView(card, openBrowser) }
            }
            if (viewModel.mlSources.isNotEmpty()) {
                Text(stringResource(R.string.chat_sources), style = MaterialTheme.typography.titleSmall)
                viewModel.mlSources.forEach { source ->
                    source.safeUrl()?.let { link ->
                        Surface(
                            onClick = { openBrowser(Uri.parse(link)) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(painterResource(R.drawable.ic_demo_docs), null,
                                    Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(source.title.orEmpty(), Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall)
                                Text("→", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            if (viewModel.isMLProcessing) Text(viewModel.mlStatus ?: stringResource(R.string.chat_loading))
            viewModel.chatError?.let { error ->
                Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::retryChat, enabled = enabled) {
                    Text(stringResource(R.string.schedule_retry))
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = DemoSpacing.page, vertical = DemoSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = viewModel.mlUserInput, onValueChange = viewModel::updateMLInput,
                    modifier = Modifier.weight(1f), enabled = enabled,
                    placeholder = { Text(stringResource(R.string.chat_composer_hint)) },
                    shape = MaterialTheme.shapes.medium, maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() })
                )
                FilledIconButton(
                    onClick = send, enabled = canSend,
                    modifier = Modifier.sizeIn(minWidth = DemoSpacing.touch, minHeight = DemoSpacing.touch),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(painterResource(R.drawable.ic_demo_send), stringResource(R.string.chat_send))
                }
            }
        }
    }
}

@Composable
private fun AssistantCardView(card: AssistantCard, openBrowser: (Uri) -> Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(DemoSpacing.gap), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                if (card.items.isNotEmpty()) {
                    Text(card.items.size.toString(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(card.summary, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            card.items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        item.meta?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        item.excerpt?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                    if (item.url != null && item.url.startsWith("https://")) {
                        TextButton(onClick = { openBrowser(Uri.parse(item.url)) }) { Text("Открыть") }
                    }
                }
            }
            card.hint?.let {
                Text(it, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
