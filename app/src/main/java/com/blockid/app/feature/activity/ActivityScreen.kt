package com.blockid.app.feature.activity

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blockid.app.core.designsystem.component.BlockIDElevatedGlassCard
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.theme.SemanticColors
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.feature.blockchain.data.BlockchainConfig

data class AuditTimelineEvent(
    val id: String,
    val title: String,
    val description: String,
    val timestamp: String,
    val eventType: String,
    val transactionHash: String? = null,
    val blockNumber: Long? = null,
    val isConfirmed: Boolean = true,
    val icon: ImageVector,
)

/**
 * Activity & On-Chain Audit Timeline Screen.
 *
 * Displays immutable cryptographic events anchored to Ethereum Sepolia
 * and local device security lifecycle milestones.
 */
@Composable
fun ActivityScreen(
    onNavigateToTransaction: ((String) -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val events = listOf(
        AuditTimelineEvent(
            id = "aud-doc-access",
            title = "Apex Global Bank Accessed PAN Document",
            description = "Verified institution accessed authorized PAN credential under approved 'Account Opening' scope. Logged as DOCUMENT_ACCESSED.",
            timestamp = "Just now",
            eventType = "DOCUMENT_ACCESSED",
            isConfirmed = true,
            icon = Icons.Rounded.Security,
        ),
        AuditTimelineEvent(
            id = "aud-perm-granted",
            title = "KYC Access Granted to Apex Global Bank",
            description = "User approved 7-day scoped access for Identity, Status, and Authenticity with biometric re-authentication.",
            timestamp = "15 minutes ago",
            eventType = "ACCESS_GRANTED",
            transactionHash = "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
            blockNumber = 5892150L,
            isConfirmed = true,
            icon = Icons.Rounded.CheckCircle,
        ),
        AuditTimelineEvent(
            id = "aud-1",
            title = "KYC Proof Anchored On-Chain",
            description = "Canonical SHA-256 integrity hash registered in KYCRegistry.sol (0x5FbD...aa3).",
            timestamp = "1 hour ago",
            eventType = "ON_CHAIN_REGISTERED",
            transactionHash = "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
            blockNumber = 5892140L,
            isConfirmed = true,
            icon = Icons.Rounded.CheckCircle,
        ),
        AuditTimelineEvent(
            id = "aud-2",
            title = "AES-256-GCM Payload Pinned to IPFS",
            description = "Encrypted ciphertext uploaded with Pinata CID: QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
            timestamp = "2 hours ago",
            eventType = "IPFS_PINNED",
            isConfirmed = true,
            icon = Icons.Rounded.Link,
        ),
        AuditTimelineEvent(
            id = "aud-3",
            title = "Document Canonical SHA-256 Hashed",
            description = "Computed deterministic hash over standard document metadata before encryption.",
            timestamp = "2 hours ago",
            eventType = "CANONICAL_HASH",
            isConfirmed = true,
            icon = Icons.Rounded.Shield,
        ),
        AuditTimelineEvent(
            id = "aud-4",
            title = "Sepolia Wallet Connection Established",
            description = "Wallet authenticated to Sepolia Testnet (Chain ID 11155111).",
            timestamp = "3 hours ago",
            eventType = "WALLET_CONNECTED",
            isConfirmed = true,
            icon = Icons.Rounded.Tag,
        ),
        AuditTimelineEvent(
            id = "aud-5",
            title = "Android Keystore Master Key Provisioned",
            description = "Hardware-backed biometric AES-256-GCM key provisioned inside Android Keystore.",
            timestamp = "Today, 10:15 AM",
            eventType = "KEY_PROVISIONED",
            isConfirmed = true,
            icon = Icons.Rounded.Lock,
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenVertical),
    ) {
        Text(
            text = "Audit Trail",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Text(
            text = "Cryptographic ledger of identity events, IPFS storage, and Sepolia transactions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        // Ledger status banner
        BlockIDGlassCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = SemanticColors.success,
                    modifier = Modifier.size(24.dp),
                )
                Column {
                    Text(
                        text = "Immutable AuditTrail.sol Active",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Contract: ${BlockchainConfig.auditTrailAddress.take(8)}...${BlockchainConfig.auditTrailAddress.takeLast(6)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // Events timeline list
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            events.forEach { event ->
                AuditTimelineCard(
                    event = event,
                    onOpenExplorer = { txHash ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getTransactionUrl(txHash)))
                        context.startActivity(intent)
                    },
                    onSelect = {
                        if (event.transactionHash != null) {
                            onNavigateToTransaction?.invoke(event.transactionHash)
                        }
                    },
                )
            }
        }

        // Bottom padding for navigation bar
        Spacer(modifier = Modifier.height(Spacing.bottomNavHeight + Spacing.md))
    }
}

@Composable
private fun AuditTimelineCard(
    event: AuditTimelineEvent,
    onOpenExplorer: (String) -> Unit,
    onSelect: () -> Unit,
) {
    BlockIDElevatedGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = event.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = event.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                )

                if (event.transactionHash != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Block #${event.blockNumber ?: 5892140} • ${event.transactionHash.take(6)}...${event.transactionHash.takeLast(4)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(
                            onClick = { onOpenExplorer(event.transactionHash) },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "View on Sepolia Etherscan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
