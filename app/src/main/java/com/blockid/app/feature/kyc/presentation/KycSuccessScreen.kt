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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDOutlinedButton
import com.blockid.app.core.designsystem.component.BlockIDPrimaryButton
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.UploadProgress

/**
 * Screen 4: Confirmation screen after successful KYC document encryption, IPFS storage, and submission.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycSuccessScreen(
    viewModel: KycViewModel,
    onTrackStatus: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val completedProgress = uiState.uploadProgress as? UploadProgress.Completed
    val context = LocalContext.current

    val copyToClipboard = { label: String, text: String ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Submission Complete",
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(Spacing.md))

            // Animated Success Circle
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(StatusColors.Verified.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(StatusColors.Verified),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success",
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "Document Secured & Submitted",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(Spacing.xxs))

            Text(
                text = "Your verification request has been queued for cryptographic validation and administrative review.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.sm),
            )

            Spacer(modifier = Modifier.height(Spacing.lg))

            // Cryptographic Receipt Card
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
                    Text(
                        text = "Cryptographic Receipt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Immutable proof of document state and decentralized storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(Spacing.sm))

                    // Submission ID
                    val subId = uiState.currentSubmission?.id ?: "N/A"
                    ReceiptRow(
                        label = "Submission ID",
                        value = subId,
                        displayValue = if (subId.length > 18) "${subId.take(8)}...${subId.takeLast(8)}" else subId,
                        onCopy = { copyToClipboard("Submission ID", subId) },
                    )

                    // Document Type
                    ReceiptRow(
                        label = "Document Type",
                        value = uiState.selectedDocumentType?.displayName ?: "KYC Document",
                        displayValue = uiState.selectedDocumentType?.displayName ?: "KYC Document",
                        onCopy = null,
                    )

                    // IPFS CID
                    val cid = completedProgress?.ipfsCid ?: "Pending"
                    ReceiptRow(
                        label = "IPFS CID",
                        value = cid,
                        displayValue = if (cid.length > 18) "${cid.take(10)}...${cid.takeLast(6)}" else cid,
                        onCopy = if (cid != "Pending") { { copyToClipboard("IPFS CID", cid) } } else null,
                    )

                    // SHA-256 Hash
                    val hash = completedProgress?.sha256Hash ?: "Pending"
                    ReceiptRow(
                        label = "SHA-256 Hash",
                        value = hash,
                        displayValue = if (hash.length > 18) "${hash.take(10)}...${hash.takeLast(6)}" else hash,
                        onCopy = if (hash != "Pending") { { copyToClipboard("SHA-256 Hash", hash) } } else null,
                    )

                    // Encryption standard
                    ReceiptRow(
                        label = "Encryption",
                        value = "AES-256-GCM (Client Side)",
                        displayValue = "AES-256-GCM",
                        onCopy = null,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            // Zero Knowledge privacy guarantee
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeTokens.Card)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        ShapeTokens.Card,
                    ),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                shape = ShapeTokens.Card,
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Text(
                        text = "Zero-Knowledge Principle: The server and IPFS network only hold encrypted bytes. Plaintext is never exposed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            // Action Buttons
            BlockIDPrimaryButton(
                text = "Track Verification Status",
                onClick = onTrackStatus,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            BlockIDOutlinedButton(
                text = "Return to Dashboard",
                onClick = {
                    viewModel.resetToIdle()
                    onReturnHome()
                },
            )

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    displayValue: String,
    onCopy: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = displayValue,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (onCopy != null) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(28.dp),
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
