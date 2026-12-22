package com.example.mytpu

import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    var uiState by mutableStateOf<UiState>(UiState.SignIn())
        private set
    var isLoggingOut by mutableStateOf(false)
        private set
    var logoutError by mutableStateOf(false)
        private set
    var mlUserInput by mutableStateOf("")
        private set
    var mlQuestion by mutableStateOf("")
        private set
    var mlResponse by mutableStateOf("")
        private set
    var mlSources by mutableStateOf<List<ChatSource>>(emptyList())
        private set
    var mlCards by mutableStateOf<List<AssistantCard>>(emptyList())
        private set
    var mlStatus by mutableStateOf<String?>(null)
        private set
    var chatError by mutableStateOf<Int?>(null)
        private set
    var isMLProcessing by mutableStateOf(false)
        private set

    private var verifier: String? = null
    private var token: String? = null
    private var conversationId: String? = null
    private var chatRequest: Job? = null
    private var chatGeneration = 0L
    private val schedule = ScheduleSearch(viewModelScope, ApiClient.schedule) {
        clearSession(R.string.auth_expired)
    }
    val scheduleState: ScheduleState get() = schedule.state
    private val calendar = DemoCalendar(viewModelScope, ApiClient.calendar) {}
    private val academic = AcademicReader(ApiClient.academic)
    internal val calendarAvailability: CalendarAvailability get() = calendar.availability
    internal val calendarState: CalendarState? get() = calendar.state

    init {
        val stored = SessionStore.load()
        if (stored != null) {
            token = stored.token
            uiState = UiState.SignedIn(stored.profile)
            verifyStoredSession(stored.token)
        }
    }

    /** Сессия из хранилища сразу открывает приложение; сервер лишь подтверждает её, пока есть сеть. */
    private fun verifyStoredSession(current: String) {
        viewModelScope.launch {
            try {
                val response = ApiClient.auth.me("Bearer $current")
                response.errorBody()?.close()
                if (token != current || isLoggingOut) return@launch
                when {
                    response.isSuccessful -> response.body()?.takeIf { it.id.isNotBlank() }?.let { profile ->
                        SessionStore.save(current, profile)
                        if (uiState is UiState.SignedIn) uiState = UiState.SignedIn(profile)
                    }
                    response.code() == 401 -> clearSession(R.string.auth_expired)
                }
            } catch (_: IOException) {
                // Без сети остаёмся в сохранённой сессии и работаем с кэшем.
            }
        }
    }

    internal fun discoverCalendar() {
        val current = token ?: return
        if (!isLoggingOut) calendar.discover(current)
    }

    internal fun selectCalendar(view: String, date: String?) {
        val current = token ?: return
        if (!isLoggingOut) calendar.select(view, date, current)
    }

    internal fun closeCalendar() = calendar.close()

    internal suspend fun readAcademic(resource: AcademicResource, date: String? = null): AcademicState {
        val current = token ?: return AcademicState.SignInRequired
        if (isLoggingOut) return AcademicState.SignInRequired
        val week = if (resource == AcademicResource.SCHEDULE) {
            date?.let(::mondayIso) ?: weekMondayIso()
        } else null
        val result = academic.read(resource, current, week)
        if (token != current || isLoggingOut) return AcademicState.SignInRequired
        return when (result) {
            is AcademicState.Disciplines -> {
                DataCache.put(academicKey(resource, week), result.rows)
                result
            }
            is AcademicState.Schedule -> {
                DataCache.put(academicKey(resource, week), result.rows)
                result
            }
            is AcademicState.Grades -> {
                DataCache.put(academicKey(resource, week), result.rows)
                result
            }
            is AcademicState.Absences -> {
                DataCache.put(academicKey(resource, week), result.rows)
                result
            }
            AcademicState.SignInRequired -> {
                val rejected = sessionRejectedByServer { ApiClient.auth.me("Bearer $current") }
                if (token != current || isLoggingOut) return AcademicState.SignInRequired
                if (rejected) {
                    clearSession(R.string.auth_expired)
                    result
                } else {
                    // identity сессию подтвердил: это ошибка учебного маршрута, а не выход из приложения.
                    AcademicState.Failure(R.string.academic_error, retry = true)
                }
            }
            is AcademicState.Failure -> cachedAcademic(resource, week) ?: result
            else -> result
        }
    }

    /** v3 — с полями teacher/building/kind и посещениями; старые записи кэша не смешиваем. */
    private fun academicKey(resource: AcademicResource, week: String?) =
        "academic:v4:${resource.name}" + (if (week != null) ":$week" else "")

    private fun cachedAcademic(resource: AcademicResource, week: String?): AcademicState? = when (resource) {
        AcademicResource.SCHEDULE -> DataCache.get<List<AcademicLesson>>(
            academicKey(resource, week), object : TypeToken<List<AcademicLesson>>() {}.type
        )?.let { AcademicState.Schedule(it) }
        AcademicResource.GRADES -> DataCache.get<List<DisciplineRow>>(
            academicKey(resource, week), object : TypeToken<List<DisciplineRow>>() {}.type
        )?.let { AcademicState.Disciplines(it) }
            ?: DataCache.get<List<AcademicGrade>>(
                academicKey(resource, week), object : TypeToken<List<AcademicGrade>>() {}.type
            )?.let { AcademicState.Grades(it) }
        AcademicResource.ABSENCES -> DataCache.get<List<AcademicAbsence>>(
            academicKey(resource, week), object : TypeToken<List<AcademicAbsence>>() {}.type
        )?.let { AcademicState.Absences(it) }
            ?: DataCache.get<List<DisciplineRow>>(
                academicKey(resource, week), object : TypeToken<List<DisciplineRow>>() {}.type
            )?.let { rows ->
                AcademicState.Absences(rows.map { row ->
                    AcademicAbsence(row.name, row.detail?.missedContactHours, row.classroomHours, row.kind)
                })
            }
    }

    fun searchSchedule(query: String) {
        val current = token ?: return
        if (!isLoggingOut) schedule.submit(query, current)
    }

    fun closeSchedule() {
        schedule.reset()
        calendar.reset()
    }

    fun loginUrl(): Uri {
        DataCache.clear()
        val random = ByteArray(32).also(SecureRandom()::nextBytes)
        val key = encode(random)
        verifier = key
        return Uri.parse(BuildConfig.WEB_ORIGIN).buildUpon()
            .appendEncodedPath("api/auth/mobile/start")
            .appendQueryParameter("challenge", challenge(key))
            .build()
    }

    fun browserUnavailable() {
        verifier = null
        uiState = UiState.SignIn(R.string.auth_browser_error)
    }

    fun finishLogin(result: Uri) {
        if (!isReturn(result)) return
        val key = verifier
        if (key == null) {
            if (uiState is UiState.SignIn) uiState = UiState.SignIn(R.string.auth_login_error)
            return
        }
        if (result.getQueryParameter("attempt") != challenge(key)) return
        verifier = null
        val code = result.getQueryParameter("code")
        if (code.isNullOrBlank() || result.getQueryParameter("error") != null) {
            uiState = UiState.SignIn(R.string.auth_login_error)
            return
        }

        uiState = UiState.Loading
        viewModelScope.launch {
            val session = try {
                ApiClient.auth.exchange(MobileExchange(code, key)).body()
            } catch (_: IOException) {
                null
            }
            if (session == null) {
                uiState = UiState.SignIn(R.string.auth_login_error)
            } else {
                token = session.token
                SessionStore.save(session.token, session.profile)
                uiState = UiState.SignedIn(session.profile)
            }
        }
    }

    fun logout(openBrowser: (Uri) -> Unit) {
        val current = token ?: return
        if (isLoggingOut) return
        isLoggingOut = true
        logoutError = false
        viewModelScope.launch {
            try {
                val response = ApiClient.auth.logout("Bearer $current")
                if (response.isSuccessful || response.code() == 401) {
                    clearSession()
                    val redirect = response.body()?.redirect?.let(Uri::parse)
                    if (redirect?.scheme == "https" && redirect.host == "oauth.tpu.ru"
                        && redirect.path == "/auth/logout"
                    ) {
                        openBrowser(redirect)
                    }
                } else {
                    logoutError = true
                }
            } catch (_: IOException) {
                logoutError = true
            } finally {
                isLoggingOut = false
            }
        }
    }

    fun updateMLInput(text: String) {
        mlUserInput = text
    }

    fun sendToNeuralNetwork() {
        sendMessage(mlUserInput)
    }

    fun retryChat() {
        if (chatError != null) sendMessage(mlQuestion)
    }

    fun newConversation() {
        chatGeneration++
        chatRequest?.cancel()
        chatRequest = null
        conversationId = null
        mlUserInput = ""
        mlQuestion = ""
        mlResponse = ""
        mlSources = emptyList()
        mlCards = emptyList()
        mlStatus = null
        chatError = null
        isMLProcessing = false
    }

    private fun sendMessage(input: String) {
        val current = token ?: return
        val message = input.trim()
        if (isMLProcessing || isLoggingOut || message.isBlank()) return
        if (input == mlUserInput) mlUserInput = ""
        mlQuestion = message
        mlResponse = ""
        mlSources = emptyList()
        mlCards = emptyList()
        mlStatus = null
        isMLProcessing = true
        chatError = null
        val generation = ++chatGeneration
        val requestedConversation = conversationId
        chatRequest = viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = ApiClient.assistant.streamMessage("Bearer $current", MLRequest(message, requestedConversation))
                if (token != current || chatGeneration != generation) {
                    response.errorBody()?.close()
                    return@launch
                }
                if (!response.isSuccessful) {
                    val errorBody = response.errorBody()?.string()
                    when {
                        response.code() == 401 -> {
                            if (isSessionRequiredError(errorBody)) clearSession(R.string.auth_expired)
                            else chatError = R.string.chat_error
                        }
                        response.code() == 404 && requestedConversation != null -> {
                            conversationId = null
                            chatError = R.string.chat_expired
                        }
                        else -> chatError = R.string.chat_error
                    }
                    return@launch
                }
                val body = response.body() ?: run {
                    chatError = R.string.chat_error
                    return@launch
                }
                body.use { stream ->
                    stream.charStream().buffered().use { reader ->
                        readChatStream(reader) { event ->
                            if (token != current || chatGeneration != generation) return@readChatStream
                            when (event) {
                                is ChatStreamEvent.Meta -> conversationId = event.conversationId
                                is ChatStreamEvent.Status -> mlStatus = event.label
                                is ChatStreamEvent.Delta -> {
                                    mlResponse += event.text
                                    mlStatus = null
                                }
                                is ChatStreamEvent.Card -> mlCards = mlCards + event.card
                                is ChatStreamEvent.Sources -> {
                                    val existing = mlSources.mapNotNull { it.url }.toSet()
                                    mlSources = mlSources + event.sources.filter {
                                        it.safeUrl() != null && it.url !in existing
                                    }
                                }
                                is ChatStreamEvent.Error -> {
                                    mlStatus = null
                                    if (event.code == "conversation_not_found") {
                                        conversationId = null
                                        chatError = R.string.chat_expired
                                    } else {
                                        chatError = R.string.chat_error
                                    }
                                }
                                ChatStreamEvent.Done -> mlStatus = null
                            }
                        }
                    }
                }
                if (token == current && chatGeneration == generation &&
                    mlResponse.isBlank() && mlCards.isEmpty() && chatError == null
                ) {
                    chatError = R.string.chat_error
                }
            } catch (_: IOException) {
                if (token == current && chatGeneration == generation) chatError = R.string.chat_error
            } finally {
                if (token == current && chatGeneration == generation) {
                    isMLProcessing = false
                    mlStatus = null
                    chatRequest = null
                }
            }
        }
    }

    private fun clearSession(error: Int? = null) {
        token = null
        SessionStore.clear()
        DataCache.clear()
        schedule.reset()
        calendar.reset()
        newConversation()
        uiState = UiState.SignIn(error)
    }

    private fun isReturn(uri: Uri): Boolean {
        if (uri.scheme == "https" && uri.host == BuildConfig.APP_LINK_HOST && uri.path == "/auth/return") {
            return true
        }
        return BuildConfig.DEBUG && uri.scheme == "mytpu-demo" && uri.host == "auth" && uri.path == "/return"
    }

    private fun encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun challenge(key: String): String =
        encode(MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.US_ASCII)))
}
