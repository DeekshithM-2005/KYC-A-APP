package com.blockid.app.feature.kyc.presentation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDStatusBadge
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.component.VerificationStatus
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.KycStatus

/**
 * Screen 7: Deep-dive Technical Details & Cryptographic Audit Screen for a Submission/Document.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailsScreen(
    submissionId: String,
    viewModel: KycViewModel,
    onNavigateBack: () -> Unit,
    onVerifyOnChain: ((recordId: String, hash: String) -> Unit)? = null,
    onAnchorOnChain: ((recordId: String, docType: String, hash: String, ipfsCid: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(submissionId) {
        viewModel.loadDocumentsForSubmission(submissionId)
    }

    val submission = uiState.submissions.find { it.id == submissionId } ?: uiState.currentSubmission
    val documents = uiState.submissionDocuments
    val primaryDoc = documents.firstOrNull()

    val copyToClipboard = { label: String, text: String ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Document Audit",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadDocumentsForSubmission(submissionId) }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Spacing.screenHorizontal)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(Spacing.xs))

            // Header summary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeTokens.Card)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ShapeTokens.Card,
                    ),
                color = MaterialTheme.colorScheme.surface,
                shape = ShapeTokens.Card,
            ) {
                Column(modifier = Modifier.padding(Spacing.cardPadding)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Column {
                                Text(
                                    text = primaryDoc?.documentType?.displayName ?: "KYC Document",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = primaryDoc?.originalFileName ?: "Encrypted File",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val badge = when (submission?.status) {
                            KycStatus.VERIFIED -> VerificationStatus.VERIFIED
                            KycStatus.PENDING_REVIEW, KycStatus.UNDER_REVIEW -> VerificationStatus.PENDING
                            KycStatus.PROCESSING -> VerificationStatus.PROCESSING
                            KycStatus.REJECTED -> VerificationStatus.REJECTED
                            else -> VerificationStatus.DRAFT
                        }
                        BlockIDStatusBadge(status = badge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            // Cryptographic Audit Section
            Text(
                text = "Cryptographic Fingerprint & Storage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeTokens.Card)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ShapeTokens.Card,
                    ),
                color = MaterialTheme.colorScheme.surface,
                shape = ShapeTokens.Card,
            ) {
                Column(modifier = Modifier.padding(Spacing.cardPadding)) {
                    // Submission UUID
                    DetailAuditRow(
                        label = "Submission ID",
                        value = submissionId,
                        onCopy = { copyToClipboard("Submission ID", submissionId) },
                    )

                    // IPFS CID
                    val cid = primaryDoc?.ipfsCid ?: "Pending"
                    DetailAuditRow(
                        label = "IPFS CID (Content Identifier)",
                        value = cid,
                        onCopy = if (cid != "Pending") { { copyToClipboard("IPFS CID", cid) } } else null,
                    )

                    // SHA-256 Hash
                    val sha = primaryDoc?.sha256Hash ?: "Pending"
                    DetailAuditRow(
                        label = "SHA-256 Canonical Hash",
                        value = sha,
                        onCopy = if (sha != "Pending") { { copyToClipboard("SHA-256", sha) } } else null,
                    )

                    // Encryption Spec
                    DetailAuditRow(
                        label = "Cipher Suite",
                        value = "AES-256-GCM (Zero-Knowledge, AuthTag 128-bit)",
                        onCopy = null,
                    )

                    // Key Storage
                    DetailAuditRow(
                        label = "Key Isolation",
                        value = "Android Hardware Keystore (TEE / StrongBox)",
                        onCopy = null,
                    )

                    // Storage Status
                    val storageStatus = primaryDoc?.storageStatus?.name ?: "STORED"
                    DetailAuditRow(
                        label = "Decentralized Status",
                        value = storageStatus,
                        onCopy = null,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            // Lifecycle Timestamps
            Text(
                text = "Audit Timestamps",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeTokens.Card)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ShapeTokens.Card,
                    ),
                color = MaterialTheme.colorScheme.surface,
                shape = ShapeTokens.Card,
            ) {
                Column(modifier = Modifier.padding(Spacing.cardPadding)) {
                    val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                    val submittedStr = submission?.submittedAt?.let { dateFormat.format(java.util.Date(it)) } ?: "Pending"
                    val reviewedStr = submission?.reviewedAt?.let { dateFormat.format(java.util.Date(it)) } ?: "Pending"
                    val updatedStr = submission?.updatedAt?.let { dateFormat.format(java.util.Date(it)) } ?: "N/A"

                    TimestampRow(label = "Submitted At", timestamp = submittedStr)
                    TimestampRow(label = "Reviewed At", timestamp = reviewedStr)
                    TimestampRow(label = "Last Updated", timestamp = updatedStr)
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            // ─── On-Chain Blockchain Actions ─────────────────────
            if (primaryDoc?.sha256Hash != null) {
                com.blockid.app.core.designsystem.component.BlockIDButton(
                    text = "Verify Integrity on Sepolia",
                    onClick = {
                        onVerifyOnChain?.invoke(primaryDoc.id, primaryDoc.sha256Hash)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                if (primaryDoc.ipfsCid != null) {
                    com.blockid.app.core.designsystem.component.BlockIDOutlinedButton(
                        text = "Anchor Proof to KYCRegistry",
                        onClick = {
                            onAnchorOnChain?.invoke(
                                primaryDoc.id,
                                primaryDoc.documentType.displayName,
                                primaryDoc.sha256Hash,
                                primaryDoc.ipfsCid,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun DetailAuditRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )

            if (onCopy != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimestampRow(
    label: String,
    timestamp: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = timestamp,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
