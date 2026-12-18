package com.example.mytpu

data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val photo: String? = null
)

class MobileExchange(val code: String, val verifier: String)
class MobileSession(val token: String, val profile: UserProfile)
data class LogoutResult(val redirect: String)

sealed interface UiState {
    data object Loading : UiState
    data class SignIn(val error: Int? = null) : UiState
    data class SignedIn(val profile: UserProfile) : UiState
}
