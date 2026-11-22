package com.example.mytpu

import com.google.gson.JsonParser
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Response

class DemoCalendarTest {
    @Test
    fun dateNavigationCrossesMonthAndYearBoundaries() {
        assertEquals("2026-11-30", CalendarDates.monday("2026-12-06"))
        assertEquals("2027-01-01", CalendarDates.shift("2026-12-25", 7))
        assertEquals("2026-12-25", CalendarDates.shift("2027-01-01", -7))
    }

    @Test
    fun rejectsLateResponseAfterNewSelectionAndAfterClosing() = runBlocking {
        val late = CompletableDeferred<CalendarResult>()
        val afterClose = CompletableDeferred<CalendarResult>()
        val api = object : CalendarApi {
            override suspend fun availability(authorization: String) = Response.success(DemoGroup(GROUP))

            override suspend fun read(authorization: String, selection: CalendarQuery): Response<CalendarResult> {
                val result = when (selection.date) {
                    "2026-11-23" -> withContext(NonCancellable) { late.await() }
                    "2026-11-24" -> withContext(NonCancellable) { afterClose.await() }
                    else -> day("2026-11-25")
                }
                return Response.success(result)
            }
        }
        val calendar = DemoCalendar(this, api) { error("Сессия должна быть действительна") }
        calendar.discover("test")
        yield()
        assertEquals(CalendarAvailability.Enabled(GROUP), calendar.availability)
        calendar.select("day", "2026-11-23", "test")
        yield()
        calendar.select("day", "2026-11-25", "test")
        yield()
        assertEquals("2026-11-25", calendar.state?.result?.selectedDate)
        late.complete(day("2026-11-23"))
        yield()
        assertEquals("2026-11-25", calendar.state?.result?.selectedDate)
        calendar.select("day", "2026-11-24", "test")
        yield()
        calendar.reset()
        afterClose.complete(day("2026-11-24"))
        yield()
        assertNull(calendar.state)
        assertEquals(CalendarAvailability.Unknown, calendar.availability)
    }

    @Test
    fun expiresSessionAndDisplaysTimeout() = runBlocking {
        var expired = false
        val api = object : CalendarApi {
            override suspend fun availability(authorization: String) = Response.success(DemoGroup(GROUP))
            override suspend fun read(authorization: String, selection: CalendarQuery): Response<CalendarResult> =
                when (selection.view) {
                    "week" -> Response.error(504, ResponseBody.create(null, ""))
                    "key" -> Response.error(401, ResponseBody.create(null, """{"error":"unauthorized"}"""))
                    else -> Response.error(401, ResponseBody.create(null, """{"error":"session_required"}"""))
                }
        }
        val calendar = DemoCalendar(this, api) { expired = true }
        calendar.discover("test")
        yield()
        calendar.select("week", null, "test")
        yield()
        assertEquals(R.string.schedule_timeout, calendar.state?.error)
        calendar.select("key", null, "test")
        yield()
        assertEquals(R.string.calendar_error, calendar.state?.error)
        assertEquals(false, expired)
        calendar.select("day", null, "test")
        yield()
        assertEquals(true, expired)
    }

    @Test
    fun retrofitUsesSameBearerRouteForDiscoveryAndReading() = runBlocking {
        val received = LinkedBlockingQueue<List<String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            try {
                received.add(listOf(exchange.requestMethod, exchange.requestURI.toString(),
                    exchange.requestHeaders.getFirst("Authorization").orEmpty(),
                    exchange.requestBody.bufferedReader().use { it.readText() }))
                val payload = if (exchange.requestMethod == "GET") """{"demoGroup":"$GROUP"}""" else """
                    {"group":"$GROUP","source":"demo","timeZone":"Asia/Tomsk","selectedDate":"2026-11-25",
                    "weekStart":"2026-11-23","minDate":"2026-11-16","maxDate":"2026-12-06",
                    "days":[{"date":"2026-11-25","lessons":[]}]}
                """.trimIndent()
                val bytes = payload.toByteArray()
                exchange.responseHeaders.set("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            val api = ApiClient.calendarApi("http://127.0.0.1:${server.address.port}/")
            val path = "/api/ai/schedule/calendar"
            assertEquals(DemoGroup(GROUP), api.availability("Bearer test").body())
            assertEquals(listOf("GET", path, "Bearer test", ""), received.poll(1, TimeUnit.SECONDS))
            assertEquals(day("2026-11-25"), api.read("Bearer test", CalendarQuery(GROUP, "day")).body())
            val post = requireNotNull(received.poll(1, TimeUnit.SECONDS))
            assertEquals(listOf("POST", path, "Bearer test"), post.take(3))
            assertEquals(JsonParser.parseString("""{"group":"$GROUP","view":"day"}"""), JsonParser.parseString(post[3]))
        } finally {
            server.stop(0)
        }
    }

    private fun day(date: String) = CalendarResult(GROUP, "demo", "Asia/Tomsk", date, "2026-11-23",
        "2026-11-16", "2026-12-06", listOf(CalendarDay(date, emptyList())))

    private companion object {
        const val GROUP = "ДЕМО-01"
    }
}
