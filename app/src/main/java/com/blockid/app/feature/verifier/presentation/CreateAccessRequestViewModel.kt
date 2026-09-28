package com.blockid.app.feature.verifier.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.DurationOption
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.PurposeOption
import com.blockid.app.feature.access.domain.usecase.CreateAccessRequestUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateAccessRequestUiState(
    val targetIdentifier: String = "",
    val scope: PermissionScope = PermissionScope(
        identity = true,
        kycStatus = true,
        documentAuthenticity = true,
        address = false,
        rawDocument = false,
    ),
    val selectedPurpose: PurposeOption = PurposeOption.ACCOUNT_OPENING,
    val customMessage: String = "",
    val selectedDuration: DurationOption = DurationOption.SEVEN_DAYS,
    val isSubmitting: Boolean = false,
    val successRequest: AccessRequest? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class CreateAccessRequestViewModel @Inject constructor(
    private val createAccessRequestUseCase: CreateAccessRequestUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateAccessRequestUiState())
    val uiState: StateFlow<CreateAccessRequestUiState> = _uiState.asStateFlow()

    fun onTargetIdentifierChanged(identifier: String) {
        _uiState.value = _uiState.value.copy(targetIdentifier = identifier, errorMessage = null)
    }

    fun onToggleIdentity(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            scope = _uiState.value.scope.copy(identity = enabled),
            errorMessage = null,
        )
    }

    fun onToggleKycStatus(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            scope = _uiState.value.scope.copy(kycStatus = enabled),
            errorMessage = null,
        )
    }

    fun onToggleAuthenticity(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            scope = _uiState.value.scope.copy(documentAuthenticity = enabled),
            errorMessage = null,
        )
    }

    fun onToggleAddress(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            scope = _uiState.value.scope.copy(address = enabled),
            errorMessage = null,
        )
    }

    fun onToggleRawDocument(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            scope = _uiState.value.scope.copy(rawDocument = enabled),
            errorMessage = null,
        )
    }

    fun onSelectPurpose(purpose: PurposeOption) {
        _uiState.value = _uiState.value.copy(selectedPurpose = purpose, errorMessage = null)
    }

    fun onCustomMessageChanged(message: String) {
        _uiState.value = _uiState.value.copy(customMessage = message)
    }

    fun onSelectDuration(duration: DurationOption) {
        _uiState.value = _uiState.value.copy(selectedDuration = duration, errorMessage = null)
    }

    fun submitRequest() {
        val state = _uiState.value

        if (state.targetIdentifier.trim().isEmpty()) {
            _uiState.value = state.copy(errorMessage = "Please enter the citizen's BlockID identifier or scan a token.")
            return
        }

        if (!state.scope.hasAnyScope) {
            _uiState.value = state.copy(errorMessage = "Please select at least one permission scope field.")
            return
        }

        _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

        viewModelScope.launch {
            val result = createAccessRequestUseCase(
                targetUserIdOrBlockId = state.targetIdentifier,
                scope = state.scope,
                purpose = state.selectedPurpose.title,
                durationSeconds = state.selectedDuration.seconds,
                message = state.customMessage.ifBlank { null },
            )

            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    successRequest = result.getOrNull(),
                    errorMessage = null,
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Unable to create access request. Please check connection.",
                )
            }
        }
    }
}
