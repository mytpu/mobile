package com.example.mytpu

import com.google.gson.JsonParseException
import java.io.IOException
import retrofit2.Response

/**
 * 401 от учебного маршрута может прийти не от identity (например, от старого маршрута Caddy).
 * Сессию завершаем только после подтверждения того же токена в /api/auth/me.
 */
internal suspend fun sessionRejectedByServer(
    check: suspend () -> Response<UserProfile>
): Boolean = try {
    val response = check()
    response.errorBody()?.close()
    response.code() == 401
} catch (_: IOException) {
    false
} catch (_: JsonParseException) {
    false
}
