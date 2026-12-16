package com.example.mytpu

private val NAMED_ROOMS = listOf(
    Regex("(?:^|[\\s,(\\-/])(?:гл(?:авн(?:ый|ом|ого))?\\.?\\s*корп(?:ус[ае]?|\\.)?|гл\\.?\\s*к\\.?|гк)(?=$|[\\s,)./])", RegexOption.IGNORE_CASE) to "bldg_main",
    Regex("(?:^|[\\s,(\\-/])(?:кц|кибер(?:центр[ае]?)?)(?=$|[\\s,)./])", RegexOption.IGNORE_CASE) to "bldg_cyber",
    Regex("(?:^|[\\s,(\\-/])нтб(?=$|[\\s,)./])", RegexOption.IGNORE_CASE) to "bldg_ntb",
    Regex("(?:^|[\\s,(\\-/])мкц(?=$|[\\s,)./])", RegexOption.IGNORE_CASE) to "bldg_mkc",
    Regex("(?:^|[\\s,(\\-/])сби(?=$|[\\s,)./])", RegexOption.IGNORE_CASE) to "bldg_sbi",
    Regex("бассейн", RegexOption.IGNORE_CASE) to "bldg_pool",
    Regex("(?:спорт(?:ивн[а-я]*)?\\s*(?:корпус|комплекс|зал)|физ(?:культур|ра)|стадион|(?:^|[\\s,(\\-/])с\\s*/\\s*[зк](?=$|[\\s,)./]))", RegexOption.IGNORE_CASE) to "bldg_sport",
    Regex("санатори", RegexOption.IGNORE_CASE) to "bldg_sanatorium",
    Regex("научн[а-я.]*\\s*парк", RegexOption.IGNORE_CASE) to "bldg_science_park",
    Regex("водн[а-я.]*\\s*институт", RegexOption.IGNORE_CASE) to "bldg_water_inst"
)

private fun knownBuilding(id: String?): String? =
    id?.takeIf { candidate -> CAMPUS_BUILDINGS_3D.any { it.id == candidate } }

internal fun buildingIdOfNumber(number: String?): String? {
    val text = number?.trim().orEmpty()
    if (text.isEmpty()) return null
    for ((pattern, id) in NAMED_ROOMS) {
        if (pattern.containsMatchIn(text)) return knownBuilding(id)
    }
    val cleaned = text
        .replace(Regex("^(?:уч(?:ебн[а-я.]*)?\\s*)?(?:корп(?:ус[аеу]?|\\.)?|к\\.?)\\s*№?\\s*", RegexOption.IGNORE_CASE), "")
        .trim().lowercase()
        .replace('а', 'a').replace('б', 'b').replace('в', 'v')
    return knownBuilding("bldg_$cleaned")
}

/** Аудитория/корпус из пары → узел 3D-модели (как buildingIdFromRoom на сайте). */
internal fun buildingIdFromRoom(room: String?, building: String? = null): String? {
    buildingIdOfNumber(building)?.let { return it }
    val text = room?.trim().orEmpty()
    if (text.isEmpty() || Regex("онлайн|дистант", RegexOption.IGNORE_CASE).containsMatchIn(text)) return null
    for ((pattern, id) in NAMED_ROOMS) {
        if (pattern.containsMatchIn(text)) return knownBuilding(id)
    }
    Regex("(?:общежити[еяю]|общ\\.?)\\s*№?\\s*(\\d+[абвabv]?)", RegexOption.IGNORE_CASE).find(text)?.let {
        val dorm = "dorm_" + it.groupValues[1].lowercase()
            .replace('а', 'a').replace('б', 'b').replace('в', 'v')
        return knownBuilding(dorm)
    }
    Regex(
        "(?:(?:уч(?:ебн[а-я.]*)?\\s*)?корп(?:ус[аеу]?|\\.)?\\s*№?\\s*(\\d+[абвabv]?)|(\\d+[абвabv]?)\\s*(?:уч(?:ебн[а-я.]*)?\\s*)?корп(?:ус[аеу]?|\\.)?|\\bк\\.?\\s*(\\d+[абвabv]?))",
        RegexOption.IGNORE_CASE
    ).find(text)?.let { match ->
        val num = match.groupValues[1].ifBlank { match.groupValues[2] }.ifBlank { match.groupValues[3] }
        buildingIdOfNumber(num)?.let { return it }
    }
    Regex("(?:^|[\\s,])\\d{2,4}[а-яёa-z]?\\s*[-–]\\s*(\\d{1,2}[абвabv]?)(?=$|[\\s,)])", RegexOption.IGNORE_CASE)
        .find(text)?.let { match ->
            buildingIdOfNumber(match.groupValues[1])?.let { return it }
        }
    Regex("\\((\\d{1,2}[абвabv]?)\\)").find(text)?.let { match ->
        buildingIdOfNumber(match.groupValues[1])?.let { return it }
    }
    // «201/3» в расписании ТПУ — аудитория 201 в корпусе 3.
    Regex("(?:^|\\s)\\d{2,4}[а-яёa-z]?\\s*/\\s*(\\d{1,2}[абвabv]?)(?=$|[\\s,)])", RegexOption.IGNORE_CASE)
        .find(text)?.let { match ->
            buildingIdOfNumber(match.groupValues[1])?.let { return it }
        }
    // Частые аудитории демо-расписания сайта.
    val demo: Map<String, String> = mapOf(
        "403" to "10", "218" to "9", "112" to "10", "301" to "8",
        "201" to "10", "405" to "10", "214" to "8", "302" to "8",
        "а-2" to "9", "л-4" to "9"
    )
    demo[text.lowercase()]?.let { return buildingIdOfNumber(it) }
    return null
}
