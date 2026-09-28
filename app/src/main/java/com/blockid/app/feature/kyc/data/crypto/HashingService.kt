package com.blockid.app.feature.kyc.data.crypto

import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SHA-256 Hashing Service.
 *
 * Canonical approach: hash the ORIGINAL PLAINTEXT bytes before encryption.
 * This ensures the hash represents the actual document content,
 * not the encrypted representation (which varies per encryption due to random IV).
 *
 * Order: original bytes → SHA-256 → then encrypt → IPFS.
 *
 * Deterministic: same input bytes always produce the same hash.
 *
 * Uses java.security.MessageDigest (standard JCA implementation).
 */
@Singleton
class HashingService @Inject constructor() {

    companion object {
        private const val ALGORITHM = "SHA-256"
    }

    /**
     * Computes SHA-256 hash of the given bytes.
     *
     * @param data Raw document bytes.
     * @return Lowercase hex string of the SHA-256 hash.
     */
    fun sha256(data: ByteArray): String {
        require(data.isNotEmpty()) { "Cannot hash empty data" }

        val digest = MessageDigest.getInstance(ALGORITHM)
        val hashBytes = digest.digest(data)
        return hashBytes.toHexString()
    }

    /**
     * Verifies that a hash matches the given data.
     *
     * @param data Raw bytes to verify.
     * @param expectedHash Expected SHA-256 hex string.
     * @return True if hashes match.
     */
    fun verify(data: ByteArray, expectedHash: String): Boolean {
        val computed = sha256(data)
        return computed.equals(expectedHash, ignoreCase = true)
    }

    /**
     * Converts byte array to lowercase hex string.
     */
    private fun ByteArray.toHexString(): String {
        return joinToString("") { byte ->
            "%02x".format(byte)
        }
    }
}
