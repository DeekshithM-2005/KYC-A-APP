package com.blockid.app.feature.kyc.data.crypto

import android.util.Base64
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Versioned encrypted payload format.
 *
 * Represents the output of AES-256-GCM document encryption.
 * This is the structure uploaded to IPFS (never plaintext).
 *
 * Format documented in SECURITY.md.
 */
@Serializable
data class EncryptedPayload(
    /** Encryption format version for forward compatibility */
    @SerialName("version") val version: String = "v1",

    /** Algorithm identifier */
    @SerialName("algorithm") val algorithm: String = "AES-256-GCM",

    /** Base64-encoded initialization vector (12 bytes for GCM) */
    @SerialName("iv") val ivBase64: String,

    /** Base64-encoded ciphertext (includes GCM auth tag) */
    @SerialName("ciphertext") val ciphertextBase64: String,

    /** Base64-encoded wrapped document encryption key */
    @SerialName("wrapped_key") val wrappedKeyBase64: String,

    /** Size of the original plaintext in bytes */
    @SerialName("original_size") val originalSize: Long,
) {
    /**
     * Total encrypted payload size in bytes.
     */
    val encryptedSize: Long
        get() {
            val ivBytes = Base64.decode(ivBase64, Base64.NO_WRAP).size
            val cipherBytes = Base64.decode(ciphertextBase64, Base64.NO_WRAP).size
            return (ivBytes + cipherBytes).toLong()
        }

    /**
     * Serializes the full payload to Base64 for transport.
     */
    fun toTransportBase64(): String {
        val jsonBytes = kotlinx.serialization.json.Json.encodeToString(
            serializer(),
            this,
        ).toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(jsonBytes, Base64.NO_WRAP)
    }

    companion object {
        /**
         * Deserializes from transport Base64.
         */
        fun fromTransportBase64(base64: String): EncryptedPayload {
            val jsonBytes = Base64.decode(base64, Base64.NO_WRAP)
            val jsonString = String(jsonBytes, Charsets.UTF_8)
            return kotlinx.serialization.json.Json.decodeFromString(
                serializer(),
                jsonString,
            )
        }
    }
}
