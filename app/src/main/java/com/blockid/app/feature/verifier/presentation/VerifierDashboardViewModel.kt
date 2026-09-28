package com.blockid.app.feature.verifier.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.VerifierMetrics
import com.blockid.app.feature.access.domain.model.VerifierProfile
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifierDashboardUiState(
    val isLoading: Boolean = false,
    val verifierProfile: VerifierProfile? = null,
    val metrics: VerifierMetrics = VerifierMetrics(),
    val pendingRequests: List<AccessRequest> = emptyList(),
    val activePermissions: List<AccessPermission> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class VerifierDashboardViewModel @Inject constructor(
    private val getAccessRequestsUseCase: GetAccessRequestsUseCase,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifierDashboardUiState())
    val uiState: StateFlow<VerifierDashboardUiState> = _uiState.asStateFlow()

    fun loadDashboard() {
        val userId = sessionManager.currentSession?.user?.id ?: "verifier-demo-user"

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // Load verifier profile
            val profileRes = getAccessRequestsUseCase.getVerifierProfile(userId)
            val profile = profileRes.getOrNull() ?: VerifierProfile(
                id = "vp-apex-1",
                userId = userId,
                institutionId = "11111111-1111-1111-1111-111111111111",
                institutionName = "Apex Global Bank",
                role = "VERIFIER",
                status = "ACTIVE",
            )

            // Load metrics
            val metricsRes = getAccessRequestsUseCase.getVerifierMetrics()
            val metrics = metricsRes.getOrNull() ?: VerifierMetrics()

            _uiState.value = _uiState.value.copy(
                verifierProfile = profile,
                metrics = metrics,
                isLoading = false,
            )

            // Stream requests & permissions
            launch {
                getAccessRequestsUseCase.getVerifierRequests()
                    .catch { emit(emptyList()) }
                    .collect { requests ->
                        _uiState.value = _uiState.value.copy(
                            pendingRequests = requests.filter { it.status == com.blockid.app.feature.access.domain.model.AccessRequestStatus.PENDING && !it.isExpired },
                        )
                    }
            }

            launch {
                getAccessRequestsUseCase.getVerifierPermissions()
                    .catch { emit(emptyList()) }
                    .collect { perms ->
                        _uiState.value = _uiState.value.copy(
                            activePermissions = perms.filter { it.isActive },
                        )
                    }
            }
        }
    }
}
