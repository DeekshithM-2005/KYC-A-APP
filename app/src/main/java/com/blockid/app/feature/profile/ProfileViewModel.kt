package com.blockid.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.core.preferences.ThemeMode
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.feature.auth.data.AuthRepository
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val fullName: String = "BlockID User",
    val phone: String = "",
    val blockId: String = "BID-7F89-4B2E",
    val walletAddress: String? = null,
    val isBiometricsActive: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isEditingName: Boolean = false,
    val editNameText: String = "",
    val isSaving: Boolean = false,
    val isLoggingOut: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _isEditing = MutableStateFlow(false)
    private val _editName = MutableStateFlow("")
    private val _isSaving = MutableStateFlow(false)
    private val _isLoggingOut = MutableStateFlow(false)
    private val _customName = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ProfileUiState> = combine(
        sessionManager.sessionState,
        preferencesRepository.themeMode,
        preferencesRepository.isBiometricEnabled,
        _isEditing,
        _editName,
        _customName,
    ) { params ->
        val themeMode = params[1] as ThemeMode
        val isBiometricEnabled = params[2] as Boolean
        val isEditing = params[3] as Boolean
        val editName = params[4] as String
        val customName = params[5] as String?

        val session = sessionManager.currentSession
        val userPhone = session?.user?.phone ?: ""
        val userId = session?.user?.id ?: "DEMO"
        val formattedId = "BID-${userId.takeLast(4).uppercase()}-${userId.take(4).uppercase()}"

        val name = customName ?: session?.user?.userMetadata?.get("name") ?: "BlockID User"

        ProfileUiState(
            fullName = name,
            phone = userPhone,
            blockId = formattedId,
            walletAddress = null,
            isBiometricsActive = isBiometricEnabled,
            themeMode = themeMode,
            isEditingName = isEditing,
            editNameText = editName,
            isSaving = _isSaving.value,
            isLoggingOut = _isLoggingOut.value,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProfileUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun startEditName() {
        _editName.value = uiState.value.fullName
        _isEditing.value = true
    }

    fun onEditNameChange(newName: String) {
        _editName.value = newName
    }

    fun cancelEditName() {
        _isEditing.value = false
    }

    fun saveName() {
        if (_editName.value.isNotBlank()) {
            _customName.value = _editName.value.trim()
            _isEditing.value = false
        }
    }

    fun signOut(onSuccess: () -> Unit) {
        _isLoggingOut.value = true
        viewModelScope.launch {
            authRepository.signOut()
            _isLoggingOut.value = false
            onSuccess()
        }
    }
}
