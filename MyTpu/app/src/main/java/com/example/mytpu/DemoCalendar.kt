package com.example.mytpu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import retrofit2.Response

internal sealed interface CalendarAvailability {
    data object Unknown : CalendarAvailability
    data object Loading : CalendarAvailability
    data object Hidden : CalendarAvailability
    data object Failed : CalendarAvailability
    data class Enabled(val group: String) : CalendarAvailability
}

internal data class CalendarState(
    val query: CalendarQuery,
    val result: CalendarResult? = null,
    val loading: Boolean = true,
    val error: Int? = null
)

internal class DemoCalendar(
    private val scope: CoroutineScope,
    private val api: CalendarApi,
    private val onExpired: () -> Unit
) {
    var availability by mutableStateOf<CalendarAvailability>(CalendarAvailability.Unknown)
        private set
    var state by mutableStateOf<CalendarState?>(null)
        private set
    private var discovery: Job? = null
    private var active: Job? = null

    fun discover(token: String) {
        if (availability != CalendarAvailability.Unknown && availability != CalendarAvailability.Failed) return
        availability = CalendarAvailability.Loading
        discovery = scope.launch {
            try {
                val response = api.availability("Bearer $token")
                val expired = sessionExpired(response)
                ensureActive()
                val offer = response.body()
                when {
                    expired -> {
                        onExpired()
                        availability = CalendarAvailability.Failed
                    }
                    response.code() == 404 -> availability = CalendarAvailability.Hidden
                    offer != null && !offer.demoGroup.isNullOrBlank() -> {
                        DataCache.put("calendar:availability", offer)
                        availability = CalendarAvailability.Enabled(offer.demoGroup)
                    }
                    else -> availability = cachedAvailability() ?: CalendarAvailability.Failed
                }
            } catch (_: IOException) {
                ensureActive()
                availability = cachedAvailability() ?: CalendarAvailability.Failed
            } catch (_: JsonParseException) {
                ensureActive()
                availability = cachedAvailability() ?: CalendarAvailability.Failed
            }
        }
    }

    fun select(view: String, date: String?, token: String) {
        val group = (availability as? CalendarAvailability.Enabled)?.group ?: return
        active?.cancel()
        val query = CalendarQuery(group, view, date)
        val pending = CalendarState(query, result = state?.result)
        state = pending
        active = scope.launch {
            try {
                val response = api.read("Bearer $token", query)
                val expired = sessionExpired(response)
                ensureActive()
                val calendar = response.body()
                when {
                    expired -> {
                        onExpired()
                        fail(pending)
                    }
                    response.code() == 504 -> fail(pending, R.string.schedule_timeout)
                    response.code() == 429 -> fail(pending, R.string.schedule_rate_limit)
                    calendar == null || calendar.source != "demo" || calendar.group != group -> fail(pending)
                    else -> {
                        DataCache.put(calendarKey(query), calendar)
                        state = CalendarState(query, calendar, loading = false)
                    }
                }
            } catch (_: IOException) {
                ensureActive()
                fail(pending)
            } catch (_: JsonParseException) {
                ensureActive()
                fail(pending)
            }
        }
    }

    fun close() {
        active?.cancel()
        state = null
    }

    fun reset() {
        close()
        discovery?.cancel()
        availability = CalendarAvailability.Unknown
    }

    private fun fail(pending: CalendarState, message: Int = R.string.calendar_error) {
        val cached = DataCache.get<CalendarResult>(calendarKey(pending.query), CalendarResult::class.java)
        state = if (cached != null && cached.source == "demo" && cached.group == pending.query.group) {
            CalendarState(pending.query, cached, loading = false, error = null)
        } else {
            pending.copy(loading = false, error = message)
        }
    }

    private fun cachedAvailability(): CalendarAvailability? =
        DataCache.get<DemoGroup>("calendar:availability", DemoGroup::class.java)
            ?.demoGroup?.takeIf { it.isNotBlank() }
            ?.let { CalendarAvailability.Enabled(it) }

    private fun calendarKey(query: CalendarQuery): String =
        "calendar:${query.group}:${query.view}:${query.date.orEmpty()}"

    private fun sessionExpired(response: Response<*>): Boolean = response.errorBody()?.use { body ->
        if (response.code() != 401) return@use false
        val data = JsonParser.parseString(body.string())
        data.isJsonObject && data.asJsonObject.get("error")?.let { it.isJsonPrimitive && it.asString == "session_required" } == true
    } ?: false
}
