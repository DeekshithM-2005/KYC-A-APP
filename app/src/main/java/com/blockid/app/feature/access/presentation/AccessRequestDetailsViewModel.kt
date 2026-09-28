package com.blockid.app.feature.access.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.usecase.ApproveAccessRequestUseCase
import com.blockid.app.feature.access.domain.usecase.DenyAccessRequestUseCase
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccessRequestDetailsUiState(
    val isLoading: Boolean = false,
    val request: AccessRequest? = null,
    val isProcessing: Boolean = false,
    val isApproved: Boolean = false,
    val isDenied: Boolean = false,
    val grantedPermission: AccessPermission? = null,
    val isWalletConnected: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class AccessRequestDetailsViewModel @Inject constructor(
    private val getAccessRequestsUseCase: GetAccessRequestsUseCase,
    private val approveAccessRequestUseCase: ApproveAccessRequestUseCase,
    private val denyAccessRequestUseCase: DenyAccessRequestUseCase,
    private val blockchainRepository: BlockchainRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val requestId: String = savedStateHandle["requestId"] ?: "req-demo-001"

    private val _uiState = MutableStateFlow(AccessRequestDetailsUiState())
    val uiState: StateFlow<AccessRequestDetailsUiState> = _uiState.asStateFlow()

    fun loadDetails(targetRequestId: String = requestId) {
        val userId = sessionManager.currentSession?.user?.id ?: "user-demo-id"
        val walletConnected = blockchainRepository.blockchainState.value is com.blockid.app.feature.blockchain.domain.model.BlockchainState.Connected

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, isWalletConnected = walletConnected, errorMessage = null)
            getAccessRequestsUseCase.getIncomingRequestsForUser(userId)
                .collect { list ->
                    val found = list.find { it.id == targetRequestId }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        request = found,
                        isApproved = found?.status == AccessRequestStatus.APPROVED,
                        isDenied = found?.status == AccessRequestStatus.DENIED,
                    )
                }
        }
    }

    fun approveRequest(onSuccess: () -> Unit) {
        val current = _uiState.value.request ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            val result = approveAccessRequestUseCase(
                requestId = current.id,
                recordId = current.userId,
            )
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    isApproved = true,
                    grantedPermission = result.getOrNull(),
                )
                onSuccess()
            } else {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to approve request.",
                )
            }
        }
    }

    fun denyRequest(reason: String? = null, onSuccess: () -> Unit) {
        val current = _uiState.value.request ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true, errorMessage = null)
            val result = denyAccessRequestUseCase(current.id, reason)
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    isDenied = true,
                )
                onSuccess()
            } else {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to deny request.",
                )
            }
        }
    }
}
