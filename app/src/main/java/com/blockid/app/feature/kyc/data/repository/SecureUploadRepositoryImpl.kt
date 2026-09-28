package com.blockid.app.feature.kyc.data.repository

import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.crypto.DocumentEncryptionService
import com.blockid.app.feature.kyc.data.crypto.HashingService
import com.blockid.app.feature.kyc.data.dto.SecureUploadRequest
import com.blockid.app.feature.kyc.data.remote.KycSupabaseService
import com.blockid.app.feature.kyc.domain.model.UploadProgress
import com.blockid.app.feature.kyc.domain.repository.SecureUploadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Secure Upload Repository Implementation.
 *
 * Orchestrates the full pipeline as a Flow:
 * 1. Prepare → 2. Validate → 3. Encrypt (AES-256-GCM)
 * → 4. Hash (SHA-256) → 5. Upload (Edge Function)
 * → 6. Register metadata → 7. Complete
 *
 * All heavy work runs on Dispatchers.IO.
 * Progress is real — no fake percentages.
 */
@Singleton
class SecureUploadRepositoryImpl @Inject constructor(
    private val encryptionService: DocumentEncryptionService,
    private val hashingService: HashingService,
    private val supabaseService: KycSupabaseService,
    private val sessionManager: SessionManager,
) : SecureUploadRepository {

    override fun uploadDocument(
        submissionId: String,
        documentType: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ): Flow<UploadProgress> = flow {

        // ─── Step 0: Preparing ──────────────────────────────
        emit(UploadProgress.Preparing)

        // Check authentication
        if (!sessionManager.isAuthenticated) {
            emit(UploadProgress.Failed(0, "Session expired. Please sign in again.", isRetryable = false))
            return@flow
        }

        // ─── Step 1: Validating ─────────────────────────────
        emit(UploadProgress.Validating)

        if (fileBytes.isEmpty()) {
            emit(UploadProgress.Failed(1, "Document is empty.", isRetryable = false))
            return@flow
        }

        // ─── Step 2: Encrypting ─────────────────────────────
        emit(UploadProgress.Encrypting)

        val encryptedPayload = try {
            encryptionService.encrypt(fileBytes)
        } catch (e: Exception) {
            emit(UploadProgress.Failed(2, "Encryption failed. Please try again."))
            return@flow
        }

        // ─── Step 3: Generating Hash ────────────────────────
        emit(UploadProgress.GeneratingHash)

        // SHA-256 of ORIGINAL plaintext bytes (before encryption)
        val sha256Hash = try {
            hashingService.sha256(fileBytes)
        } catch (e: Exception) {
            emit(UploadProgress.Failed(3, "Hash generation failed."))
            return@flow
        }

        // Clear plaintext from this scope reference
        // (caller should also clear their copy)

        // ─── Step 4: Uploading ──────────────────────────────
        emit(UploadProgress.Uploading)

        val uploadRequest = SecureUploadRequest(
            submissionId = submissionId,
            documentId = "", // Server will create
            documentType = documentType,
            originalFileName = fileName,
            mimeType = mimeType,
            fileSize = fileBytes.size.toLong(),
            encryptedPayload = encryptedPayload.toTransportBase64(),
            encryptedSize = encryptedPayload.encryptedSize,
            sha256Hash = sha256Hash,
            encryptionVersion = encryptedPayload.version,
            wrappedDek = encryptedPayload.wrappedKeyBase64,
        )

        val uploadResult = supabaseService.invokeSecureUpload(uploadRequest)

        if (uploadResult.isFailure) {
            val errorMsg = uploadResult.exceptionOrNull()?.message ?: "Upload failed"
            emit(UploadProgress.Failed(4, errorMsg, isRetryable = true))
            return@flow
        }

        val response = uploadResult.getOrThrow()

        // ─── Step 5: Registering Metadata ───────────────────
        emit(UploadProgress.RegisteringMetadata)

        if (!response.success) {
            emit(UploadProgress.Failed(5, response.error ?: "Registration failed", isRetryable = true))
            return@flow
        }

        // ─── Step 6: Completed ──────────────────────────────
        emit(
            UploadProgress.Completed(
                documentId = response.documentId ?: "",
                ipfsCid = response.ipfsCid ?: "",
                sha256Hash = sha256Hash,
            ),
        )
    }.flowOn(Dispatchers.IO)
}
