package com.blockid.app.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Result status for biometric hardware and enrollment checks.
 */
sealed interface BiometricStatus {
    object Available : BiometricStatus
    object NoHardware : BiometricStatus
    object HardwareUnavailable : BiometricStatus
    object NoneEnrolled : BiometricStatus
    object SecurityUpdateRequired : BiometricStatus
    object Unsupported : BiometricStatus
}

/**
 * Result from a BiometricPrompt authentication attempt.
 */
sealed interface BiometricAuthResult {
    object Success : BiometricAuthResult
    data class Error(val errorCode: Int, val errString: CharSequence) : BiometricAuthResult
    object Failed : BiometricAuthResult
    object Cancelled : BiometricAuthResult
}

/**
 * Biometric Security Helper
 *
 * Wraps AndroidX BiometricManager & BiometricPrompt.
 * Never accesses or stores biometric data.
 * Adheres strictly to native Android biometric security standards.
 */
@Singleton
class BiometricHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    /**
     * Checks if biometric hardware is present, ready, and enrolled.
     */
    fun checkBiometricAvailability(): BiometricStatus {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.Available
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NoHardware
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HardwareUnavailable
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NoneEnrolled
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricStatus.SecurityUpdateRequired
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricStatus.Unsupported
            else -> BiometricStatus.HardwareUnavailable
        }
    }

    /**
     * Shows native Android BiometricPrompt.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock BlockID",
        subtitle: String = "Use biometric or device credentials to continue",
        onResult: (BiometricAuthResult) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onResult(BiometricAuthResult.Success)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> {
                        onResult(BiometricAuthResult.Cancelled)
                    }
                    else -> {
                        onResult(BiometricAuthResult.Error(errorCode, errString))
                    }
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onResult(BiometricAuthResult.Failed)
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, callback)
        biometricPrompt.authenticate(promptInfo)
    }
}
