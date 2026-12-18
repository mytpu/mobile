package com.example.mytpu

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson

/**
 * Сессия входа, которая переживает перезапуск приложения: токен и профиль лежат в
 * SharedPreferences. Срок совпадает с серверной сессией identity (7 суток), чтобы
 * приложение не просило вход каждый день, пока сервер ещё принимает токен.
 */
internal object SessionStore {
    const val LIFETIME_MS = 7L * 24 * 60 * 60 * 1000
    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    data class Stored(val token: String, val profile: UserProfile, val expiresAt: Long)

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
        }
    }

    fun load(now: Long = System.currentTimeMillis()): Stored? {
        val store = prefs ?: return null
        val token = store.getString("token", null)?.takeIf { it.isNotBlank() } ?: return null
        val json = store.getString("profile", null) ?: return null
        val expiresAt = store.getLong("expiresAt", 0L)
        if (expiresAt <= now) {
            clear()
            return null
        }
        val profile = runCatching { gson.fromJson(json, UserProfile::class.java) }.getOrNull() ?: return null
        if (profile.id.isBlank()) return null
        return Stored(token, profile, expiresAt)
    }

    fun save(token: String, profile: UserProfile, now: Long = System.currentTimeMillis()) {
        prefs?.edit()
            ?.putString("token", token)
            ?.putString("profile", gson.toJson(profile))
            ?.putLong("expiresAt", now + LIFETIME_MS)
            ?.apply()
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }
}
