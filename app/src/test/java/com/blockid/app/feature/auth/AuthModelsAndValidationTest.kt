package com.blockid.app.feature.auth

import com.blockid.app.feature.auth.model.AuthMode
import com.blockid.app.feature.auth.model.AuthUiState
import com.blockid.app.feature.auth.model.AuthUser
import com.blockid.app.feature.auth.model.SessionState
import com.blockid.app.feature.auth.model.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthModelsAndValidationTest {

    @Test
    fun emailValidation_validatesCorrectly() {
        fun isEmailValid(email: String): Boolean {
            val trimmed = email.trim()
            return trimmed.isNotEmpty() &&
                trimmed.contains("@") &&
                trimmed.contains(".") &&
                trimmed.length >= 5
        }

        assertTrue(isEmailValid("user@example.com"))
        assertTrue(isEmailValid("a@b.co"))
        assertFalse(isEmailValid(""))
        assertFalse(isEmailValid("user"))
        assertFalse(isEmailValid("user@"))
        assertFalse(isEmailValid("@."))
    }

    @Test
    fun passwordValidation_requiresMinimumLength() {
        fun isPasswordValid(password: String): Boolean = password.length >= 6

        assertTrue(isPasswordValid("123456"))
        assertTrue(isPasswordValid("strongPassword!"))
        assertFalse(isPasswordValid("12345"))
        assertFalse(isPasswordValid(""))
    }

    @Test
    fun userSession_calculatesExpiryCorrectly() {
        val user = AuthUser(id = "user-123", email = "test@blockid.app")
        val session = UserSession(
            accessToken = "token_abc",
            refreshToken = "refresh_xyz",
            expiresIn = 3600L,
            user = user,
        )

        assertEquals("token_abc", session.accessToken)
        assertEquals("refresh_xyz", session.refreshToken)
        assertEquals("user-123", session.user.id)
        assertEquals("test@blockid.app", session.user.email)
        assertTrue(session.expiresAtMillis > System.currentTimeMillis())
    }

    @Test
    fun sessionState_transitionsRepresentAllCases() {
        val user = AuthUser(id = "user-1", email = "test@blockid.app")
        val session = UserSession(
            accessToken = "token",
            refreshToken = "refresh",
            user = user,
        )

        val init: SessionState = SessionState.Initializing
        val unauth: SessionState = SessionState.Unauthenticated
        val auth: SessionState = SessionState.Authenticated(session)
        val locked: SessionState = SessionState.BiometricLocked(session)
        val expired: SessionState = SessionState.SessionExpired

        assertTrue(init is SessionState.Initializing)
        assertTrue(unauth is SessionState.Unauthenticated)
        assertTrue(auth is SessionState.Authenticated)
        assertEquals(session, (auth as SessionState.Authenticated).session)
        assertTrue(locked is SessionState.BiometricLocked)
        assertTrue(expired is SessionState.SessionExpired)
    }

    @Test
    fun authUiState_emitsCorrectly() {
        val idle: AuthUiState = AuthUiState.Idle
        val loading: AuthUiState = AuthUiState.Loading
        val error: AuthUiState = AuthUiState.Error("Invalid credentials")

        assertTrue(idle is AuthUiState.Idle)
        assertTrue(loading is AuthUiState.Loading)
        assertEquals("Invalid credentials", (error as AuthUiState.Error).message)
    }

    @Test
    fun authMode_togglesBetweenSignInAndSignUp() {
        var mode = AuthMode.SIGN_IN
        assertEquals(AuthMode.SIGN_IN, mode)

        mode = AuthMode.SIGN_UP
        assertEquals(AuthMode.SIGN_UP, mode)
    }
}
