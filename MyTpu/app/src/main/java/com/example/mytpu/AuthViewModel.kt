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
    var mlResponse by mutableStateOf("")
        private set
    var chatError by mutableStateOf<Int?>(null)
        private set
    var isMLProcessing by mutableStateOf(false)
        private set

    private var verifier: String? = null
    private var token: String? = null
    private var conversationId: String? = null
    private val schedule = ScheduleSearch(viewModelScope, ApiClient.schedule) {
        clearSession(R.string.auth_expired)
    }
    val scheduleState: ScheduleState get() = schedule.state
    private val calendar = DemoCalendar(viewModelScope, ApiClient.calendar) { clearSession(R.string.auth_expired) }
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

    fun searchSchedule(query: String) {
        val current = token ?: return
        if (!isLoggingOut) schedule.submit(query, current)
    }

    fun closeSchedule() {
        schedule.reset()
        calendar.reset()
    }

    fun loginUrl(): Uri {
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
        val current = token ?: return
        if (isMLProcessing || isLoggingOut || mlUserInput.isBlank()) return
        val message = mlUserInput
        isMLProcessing = true
        chatError = null
        viewModelScope.launch {
            try {
                val response = ApiClient.assistant.sendMessage("Bearer $current", MLRequest(message, conversationId))
                if (token != current) return@launch
                val answer = response.body()
                when {
                    response.code() == 401 -> clearSession(R.string.auth_expired)
                    response.code() == 404 && conversationId != null -> {
                        conversationId = null
                        chatError = R.string.chat_expired
                    }
                    answer == null || answer.message.isBlank() -> chatError = R.string.chat_error
                    else -> {
                        conversationId = answer.conversationId
                        mlResponse = answer.message
                    }
                }
            } catch (_: IOException) {
                if (token == current) chatError = R.string.chat_error
            } finally {
                isMLProcessing = false
            }
        }
    }

    private fun clearSession(error: Int? = null) {
        token = null
        schedule.reset()
        calendar.reset()
        conversationId = null
        mlUserInput = ""
        mlResponse = ""
        chatError = null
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
