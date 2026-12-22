package com.example.mytpu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mytpu.ui.theme.DemoSpacing

private enum class StudyTab(val label: String, val resource: AcademicResource) {
    GRADES("Оценки", AcademicResource.GRADES),
    ABSENCES("Посещения", AcademicResource.ABSENCES)
}

/** Вкладка «Учёба»: оценки и посещения из API — как на сайте, без демо-подстановок. */
@Composable
internal fun AcademicsScreen(load: suspend (AcademicResource) -> AcademicState) {
    var tab by rememberSaveable { mutableStateOf(StudyTab.GRADES) }
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<AcademicState>(AcademicState.Loading) }

    LaunchedEffect(tab, attempt) {
        state = AcademicState.Loading
        state = load(tab.resource)
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(DemoSpacing.page)
            .padding(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(DemoSpacing.gap)
    ) {
        Text(stringResource(R.string.study_title), style = MaterialTheme.typography.headlineLarge)
        StudyTabs(tab) {
            if (it != tab) {
                tab = it
                state = AcademicState.Loading
            }
        }
        when (val current = state) {
            AcademicState.Loading -> StudySkeleton()
            AcademicState.SignInRequired -> Text(
                "Войдите через ТПУ, чтобы увидеть учебные данные.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            is AcademicState.Failure -> {
                Text(
                    stringResource(current.message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                if (current.retry) {
                    TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.schedule_retry)) }
                }
            }
            is AcademicState.Disciplines -> if (current.rows.isEmpty()) {
                EmptyStudy(
                    icon = R.drawable.ic_demo_book,
                    title = "Оценок пока нет",
                    text = "API пока не вернул записи. Как только они появятся, экран заполнится автоматически."
                )
            } else {
                DisciplinesView(current.rows)
            }
            is AcademicState.Grades -> if (current.rows.isEmpty()) {
                EmptyStudy(
                    icon = R.drawable.ic_demo_book,
                    title = "Оценок пока нет",
                    text = "API пока не вернул записи. Как только они появятся, экран заполнится автоматически."
                )
            } else {
                GradesView(current.rows)
            }
            is AcademicState.Absences -> if (current.rows.isEmpty()) {
                EmptyStudy(
                    icon = R.drawable.ic_demo_calendar,
                    title = "Пропусков пока нет",
                    text = "API пока не вернул записи. Как только они появятся, экран заполнится автоматически."
                )
            } else {
                AbsencesView(current.rows)
            }
            else -> Unit
        }
    }
}

@Composable
private fun StudyTabs(selected: StudyTab, onSelect: (StudyTab) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        StudyTab.entries.forEach { item ->
            val active = item == selected
            Surface(
                onClick = { onSelect(item) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Text(
                    item.label,
                    Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StudySkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
        Box(
            Modifier.fillMaxWidth().height(64.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
        )
        repeat(3) {
            Box(
                Modifier.fillMaxWidth().height(52.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
private fun EmptyStudy(icon: Int, title: String, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.padding(DemoSpacing.page),
            horizontalArrangement = Arrangement.spacedBy(DemoSpacing.gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(text, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun SummaryItem(label: String, value: String, hint: String? = null, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (!hint.isNullOrBlank()) {
                Text(hint, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun ToneLabel(text: String, tone: GradeTone) {
    val color = when (tone) {
        GradeTone.OK -> MaterialTheme.colorScheme.primary
        GradeTone.WARN -> Color(0xFFB26A00)
        GradeTone.LOW -> MaterialTheme.colorScheme.error
    }
    Text(text, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.SemiBold)
}

/** Общая строка аккордеона как grade-item на сайте: подсветка открытой шапки, шеврон, плавная шторка. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudyRow(
    expanded: Boolean,
    subject: String,
    kind: String?,
    onToggle: () -> Unit,
    right: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(180),
        label = "studyChevron",
    )
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    if (expanded) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                )
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "▸",
                style = MaterialTheme.typography.titleMedium,
                color = if (expanded) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(22.dp).graphicsLayer { rotationZ = chevron },
            )
            FlowRow(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(subject, style = MaterialTheme.typography.titleSmall)
                val short = shortKind(kind)
                if (!short.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            short,
                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            right()
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(240)) + fadeIn(animationSpec = tween(240)),
            exit = shrinkVertically(animationSpec = tween(240)) + fadeOut(animationSpec = tween(180)),
        ) {
            Box(
                Modifier.fillMaxWidth().padding(start = 34.dp, end = 4.dp, top = 4.dp, bottom = 12.dp)
            ) {
                content()
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun GradesView(rows: List<AcademicGrade>) {
    var open by remember { mutableStateOf(-1) }
    val scored = rows.filter { row ->
        row.score != null && row.maxScore != null && row.maxScore > 0 && row.score in 0..row.maxScore
    }

    if (scored.isEmpty()) {
        Text(
            "Баллы появятся, когда API их вернёт; пока показаны дисциплины и вид контроля.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        val percents = scored.map { percentOf(it.score!!, it.maxScore!!) }
        val average = Math.round(percents.average()).toInt()
        val best = scored.maxByOrNull { percentOf(it.score!!, it.maxScore!!) }!!
        Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
            SummaryItem("Средний результат", "$average%", modifier = Modifier.weight(1f))
            SummaryItem("Предметов", rows.size.toString(), modifier = Modifier.weight(1f))
            SummaryItem(
                "Лучший результат",
                "${percentOf(best.score!!, best.maxScore!!)}%",
                hint = best.subject,
                modifier = Modifier.weight(1f)
            )
        }
    }

    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            val scoredRow = row.score != null && row.maxScore != null && row.maxScore > 0
            val percent = if (scoredRow) percentOf(row.score!!, row.maxScore!!) else null
            val conversion = percent?.let { convertGrade(row.kind, it) }
            val expanded = open == index
            StudyRow(
                expanded = expanded,
                subject = row.subject.orEmpty(),
                kind = row.kind,
                onToggle = { open = if (expanded) -1 else index },
                right = {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (conversion != null) ToneLabel(conversion.label, conversion.tone)
                        if (scoredRow) {
                            Text(
                                "${row.score} / ${row.maxScore}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (scoredRow) {
                        GradeTableRow("#", "Контролирующее мероприятие", "Балл", "Макс. балл", "Оценка", header = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        GradeTableRow("1", "Итог по дисциплине", row.score.toString(),
                            row.maxScore.toString(), conversion?.label ?: "—")
                        Text(
                            "$percent% от максимума" + (shortKind(row.kind)?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("Баллы по дисциплине API пока не передал.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeTableRow(
    number: String, label: String, score: String, max: String, mark: String, header: Boolean = false
) {
    val textStyle = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Text(number, modifier = Modifier.width(18.dp), color = color, style = textStyle)
        Text(label, modifier = Modifier.weight(1f), color = color, style = textStyle)
        Text(score, modifier = Modifier.width(44.dp), color = color, style = textStyle, textAlign = TextAlign.End)
        Text(max, modifier = Modifier.width(60.dp), color = color, style = textStyle, textAlign = TextAlign.End)
        Text(mark, modifier = Modifier.width(66.dp), color = color, style = textStyle, textAlign = TextAlign.End)
    }
}

@Composable
private fun AbsencesView(rows: List<AcademicAbsence>) {
    var open by remember { mutableStateOf(-1) }
    val missed = rows.sumOf { it.absence ?: 0 }
    val total = rows.sumOf { it.absenceAll ?: 0 }

    Row(horizontalArrangement = Arrangement.spacedBy(DemoSpacing.small)) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("$missed/$total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("часов пропущено", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.weight(2f))
    }

    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            val absence = row.absence ?: 0
            val all = row.absenceAll ?: 0
            val percent = if (all > 0) percentOf(absence, all) else 0
            val tone = when {
                percent > 20 -> GradeTone.LOW
                percent > 10 -> GradeTone.WARN
                else -> GradeTone.OK
            }
            val expanded = open == index
            StudyRow(
                expanded = expanded,
                subject = row.subject.orEmpty(),
                kind = row.kind,
                onToggle = { open = if (expanded) -1 else index },
                right = {
                    Text(
                        "$absence/$all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.fillMaxWidth().height(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(percent / 100f).fillMaxHeight()
                                .background(
                                    when (tone) {
                                        GradeTone.OK -> MaterialTheme.colorScheme.primary
                                        GradeTone.WARN -> Color(0xFFB26A00)
                                        GradeTone.LOW -> MaterialTheme.colorScheme.error
                                    },
                                    RoundedCornerShape(6.dp)
                                )
                        )
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Text("пропущено", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.weight(1f))
                        Text("$percent% занятий", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
