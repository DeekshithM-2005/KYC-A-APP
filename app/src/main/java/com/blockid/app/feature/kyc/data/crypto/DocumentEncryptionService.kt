package com.blockid.app.feature.kyc.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Document Encryption Service — AES-256-GCM.
 *
 * Security architecture:
 * 1. Each document gets a unique 256-bit DEK (Document Encryption Key)
 * 2. DEK is generated using SecureRandom
 * 3. Document bytes are encrypted with DEK using AES-256-GCM
 * 4. DEK is wrapped (encrypted) using Android Keystore master key
 * 5. Wrapped DEK travels with the encrypted payload
 * 6. Raw DEK never leaves memory; never logged; never stored in plaintext
 *
 * IV/Nonce: 12-byte cryptographically random, unique per encryption.
 * Auth tag: 128-bit, included in GCM ciphertext output.
 *
 * NEVER:
 * - Reuse an IV/nonce
 * - Use ECB mode
 * - Use insecure random generation
 * - Log encryption keys or plaintext
 * - Store raw DEK in SharedPreferences
 */
@Singleton
class DocumentEncryptionService @Inject constructor() {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val MASTER_KEY_ALIAS = "BlockID_Document_Master_Key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val KEY_SIZE_BITS = 256
    }

    private val secureRandom = SecureRandom()

    private val keyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    init {
        ensureMasterKey()
    }

    /**
     * Encrypts document bytes using a fresh per-document AES-256-GCM key.
     *
     * @param plaintext Raw document bytes.
     * @return [EncryptedPayload] containing IV, ciphertext, and wrapped DEK.
     */
    fun encrypt(plaintext: ByteArray): EncryptedPayload {
        require(plaintext.isNotEmpty()) { "Cannot encrypt empty document" }

        // 1. Generate per-document encryption key (DEK)
        val dek = generateDocumentKey()

        // 2. Generate unique IV
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)

        // 3. Encrypt with AES-256-GCM
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, dek, gcmSpec)
        val ciphertext = cipher.doFinal(plaintext)

        // 4. Wrap (encrypt) the DEK with Android Keystore master key
        val wrappedDek = wrapKey(dek)

        // 5. Zero out the raw DEK from memory
        val dekBytes = dek.encoded
        dekBytes.fill(0)

        return EncryptedPayload(
            version = "v1",
            algorithm = "AES-256-GCM",
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
            wrappedKeyBase64 = Base64.encodeToString(wrappedDek, Base64.NO_WRAP),
            originalSize = plaintext.size.toLong(),
        )
    }

    /**
     * Decrypts an encrypted payload using the wrapped DEK.
     *
     * @param payload [EncryptedPayload] containing IV, ciphertext, and wrapped DEK.
     * @return Decrypted plaintext bytes.
     * @throws SecurityException if decryption fails (tampered, wrong key, etc.)
     */
    fun decrypt(payload: EncryptedPayload): ByteArray {
        // 1. Unwrap the DEK
        val wrappedDekBytes = Base64.decode(payload.wrappedKeyBase64, Base64.NO_WRAP)
        val dek = unwrapKey(wrappedDekBytes)

        // 2. Decode IV and ciphertext
        val iv = Base64.decode(payload.ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(payload.ciphertextBase64, Base64.NO_WRAP)

        // 3. Decrypt
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, dek, gcmSpec)

        val plaintext = try {
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            throw SecurityException("Decryption failed — document may have been tampered with", e)
        }

        // 4. Zero out DEK
        val dekBytes = dek.encoded
        dekBytes.fill(0)

        return plaintext
    }

    /**
     * Generates a fresh 256-bit AES key for document encryption.
     */
    private fun generateDocumentKey(): SecretKey {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(KEY_SIZE_BITS, secureRandom)
        return keyGen.generateKey()
    }

    /**
     * Wraps (encrypts) a DEK using the Android Keystore master key.
     * The master key never leaves the hardware-backed keystore.
     */
    private fun wrapKey(dek: SecretKey): ByteArray {
        val masterKey = getMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val iv = cipher.iv
        val wrappedBytes = cipher.doFinal(dek.encoded)

        // Prepend IV to wrapped key for later unwrapping
        return iv + wrappedBytes
    }

    /**
     * Unwraps (decrypts) a DEK using the Android Keystore master key.
     */
    private fun unwrapKey(wrappedData: ByteArray): SecretKey {
        val masterKey = getMasterKey()

        // Extract IV (first 12 bytes) and wrapped key
        val iv = wrappedData.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val wrappedKey = wrappedData.copyOfRange(GCM_IV_LENGTH_BYTES, wrappedData.size)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, masterKey, gcmSpec)
        val dekBytes = cipher.doFinal(wrappedKey)

        return SecretKeySpec(dekBytes, "AES")
    }

    /**
     * Retrieves the master key from Android Keystore.
     */
    private fun getMasterKey(): SecretKey {
        return (keyStore.getEntry(MASTER_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }

    /**
     * Ensures the hardware-backed master key exists in Android Keystore.
     */
    private fun ensureMasterKey() {
        if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE,
            )
            val spec = KeyGenParameterSpec.Builder(
                MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build()

            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
    }
}
