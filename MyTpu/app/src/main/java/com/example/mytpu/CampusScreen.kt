package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val CAMPUS_FILTERS = listOf(
    "all" to "Всё", "study" to "Учебные корпуса", "dorm" to "Общежития", "infra" to "Спорт и инфраструктура"
)

@Composable
internal fun CampusScreen(openUrl: (String) -> Boolean) {
    var filter by remember { mutableStateOf("all") }
    var selected by remember { mutableStateOf<CampusBuilding3D?>(null) }
    var yaw by remember { mutableStateOf(-0.65f) }
    var pitch by remember { mutableStateOf(0.92f) }
    var zoom by remember { mutableStateOf(1f) }
    val filtered = CAMPUS_BUILDINGS_3D.filter { filter == "all" || it.kind == filter }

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

        CampusMap3D(
            buildings = filtered,
            selected = selected,
            yaw = yaw,
            pitch = pitch,
            zoom = zoom,
            onCamera = { newYaw, newPitch, newZoom ->
                yaw = newYaw
                pitch = newPitch
                zoom = newZoom
            },
            onSelect = { selected = it }
        )
        Text("Потяните — поворот и наклон, щипок — масштаб, нажатие — выбор корпуса.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                yaw = -0.65f
                pitch = 0.92f
                zoom = 1f
            }) { Text("Сбросить вид") }
            selected?.let { building ->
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
            OutlinedCard(Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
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

private data class Face3D(val points: List<Offset>, val depth: Float, val color: Color, val outline: Boolean)
private data class CampusFit(val scale: Float, val offsetX: Float, val offsetY: Float)

@Composable
private fun CampusMap3D(
    buildings: List<CampusBuilding3D>,
    selected: CampusBuilding3D?,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    onCamera: (Float, Float, Float) -> Unit,
    onSelect: (CampusBuilding3D?) -> Unit
) {
    val centerX = remember { CAMPUS_BUILDINGS_3D.map { it.x }.average().toFloat() }
    val centerZ = remember { CAMPUS_BUILDINGS_3D.map { it.z }.average().toFloat() }
    val span = remember {
        val xs = CAMPUS_BUILDINGS_3D.map { it.x }
        val zs = CAMPUS_BUILDINGS_3D.map { it.z }
        val minX = xs.minOrNull() ?: 0f
        val maxX = xs.maxOrNull() ?: 0f
        val minZ = zs.minOrNull() ?: 0f
        val maxZ = zs.maxOrNull() ?: 0f
        max(maxX - minX, maxZ - minZ)
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val studyColor = MaterialTheme.colorScheme.primary
    val dormColor = if (dark) Color(0xFF93B4FF) else Color(0xFF2F6FDB)
    val infraColor = if (dark) Color(0xFFFBBF24) else Color(0xFFE8870E)
    val highlight = if (dark) Color(0xFF2FCB53) else Color(0xFF0B7A37)
    val edge = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val groundLine = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val mapBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
    val selectedId = selected?.id
    val cosYaw = cos(yaw)
    val sinYaw = sin(yaw)
    val cosPitch = cos(pitch)
    val sinPitch = sin(pitch)
    val padPx = with(LocalDensity.current) { 16.dp.toPx() }

    fun project(x: Float, y: Float, z: Float, fit: CampusFit): Offset {
        val dx = x - centerX
        val dz = z - centerZ
        val rx = dx * cosYaw - dz * sinYaw
        val rz = dx * sinYaw + dz * cosYaw
        return Offset(
            fit.offsetX + rx * fit.scale,
            fit.offsetY + (rz * sinPitch - y * cosPitch) * fit.scale
        )
    }

    fun faceColor(kind: String, factor: Float): Color {
        val base = when (kind) {
            "dorm" -> dormColor
            "infra" -> infraColor
            else -> studyColor
        }
        return base.copy(alpha = factor)
    }

    Box(
        Modifier.fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(mapBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(yaw, pitch, zoom, canvasSize, buildings) {
                detectTapGestures { tap ->
                    val size = canvasSize
                    if (size.width == 0) return@detectTapGestures
                    val fit = computeCampusFit(
                        buildings, centerX, centerZ, yaw, pitch, zoom,
                        size.width.toFloat(), size.height.toFloat(), padPx
                    )
                    val nearest = buildings.minByOrNull { building ->
                        val point = projectCampusPoint(
                            building.x, building.y + building.h / 2f, building.z,
                            centerX, centerZ, yaw, pitch, fit
                        )
                        abs(point.x - tap.x) + abs(point.y - tap.y)
                    }
                    if (nearest != null) {
                        val point = projectCampusPoint(
                            nearest.x, nearest.y + nearest.h / 2f, nearest.z,
                            centerX, centerZ, yaw, pitch, fit
                        )
                        if (abs(point.x - tap.x) + abs(point.y - tap.y) < 44.dp.toPx()) {
                            onSelect(nearest)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    onCamera(
                        yaw + pan.x * 0.008f,
                        (pitch + pan.y * 0.004f).coerceIn(0.35f, 1.25f),
                        (zoom * zoomChange).coerceIn(0.6f, 2.4f)
                    )
                }
            }
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val fit = computeCampusFit(
                buildings, centerX, centerZ, yaw, pitch, zoom, w, h, padPx
            )
            // Дорожки-оси на земле, чтобы читалась глубина сцены.
            for (step in -2..2) {
                val y = step * span * 0.28f
                val a = project(centerX - span * 0.75f, 0f, centerZ + y, fit)
                val b = project(centerX + span * 0.75f, 0f, centerZ + y, fit)
                val c = project(centerX + y, 0f, centerZ - span * 0.75f, fit)
                val d = project(centerX + y, 0f, centerZ + span * 0.75f, fit)
                drawLine(groundLine, a, b, strokeWidth = 1.5f)
                drawLine(groundLine, c, d, strokeWidth = 1.5f)
            }

            val faces = mutableListOf<Face3D>()
            for (building in buildings) {
                val x0 = building.x - building.w / 2f
                val x1 = building.x + building.w / 2f
                val y0 = building.y - building.h / 2f
                val y1 = building.y + building.h / 2f
                val z0 = building.z - building.d / 2f
                val z1 = building.z + building.d / 2f
                val isSelected = building.id == selectedId
                val topColor = if (isSelected) highlight else faceColor(building.kind, 0.95f)
                val sideA = if (isSelected) highlight.copy(alpha = 0.82f) else faceColor(building.kind, 0.72f)
                val sideB = if (isSelected) highlight.copy(alpha = 0.68f) else faceColor(building.kind, 0.58f)

                fun addFace(points: List<Triple<Float, Float, Float>>, color: Color) {
                    val projected = points.map { (px, py, pz) -> project(px, py, pz, fit) }
                    val avgDepth = points.map { (px, _, pz) ->
                        (px - centerX) * sinYaw + (pz - centerZ) * cosYaw
                    }.average().toFloat()
                    faces += Face3D(projected, avgDepth, color, isSelected)
                }

                addFace(listOf(
                    Triple(x0, y1, z0), Triple(x0, y1, z1),
                    Triple(x1, y1, z1), Triple(x1, y1, z0)
                ), topColor)
                addFace(listOf(
                    Triple(x0, y0, z0), Triple(x0, y1, z0),
                    Triple(x1, y1, z0), Triple(x1, y0, z0)
                ), sideB)
                addFace(listOf(
                    Triple(x0, y0, z1), Triple(x0, y1, z1),
                    Triple(x1, y1, z1), Triple(x1, y0, z1)
                ), sideB)
                addFace(listOf(
                    Triple(x0, y0, z0), Triple(x0, y1, z0),
                    Triple(x0, y1, z1), Triple(x0, y0, z1)
                ), sideA)
                addFace(listOf(
                    Triple(x1, y0, z0), Triple(x1, y1, z0),
                    Triple(x1, y1, z1), Triple(x1, y0, z1)
                ), sideA)
            }
            faces.sortBy { it.depth }
            for (face in faces) {
                val path = Path().apply {
                    face.points.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                    close()
                }
                drawPath(path, face.color)
                drawPath(
                    path,
                    if (face.outline) highlight else edge,
                    style = Stroke(width = if (face.outline) 2f else 1f)
                )
            }
        }
    }
}

private fun kindLabel(kind: String) = when (kind) {
    "study" -> "Учебный корпус"
    "dorm" -> "Общежитие"
    else -> "Спорт и инфраструктура"
}

private fun projectCampusPoint(
    x: Float, y: Float, z: Float,
    centerX: Float, centerZ: Float,
    yaw: Float, pitch: Float, fit: CampusFit
): Offset {
    val dx = x - centerX
    val dz = z - centerZ
    val rx = dx * cos(yaw) - dz * sin(yaw)
    val rz = dx * sin(yaw) + dz * cos(yaw)
    return Offset(
        fit.offsetX + rx * fit.scale,
        fit.offsetY + (rz * sin(pitch) - y * cos(pitch)) * fit.scale
    )
}

private fun computeCampusFit(
    buildings: List<CampusBuilding3D>,
    centerX: Float, centerZ: Float,
    yaw: Float, pitch: Float, zoom: Float,
    width: Float, height: Float, pad: Float
): CampusFit {
    if (buildings.isEmpty() || width <= 0f || height <= 0f) {
        return CampusFit(0f, width / 2f, height / 2f)
    }
    val cosYaw = cos(yaw)
    val sinYaw = sin(yaw)
    val sinPitch = sin(pitch)
    val cosPitch = cos(pitch)
    var minRx = Float.MAX_VALUE
    var maxRx = -Float.MAX_VALUE
    var minRy = Float.MAX_VALUE
    var maxRy = -Float.MAX_VALUE
    for (building in buildings) {
        val yTop = building.y + building.h / 2f
        val yBottom = building.y - building.h / 2f
        for (sx in listOf(-1f, 1f)) {
            for (sz in listOf(-1f, 1f)) {
                val x = building.x + sx * building.w / 2f
                val z = building.z + sz * building.d / 2f
                val dx = x - centerX
                val dz = z - centerZ
                val rx = dx * cosYaw - dz * sinYaw
                val rz = dx * sinYaw + dz * cosYaw
                minRx = min(minRx, rx)
                maxRx = max(maxRx, rx)
                val top = rz * sinPitch - yTop * cosPitch
                val bottom = rz * sinPitch - yBottom * cosPitch
                minRy = min(minRy, min(top, bottom))
                maxRy = max(maxRy, max(top, bottom))
            }
        }
    }
    val rangeX = max(maxRx - minRx, 1f)
    val rangeY = max(maxRy - minRy, 1f)
    val scale = min(
        max(width - 2f * pad, 1f) / rangeX,
        max(height - 2f * pad, 1f) / rangeY
    ) * zoom
    return CampusFit(
        scale = scale,
        offsetX = width / 2f - (minRx + maxRx) / 2f * scale,
        offsetY = height / 2f - (minRy + maxRy) / 2f * scale
    )
}
