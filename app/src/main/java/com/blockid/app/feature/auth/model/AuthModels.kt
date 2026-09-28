package com.blockid.app.feature.auth.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supabase User Session model.
 */
@Serializable
data class UserSession(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("user") val user: AuthUser,
    val expiresAtMillis: Long = System.currentTimeMillis() + (expiresIn * 1000),
)

/**
 * Supabase Authenticated User model.
 */
@Serializable
data class AuthUser(
    @SerialName("id") val id: String,
    @SerialName("phone") val phone: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("user_metadata") val userMetadata: Map<String, String> = emptyMap(),
)

/**
 * High-level centralized session states.
 */
sealed interface SessionState {
    object Initializing : SessionState
    object Unauthenticated : SessionState
    data class Authenticated(val session: UserSession) : SessionState
    data class BiometricLocked(val session: UserSession) : SessionState
    object SessionExpired : SessionState
}

/**
 * Email-based Authentication UI State.
 */
sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Success(val session: UserSession) : AuthUiState
    data class Error(val message: String, val isNetworkError: Boolean = false) : AuthUiState
}

/**
 * Whether the login screen is in sign-in or sign-up mode.
 */
enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
}
