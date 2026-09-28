package com.blockid.app.feature.kyc.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDDocumentCard
import com.blockid.app.core.designsystem.component.BlockIDEmptyState
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission

/**
 * Screen 6: History of all KYC submissions and document records.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycHistoryScreen(
    viewModel: KycViewModel,
    onNavigateBack: () -> Unit,
    onSelectSubmission: (String) -> Unit,
    onAddNewDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadSubmissions()
    }

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "KYC History",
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNewDocument,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add New Document",
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { paddingValues ->
        when {
            uiState.isLoadingHistory -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            uiState.submissions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    BlockIDEmptyState(
                        icon = Icons.Default.Description,
                        title = "No KYC Submissions",
                        description = "You haven't submitted any identity verification documents yet. Add your first document to verify your identity.",
                        actionLabel = "Start Verification",
                        onAction = onAddNewDocument,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = Spacing.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    item {
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = "Past Submissions (${uiState.submissions.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xxs))
                    }

                    items(uiState.submissions) { submission ->
                        val (statusText, statusColor) = getStatusPresentation(submission.status)
                        val dateFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                        val formattedDate = submission.submittedAt?.let { dateFormat.format(java.util.Date(it)) } ?: "Draft"
                        val updatedDate = dateFormat.format(java.util.Date(submission.updatedAt))

                        BlockIDDocumentCard(
                            title = "Submission #${submission.id.take(8)}",
                            subtitle = "Submitted: $formattedDate",
                            statusText = statusText,
                            statusColor = statusColor,
                            dateText = "Updated: $updatedDate",
                            onClick = {
                                onSelectSubmission(submission.id)
                            },
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

private fun getStatusPresentation(status: KycStatus): Pair<String, Color> {
    return when (status) {
        KycStatus.VERIFIED -> Pair("VERIFIED", StatusColors.Verified)
        KycStatus.PENDING_REVIEW -> Pair("PENDING", StatusColors.Pending)
        KycStatus.UNDER_REVIEW -> Pair("UNDER REVIEW", StatusColors.Pending)
        KycStatus.PROCESSING -> Pair("PROCESSING", StatusColors.Processing)
        KycStatus.REJECTED -> Pair("REJECTED", StatusColors.Rejected)
        KycStatus.EXPIRED -> Pair("EXPIRED", StatusColors.Expired)
        KycStatus.DRAFT -> Pair("DRAFT", StatusColors.Draft)
        KycStatus.REVOKED -> Pair("REVOKED", StatusColors.Rejected)
    }
}
