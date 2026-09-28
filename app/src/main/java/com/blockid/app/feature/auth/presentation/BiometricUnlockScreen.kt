package com.blockid.app.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.blockid.app.core.designsystem.component.BlockIDButton
import com.blockid.app.core.designsystem.component.glassEffect
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.security.BiometricAuthResult
import com.blockid.app.core.security.BiometricHelper
import com.blockid.app.core.security.BiometricStatus
import com.blockid.app.feature.auth.domain.SessionManager

/**
 * Gatekeeper screen for returning authenticated users protected by biometrics.
 */
@Composable
fun BiometricUnlockScreen(
    biometricHelper: BiometricHelper,
    sessionManager: SessionManager,
    onUnlockSuccess: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isAuthenticating by remember { mutableStateOf(false) }

    fun triggerBiometricPrompt() {
        if (activity == null) {
            statusMessage = "Unable to launch biometrics on this device."
            return
        }

        val status = biometricHelper.checkBiometricAvailability()
        when (status) {
            BiometricStatus.Available -> {
                isAuthenticating = true
                biometricHelper.authenticate(
                    activity = activity,
                    title = "Unlock BlockID",
                    subtitle = "Use fingerprint or device credentials to continue",
                ) { result ->
                    isAuthenticating = false
                    when (result) {
                        is BiometricAuthResult.Success -> {
                            sessionManager.onBiometricUnlocked()
                            onUnlockSuccess()
                        }
                        is BiometricAuthResult.Cancelled -> {
                            statusMessage = "Authentication cancelled. Tap Unlock to try again."
                        }
                        is BiometricAuthResult.Failed -> {
                            statusMessage = "Authentication failed. Please try again."
                        }
                        is BiometricAuthResult.Error -> {
                            statusMessage = result.errString.toString()
                        }
                    }
                }
            }
            BiometricStatus.NoneEnrolled -> {
                statusMessage = "No biometric or screen lock enrolled. Please set up a screen lock in device Settings."
            }
            BiometricStatus.NoHardware -> {
                // If device lacks biometric hardware, allow immediate fallback
                sessionManager.onBiometricUnlocked()
                onUnlockSuccess()
            }
            BiometricStatus.HardwareUnavailable -> {
                statusMessage = "Biometric hardware is temporarily unavailable."
            }
            else -> {
                statusMessage = "Device security credentials required."
            }
        }
    }

    // Launch biometric prompt on first entry
    LaunchedEffect(Unit) {
        triggerBiometricPrompt()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.xxxl, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(Spacing.xxl))

            // Lock / Shield icon
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .glassEffect(cornerRadius = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Lock",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(Spacing.xxl))

            Text(
                text = "Unlock BlockID",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            Text(
                text = "Use fingerprint or device biometrics to continue.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(Spacing.lg))
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            BlockIDButton(
                text = "Unlock with Biometrics",
                onClick = { triggerBiometricPrompt() },
                isLoading = isAuthenticating,
            )

            TextButton(onClick = onSignOut) {
                Text(
                    text = "Sign out of BlockID",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
