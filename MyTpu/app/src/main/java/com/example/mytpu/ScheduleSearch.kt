package com.example.mytpu

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

sealed interface ScheduleState {
    data object Idle : ScheduleState
    data object Loading : ScheduleState
    data class Ready(val results: ScheduleResults) : ScheduleState
    data class Error(val message: Int, val retryQuery: String? = null) : ScheduleState
}

internal class ScheduleSearch(
    private val scope: CoroutineScope,
    private val api: ScheduleApi,
    private val onExpired: () -> Unit
) {
    var state by mutableStateOf<ScheduleState>(ScheduleState.Idle)
        private set
    private var active: Job? = null

    fun submit(input: String, token: String) {
        active?.cancel()
        val query = input.trim()
        if (query.isEmpty() || query.length > 100) {
            state = ScheduleState.Error(R.string.schedule_invalid)
            return
        }
        state = ScheduleState.Loading
        active = scope.launch {
            try {
                val response = api.search("Bearer $token", ScheduleQuery(query))
                response.errorBody()?.close()
                ensureActive()
                val results = response.body()
                when {
                    response.code() == 401 -> onExpired()
                    response.code() == 504 -> fail(query, R.string.schedule_timeout)
                    response.code() == 429 -> fail(query, R.string.schedule_rate_limit)
                    results == null -> fail(query)
                    else -> {
                        DataCache.put("schedule:$query", results)
                        state = ScheduleState.Ready(results)
                    }
                }
            } catch (_: IOException) {
                ensureActive()
                fail(query)
            } catch (_: JsonParseException) {
                ensureActive()
                fail(query)
            }
        }
    }

    fun reset() {
        active?.cancel()
        state = ScheduleState.Idle
    }

    private fun fail(query: String, message: Int = R.string.schedule_error) {
        val cached = DataCache.get<ScheduleResults>("schedule:$query", ScheduleResults::class.java)
        state = if (cached != null) ScheduleState.Ready(cached) else ScheduleState.Error(message, query)
    }
}
