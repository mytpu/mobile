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
import kotlinx.coroutines.Job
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
    var chatError by mutableStateOf<Int?>(null)
        private set
    var isMLProcessing by mutableStateOf(false)
        private set

    private data class LoginAttempt(val verifier: String, val binding: String)

    private var loginAttempt: LoginAttempt? = null
    private var token: String? = null
    private var conversationId: String? = null
    private var chatRequest: Job? = null
    private var chatGeneration = 0L
    private val schedule = ScheduleSearch(viewModelScope, ApiClient.schedule) {
        clearSession(R.string.auth_expired)
    }
    val scheduleState: ScheduleState get() = schedule.state
    private val calendar = DemoCalendar(viewModelScope, ApiClient.calendar) { clearSession(R.string.auth_expired) }
    private val academic = AcademicReader(ApiClient.academic)
    internal val calendarAvailability: CalendarAvailability get() = calendar.availability
    internal val calendarState: CalendarState? get() = calendar.state

    internal fun discoverCalendar() {
        val current = token ?: return
        if (!isLoggingOut) calendar.discover(current)
    }

    internal fun selectCalendar(view: String, date: String?) {
        val current = token ?: return
        if (!isLoggingOut) calendar.select(view, date, current)
    }

    internal fun closeCalendar() = calendar.close()

    internal suspend fun readAcademic(resource: AcademicResource): AcademicState {
        val current = token ?: return AcademicState.SignInRequired
        if (isLoggingOut) return AcademicState.SignInRequired
        val result = academic.read(resource, current)
        if (token != current || isLoggingOut) return AcademicState.SignInRequired
        if (result == AcademicState.SignInRequired) clearSession(R.string.auth_expired)
        return result
    }

    fun searchSchedule(query: String) {
        val current = token ?: return
        if (!isLoggingOut) schedule.submit(query, current)
    }

    fun closeSchedule() {
        schedule.reset()
        calendar.reset()
    }

    fun startLogin(openBrowser: (Uri) -> Boolean) {
        if (uiState !is UiState.SignIn) return
        loginAttempt = null
        uiState = UiState.Loading
        val random = ByteArray(32).also(SecureRandom()::nextBytes)
        val key = encode(random)
        viewModelScope.launch {
            val start = try {
                val response = ApiClient.auth.prepare(MobilePrepare(challenge(key)))
                response.errorBody()?.close()
                response.body()
            } catch (_: IOException) {
                null
            } catch (_: com.google.gson.JsonParseException) {
                null
            }
            if (start == null || !validToken(start.ticket) || !validToken(start.attempt)) {
                uiState = UiState.SignIn(R.string.auth_login_error)
                return@launch
            }
            loginAttempt = LoginAttempt(key, start.attempt)
            uiState = UiState.SignIn()
            val url = Uri.parse(BuildConfig.WEB_ORIGIN).buildUpon()
                .appendEncodedPath("api/auth/mobile/start")
                .appendQueryParameter("ticket", start.ticket)
                .build()
            if (!openBrowser(url)) {
                loginAttempt = null
                uiState = UiState.SignIn(R.string.auth_browser_error)
            }
        }
    }

    fun finishLogin(result: Uri) {
        if (!isReturn(result)) return
        val attempt = loginAttempt
        if (attempt == null) {
            if (uiState is UiState.SignIn) uiState = UiState.SignIn(R.string.auth_login_error)
            return
        }
        if (result.getQueryParameters("attempt").singleOrNull() != attempt.binding) return
        loginAttempt = null
        val code = result.getQueryParameters("code").singleOrNull()
        if (code == null || !validToken(code) || result.getQueryParameter("error") != null) {
            uiState = UiState.SignIn(R.string.auth_login_error)
            return
        }

        uiState = UiState.Loading
        viewModelScope.launch {
            val session = try {
                val response = ApiClient.auth.exchange(MobileExchange(code, attempt.verifier, attempt.binding))
                response.errorBody()?.close()
                response.body()
            } catch (_: IOException) {
                null
            } catch (_: com.google.gson.JsonParseException) {
                null
            }
            if (session == null) {
                uiState = UiState.SignIn(R.string.auth_login_error)
            } else {
                token = session.token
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
        isMLProcessing = true
        chatError = null
        val generation = ++chatGeneration
        val requestedConversation = conversationId
        chatRequest = viewModelScope.launch {
            try {
                val response = ApiClient.assistant.sendMessage("Bearer $current", MLRequest(message, requestedConversation))
                if (token != current || chatGeneration != generation) {
                    response.errorBody()?.close()
                    return@launch
                }
                val answer = response.body()
                response.errorBody()?.close()
                when {
                    response.code() == 401 -> clearSession(R.string.auth_expired)
                    response.code() == 404 && requestedConversation != null -> {
                        conversationId = null
                        chatError = R.string.chat_expired
                    }
                    answer == null || answer.message.isBlank() -> chatError = R.string.chat_error
                    else -> {
                        conversationId = answer.conversationId
                        mlResponse = answer.message
                        mlSources = answer.sources.orEmpty().filterNotNull().filter { it.safeUrl() != null }
                    }
                }
            } catch (_: IOException) {
                if (token == current && chatGeneration == generation) chatError = R.string.chat_error
            } finally {
                if (token == current && chatGeneration == generation) {
                    isMLProcessing = false
                    chatRequest = null
                }
            }
        }
    }

    private fun clearSession(error: Int? = null) {
        token = null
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

    private fun validToken(value: String?): Boolean = value != null && loginToken.matches(value)

    private companion object {
        val loginToken = Regex("[A-Za-z0-9_-]{43}")
    }
}
