package com.blockid.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blockid.app.core.designsystem.component.BlockIDCard
import com.blockid.app.core.designsystem.component.BlockIDEmpty
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.component.BlockIDIdentityCard
import com.blockid.app.core.designsystem.component.BlockIDStatusBadge
import com.blockid.app.core.designsystem.component.VerificationStatus
import com.blockid.app.core.designsystem.component.glassEffect
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing

/**
 * Premium Home Dashboard Screen.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToProfile: () -> Unit,
    onNavigateToIdentity: () -> Unit,
    onNavigateToAccess: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onNavigateToWallet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenVertical),
    ) {
        // ─── Header ─────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "${state.greeting},",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Spacing.xxs))
                Text(
                    text = state.userName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (state.verificationStatus == VerificationStatus.VERIFIED) {
                        "Your identity is secure."
                    } else {
                        "KYC verification needs your attention."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.verificationStatus == VerificationStatus.VERIFIED) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateToProfile) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Profile",
                        modifier = Modifier.size(34.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Identity Card ──────────────────────────────────
        BlockIDIdentityCard(
            fullName = state.userName,
            blockId = state.blockId,
            verificationStatus = state.verificationStatus,
            walletAddress = state.walletAddress,
            isBiometricActive = state.isBiometricsActive,
            onClick = onNavigateToIdentity,
        )

        Spacer(modifier = Modifier.height(Spacing.cardGap))

        // ─── Verification Status Card ───────────────────────
        BlockIDGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(ShapeTokens.Small)
                            .background(
                                if (state.verificationStatus == VerificationStatus.VERIFIED) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = if (state.verificationStatus == VerificationStatus.VERIFIED) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }

                    Column {
                        Text(
                            text = "Identity Verification",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (state.verificationStatus == VerificationStatus.VERIFIED) {
                                "Your digital identity is verified."
                            } else {
                                "Complete KYC to activate digital credentials."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = "Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { onNavigateToIdentity() }
                        .padding(Spacing.xs),
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.cardGap))

        // ─── Sepolia Blockchain Wallet Card ─────────────────
        BlockIDGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(ShapeTokens.Small)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Ethereum Sepolia",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(if (state.isWalletConnected) com.blockid.app.core.designsystem.theme.SemanticColors.success else com.blockid.app.core.designsystem.theme.SemanticColors.warning),
                            )
                        }
                        Text(
                            text = if (state.isWalletConnected) {
                                "${state.walletAddress?.take(6)}...${state.walletAddress?.takeLast(4)} • ${state.walletBalance ?: "SEP"}"
                            } else {
                                "Connect wallet for on-chain KYC anchoring"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = if (state.isWalletConnected) "Manage" else "Connect",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { onNavigateToWallet() }
                        .padding(Spacing.xs),
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Quick Actions ──────────────────────────────────
        Text(
            text = "Quick Actions",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            QuickActionItem(
                icon = Icons.Rounded.Person,
                label = "Identity",
                onClick = onNavigateToIdentity,
                modifier = Modifier.weight(1f),
            )
            QuickActionItem(
                icon = Icons.Default.AccountBalanceWallet,
                label = "Wallet",
                onClick = onNavigateToWallet,
                modifier = Modifier.weight(1f),
            )
            QuickActionItem(
                icon = Icons.Rounded.Security,
                label = "Access",
                onClick = onNavigateToAccess,
                modifier = Modifier.weight(1f),
            )
            QuickActionItem(
                icon = Icons.Rounded.Shield,
                label = "Security",
                onClick = onNavigateToSecurity,
                modifier = Modifier.weight(1f),
            )
        }


        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Recent Activity Section ────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent Activity",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            if (state.recentActivities.isNotEmpty()) {
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onNavigateToActivity() },
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        if (state.recentActivities.isEmpty()) {
            BlockIDEmpty(
                icon = Icons.Rounded.History,
                title = "Your BlockID is ready",
                description = "Complete KYC verification to begin recording secure access activity.",
                actionLabel = "Start verification",
                onAction = onNavigateToIdentity,
            )
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                state.recentActivities.forEach { event ->
                    ActivityRowItem(event = event)
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.bottomNavHeight + Spacing.md))
    }
}

@Composable
private fun QuickActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .glassEffect(cornerRadius = 16.dp)
            .clickable { onClick() },
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
        shape = ShapeTokens.Card,
    ) {
        Column(
            modifier = Modifier.padding(vertical = Spacing.md, horizontal = Spacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ActivityRowItem(
    event: ActivityEvent,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = ShapeTokens.Card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(Spacing.sm))

            Column(horizontalAlignment = Alignment.End) {
                BlockIDStatusBadge(status = event.status)
                Spacer(modifier = Modifier.height(Spacing.xxs))
                Text(
                    text = event.timestampFormatted,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}
