package com.blockid.app.feature.auth.domain

import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.core.security.AndroidKeystoreHelper
import com.blockid.app.feature.auth.model.AuthUser
import com.blockid.app.feature.auth.model.SessionState
import com.blockid.app.feature.auth.model.UserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralized Session Manager
 *
 * Single source of truth for user authentication and security lock state.
 * Controls session restoration, biometric lock state, and secure sign out.
 */
@Singleton
class SessionManager(
    private val keystoreHelper: AndroidKeystoreHelper?,
    private val preferencesRepository: UserPreferencesRepository?,
    @Suppress("UNUSED_PARAMETER") forTesting: Boolean,
) {
    @Inject
    constructor(
        keystoreHelper: AndroidKeystoreHelper,
        preferencesRepository: UserPreferencesRepository,
    ) : this(keystoreHelper, preferencesRepository, false)

    constructor() : this(null, null, true)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Initializing)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _isBiometricLocked = MutableStateFlow(false)
    val isBiometricLocked: StateFlow<Boolean> = _isBiometricLocked.asStateFlow()

    private val _userRole = MutableStateFlow(com.blockid.app.feature.access.domain.model.UserRole.USER)
    val userRole: StateFlow<com.blockid.app.feature.access.domain.model.UserRole> = _userRole.asStateFlow()

    fun setUserRole(role: com.blockid.app.feature.access.domain.model.UserRole) {
        _userRole.value = role
    }

    val currentSession: UserSession?
        get() = when (val state = _sessionState.value) {
            is SessionState.Authenticated -> state.session
            is SessionState.BiometricLocked -> state.session
            else -> null
        }

    val isAuthenticated: Boolean
        get() = _sessionState.value is SessionState.Authenticated

    /**
     * Testing helper to seed an authenticated session without Android Keystore.
     */
    fun setSessionForTesting(session: UserSession) {
        _isBiometricLocked.value = false
        _sessionState.value = SessionState.Authenticated(session)
    }

    /**
     * Initializes session state on startup:
     * Checks Keystore for stored encrypted session tokens and biometric preferences.
     */
    fun checkSession() {
        scope.launch {
            val stored = keystoreHelper?.getStoredSession()
            if (stored != null) {
                val user = AuthUser(
                    id = stored.userId,
                    phone = stored.phone,
                )
                val session = UserSession(
                    accessToken = stored.accessToken,
                    refreshToken = stored.refreshToken,
                    user = user,
                    expiresAtMillis = stored.expiresAt,
                )

                val isBiometricEnabled = preferencesRepository?.isBiometricEnabled?.first() ?: false
                if (isBiometricEnabled) {
                    _isBiometricLocked.value = true
                    _sessionState.value = SessionState.BiometricLocked(session)
                } else {
                    _isBiometricLocked.value = false
                    _sessionState.value = SessionState.Authenticated(session)
                }
            } else {
                _sessionState.value = SessionState.Unauthenticated
            }
        }
    }

    /**
     * Establishes a new authenticated session after login / OTP verification.
     */
    fun onAuthenticated(session: UserSession) {
        keystoreHelper?.saveSession(
            accessToken = session.accessToken,
            refreshToken = session.refreshToken,
            userId = session.user.id,
            phone = session.user.phone ?: "",
            expiresAt = session.expiresAtMillis,
        )
        _isBiometricLocked.value = false
        _sessionState.value = SessionState.Authenticated(session)
    }

    /**
     * Called when biometric authentication succeeds.
     */
    fun onBiometricUnlocked() {
        val current = currentSession
        if (current != null) {
            _isBiometricLocked.value = false
            _sessionState.value = SessionState.Authenticated(current)
        }
    }

    /**
     * Called when the app moves to background or is manually locked.
     */
    fun lockWithBiometrics() {
        val current = currentSession
        if (current != null) {
            scope.launch {
                val isBiometricEnabled = preferencesRepository?.isBiometricEnabled?.first() ?: false
                if (isBiometricEnabled) {
                    _isBiometricLocked.value = true
                    _sessionState.value = SessionState.BiometricLocked(current)
                }
            }
        }
    }

    /**
     * Signs out the user, clearing secure credentials while preserving preferences.
     */
    fun signOut() {
        keystoreHelper?.clearSession()
        _isBiometricLocked.value = false
        _sessionState.value = SessionState.Unauthenticated
    }

    /**
     * Handles expired tokens gracefully.
     */
    fun onSessionExpired() {
        keystoreHelper?.clearSession()
        _isBiometricLocked.value = false
        _sessionState.value = SessionState.SessionExpired
    }
}
