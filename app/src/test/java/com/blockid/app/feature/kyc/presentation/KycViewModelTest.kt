package com.blockid.app.feature.kyc.presentation

import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.model.SelectedDocument
import com.blockid.app.feature.kyc.domain.model.UploadProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KycViewModelTest {

    @Test
    fun kycUiState_initialState_isIdle() {
        val state = KycUiState()
        assertEquals(KycScreenState.Idle, state.screenState)
        assertNull(state.selectedDocumentType)
        assertNull(state.selectedDocument)
        assertNull(state.currentSubmission)
        assertNull(state.uploadProgress)
        assertNull(state.errorMessage)
        assertTrue(state.submissions.isEmpty())
        assertFalse(state.isLoadingHistory)
    }

    @Test
    fun kycUiState_documentTypeSelected_updatesState() {
        val initialState = KycUiState()
        val updated = initialState.copy(
            selectedDocumentType = DocumentType.PAN,
            screenState = KycScreenState.DocumentTypeSelected,
        )

        assertEquals(DocumentType.PAN, updated.selectedDocumentType)
        assertEquals(KycScreenState.DocumentTypeSelected, updated.screenState)
    }

    @Test
    fun kycUiState_documentSelected_updatesState() {
        val doc = SelectedDocument(
            uri = "content://media/1",
            fileName = "pan.pdf",
            mimeType = "application/pdf",
            fileSize = 2048L,
            bytes = ByteArray(10),
        )

        val state = KycUiState(
            selectedDocumentType = DocumentType.PAN,
            selectedDocument = doc,
            screenState = KycScreenState.DocumentSelected,
        )

        assertEquals(doc, state.selectedDocument)
        assertEquals(KycScreenState.DocumentSelected, state.screenState)
        assertNull(state.errorMessage)
    }

    @Test
    fun uploadProgress_completed_containsIntegrityReceipt() {
        val completed = UploadProgress.Completed(
            documentId = "doc-1234",
            ipfsCid = "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
            sha256Hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        )

        assertEquals("doc-1234", completed.documentId)
        assertTrue(completed.ipfsCid.startsWith("Qm"))
        assertEquals(64, completed.sha256Hash.length)
        assertEquals(UploadProgress.TOTAL_STEPS - 1, completed.stepIndex)
    }

    @Test
    fun kycStatus_lifecycleHierarchy_representsAllStates() {
        val draft = KycStatus.DRAFT
        val processing = KycStatus.PROCESSING
        val pendingReview = KycStatus.PENDING_REVIEW
        val underReview = KycStatus.UNDER_REVIEW
        val verified = KycStatus.VERIFIED
        val rejected = KycStatus.REJECTED
        val expired = KycStatus.EXPIRED
        val revoked = KycStatus.REVOKED

        assertEquals("DRAFT", draft.name)
        assertEquals("PROCESSING", processing.name)
        assertEquals("PENDING_REVIEW", pendingReview.name)
        assertEquals("UNDER_REVIEW", underReview.name)
        assertEquals("VERIFIED", verified.name)
        assertEquals("REJECTED", rejected.name)
        assertEquals("EXPIRED", expired.name)
        assertEquals("REVOKED", revoked.name)

        assertTrue(verified.isTerminal)
        assertTrue(rejected.isTerminal)
        assertTrue(processing.isActive)
        assertTrue(pendingReview.isActive)
        assertTrue(draft.requiresAction)
        assertTrue(rejected.requiresAction)

        assertEquals(KycStatus.VERIFIED, KycStatus.fromString("VERIFIED"))
        assertEquals(KycStatus.DRAFT, KycStatus.fromString("UNKNOWN_STATUS"))
    }
}
