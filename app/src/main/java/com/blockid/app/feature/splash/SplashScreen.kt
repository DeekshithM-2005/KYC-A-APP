package com.blockid.app.feature.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blockid.app.core.designsystem.theme.Motion
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.auth.model.SessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Fast, elegant startup splash experience.
 *
 * Sequence:
 * 1. Logo fades in with subtle scale
 * 2. Asynchronous session and onboarding verification
 * 3. Immediate, smooth transition to target destination
 */
@Composable
fun SplashScreen(
    sessionManager: SessionManager,
    preferencesRepository: UserPreferencesRepository,
    onNavigateToHome: () -> Unit,
    onNavigateToBiometricUnlock: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    var startAnimation by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = Motion.DurationSlow, easing = Motion.DecelerateEasing),
        label = "splash_alpha",
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.92f,
        animationSpec = Motion.springGentle(),
        label = "splash_scale",
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        // Initiate session check
        sessionManager.checkSession()

        // Wait brief moment for animation to settle (under 600ms total)
        delay(400L)

        val isOnboardingDone = preferencesRepository.isOnboardingCompleted.first()
        val isBiometricEnabled = preferencesRepository.isBiometricEnabled.first()
        val sessionState = sessionManager.sessionState.value

        when {
            sessionState is SessionState.Authenticated -> {
                onNavigateToHome()
            }
            sessionState is SessionState.BiometricLocked ||
                (sessionManager.currentSession != null && isBiometricEnabled) -> {
                onNavigateToBiometricUnlock()
            }
            !isOnboardingDone -> {
                onNavigateToOnboarding()
            }
            else -> {
                onNavigateToLogin()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(alphaAnim)
                .scale(scaleAnim),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "BlockID Shield",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "BLOCKID",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(Spacing.xxs))

            Text(
                text = "Decentralized Identity & Security",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
