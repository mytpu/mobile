package com.example.mytpu

import com.google.gson.JsonParser

/** 401 бывает не только истёкшей сессией: прокси/ассистент может ответить unauthorized. */
internal fun isSessionRequiredError(body: String?): Boolean = runCatching {
    val error = JsonParser.parseString(body).asJsonObject.get("error")
    error != null && error.isJsonPrimitive && error.asString == "session_required"
}.getOrDefault(false)
