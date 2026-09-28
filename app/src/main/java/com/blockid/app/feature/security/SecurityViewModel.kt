package com.blockid.app.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.feature.auth.data.AuthRepository
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityLog(
    val title: String,
    val detail: String,
    val time: String,
)

data class SecurityUiState(
    val isBiometricEnabled: Boolean = false,
    val activeSessionDevice: String = "This Android Device (Active)",
    val keyAlgorithm: String = "AES-256-GCM / AndroidKeyStore",
    val securityLogs: List<SecurityLog> = emptyList(),
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _logs = MutableStateFlow(
        listOf(
            SecurityLog("Session Created", "Authenticated via Supabase GoTrue Phone OTP", "Just now"),
            SecurityLog("Master Key Verified", "Hardware-backed AndroidKeyStore master key active", "Session start"),
        )
    )

    val uiState: StateFlow<SecurityUiState> = combine(
        preferencesRepository.isBiometricEnabled,
        _logs,
    ) { isBiometricEnabled, logs ->
        SecurityUiState(
            isBiometricEnabled = isBiometricEnabled,
            securityLogs = logs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SecurityUiState(),
    )

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
        }
    }

    fun logoutAllSessions(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onSuccess()
        }
    }
}
