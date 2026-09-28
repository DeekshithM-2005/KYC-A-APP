package com.blockid.app.feature.accounting.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.repository.AccessRepository
import com.blockid.app.feature.accounting.domain.repository.AccountingRepository
import com.blockid.app.feature.accounting.model.CompanyAccount
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CompanyDashboardUiState(
    val isLoading: Boolean = false,
    val account: CompanyAccount? = null,
    val requests: List<AccessRequest> = emptyList(),
    val pendingRequests: List<AccessRequest> = emptyList(),
    val approvedRequests: List<AccessRequest> = emptyList(),
    val rejectedRequests: List<AccessRequest> = emptyList(),
)

@HiltViewModel
class CompanyDashboardViewModel @Inject constructor(
    private val accessRepository: AccessRepository,
    private val accountingRepository: AccountingRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompanyDashboardUiState(isLoading = true))
    val uiState: StateFlow<CompanyDashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun loadDashboard() {
        val userId = sessionManager.currentSession?.user?.id ?: "user-demo-id"
        viewModelScope.launch {
            // Load accounting balance
            launch {
                accountingRepository.getCompanyAccount(userId)
                    .catch { emit(CompanyAccount(userId = userId)) }
                    .collect { account ->
                        _uiState.value = _uiState.value.copy(account = account)
                    }
            }

            // Load verification requests
            launch {
                accessRepository.getVerifierRequests()
                    .catch { emit(emptyList()) }
                    .collect { list ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            requests = list,
                            pendingRequests = list.filter { it.effectiveStatus == AccessRequestStatus.PENDING },
                            approvedRequests = list.filter { it.effectiveStatus == AccessRequestStatus.APPROVED },
                            rejectedRequests = list.filter { it.effectiveStatus == AccessRequestStatus.DENIED },
                        )
                    }
            }
        }
    }
}
