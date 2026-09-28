package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.data.crypto.DocumentEncryptionService
import com.blockid.app.feature.kyc.data.crypto.EncryptedPayload
import javax.inject.Inject

/**
 * Encrypts document bytes using AES-256-GCM.
 * Returns the encrypted payload with wrapped key.
 */
class EncryptDocumentUseCase @Inject constructor(
    private val encryptionService: DocumentEncryptionService,
) {
    operator fun invoke(plaintext: ByteArray): Result<EncryptedPayload> {
        return try {
            val payload = encryptionService.encrypt(plaintext)
            Result.success(payload)
        } catch (e: Exception) {
            Result.failure(Exception("Encryption failed. Please try again."))
        }
    }
}
