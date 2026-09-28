package com.blockid.app.feature.kyc.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.kyc.data.picker.DocumentPickerHelper
import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.KycDocument
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.model.SelectedDocument
import com.blockid.app.feature.kyc.domain.model.UploadProgress
import com.blockid.app.feature.kyc.domain.repository.DocumentRepository
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import com.blockid.app.feature.kyc.domain.repository.SecureUploadRepository
import com.blockid.app.feature.kyc.domain.usecase.CreateKycSubmissionUseCase
import com.blockid.app.feature.kyc.domain.usecase.ValidateDocumentUseCase
import com.blockid.app.feature.kyc.domain.usecase.ValidationResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * KYC ViewModel — manages the entire KYC submission flow.
 *
 * UI State is strongly typed — no unrelated booleans.
 */
@HiltViewModel
class KycViewModel @Inject constructor(
    private val createSubmissionUseCase: CreateKycSubmissionUseCase,
    private val validateDocumentUseCase: ValidateDocumentUseCase,
    private val kycRepository: KycRepository,
    private val documentRepository: DocumentRepository,
    private val secureUploadRepository: SecureUploadRepository,
    private val documentPickerHelper: DocumentPickerHelper,
) : ViewModel() {

    private val _uiState = MutableStateFlow(KycUiState())
    val uiState: StateFlow<KycUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<KycEvent>()
    val events: SharedFlow<KycEvent> = _events.asSharedFlow()

    // ─── Document Type Selection ────────────────────────────

    fun selectDocumentType(documentType: DocumentType) {
        _uiState.update {
            it.copy(
                selectedDocumentType = documentType,
                screenState = KycScreenState.DocumentTypeSelected,
            )
        }
    }

    // ─── Document Selection from File Picker ────────────────

    fun onDocumentPicked(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(screenState = KycScreenState.Loading) }

            val result = documentPickerHelper.readDocument(uri)
            result.fold(
                onSuccess = { selectedDoc ->
                    val docType = _uiState.value.selectedDocumentType ?: DocumentType.OTHER
                    val validationResult = validateDocumentUseCase(selectedDoc, docType)

                    when (validationResult) {
                        is ValidationResult.Valid -> {
                            _uiState.update {
                                it.copy(
                                    selectedDocument = selectedDoc,
                                    screenState = KycScreenState.DocumentSelected,
                                    errorMessage = null,
                                )
                            }
                        }
                        is ValidationResult.Invalid -> {
                            _uiState.update {
                                it.copy(
                                    screenState = KycScreenState.Error,
                                    errorMessage = validationResult.reason,
                                )
                            }
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            screenState = KycScreenState.Error,
                            errorMessage = error.message ?: "Unable to read document.",
                        )
                    }
                },
            )
        }
    }

    // ─── Remove Selected Document ───────────────────────────

    fun removeDocument() {
        _uiState.update {
            it.copy(
                selectedDocument = null,
                screenState = if (it.selectedDocumentType != null) {
                    KycScreenState.DocumentTypeSelected
                } else {
                    KycScreenState.Idle
                },
                errorMessage = null,
            )
        }
    }

    // ─── Submit: Secure & Upload ────────────────────────────

    fun submitDocument() {
        val document = _uiState.value.selectedDocument ?: return
        val docType = _uiState.value.selectedDocumentType ?: return

        viewModelScope.launch {
            // 1. Create/get submission
            _uiState.update { it.copy(screenState = KycScreenState.Uploading) }

            val submissionResult = createSubmissionUseCase()
            if (submissionResult.isFailure) {
                _uiState.update {
                    it.copy(
                        screenState = KycScreenState.Error,
                        errorMessage = submissionResult.exceptionOrNull()?.message
                            ?: "Failed to create submission.",
                    )
                }
                return@launch
            }

            val submission = submissionResult.getOrThrow()
            _uiState.update { it.copy(currentSubmission = submission) }

            // 2. Execute upload pipeline
            secureUploadRepository.uploadDocument(
                submissionId = submission.id,
                documentType = docType.id,
                fileName = document.fileName,
                mimeType = document.mimeType,
                fileBytes = document.bytes,
            ).collect { progress ->
                _uiState.update {
                    it.copy(
                        uploadProgress = progress,
                        screenState = when (progress) {
                            is UploadProgress.Completed -> KycScreenState.Submitted
                            is UploadProgress.Failed -> KycScreenState.Error
                            else -> KycScreenState.Uploading
                        },
                        errorMessage = if (progress is UploadProgress.Failed) {
                            progress.errorMessage
                        } else {
                            null
                        },
                    )
                }

                if (progress is UploadProgress.Completed) {
                    _events.emit(KycEvent.SubmissionSuccess(
                        documentId = progress.documentId,
                        ipfsCid = progress.ipfsCid,
                        sha256Hash = progress.sha256Hash,
                    ))
                }
            }
        }
    }

    // ─── Retry ──────────────────────────────────────────────

    fun retry() {
        val currentProgress = _uiState.value.uploadProgress
        if (currentProgress is UploadProgress.Failed && currentProgress.isRetryable) {
            submitDocument()
        }
    }

    // ─── History & Details ──────────────────────────────────

    fun loadSubmissions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true) }
            val result = kycRepository.getSubmissions()
            result.fold(
                onSuccess = { submissions ->
                    _uiState.update {
                        it.copy(
                            submissions = submissions,
                            isLoadingHistory = false,
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingHistory = false) }
                },
            )
        }
    }

    fun loadDocumentDetails(documentId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetails = true) }
            val result = documentRepository.getDocumentDetails(documentId)
            result.fold(
                onSuccess = { document ->
                    _uiState.update {
                        it.copy(
                            selectedDocumentDetails = document,
                            isLoadingDetails = false,
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isLoadingDetails = false) }
                },
            )
        }
    }

    fun loadDocumentsForSubmission(submissionId: String) {
        viewModelScope.launch {
            val result = documentRepository.getDocuments(submissionId)
            result.fold(
                onSuccess = { documents ->
                    _uiState.update { it.copy(submissionDocuments = documents) }
                },
                onFailure = { /* handled via UI state */ },
            )
        }
    }

    // ─── Reset ──────────────────────────────────────────────

    fun resetToIdle() {
        _uiState.update {
            KycUiState()
        }
    }
}

// ─── UI State ───────────────────────────────────────────────

data class KycUiState(
    val screenState: KycScreenState = KycScreenState.Idle,
    val selectedDocumentType: DocumentType? = null,
    val selectedDocument: SelectedDocument? = null,
    val currentSubmission: KycSubmission? = null,
    val uploadProgress: UploadProgress? = null,
    val errorMessage: String? = null,

    // History & details
    val submissions: List<KycSubmission> = emptyList(),
    val submissionDocuments: List<KycDocument> = emptyList(),
    val selectedDocumentDetails: KycDocument? = null,
    val isLoadingHistory: Boolean = false,
    val isLoadingDetails: Boolean = false,
)

/**
 * Strongly typed screen states — no unrelated booleans.
 */
enum class KycScreenState {
    Idle,
    Loading,
    DocumentTypeSelected,
    DocumentSelected,
    Uploading,
    Submitted,
    Error,
}

/**
 * One-time events emitted to the UI.
 */
sealed interface KycEvent {
    data class SubmissionSuccess(
        val documentId: String,
        val ipfsCid: String,
        val sha256Hash: String,
    ) : KycEvent
}
