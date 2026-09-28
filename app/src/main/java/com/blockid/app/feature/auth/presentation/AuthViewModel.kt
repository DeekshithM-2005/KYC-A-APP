package com.blockid.app.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.auth.data.AuthRepository
import com.blockid.app.feature.auth.model.AuthMode
import com.blockid.app.feature.auth.model.AuthUiState
import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing Email/Password Login and Sign-Up authentication.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()

    private val _authMode = MutableStateFlow(AuthMode.SIGN_IN)
    val authMode: StateFlow<AuthMode> = _authMode.asStateFlow()

    private val _selectedRole = MutableStateFlow(UserRole.CUSTOMER)
    val selectedRole: StateFlow<UserRole> = _selectedRole.asStateFlow()

    private val _companyName = MutableStateFlow("")
    val companyName: StateFlow<String> = _companyName.asStateFlow()

    private val _companyRegistrationId = MutableStateFlow("")
    val companyRegistrationId: StateFlow<String> = _companyRegistrationId.asStateFlow()

    private val _passwordVisible = MutableStateFlow(false)
    val passwordVisible: StateFlow<Boolean> = _passwordVisible.asStateFlow()

    fun onRoleSelected(role: UserRole) {
        _selectedRole.value = role
        clearErrorIfNeeded()
    }

    fun onCompanyNameChange(input: String) {
        _companyName.value = input
        clearErrorIfNeeded()
    }

    fun onCompanyRegistrationIdChange(input: String) {
        _companyRegistrationId.value = input
        clearErrorIfNeeded()
    }

    val isEmailValid: Boolean
        get() {
            val trimmed = _email.value.trim()
            return trimmed.isNotEmpty() &&
                trimmed.contains("@") &&
                trimmed.contains(".") &&
                trimmed.length >= 5
        }

    val isPasswordValid: Boolean
        get() = _password.value.length >= 6

    val isConfirmPasswordValid: Boolean
        get() = _confirmPassword.value == _password.value && _confirmPassword.value.isNotEmpty()

    val isFormValid: Boolean
        get() = when (_authMode.value) {
            AuthMode.SIGN_IN -> isEmailValid && isPasswordValid
            AuthMode.SIGN_UP -> isEmailValid && isPasswordValid && isConfirmPasswordValid
        }

    fun onEmailChange(input: String) {
        _email.value = input.trim()
        clearErrorIfNeeded()
    }

    fun onPasswordChange(input: String) {
        _password.value = input
        clearErrorIfNeeded()
    }

    fun onConfirmPasswordChange(input: String) {
        _confirmPassword.value = input
        clearErrorIfNeeded()
    }

    fun togglePasswordVisibility() {
        _passwordVisible.value = !_passwordVisible.value
    }

    fun toggleAuthMode() {
        _authMode.value = when (_authMode.value) {
            AuthMode.SIGN_IN -> AuthMode.SIGN_UP
            AuthMode.SIGN_UP -> AuthMode.SIGN_IN
        }
        _confirmPassword.value = ""
        clearErrorIfNeeded()
    }

    /**
     * Primary auth action — sign in or sign up based on current mode.
     */
    fun authenticate(onSuccess: (() -> Unit)? = null) {
        if (!isFormValid) {
            val errorMsg = when {
                !isEmailValid -> "Please enter a valid email address"
                !isPasswordValid -> "Password must be at least 6 characters"
                _authMode.value == AuthMode.SIGN_UP && !isConfirmPasswordValid -> "Passwords do not match"
                else -> "Please fill in all fields"
            }
            _uiState.value = AuthUiState.Error(errorMsg)
            return
        }

        val emailValue = _email.value.trim()
        val passwordValue = _password.value
        _uiState.value = AuthUiState.Loading

        viewModelScope.launch {
            val result = when (_authMode.value) {
                AuthMode.SIGN_IN -> {
                    val res = authRepository.signInWithEmail(emailValue, passwordValue)
                    res.onSuccess { session ->
                        val metaRole = session.user.userMetadata["role"]
                        if (metaRole != null) {
                            sessionManager.setUserRole(UserRole.fromString(metaRole))
                        }
                    }
                    res
                }
                AuthMode.SIGN_UP -> authRepository.signUpWithEmail(
                    email = emailValue,
                    password = passwordValue,
                    role = _selectedRole.value,
                    companyName = _companyName.value.ifBlank { null },
                    registrationId = _companyRegistrationId.value.ifBlank { null },
                )
            }

            result.fold(
                onSuccess = { session ->
                    _uiState.value = AuthUiState.Success(session)
                    onSuccess?.invoke()
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(
                        message = error.localizedMessage ?: "Authentication failed. Please try again.",
                    )
                },
            )
        }
    }

    /**
     * Sets biometric unlock preference after first successful login.
     */
    fun setBiometricProtection(enabled: Boolean) {
        viewModelScope.launch {
            authRepository.setBiometricEnabled(enabled)
        }
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }

    private fun clearErrorIfNeeded() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }
}
