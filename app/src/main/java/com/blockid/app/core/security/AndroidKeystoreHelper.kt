package com.blockid.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android Keystore Secure Storage Helper
 *
 * Secures sensitive authentication tokens (Access Token, Refresh Token, User ID)
 * using hardware-backed AES-256-GCM encryption provided by AndroidKeyStore.
 * Plaintext secrets are NEVER written to disk.
 */
@Singleton
class AndroidKeystoreHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "BlockID_Master_Auth_Key"
        private const val PREFS_NAME = "blockid_secure_tokens"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_ACCESS_TOKEN_IV = "enc_access_token_iv"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_REFRESH_TOKEN_IV = "enc_refresh_token_iv"
        private const val KEY_USER_ID = "enc_user_id"
        private const val KEY_USER_ID_IV = "enc_user_id_iv"
        private const val KEY_EXPIRES_AT = "auth_expires_at"
        private const val KEY_PHONE = "enc_user_phone"
        private const val KEY_PHONE_IV = "enc_user_phone_iv"
    }

    private val sharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val keyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    init {
        ensureMasterKey()
    }

    private fun ensureMasterKey() {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE,
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()

            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
    }

    private fun getSecretKey(): SecretKey {
        return (keyStore.getEntry(KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }

    /**
     * Encrypts plaintext string using AES-256-GCM.
     * Returns Pair of (Base64 IV, Base64 Ciphertext).
     */
    fun encrypt(plaintext: String): Pair<String, String>? {
        if (plaintext.isBlank()) return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val cipherBase64 = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP)
            Pair(ivBase64, cipherBase64)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decrypts ciphertext string using stored IV.
     */
    fun decrypt(ivBase64: String?, cipherBase64: String?): String? {
        if (ivBase64.isNullOrBlank() || cipherBase64.isNullOrBlank()) return null
        return try {
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(cipherBase64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
            val decryptedBytes = cipher.doFinal(cipherBytes)
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Persists authentication session encrypted into secure preferences.
     */
    fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String,
        phone: String,
        expiresAt: Long,
    ) {
        val encAccess = encrypt(accessToken) ?: return
        val encRefresh = encrypt(refreshToken) ?: return
        val encUser = encrypt(userId) ?: return
        val encPhone = encrypt(phone) ?: return

        sharedPreferences.edit()
            .putString(KEY_ACCESS_TOKEN_IV, encAccess.first)
            .putString(KEY_ACCESS_TOKEN, encAccess.second)
            .putString(KEY_REFRESH_TOKEN_IV, encRefresh.first)
            .putString(KEY_REFRESH_TOKEN, encRefresh.second)
            .putString(KEY_USER_ID_IV, encUser.first)
            .putString(KEY_USER_ID, encUser.second)
            .putString(KEY_PHONE_IV, encPhone.first)
            .putString(KEY_PHONE, encPhone.second)
            .putLong(KEY_EXPIRES_AT, expiresAt)
            .apply()
    }

    /**
     * Reads and decrypts stored authentication session.
     */
    fun getStoredSession(): StoredSession? {
        val accessIv = sharedPreferences.getString(KEY_ACCESS_TOKEN_IV, null)
        val accessCipher = sharedPreferences.getString(KEY_ACCESS_TOKEN, null)
        val refreshIv = sharedPreferences.getString(KEY_REFRESH_TOKEN_IV, null)
        val refreshCipher = sharedPreferences.getString(KEY_REFRESH_TOKEN, null)
        val userIv = sharedPreferences.getString(KEY_USER_ID_IV, null)
        val userCipher = sharedPreferences.getString(KEY_USER_ID, null)
        val phoneIv = sharedPreferences.getString(KEY_PHONE_IV, null)
        val phoneCipher = sharedPreferences.getString(KEY_PHONE, null)
        val expiresAt = sharedPreferences.getLong(KEY_EXPIRES_AT, 0L)

        val accessToken = decrypt(accessIv, accessCipher) ?: return null
        val refreshToken = decrypt(refreshIv, refreshCipher) ?: return null
        val userId = decrypt(userIv, userCipher) ?: return null
        val phone = decrypt(phoneIv, phoneCipher) ?: ""

        return StoredSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId,
            phone = phone,
            expiresAt = expiresAt,
        )
    }

    /**
     * Clears all encrypted session tokens on logout.
     */
    fun clearSession() {
        sharedPreferences.edit().clear().apply()
    }

    /**
     * Checks if session tokens exist in storage.
     */
    fun hasSession(): Boolean {
        return sharedPreferences.contains(KEY_ACCESS_TOKEN) &&
            sharedPreferences.contains(KEY_REFRESH_TOKEN)
    }
}

/**
 * Decrypted in-memory representation of persisted session tokens.
 */
data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val phone: String,
    val expiresAt: Long,
)
