package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val CAMPUS_FILTERS = listOf(
    "all" to "Всё", "study" to "Учебные корпуса", "dorm" to "Общежития", "infra" to "Спорт и инфраструктура"
)

@Composable
internal fun CampusScreen(openUrl: (String) -> Boolean) {
    var filter by remember { mutableStateOf("all") }
    var selected by remember { mutableStateOf<DemoBuilding?>(null) }
    val filtered = SiteDemoData.buildings.filter { filter == "all" || it.kind == filter }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text("Кампус", style = MaterialTheme.typography.headlineLarge)
        Text("Корпуса ТПУ, адреса и маршруты", style = MaterialTheme.typography.bodyMedium,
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

        Text("Карта кампуса", style = MaterialTheme.typography.titleMedium)
        CampusMap(filtered.take(12)) { selected = it }
        selected?.let { building ->
            OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(building.title, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { selected = null }) { Text("Сбросить") }
                    }
                    Text("${kindLabel(building.kind)} · ${building.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val query = URLEncoder.encode("Томск, ${building.address}", StandardCharsets.UTF_8.toString())
                            openUrl("https://yandex.ru/maps/?text=$query")
                        }) { Text("Маршрут в Яндекс Картах") }
                        TextButton(onClick = {
                            val query = URLEncoder.encode("${building.title} ТПУ Томск", StandardCharsets.UTF_8.toString())
                            openUrl("https://2gis.ru/tomsk/search/$query")
                        }) { Text("2ГИС") }
                    }
                }
            }
        }

        filtered.forEach { building ->
            OutlinedCard(Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(Modifier.fillMaxWidth().padding(DemoSpacing.page),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(building.title, style = MaterialTheme.typography.titleMedium)
                        Text("${kindLabel(building.kind)} · ${building.address}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        val query = URLEncoder.encode("Томск, ${building.address}", StandardCharsets.UTF_8.toString())
                        openUrl("https://yandex.ru/maps/?text=$query")
                    }) { Text("Маршрут") }
                }
            }
        }
    }
}

@Composable
private fun CampusMap(buildings: List<DemoBuilding>, onSelect: (DemoBuilding) -> Unit) {
    val cols = 4
    val rows = maxOf(1, (buildings.size + cols - 1) / cols)
    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .height((rows * 78).dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        val cellW = maxWidth / cols
        val road = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
        val sheet = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawPath(Path().apply {
                moveTo(0f, h * 0.32f); lineTo(w, h * 0.48f); lineTo(w, h * 0.62f); lineTo(0f, h * 0.46f); close()
            }, road)
            drawPath(Path().apply {
                moveTo(w * 0.08f, 0f); lineTo(w * 0.4f, h); lineTo(w * 0.34f, h); lineTo(w * 0.02f, 0f); close()
            }, sheet)
            drawRoundRect(
                color = sheet,
                topLeft = Offset(w * 0.72f, h * 0.06f),
                size = androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.2f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
            )
        }
        buildings.forEachIndexed { index, building ->
            val col = index % cols
            val row = index / cols
            Surface(
                onClick = { onSelect(building) },
                modifier = Modifier
                    .offset(x = cellW * col + 4.dp, y = 78.dp * row + 4.dp)
                    .size(cellW - 8.dp, 70.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(shortLabel(building), style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center, maxLines = 2)
                        Text(kindShort(building.kind), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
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

private fun kindShort(kind: String) = when (kind) {
    "study" -> "учебный"
    "dorm" -> "общежитие"
    else -> "инфра"
}

private fun shortLabel(building: DemoBuilding): String {
    val title = building.title
    return when {
        title == "Главный корпус" -> "Главный"
        title.startsWith("Учебный корпус № ") -> title.removePrefix("Учебный корпус № ")
        title.startsWith("Общежитие № ") -> "общ. " + title.removePrefix("Общежитие № ")
        title == "Спорткорпус" -> "Спорт"
        title == "Санаторий" -> "Сан."
        else -> title
    }
}
