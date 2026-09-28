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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDOutlinedButton
import com.blockid.app.core.designsystem.component.BlockIDPrimaryButton
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.component.ProcessingStep
import com.blockid.app.core.designsystem.component.SecureProcessingTimeline
import com.blockid.app.core.designsystem.component.TimelineStepState
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.UploadProgress

/**
 * Screen 3: Secure Document Upload Screen with real-time cryptographic pipeline visualization.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecureDocumentUploadScreen(
    viewModel: KycViewModel,
    onNavigateBack: () -> Unit,
    onUploadSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val progress = uiState.uploadProgress
    val isUploading = uiState.screenState == KycScreenState.Uploading

    LaunchedEffect(uiState.screenState) {
        if (uiState.screenState == KycScreenState.Submitted) {
            onUploadSuccess()
        }
    }

    val steps = buildTimelineSteps(progress)

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Securing Document",
                navigationIcon = {
                    if (!isUploading) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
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

            // Active document summary card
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
                Row(
                    modifier = Modifier.padding(Spacing.cardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(Spacing.sm))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.selectedDocumentType?.displayName ?: "KYC Document",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = uiState.selectedDocument?.fileName ?: "Selected document",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Step progress bar if uploading
            if (isUploading && progress != null) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = progress.stepName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Step ${progress.stepIndex + 1} of ${UploadProgress.TOTAL_STEPS}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val progressFraction = (progress.stepIndex + 1).toFloat() / UploadProgress.TOTAL_STEPS
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "Cryptographic Pipeline",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            // Timeline component
            SecureProcessingTimeline(steps = steps)

            // Error banner if failed
            if (progress is UploadProgress.Failed) {
                Spacer(modifier = Modifier.height(Spacing.md))
                Surface(
                    shape = ShapeTokens.Card,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Column {
                            Text(
                                text = "Pipeline Error",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = progress.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            // Bottom Buttons
            when {
                progress == null || (uiState.screenState == KycScreenState.DocumentSelected) -> {
                    BlockIDPrimaryButton(
                        text = "Secure & Submit",
                        onClick = { viewModel.submitDocument() },
                    )
                }
                progress is UploadProgress.Failed -> {
                    if (progress.isRetryable) {
                        BlockIDPrimaryButton(
                            text = "Retry Submission",
                            onClick = { viewModel.retry() },
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                    }
                    BlockIDOutlinedButton(
                        text = "Change Document",
                        onClick = onNavigateBack,
                    )
                }
                isUploading -> {
                    BlockIDPrimaryButton(
                        text = "Securing in progress...",
                        onClick = {},
                        enabled = false,
                        isLoading = true,
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))
        }
    }
}

private fun buildTimelineSteps(progress: UploadProgress?): List<ProcessingStep> {
    val step1State = when (progress) {
        null -> TimelineStepState.PENDING
        is UploadProgress.Preparing -> TimelineStepState.IN_PROGRESS
        else -> TimelineStepState.COMPLETED
    }

    val step2State = when (progress) {
        null, is UploadProgress.Preparing -> TimelineStepState.PENDING
        is UploadProgress.Validating -> TimelineStepState.IN_PROGRESS
        else -> TimelineStepState.COMPLETED
    }

    val step3State = when (progress) {
        null, is UploadProgress.Preparing, is UploadProgress.Validating -> TimelineStepState.PENDING
        is UploadProgress.GeneratingHash -> TimelineStepState.IN_PROGRESS
        else -> TimelineStepState.COMPLETED
    }

    val step4State = when (progress) {
        null, is UploadProgress.Preparing, is UploadProgress.Validating, is UploadProgress.GeneratingHash -> TimelineStepState.PENDING
        is UploadProgress.Encrypting -> TimelineStepState.IN_PROGRESS
        else -> TimelineStepState.COMPLETED
    }

    val step5State = when (progress) {
        null, is UploadProgress.Preparing, is UploadProgress.Validating, is UploadProgress.GeneratingHash, is UploadProgress.Encrypting -> TimelineStepState.PENDING
        is UploadProgress.Uploading -> TimelineStepState.IN_PROGRESS
        is UploadProgress.Completed, is UploadProgress.RegisteringMetadata -> TimelineStepState.COMPLETED
        is UploadProgress.Failed -> TimelineStepState.FAILED
    }

    val step6State = when (progress) {
        is UploadProgress.RegisteringMetadata -> TimelineStepState.IN_PROGRESS
        is UploadProgress.Completed -> TimelineStepState.COMPLETED
        is UploadProgress.Failed -> TimelineStepState.FAILED
        else -> TimelineStepState.PENDING
    }

    return listOf(
        ProcessingStep(
            title = "Document Preparation",
            description = "Reading original bytes and confirming file bounds.",
            state = step1State,
        ),
        ProcessingStep(
            title = "Structure Validation",
            description = "MIME type verification, non-empty and readable checks.",
            state = step2State,
        ),
        ProcessingStep(
            title = "SHA-256 Fingerprinting",
            description = "Canonical cryptographic integrity hash of raw document.",
            state = step3State,
            metadata = if (progress is UploadProgress.Completed) "Hash: ${progress.sha256Hash.take(16)}..." else null,
        ),
        ProcessingStep(
            title = "Client-Side Encryption",
            description = "AES-256-GCM authenticated cipher with Keystore master key wrapping.",
            state = step4State,
            metadata = "256-bit Key / 96-bit IV / 128-bit Tag",
        ),
        ProcessingStep(
            title = "Pinata IPFS Upload",
            description = "Decentralized immutable storage for encrypted payload only.",
            state = step5State,
            metadata = if (progress is UploadProgress.Completed) "CID: ${progress.ipfsCid.take(16)}..." else null,
        ),
        ProcessingStep(
            title = "Supabase Verification Ledger",
            description = "PostgreSQL metadata registration and audit event recording.",
            state = step6State,
        ),
    )
}
