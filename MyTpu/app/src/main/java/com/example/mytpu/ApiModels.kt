package com.example.mytpu

data class UserProfile(val id: String, val name: String, val email: String)

class MobilePrepare(val challenge: String)
class MobileStart(val ticket: String, val attempt: String)
class MobileExchange(val code: String, val verifier: String, val attempt: String)
class MobileSession(val token: String, val profile: UserProfile)
data class LogoutResult(val redirect: String)

sealed interface UiState {
    data object Loading : UiState
    data class SignIn(val error: Int? = null) : UiState
    data class SignedIn(val profile: UserProfile) : UiState
}
