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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.mytpu.ui.theme.DemoSpacing
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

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
    var selected by remember { mutableStateOf<CampusBuilding3D?>(null) }
    var mapView by remember { mutableStateOf<CampusGLView?>(null) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val filtered = CAMPUS_BUILDINGS_3D.filter { filter == "all" || it.kind == filter }

    LaunchedEffect(focusId) {
        if (!focusId.isNullOrBlank()) {
            CAMPUS_BUILDINGS_3D.firstOrNull { it.id == focusId }?.let { selected = it }
            onFocusConsumed()
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text("Кампус", style = MaterialTheme.typography.headlineLarge)
        Text("3D-карта корпусов ТПУ и маршруты", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CAMPUS_FILTERS.take(3).forEach { (id, label) ->
                FilterChip(
                    selected = filter == id,
                    onClick = { filter = id; selected = null },
                    label = { Text(label) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == "infra", onClick = { filter = "infra"; selected = null },
                label = { Text("Спорт и инфраструктура") })
        }

        AndroidView(
            factory = { context ->
                CampusGLView(context).also { view ->
                    mapView = view
                    view.onPick = { id ->
                        selected = CAMPUS_BUILDINGS_3D.firstOrNull { it.id == id }
                    }
                }
            },
            update = { view ->
                view.setDark(dark)
                view.setSelected(selected?.id)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Text("Потяните — поворот и наклон, щипок — масштаб, нажатие — выбор корпуса.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                selected = null
                mapView?.resetView()
            }) { Text("Весь кампус") }
            selected?.let {
                TextButton(onClick = { selected = null }) { Text("Снять выбор") }
            }
        }
        selected?.let { building ->
            OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(building.title, style = MaterialTheme.typography.titleMedium)
                    Text("${kindLabel(building.kind)}${if (building.address.isNotBlank()) " · ${building.address}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (building.address.isNotBlank()) {
                            TextButton(onClick = {
                                val query = URLEncoder.encode("Томск, ${building.address}", StandardCharsets.UTF_8.toString())
                                openUrl("https://yandex.ru/maps/?text=$query")
                            }) { Text("Маршрут в Яндекс Картах") }
                        }
                        TextButton(onClick = {
                            val query = URLEncoder.encode("${building.title} ТПУ Томск", StandardCharsets.UTF_8.toString())
                            openUrl("https://2gis.ru/tomsk/search/$query")
                        }) { Text("2ГИС") }
                    }
                }
            }
        }

        filtered.forEach { building ->
            OutlinedCard(Modifier.fillMaxWidth().clickable { selected = building },
                border = BorderStroke(
                    1.dp,
                    if (building.id == selected?.id) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )) {
                Row(Modifier.fillMaxWidth().padding(DemoSpacing.page),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(building.title, style = MaterialTheme.typography.titleMedium)
                        Text("${kindLabel(building.kind)}${if (building.address.isNotBlank()) " · ${building.address}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (building.address.isNotBlank()) {
                        TextButton(onClick = {
                            val query = URLEncoder.encode("Томск, ${building.address}", StandardCharsets.UTF_8.toString())
                            openUrl("https://yandex.ru/maps/?text=$query")
                        }) { Text("Маршрут") }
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
