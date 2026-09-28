package com.blockid.app.feature.verifier.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AuthorizedDocumentPayload
import com.blockid.app.feature.access.domain.usecase.GetAuthorizedDocumentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifierDocumentViewerUiState(
    val isLoading: Boolean = false,
    val payload: AuthorizedDocumentPayload? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class VerifierDocumentViewerViewModel @Inject constructor(
    private val getAuthorizedDocumentUseCase: GetAuthorizedDocumentUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val permissionId: String = savedStateHandle["permissionId"] ?: "perm-demo-001"

    private val _uiState = MutableStateFlow(VerifierDocumentViewerUiState())
    val uiState: StateFlow<VerifierDocumentViewerUiState> = _uiState.asStateFlow()

    fun loadDocument(targetPermissionId: String = permissionId) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = getAuthorizedDocumentUseCase(targetPermissionId)
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    payload = result.getOrNull(),
                    errorMessage = null,
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Unable to retrieve authorized document.",
                )
            }
        }
    }
}
