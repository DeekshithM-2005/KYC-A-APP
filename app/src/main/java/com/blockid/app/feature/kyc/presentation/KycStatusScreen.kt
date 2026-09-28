package com.blockid.app.feature.kyc.presentation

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDOutlinedButton
import com.blockid.app.core.designsystem.component.BlockIDPrimaryButton
import com.blockid.app.core.designsystem.component.BlockIDStatusBadge
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.component.ProcessingStep
import com.blockid.app.core.designsystem.component.SecureProcessingTimeline
import com.blockid.app.core.designsystem.component.TimelineStepState
import com.blockid.app.core.designsystem.component.VerificationStatus
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.KycStatus

/**
 * Screen 5: KYC Verification Status & Lifecycle Tracking Screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycStatusScreen(
    viewModel: KycViewModel,
    onNavigateBack: () -> Unit,
    onViewHistory: () -> Unit,
    onResubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadSubmissions()
    }

    val latestSubmission = uiState.submissions.firstOrNull() ?: uiState.currentSubmission
    val currentStatus = latestSubmission?.status ?: KycStatus.DRAFT

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Verification Status",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadSubmissions() }) {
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
        if (uiState.isLoadingHistory && latestSubmission == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Spacing.screenHorizontal)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(Spacing.xs))

            // Main Status Banner
            StatusBanner(status = currentStatus)

            Spacer(modifier = Modifier.height(Spacing.md))

            // Verification Lifecycle Timeline
            Text(
                text = "Verification Lifecycle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            val lifecycleSteps = buildLifecycleSteps(currentStatus)
            SecureProcessingTimeline(steps = lifecycleSteps)

            Spacer(modifier = Modifier.height(Spacing.md))

            // Rejection note if applicable
            if (currentStatus == KycStatus.REJECTED) {
                Surface(
                    shape = ShapeTokens.Card,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(Spacing.cardPadding)) {
                        Text(
                            text = "Reason for Rejection",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = latestSubmission?.rejectionReason ?: "The document submitted could not be verified. Please ensure the full document is clear and readable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Spacing.sm))
            }

            // Actions
            if (currentStatus == KycStatus.REJECTED || currentStatus == KycStatus.DRAFT) {
                BlockIDPrimaryButton(
                    text = "Submit Verification Documents",
                    onClick = onResubmit,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
            }

            BlockIDOutlinedButton(
                text = "View Submission History",
                onClick = onViewHistory,
            )

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun StatusBanner(status: KycStatus) {
    val (statusTitle, statusDesc, badgeStatus, icon, tintColor) = when (status) {
        KycStatus.VERIFIED -> Tuple5(
            "Identity Verified",
            "Your official identity documents have been cryptographically verified and approved.",
            VerificationStatus.VERIFIED,
            Icons.Default.CheckCircle,
            StatusColors.Verified,
        )
        KycStatus.PENDING_REVIEW, KycStatus.UNDER_REVIEW -> Tuple5(
            "Under Review",
            "Your encrypted documents are currently undergoing administrative compliance checks.",
            VerificationStatus.PENDING,
            Icons.Default.HourglassEmpty,
            StatusColors.Pending,
        )
        KycStatus.PROCESSING -> Tuple5(
            "Processing Submission",
            "Cryptographic hashing, zero-knowledge proofs, and IPFS verification are running.",
            VerificationStatus.PROCESSING,
            Icons.Default.PendingActions,
            StatusColors.Processing,
        )
        KycStatus.REJECTED -> Tuple5(
            "Verification Unsuccessful",
            "Your submission was rejected. Please review the notes and resubmit valid documents.",
            VerificationStatus.REJECTED,
            Icons.Default.Error,
            StatusColors.Rejected,
        )
        KycStatus.EXPIRED -> Tuple5(
            "Verification Expired",
            "Your verification credentials have exceeded their validity duration. Resubmission required.",
            VerificationStatus.EXPIRED,
            Icons.Default.HourglassEmpty,
            StatusColors.Expired,
        )
        else -> Tuple5(
            "Not Submitted",
            "Begin your identity verification to unlock full BlockID decentralized capabilities.",
            VerificationStatus.DRAFT,
            Icons.Default.Shield,
            StatusColors.Draft,
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeTokens.Card)
            .border(
                1.dp,
                tintColor.copy(alpha = 0.3f),
                ShapeTokens.Card,
            ),
        color = tintColor.copy(alpha = 0.08f),
        shape = ShapeTokens.Card,
    ) {
        Row(
            modifier = Modifier.padding(Spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(tintColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(26.dp),
                )
            }

            Spacer(modifier = Modifier.width(Spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BlockIDStatusBadge(status = badgeStatus)
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = statusDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun buildLifecycleSteps(status: KycStatus): List<ProcessingStep> {
    val step1 = ProcessingStep(
        title = "1. Submission Received",
        description = "Document encrypted and registered to Supabase ledger.",
        state = if (status != KycStatus.DRAFT) TimelineStepState.COMPLETED else TimelineStepState.PENDING,
    )

    val step2 = ProcessingStep(
        title = "2. Cryptographic Integrity Validation",
        description = "SHA-256 fingerprint checked against tamper-proof IPFS storage.",
        state = when (status) {
            KycStatus.DRAFT -> TimelineStepState.PENDING
            KycStatus.PROCESSING -> TimelineStepState.IN_PROGRESS
            else -> TimelineStepState.COMPLETED
        },
    )

    val step3 = ProcessingStep(
        title = "3. Compliance & Administrative Review",
        description = "Verification of document validity by authorized compliance officer.",
        state = when (status) {
            KycStatus.DRAFT, KycStatus.PROCESSING -> TimelineStepState.PENDING
            KycStatus.PENDING_REVIEW, KycStatus.UNDER_REVIEW -> TimelineStepState.IN_PROGRESS
            KycStatus.VERIFIED -> TimelineStepState.COMPLETED
            KycStatus.REJECTED -> TimelineStepState.FAILED
            else -> TimelineStepState.PENDING
        },
    )

    val step4 = ProcessingStep(
        title = "4. Verified Identity Credential",
        description = "Soulbound verifiable identity attestation issued to wallet.",
        state = when (status) {
            KycStatus.VERIFIED -> TimelineStepState.COMPLETED
            KycStatus.REJECTED -> TimelineStepState.FAILED
            else -> TimelineStepState.PENDING
        },
    )

    return listOf(step1, step2, step3, step4)
}

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
