package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.data.crypto.HashingService
import javax.inject.Inject

/**
 * Computes SHA-256 hash of the original document bytes.
 * Hash is computed BEFORE encryption (canonical approach).
 */
class HashDocumentUseCase @Inject constructor(
    private val hashingService: HashingService,
) {
    operator fun invoke(documentBytes: ByteArray): Result<String> {
        return try {
            val hash = hashingService.sha256(documentBytes)
            Result.success(hash)
        } catch (e: Exception) {
            Result.failure(Exception("Hash generation failed."))
        }
    }
}
