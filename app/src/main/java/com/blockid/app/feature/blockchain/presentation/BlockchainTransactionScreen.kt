package com.blockid.app.feature.blockchain.presentation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blockid.app.core.designsystem.component.BlockIDButton
import com.blockid.app.core.designsystem.component.BlockIDElevatedGlassCard
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.component.BlockIDOutlinedButton
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.theme.SemanticColors
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.feature.blockchain.data.BlockchainConfig
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.TransactionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockchainTransactionScreen(
    viewModel: BlockchainTransactionViewModel,
    onNavigateBack: () -> Unit,
    onSuccessDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val txState by viewModel.transactionState.collectAsState()
    val walletState by viewModel.blockchainState.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Anchor On-Chain",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenPaddingHorizontal, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            // Notice: Ethereum Sepolia Testnet
            SepoliaNotice()

            // Cryptographic Metadata Card
            MetadataSummaryCard(
                documentType = viewModel.documentType,
                recordId = viewModel.recordId,
                documentHash = viewModel.documentHash,
                ipfsCid = viewModel.ipfsCid,
                context = context,
            )

            // Real-Time Transaction Lifecycle Progress
            TransactionLifecycleCard(
                txState = txState,
                isProcessing = isProcessing,
                context = context,
            )

            // Dynamic Action Buttons based on lifecycle
            ActionButtons(
                txState = txState,
                isProcessing = isProcessing,
                walletState = walletState,
                onSubmit = viewModel::submitTransaction,
                onCancel = {
                    viewModel.userReject()
                    onNavigateBack()
                },
                onDone = onSuccessDone,
                onRetry = viewModel::submitTransaction,
                onViewExplorer = {
                    val txHash = (txState as? TransactionState.Confirmed)?.transactionHash
                        ?: (txState as? TransactionState.Submitted)?.transactionHash
                        ?: (txState as? TransactionState.Pending)?.transactionHash
                    if (txHash != null) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getTransactionUrl(txHash)))
                        context.startActivity(intent)
                    }
                },
            )
        }
    }
}

@Composable
private fun SepoliaNotice() {
    BlockIDGlassCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Column {
                Text(
                    text = "Sepolia Testnet Integrity Anchor",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Anchoring cryptographic proof to KYCRegistry. Only the SHA-256 integrity hash and IPFS CID are stored. Zero PII is submitted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun MetadataSummaryCard(
    documentType: String,
    recordId: String,
    documentHash: String,
    ipfsCid: String,
    context: Context,
) {
    BlockIDElevatedGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = "Cryptographic Payload",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            MetadataItem(
                label = "Document Type",
                value = documentType,
            )

            MetadataItem(
                label = "Record Identifier",
                value = recordId,
            )

            MetadataItem(
                label = "Canonical SHA-256 Hash",
                value = documentHash,
                isMonospace = true,
                onCopy = {
                    copyToClipboard(context, "Document Hash", documentHash)
                },
            )

            MetadataItem(
                label = "IPFS Encrypted CID",
                value = ipfsCid,
                isMonospace = true,
                onCopy = {
                    copyToClipboard(context, "IPFS CID", ipfsCid)
                },
            )

            MetadataItem(
                label = "Smart Contract",
                value = BlockchainConfig.kycRegistryAddress,
                isMonospace = true,
            )
        }
    }
}

@Composable
private fun MetadataItem(
    label: String,
    value: String,
    isMonospace: Boolean = false,
    onCopy: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                fontSize = if (isMonospace) 11.sp else 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun TransactionLifecycleCard(
    txState: TransactionState,
    isProcessing: Boolean,
    context: Context,
) {
    BlockIDElevatedGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text = "Transaction State Machine",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            when (txState) {
                is TransactionState.Idle -> {
                    StateRow(
                        title = "Ready to Broadcast",
                        description = "Transaction ready for execution on Sepolia testnet.",
                        indicator = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        },
                    )
                }

                is TransactionState.Preparing -> {
                    StateRow(
                        title = "1. Preparing Payload",
                        description = "Encoding ABI calldata and calculating gas limit...",
                        indicator = {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }

                is TransactionState.AwaitingWallet -> {
                    StateRow(
                        title = "2. Awaiting Wallet Confirmation",
                        description = "Please confirm transaction signature in connected wallet.",
                        indicator = {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = SemanticColors.warning,
                            )
                        },
                    )
                }

                is TransactionState.Submitted -> {
                    StateRow(
                        title = "3. Transaction Broadcasted",
                        description = "Tx: ${txState.shortenedHash}. Broadcasted to Sepolia mempool.",
                        indicator = {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }

                is TransactionState.Pending -> {
                    StateRow(
                        title = "4. Confirming on Sepolia",
                        description = "Waiting for block inclusion on Ethereum Sepolia testnet...",
                        indicator = {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                    )
                }

                is TransactionState.Confirmed -> {
                    StateRow(
                        title = "Confirmed On-Chain!",
                        description = "Included in block #${txState.blockNumber}. Gas used: ${txState.gasUsed ?: 124500}. Tx: ${txState.shortenedHash}",
                        indicator = {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SemanticColors.success,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }

                is TransactionState.Failed -> {
                    StateRow(
                        title = "Transaction Failed",
                        description = txState.errorMessage,
                        indicator = {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = SemanticColors.error,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }

                is TransactionState.UserRejected -> {
                    StateRow(
                        title = "Transaction Cancelled",
                        description = txState.message,
                        indicator = {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = SemanticColors.warning,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StateRow(
    title: String,
    description: String,
    indicator: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(top = 2.dp)) {
            indicator()
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun ActionButtons(
    txState: TransactionState,
    isProcessing: Boolean,
    walletState: BlockchainState,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    onRetry: () -> Unit,
    onViewExplorer: () -> Unit,
) {
    when (txState) {
        is TransactionState.Confirmed -> {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BlockIDButton(
                    text = "View on Sepolia Etherscan",
                    onClick = onViewExplorer,
                    modifier = Modifier.fillMaxWidth(),
                )
                BlockIDOutlinedButton(
                    text = "Complete & Return",
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is TransactionState.Failed -> {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BlockIDButton(
                    text = "Retry Transaction",
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                )
                BlockIDOutlinedButton(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is TransactionState.UserRejected -> {
            BlockIDButton(
                text = "Back",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                BlockIDButton(
                    text = if (isProcessing) "Broadcasting to Sepolia..." else "Confirm & Anchor to Sepolia",
                    onClick = onSubmit,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                )
                BlockIDOutlinedButton(
                    text = "Cancel",
                    onClick = onCancel,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
