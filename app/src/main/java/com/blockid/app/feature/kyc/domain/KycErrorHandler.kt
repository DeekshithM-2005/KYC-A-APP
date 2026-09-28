package com.blockid.app.feature.kyc.domain

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Standardized error handling and classification for KYC operations.
 */
@Singleton
class KycErrorHandler @Inject constructor() {

    sealed class KycError(
        val userFriendlyMessage: String,
        val isRetryable: Boolean,
        val cause: Throwable? = null,
    ) {
        class NetworkOffline(cause: Throwable?) : KycError(
            userFriendlyMessage = "No internet connection. Please check your network and try again.",
            isRetryable = true,
            cause = cause,
        )

        class Timeout(cause: Throwable?) : KycError(
            userFriendlyMessage = "The request timed out while contacting the secure verification network.",
            isRetryable = true,
            cause = cause,
        )

        class EncryptionFailure(cause: Throwable?) : KycError(
            userFriendlyMessage = "Hardware Keystore encryption failed. Please verify your device security lock.",
            isRetryable = false,
            cause = cause,
        )

        class IpfsUploadFailed(cause: Throwable?) : KycError(
            userFriendlyMessage = "Decentralized IPFS storage is temporarily unreachable. Please retry shortly.",
            isRetryable = true,
            cause = cause,
        )

        class SessionExpired(cause: Throwable?) : KycError(
            userFriendlyMessage = "Your security session has expired. Please sign in again.",
            isRetryable = false,
            cause = cause,
        )

        class ServerError(val code: Int, cause: Throwable?) : KycError(
            userFriendlyMessage = "The verification service encountered an internal error ($code). Please try again later.",
            isRetryable = code >= 500,
            cause = cause,
        )

        class DocumentValidationFailed(val reason: String) : KycError(
            userFriendlyMessage = reason,
            isRetryable = false,
        )

        class Unknown(cause: Throwable?) : KycError(
            userFriendlyMessage = cause?.message ?: "An unexpected error occurred during document processing.",
            isRetryable = true,
            cause = cause,
        )
    }

    fun handleError(throwable: Throwable): KycError {
        return when (throwable) {
            is UnknownHostException -> KycError.NetworkOffline(throwable)
            is SocketTimeoutException -> KycError.Timeout(throwable)
            is GeneralSecurityException -> KycError.EncryptionFailure(throwable)
            is IOException -> {
                if (throwable.message?.contains("Pinata", ignoreCase = true) == true ||
                    throwable.message?.contains("IPFS", ignoreCase = true) == true
                ) {
                    KycError.IpfsUploadFailed(throwable)
                } else if (throwable.message?.contains("401", ignoreCase = true) == true) {
                    KycError.SessionExpired(throwable)
                } else {
                    KycError.NetworkOffline(throwable)
                }
            }
            else -> KycError.Unknown(throwable)
        }
    }
}
