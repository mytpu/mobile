package com.example.mytpu

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import java.lang.reflect.Type

/**
 * Небольшой офлайн-кэш ответов в SharedPreferences: сеть всегда пробуем первой,
 * при ошибке показываем последний удачный ответ (не старше суток).
 */
internal object DataCache {
    private const val MAX_AGE_MS = 24 * 60 * 60 * 1000L
    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("api_cache", Context.MODE_PRIVATE)
        }
    }

    fun <T> get(key: String, type: Type, maxAgeMs: Long = MAX_AGE_MS): T? {
        val store = prefs ?: return null
        val at = store.getLong("$key.at", 0L)
        if (at == 0L || System.currentTimeMillis() - at > maxAgeMs) return null
        val json = store.getString("$key.json", null) ?: return null
        return runCatching { gson.fromJson<T>(json, type) }.getOrNull()
    }

    fun put(key: String, value: Any?) {
        val store = prefs ?: return
        val json = runCatching { gson.toJson(value) }.getOrNull() ?: return
        store.edit()
            .putLong("$key.at", System.currentTimeMillis())
            .putString("$key.json", json)
            .apply()
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }
}
