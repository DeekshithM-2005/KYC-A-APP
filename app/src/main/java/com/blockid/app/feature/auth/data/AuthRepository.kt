package com.blockid.app.feature.auth.data

import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.auth.model.UserSession
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-level Authentication Repository
 *
 * Coordinates SupabaseAuthService and SessionManager.
 * Supports email/password authentication flow.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val authService: SupabaseAuthService,
    private val sessionManager: SessionManager,
    private val preferencesRepository: UserPreferencesRepository,
) {
    /**
     * Signs in or signs up with email + password.
     * Persists session on success.
     */
    suspend fun signInWithEmail(email: String, password: String): Result<UserSession> {
        val result = authService.signUpOrSignIn(email, password)
        result.onSuccess { session ->
            sessionManager.onAuthenticated(session)
        }
        return result
    }

    /**
     * Signs up a new account with email + password.
     * Persists session on success.
     */
    suspend fun signUpWithEmail(
        email: String,
        password: String,
        role: com.blockid.app.feature.access.domain.model.UserRole = com.blockid.app.feature.access.domain.model.UserRole.CUSTOMER,
        companyName: String? = null,
        registrationId: String? = null,
    ): Result<UserSession> {
        val result = authService.signUp(
            email = email,
            password = password,
            role = role.name,
            companyName = companyName,
            registrationId = registrationId,
        )
        result.onSuccess { session ->
            sessionManager.setUserRole(role)
            sessionManager.onAuthenticated(session)
        }
        return result
    }

    /**
     * Signs out the user, notifying remote Supabase endpoint and clearing local tokens.
     */
    suspend fun signOut(): Result<Unit> {
        val current = sessionManager.currentSession
        if (current != null) {
            authService.signOut(current.accessToken)
        }
        sessionManager.signOut()
        return Result.success(Unit)
    }

    /**
     * Sets biometric enable preference.
     */
    suspend fun setBiometricEnabled(enabled: Boolean) {
        preferencesRepository.setBiometricEnabled(enabled)
    }

    // ─── Legacy OTP methods (backward compat) ───────────────────

    /** @deprecated Use signInWithEmail instead */
    suspend fun sendOtp(phone: String): Result<Unit> = authService.sendOtp(phone)

    /** @deprecated Use signInWithEmail instead */
    suspend fun verifyOtp(phone: String, token: String): Result<UserSession> {
        val result = authService.verifyOtp(phone, token)
        result.onSuccess { session ->
            sessionManager.onAuthenticated(session)
        }
        return result
    }
}
