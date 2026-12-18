package com.example.mytpu

internal enum class GradeTone { OK, WARN, LOW }

internal data class GradeConversion(val label: String, val tone: GradeTone)

/** Перевод баллов ТПУ в оценку для зачёта, дифзачёта, экзамена или сессии — как на сайте. */
internal fun convertGrade(kind: String?, percent: Int): GradeConversion? {
    if (kind.isNullOrBlank()) return null
    val value = kind.lowercase().replace('ё', 'е')
    val score = percent.coerceIn(0, 100)
    val isExam = Regex("(дифф|diff|экзам|exam|сесси|session|graded|оценк)").containsMatchIn(value)
    val isCredit = Regex("(зачет|credit|pass)").containsMatchIn(value)

    if (isExam) {
        return when {
            score >= 90 -> GradeConversion("5", GradeTone.OK)
            score >= 70 -> GradeConversion("4", GradeTone.OK)
            score >= 55 -> GradeConversion("3", GradeTone.WARN)
            else -> GradeConversion("Не аттестован", GradeTone.LOW)
        }
    }
    if (isCredit) {
        return if (score >= 55) GradeConversion("Зачёт", GradeTone.OK)
        else GradeConversion("Не зачтено", GradeTone.LOW)
    }
    return null
}

/** Короткая подпись вида контроля: длинный «Дифференцированный зачёт» не влезает. */
internal fun shortKind(kind: String?): String? {
    if (kind == null) return null
    return Regex("^Дифференцированный\\s+зач[её]т$", RegexOption.IGNORE_CASE).replace(kind, "Диф. зачёт")
}

internal fun percentOf(score: Int, maxScore: Int): Int {
    if (maxScore <= 0) return 0
    return ((score.toDouble() / maxScore) * 100).let { Math.round(it).toInt() }.coerceIn(0, 100)
}
