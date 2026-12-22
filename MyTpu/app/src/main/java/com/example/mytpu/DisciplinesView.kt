package com.example.mytpu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing

/** Вкладка «Оценки» на данных /disciplines: сводки и graded_activities как на сайте. */
@Composable
internal fun DisciplinesView(rows: List<DisciplineRow>) {
    var open by remember { mutableStateOf(-1) }
    val percents = rows.mapNotNull { row ->
        val final = row.detail?.finalAssessment
        val score = row.score ?: final?.score
        val max = final?.maxScore ?: 100.0
        if (score != null && max > 0.0 && score in 0.0..max) percentOf(Math.round(score).toInt(), Math.round(max).toInt()) else null
    }
    val totalCredits = rows.sumOf { it.credits }

    Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
        if (percents.isNotEmpty()) {
            SummaryItem("Средний результат", "${Math.round(percents.average()).toInt()}%", modifier = Modifier.weight(1f))
        }
        SummaryItem("Предметов", rows.size.toString(), modifier = Modifier.weight(1f))
        if (totalCredits > 0) SummaryItem("Зачётных ед.", totalCredits.toString(), modifier = Modifier.weight(1f))
    }

    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            val final = row.detail?.finalAssessment
            val score = row.score ?: final?.score
            val max = final?.maxScore ?: 100.0
            val percent = if (score != null && max > 0.0) percentOf(Math.round(score).toInt(), Math.round(max).toInt()) else null
            val conversion = percent?.let { convertGrade(row.kind, it) }
            val expanded = open == index
            StudyRow(
                expanded = expanded,
                subject = row.name,
                kind = row.kind,
                onToggle = { open = if (expanded) -1 else index },
                right = {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!row.gradeTitle.isNullOrBlank()) {
                            conversion?.let { ToneLabel(row.gradeTitle, it.tone) }
                        } else if (conversion != null) {
                            ToneLabel(conversion.label, conversion.tone)
                        }
                        if (score != null) {
                            Text(
                                "${formatScoreValue(score)} / ${formatScoreValue(max)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val detail = row.detail
                    val summaries = buildList {
                        detail?.continuousAssessment?.let { if (!isEmptySummary(it)) add("Текущая" to it) }
                        detail?.midtermAssessment?.let { if (!isEmptySummary(it)) add("Рубежная" to it) }
                        detail?.finalAssessment?.let { if (!isEmptySummary(it)) add("Итоговая" to it) }
                    }
                    if (summaries.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            summaries.forEach { (label, value) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(label, style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "${formatScoreValue(value.score)} / ${formatScoreValue(value.maxScore)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        value.minScore?.takeIf { it > 0.0 }?.let { min ->
                                            Text("мин. ${formatScoreValue(min)}", style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val activities = detail?.gradedActivities.orEmpty()
                    if (activities.isNotEmpty()) {
                        ActivityRow("Мероприятие", "Срок", "Балл", "Оценено", header = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        activities.forEach { activity ->
                            val title = listOfNotNull(
                                listOfNotNull(activity.type, activity.number?.toString()).joinToString(" ").ifBlank { null },
                                activity.name?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ").ifBlank { "Мероприятие" }
                            val scoreText = if (activity.score != null) {
                                "${formatScoreValue(activity.score)} / ${formatScoreValue(activity.maxScore)}"
                            } else "— / ${formatScoreValue(activity.maxScore)}"
                            ActivityRow(title, activity.dueDate ?: "—", scoreText, activity.assessmentDate ?: "—")
                        }
                    } else {
                        Text("Текущих мероприятий пока нет.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        "Всего ${row.totalHours} ч (аудиторных ${row.classroomHours} ч)" +
                            (row.assessmentDate?.let { " · итог $it" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun isEmptySummary(summary: DisciplineAssessment): Boolean =
    (summary.score ?: 0.0) == 0.0 && (summary.maxScore ?: 0.0) == 0.0 && (summary.minScore ?: 0.0) == 0.0

private fun formatScoreValue(value: Double?): String {
    if (value == null) return "—"
    return if (value == Math.floor(value)) value.toInt().toString()
    else String.format(java.util.Locale.ROOT, "%.1f", value)
}

@Composable
private fun ActivityRow(label: String, due: String, score: String, date: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(label, modifier = Modifier.weight(1f), style = style, color = color)
        Text(due, modifier = Modifier.width(74.dp), style = style, color = color, textAlign = TextAlign.End)
        Text(score, modifier = Modifier.width(64.dp), style = style, color = color, textAlign = TextAlign.End)
        Text(date, modifier = Modifier.width(74.dp), style = style, color = color, textAlign = TextAlign.End)
    }
}
