package com.blockid.app.feature.access.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.domain.usecase.GenerateVerificationQrUseCase
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import com.blockid.app.feature.access.domain.usecase.RevokeAccessPermissionUseCase
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccessUiState(
    val isLoading: Boolean = false,
    val pendingRequests: List<AccessRequest> = emptyList(),
    val rejectedRequests: List<AccessRequest> = emptyList(),
    val activePermissions: List<AccessPermission> = emptyList(),
    val expiredPermissions: List<AccessPermission> = emptyList(),
    val revokedPermissions: List<AccessPermission> = emptyList(),
    val qrToken: String? = null,
    val isGeneratingQr: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class AccessViewModel @Inject constructor(
    private val getAccessRequestsUseCase: GetAccessRequestsUseCase,
    private val revokeAccessPermissionUseCase: RevokeAccessPermissionUseCase,
    private val generateVerificationQrUseCase: GenerateVerificationQrUseCase,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccessUiState())
    val uiState: StateFlow<AccessUiState> = _uiState.asStateFlow()

    fun loadAccessData() {
        val userId = sessionManager.currentSession?.user?.id ?: "user-demo-id"

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // Stream requests
            launch {
                getAccessRequestsUseCase.getIncomingRequestsForUser(userId)
                    .catch { emit(emptyList()) }
                    .collect { requests ->
                        val pending = requests.filter { it.effectiveStatus == AccessRequestStatus.PENDING }
                        val rejected = requests.filter { it.effectiveStatus == AccessRequestStatus.DENIED }
                        _uiState.value = _uiState.value.copy(
                            pendingRequests = pending,
                            rejectedRequests = rejected,
                        )
                    }
            }

            // Stream permissions
            launch {
                getAccessRequestsUseCase.getPermissionsForUser(userId)
                    .catch { emit(emptyList()) }
                    .collect { perms ->
                        _uiState.value = _uiState.value.copy(
                            activePermissions = perms.filter { it.isActive },
                            expiredPermissions = perms.filter { it.effectiveStatus == PermissionRecordStatus.EXPIRED },
                            revokedPermissions = perms.filter { it.effectiveStatus == PermissionRecordStatus.REVOKED },
                            isLoading = false,
                        )
                    }
            }
        }
    }

    fun generateVerificationQr() {
        val userId = sessionManager.currentSession?.user?.id ?: "user-demo-id"
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isGeneratingQr = true)
            val result = generateVerificationQrUseCase(userId)
            _uiState.value = _uiState.value.copy(
                isGeneratingQr = false,
                qrToken = result.getOrNull(),
            )
        }
    }

    fun dismissQrDialog() {
        _uiState.value = _uiState.value.copy(qrToken = null)
    }

    fun revokePermission(permissionId: String, reason: String? = null, onRevoked: () -> Unit) {
        viewModelScope.launch {
            val result = revokeAccessPermissionUseCase(
                permissionId = permissionId,
                reason = reason ?: "Revoked by citizen",
            )
            if (result.isSuccess) {
                loadAccessData()
                onRevoked()
            } else {
                _uiState.value = _uiState.value.copy(
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to revoke access.",
                )
            }
        }
    }
}
