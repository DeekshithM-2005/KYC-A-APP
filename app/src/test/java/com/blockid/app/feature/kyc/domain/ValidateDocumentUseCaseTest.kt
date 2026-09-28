package com.blockid.app.feature.kyc.domain

import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.SelectedDocument
import com.blockid.app.feature.kyc.domain.usecase.ValidateDocumentUseCase
import com.blockid.app.feature.kyc.domain.usecase.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidateDocumentUseCaseTest {

    private lateinit var validateDocumentUseCase: ValidateDocumentUseCase

    @Before
    fun setUp() {
        validateDocumentUseCase = ValidateDocumentUseCase()
    }

    @Test
    fun validDocument_passesValidation() {
        val sampleBytes = ByteArray(1024) { 1 } // 1 KB
        val document = SelectedDocument(
            uri = "content://media/document/1",
            fileName = "aadhaar_card.pdf",
            mimeType = "application/pdf",
            fileSize = 1024L,
            bytes = sampleBytes,
        )

        val result = validateDocumentUseCase(document, DocumentType.AADHAAR)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun emptyDocument_failsValidation() {
        val document = SelectedDocument(
            uri = "content://media/document/2",
            fileName = "empty.pdf",
            mimeType = "application/pdf",
            fileSize = 0L,
            bytes = ByteArray(0),
        )

        val result = validateDocumentUseCase(document, DocumentType.PAN)
        assertTrue(result is ValidationResult.Invalid)
        assertEquals("The selected file is empty.", (result as ValidationResult.Invalid).reason)
    }

    @Test
    fun oversizedDocument_failsValidation() {
        // DocumentType allows up to 10MB by default
        val oversizedBytes = ByteArray(100) // Dummy bytes for test, but metadata size is 15MB
        val document = SelectedDocument(
            uri = "content://media/document/3",
            fileName = "large_scan.pdf",
            mimeType = "application/pdf",
            fileSize = 15L * 1024 * 1024,
            bytes = oversizedBytes,
        )

        val result = validateDocumentUseCase(document, DocumentType.PASSPORT)
        assertTrue(result is ValidationResult.Invalid)
        assertTrue((result as ValidationResult.Invalid).reason.contains("Maximum file size"))
    }

    @Test
    fun unsupportedMimeType_failsValidation() {
        val bytes = ByteArray(500) { 2 }
        val document = SelectedDocument(
            uri = "content://media/document/4",
            fileName = "archive.zip",
            mimeType = "application/zip",
            fileSize = 500L,
            bytes = bytes,
        )

        val result = validateDocumentUseCase(document, DocumentType.DRIVING_LICENCE)
        assertTrue(result is ValidationResult.Invalid)
        assertTrue((result as ValidationResult.Invalid).reason.contains("only accepts"))
    }

    @Test
    fun tinyFileUnder100Bytes_failsValidation() {
        val tinyBytes = ByteArray(50) { 1 }
        val document = SelectedDocument(
            uri = "content://media/document/5",
            fileName = "corrupt.jpg",
            mimeType = "image/jpeg",
            fileSize = 50L,
            bytes = tinyBytes,
        )

        val result = validateDocumentUseCase(document, DocumentType.VOTER_ID)
        assertTrue(result is ValidationResult.Invalid)
        assertEquals("This file appears to be invalid or corrupted.", (result as ValidationResult.Invalid).reason)
    }
}
