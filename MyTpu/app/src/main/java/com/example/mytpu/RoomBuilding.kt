package com.example.mytpu

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal fun buildingById(id: String?): CampusBuilding3D? =
    id?.let { key -> CAMPUS_BUILDINGS_3D.firstOrNull { it.id == key } }

/** «403» или «403-10» → 4-й этаж. Буквенные аудитории этажа не называют. */
internal fun floorOf(room: String?): Int? {
    val match = Regex("^(\\d)\\d{2,3}(?=$|[\\s\\-/(,])").find(room?.trim().orEmpty()) ?: return null
    val floor = match.groupValues[1].toIntOrNull() ?: return null
    return floor.takeIf { it > 0 }
}

internal data class MapLinks(val tgis: String, val yandex: String)

/** Ссылки наружу как на сайте: 2ГИС ищет адрес, Яндекс Карты строят маршрут до корпуса. */
internal fun mapLinks(id: String?): MapLinks? {
    val building = buildingById(id) ?: return null
    val target = if (building.address.isNotBlank()) "Томск, ${building.address}"
    else "${building.title}, ТПУ, Томск"
    val encoded = URLEncoder.encode(target, StandardCharsets.UTF_8.toString())
    return MapLinks(
        tgis = "https://2gis.ru/tomsk/search/$encoded",
        yandex = if (building.address.isNotBlank()) {
            "https://yandex.ru/maps/?rtext=~$encoded&rtt=pd"
        } else {
            "https://yandex.ru/maps/?text=$encoded"
        }
    )
}

/** Пеший маршрут между двумя корпусами: по координатам, а без них — по подтверждённым адресам. */
internal fun routeBetween(fromId: String?, toId: String?): String? {
    val from = buildingById(fromId) ?: return null
    val to = buildingById(toId) ?: return null
    if (from.lat != null && from.lon != null && to.lat != null && to.lon != null) {
        return "https://yandex.ru/maps/?rtext=${from.lat}%2C${from.lon}~${to.lat}%2C${to.lon}&rtt=pd"
    }
    if (from.address.isBlank() || to.address.isBlank()) return null
    val a = URLEncoder.encode("Томск, ${from.address}", StandardCharsets.UTF_8.toString())
    val b = URLEncoder.encode("Томск, ${to.address}", StandardCharsets.UTF_8.toString())
    return "https://yandex.ru/maps/?rtext=$a~$b&rtt=pd"
}

/** Пеший маршрут в 2ГИС: точки задаются координатами «долгота,широта» через «|». */
internal fun twoGisRouteBetween(fromId: String?, toId: String?): String? {
    val from = buildingById(fromId) ?: return null
    val to = buildingById(toId) ?: return null
    if (from.lat == null || from.lon == null || to.lat == null || to.lon == null) return null
    return "https://2gis.ru/tomsk/directions/points/${from.lon},${from.lat}%7C${to.lon},${to.lat}"
}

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
    knownBuilding(building?.trim())?.let { return it }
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
    return null
}
