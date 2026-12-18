package com.example.mytpu

import com.google.gson.JsonParser
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetSocketAddress
import java.util.concurrent.CompletableFuture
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

class ScheduleSearchTest {
    @Test
    fun retrofitSendsPostJsonAndBearerToScheduleRoute() = runBlocking {
        val captured = CompletableFuture<List<String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            try {
                captured.complete(listOf(
                    exchange.requestMethod,
                    exchange.requestURI.toString(),
                    exchange.requestHeaders.getFirst("Authorization").orEmpty(),
                    exchange.requestHeaders.getFirst("Content-Type").orEmpty(),
                    exchange.requestBody.bufferedReader().use { it.readText() }
                ))
                val reply = """
                    {"total":1,"items":[{"name":"8К31","kind":"группа","hint":null,"url":"$CALENDAR"}]}
                """.trimIndent().toByteArray()
                exchange.responseHeaders.set("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, reply.size.toLong())
                exchange.responseBody.use { it.write(reply) }
            } finally {
                exchange.close()
            }
        }
        server.start()
        try {
            val api = ApiClient.scheduleApi("http://127.0.0.1:${server.address.port}/")
            val response = api.search("Bearer test-session", ScheduleQuery("8К31"))
            val request = captured.get(1, TimeUnit.SECONDS)
            assertEquals(listOf("POST", "/api/ai/schedule/search", "Bearer test-session"), request.take(3))
            assertEquals("application/json", request[3].substringBefore(';'))
            assertEquals("8К31", JsonParser.parseString(request[4]).asJsonObject.get("query").asString)
            assertEquals(ScheduleResults(1, listOf(ScheduleItem("8К31", "группа", null, CALENDAR))), response.body())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun sendsTrimmedQueryWithBearerAndPreservesResult() = runBlocking {
        val results = ScheduleResults(1, listOf(ScheduleItem("8К31", "Группа", null, CALENDAR)))
        val search = ScheduleSearch(this, api { auth, query ->
            assertEquals("Bearer session", auth)
            assertEquals(ScheduleQuery("8К31"), query)
            Response.success(results)
        }) { error("Сессия должна быть действительна") }

        search.submit(" 8К31 ", "session")
        assertEquals(ScheduleState.Loading, search.state)
        yield()
        assertEquals(ScheduleState.Ready(results), search.state)
        search.submit(" ".repeat(8), "session")
        assertEquals(ScheduleState.Error(R.string.schedule_invalid), search.state)
    }

    @Test
    fun ignoresSupersededAndResetRequestsEvenIfNetworkFinishes() = runBlocking {
        val oldResponse = CompletableDeferred<Response<ScheduleResults>>()
        val afterReset = CompletableDeferred<Response<ScheduleResults>>()
        val empty = ScheduleResults(0, emptyList())
        val search = ScheduleSearch(this, api { _, query ->
            when (query.query) {
                "старый" -> withContext(NonCancellable) { oldResponse.await() }
                "после выхода" -> withContext(NonCancellable) { afterReset.await() }
                else -> Response.success(empty)
            }
        }) { error("Сессия должна быть действительна") }

        search.submit("старый", "session")
        yield()
        search.submit("новый", "session")
        yield()
        assertEquals(ScheduleState.Ready(empty), search.state)
        oldResponse.complete(Response.success(ScheduleResults(1, listOf(ScheduleItem("8К31", "группа", null, CALENDAR)))))
        yield()
        assertEquals(ScheduleState.Ready(empty), search.state)

        search.submit("после выхода", "session")
        yield()
        search.reset()
        afterReset.complete(httpError(401))
        yield()
        assertEquals(ScheduleState.Idle, search.state)
    }

    @Test
    fun reportsTimeoutAndNetworkFailureAndClearsExpiredSession() = runBlocking {
        val search = ScheduleSearch(this, api { _, query ->
            when (query.query) {
                "сеть" -> throw IOException()
                "таймаут" -> httpError(504)
                else -> httpError(401)
            }
        }, onExpired = { expired = true })

        search.submit("сеть", "session")
        yield()
        assertEquals(ScheduleState.Error(R.string.schedule_error, "сеть"), search.state)
        search.submit("таймаут", "session")
        yield()
        assertEquals(ScheduleState.Error(R.string.schedule_timeout, "таймаут"), search.state)
        search.submit("8К31", "session")
        yield()
        assertEquals(true, expired)
    }

    @Test
    fun onlyOpensHttpsCalendarsOnTpuHost() {
        val item = ScheduleItem("8К31", "Группа", null, CALENDAR)
        assertEquals(CALENDAR, item.calendarUrl())
        for (url in listOf("http://rasp.tpu.ru", "https://rasp.tpu.ru.example", "https://rasp.tpu.ru:8080",
            "https://rasp.tpu.ru@example.org", "https://example.org@rasp.tpu.ru", "javascript:alert(1)", "/rasp")) {
            assertNull(item.copy(url = url).calendarUrl())
        }
    }

    private var expired = false

    private fun httpError(code: Int): Response<ScheduleResults> = Response.error(code, ResponseBody.create(null, ""))

    private fun api(request: suspend (String, ScheduleQuery) -> Response<ScheduleResults>) =
        object : ScheduleApi {
            override suspend fun search(authorization: String, query: ScheduleQuery): Response<ScheduleResults> =
                request(authorization, query)
        }

    private companion object {
        const val CALENDAR = "https://rasp.tpu.ru/redirect/kalendar.html?hash=demo"
    }
}
