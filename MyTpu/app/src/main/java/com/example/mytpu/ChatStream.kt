package com.example.mytpu

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.BufferedReader

internal sealed interface ChatStreamEvent {
    data class Meta(val conversationId: String) : ChatStreamEvent
    data class Status(val label: String) : ChatStreamEvent
    data class Delta(val text: String) : ChatStreamEvent
    data class Card(val card: AssistantCard) : ChatStreamEvent
    data class Sources(val sources: List<ChatSource>) : ChatStreamEvent
    data class Error(val code: String) : ChatStreamEvent
    data object Done : ChatStreamEvent
}

/** Разбор SSE-потока помощника (`/api/ai/chat/stream`) событиями как в веб-клиенте. */
internal fun readChatStream(reader: BufferedReader, onEvent: (ChatStreamEvent) -> Unit) {
    var event = ""
    val data = StringBuilder()
    while (true) {
        val raw = reader.readLine() ?: break
        val line = raw.trimEnd('\r')
        if (line.isBlank()) {
            if (event.isNotEmpty() || data.isNotEmpty()) {
                parseEvent(event.ifEmpty { "message" }, data.toString())?.let(onEvent)
            }
            event = ""
            data.setLength(0)
            continue
        }
        if (line.startsWith(":")) continue
        val colon = line.indexOf(':')
        val field = if (colon < 0) line else line.substring(0, colon)
        var value = if (colon < 0) "" else line.substring(colon + 1)
        if (value.startsWith(" ")) value = value.substring(1)
        if (field == "event") event = value
        if (field == "data") {
            if (data.isNotEmpty()) data.append('\n')
            data.append(value)
        }
    }
    if (event.isNotEmpty() || data.isNotEmpty()) {
        parseEvent(event.ifEmpty { "message" }, data.toString())?.let(onEvent)
    }
}

private fun parseEvent(event: String, data: String): ChatStreamEvent? {
    if (data.isBlank()) return null
    val payload = runCatching { JsonParser.parseString(data) }.getOrNull() ?: return null
    val obj = payload.takeIf { it.isJsonObject }?.asJsonObject
    return when (event) {
        "meta" -> obj.str("conversation_id")?.let { ChatStreamEvent.Meta(it) }
        "status" -> obj.str("label")?.let { ChatStreamEvent.Status(it) }
        "delta" -> obj.str("text")?.let { ChatStreamEvent.Delta(it) }
        "card" -> parseCard(obj)
        "sources" -> parseSources(payload)
        "error" -> ChatStreamEvent.Error(obj.str("code") ?: "error")
        "done" -> ChatStreamEvent.Done
        else -> null
    }
}

private fun parseCard(obj: JsonObject?): ChatStreamEvent.Card? {
    val tool = obj.str("tool") ?: return null
    val summary = obj.str("summary") ?: return null
    val data = obj?.get("data")?.takeIf { it.isJsonObject }?.asJsonObject
    val items = mutableListOf<ChatCardItem>()
    if (tool == "rasp_find") {
        data?.array("items")?.forEach { item ->
            val itemObj = item.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            val name = itemObj.str("name") ?: return@forEach
            val kind = itemObj.str("kind").orEmpty()
            val hint = itemObj.str("hint")
            items += ChatCardItem(name, listOfNotNull(kind, hint).joinToString(" · ").ifBlank { null },
                itemObj.str("url"), null)
        }
    } else if (tool == "docs_search") {
        data?.array("hits")?.forEach { hit ->
            val hitObj = hit.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            val title = hitObj.str("title") ?: return@forEach
            items += ChatCardItem(title, hitObj.str("section"), hitObj.str("url"), hitObj.str("excerpt"))
        }
    }
    val title = when (tool) {
        "rasp_find" -> "Расписание ТПУ"
        "docs_search" -> "Документы ТПУ"
        else -> tool
    }
    return ChatStreamEvent.Card(
        AssistantCard(tool, title, summary, obj.str("hint"), items)
    )
}

private fun parseSources(payload: JsonElement): ChatStreamEvent.Sources? {
    val array = when {
        payload.isJsonArray -> payload.asJsonArray
        payload.isJsonObject -> payload.asJsonObject.array("sources")
        else -> null
    } ?: return null
    val sources = array.mapNotNull { element ->
        val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val title = item.str("title") ?: return@mapNotNull null
        val url = item.str("url") ?: return@mapNotNull null
        val source = ChatSource(title, url)
        source.takeIf { it.safeUrl() != null }
    }
    return if (sources.isEmpty()) null else ChatStreamEvent.Sources(sources)
}

private fun JsonObject?.str(name: String): String? =
    this?.get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

private fun JsonObject.array(name: String): JsonArray? =
    get(name)?.takeIf { it.isJsonArray }?.asJsonArray
