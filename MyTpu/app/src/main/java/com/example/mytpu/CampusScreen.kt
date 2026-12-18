package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.mytpu.ui.theme.DemoSpacing

private val CAMPUS_FILTERS = listOf(
    "all" to "Всё", "study" to "Учебные корпуса", "dorm" to "Общежития", "infra" to "Спорт и инфраструктура"
)

@Composable
internal fun CampusScreen(
    openUrl: (String) -> Boolean,
    focusId: String? = null,
    onFocusConsumed: () -> Unit = {}
) {
    var filter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var routeFrom by remember { mutableStateOf<String?>(null) }
    var routeTo by remember { mutableStateOf<String?>(null) }
    var mapView by remember { mutableStateOf<CampusGLView?>(null) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptics = LocalHapticFeedback.current
    val needle = query.trim().lowercase()
    val visible = remember(filter, needle) {
        CAMPUS_BUILDINGS_3D
            .filter { (filter == "all" || it.kind == filter) && (needle.isEmpty() || it.title.lowercase().contains(needle)) }
            .sortedBy { it.title }
    }

    val selected = buildingById(selectedId)
    val from = buildingById(routeFrom)
    val to = buildingById(routeTo)
    val routeUrl = if (routeFrom != null && routeTo != null) routeBetween(routeFrom, routeTo) else null
    val tgisRoute = if (routeFrom != null && routeTo != null) twoGisRouteBetween(routeFrom, routeTo) else null

    fun select(id: String?) {
        selectedId = id
        if (id == null) {
            routeFrom = null
            routeTo = null
        }
    }

    fun pick(id: String?) {
        if (id == null) {
            select(null)
        } else {
            routeFrom = null
            routeTo = null
            selectedId = id
        }
    }

    fun pickLong(id: String?) {
        if (id == null) return
        val current = selectedId
        if (current != null && current != id) {
            routeFrom = current
            routeTo = id
            selectedId = id
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            selectedId = id
        }
    }

    LaunchedEffect(focusId) {
        if (!focusId.isNullOrBlank()) {
            selectedId = focusId
            onFocusConsumed()
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text("Кампус", style = MaterialTheme.typography.headlineLarge)
        Text("3D-карта корпусов ТПУ и маршруты", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Корпус или общежитие") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_demo_search), contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CAMPUS_FILTERS.take(3).forEach { (id, label) ->
                FilterChip(
                    selected = filter == id,
                    onClick = { filter = id },
                    label = { Text(label) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == "infra", onClick = { filter = "infra" },
                label = { Text("Спорт и инфраструктура") })
        }

        AndroidView(
            factory = { context ->
                CampusGLView(context).also { view ->
                    mapView = view
                    view.onPick = { id -> pick(id) }
                    view.onLongPick = { id -> pickLong(id) }
                }
            },
            update = { view ->
                view.setDark(dark)
                view.setSelected(selectedId)
                view.setRoute(routeFrom, routeTo)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Text("Касание корпуса — подлёт. Удерживайте корпус, чтобы построить маршрут от выбранного. Двумя пальцами — масштаб.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (from != null && to != null) {
            OutlinedCard(Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Маршрут", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${from.title} → ${to.title}", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tgisRoute != null) {
                            TextButton(onClick = { openUrl(tgisRoute) }) { Text("2ГИС ↗") }
                        }
                        if (routeUrl != null) {
                            TextButton(onClick = { openUrl(routeUrl) }) { Text("Яндекс Карты ↗") }
                        }
                        TextButton(onClick = {
                            routeFrom = null
                            routeTo = null
                        }) { Text("Сбросить") }
                    }
                }
            }
        }

        selected?.let { building ->
            OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(building.title, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { select(null) }) { Text("Снять выбор") }
                    }
                    Text(
                        "${kindLabel(building.kind)}" + if (building.address.isNotBlank()) " · ${building.address}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val activeFrom = routeFrom?.takeIf { it != building.id }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeFrom != null) {
                            val tgis = twoGisRouteBetween(activeFrom, building.id)
                            val yandex = routeBetween(activeFrom, building.id)
                            if (tgis != null) TextButton(onClick = { openUrl(tgis) }) { Text("Маршрут 2ГИС ↗") }
                            if (yandex != null) TextButton(onClick = { openUrl(yandex) }) { Text("Маршрут Яндекс ↗") }
                        } else {
                            val links = mapLinks(building.id)
                            if (links != null) {
                                TextButton(onClick = { openUrl(links.tgis) }) { Text("2ГИС ↗") }
                                TextButton(onClick = { openUrl(links.yandex) }) { Text("Яндекс Карты ↗") }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                select(null)
                mapView?.resetView()
            }) { Text("Весь кампус") }
        }

        if (visible.isEmpty()) {
            Text("Ничего не нашлось", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        visible.forEach { building ->
            OutlinedCard(Modifier.fillMaxWidth().clickable { pick(building.id) },
                border = BorderStroke(
                    1.dp,
                    if (building.id == selectedId) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )) {
                Row(Modifier.fillMaxWidth().padding(DemoSpacing.page),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(building.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            kindLabel(building.kind) + if (building.address.isNotBlank()) " · ${building.address}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    mapLinks(building.id)?.let { links ->
                        TextButton(onClick = { openUrl(links.yandex) }) { Text("Маршрут") }
                    }
                }
            }
        }
    }
}

private fun kindLabel(kind: String) = when (kind) {
    "study" -> "Учебный корпус"
    "dorm" -> "Общежитие"
    else -> "Спорт и инфраструктура"
}
