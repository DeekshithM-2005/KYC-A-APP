package com.blockid.app.feature.verifier.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifierRequestsUiState(
    val isLoading: Boolean = false,
    val selectedFilter: AccessRequestStatus? = null,
    val allRequests: List<AccessRequest> = emptyList(),
    val filteredRequests: List<AccessRequest> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class VerifierRequestsViewModel @Inject constructor(
    private val getAccessRequestsUseCase: GetAccessRequestsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifierRequestsUiState())
    val uiState: StateFlow<VerifierRequestsUiState> = _uiState.asStateFlow()

    fun loadRequests() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            getAccessRequestsUseCase.getVerifierRequests()
                .catch {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = it.message)
                }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        allRequests = list,
                        filteredRequests = applyFilter(list, _uiState.value.selectedFilter),
                    )
                }
        }
    }

    fun onSelectFilter(filter: AccessRequestStatus?) {
        _uiState.value = _uiState.value.copy(
            selectedFilter = filter,
            filteredRequests = applyFilter(_uiState.value.allRequests, filter),
        )
    }

    private fun applyFilter(list: List<AccessRequest>, filter: AccessRequestStatus?): List<AccessRequest> {
        return if (filter == null) {
            list
        } else {
            list.filter { it.effectiveStatus == filter }
        }
    }
}
