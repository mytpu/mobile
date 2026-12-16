package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var mapOpen by remember { mutableStateOf(false) }
    if (mapOpen) {
        WebPanelScreen("3D-карта кампуса", BuildConfig.WEB_ORIGIN.trimEnd('/') + "/map") {
            mapOpen = false
        }
        return
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text("Кампус", style = MaterialTheme.typography.headlineLarge)
        Text("Корпуса ТПУ, адреса и маршруты", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CAMPUS_FILTERS.take(3).forEach { (id, label) ->
                FilterChip(selected = filter == id, onClick = { filter = id }, label = { Text(label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == "infra", onClick = { filter = "infra" },
                label = { Text("Спорт и инфраструктура") })
        }
        OutlinedCard(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(DemoSpacing.page), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("3D-карта кампуса", style = MaterialTheme.typography.titleMedium)
                Text("Интерактивная 3D-карта открывается внутри приложения; ниже — каталог корпусов и адреса.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { mapOpen = true }) { Text("Открыть 3D-карту") }
            }
        }
        SiteDemoData.buildings
            .filter { filter == "all" || it.kind == filter }
            .forEach { building ->
                OutlinedCard(Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().padding(DemoSpacing.page),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(building.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                (when (building.kind) {
                                    "study" -> "Учебный корпус"
                                    "dorm" -> "Общежитие"
                                    else -> "Спорт и инфраструктура"
                                }) + " · " + building.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
