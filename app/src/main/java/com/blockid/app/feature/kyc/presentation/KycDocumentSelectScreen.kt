package com.blockid.app.feature.kyc.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveEta
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.component.BlockIDButton
import com.blockid.app.core.designsystem.component.BlockIDCard
import com.blockid.app.core.designsystem.component.BlockIDPrimaryButton
import com.blockid.app.core.designsystem.component.BlockIDTopBar
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors
import com.blockid.app.feature.kyc.domain.model.DocumentType

/**
 * Screen 1: Select KYC Document Type and Launch File Picker
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycDocumentSelectScreen(
    viewModel: KycViewModel,
    onNavigateBack: () -> Unit,
    onDocumentSelected: () -> Unit,
    onViewHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let { viewModel.onDocumentPicked(it) }
    }

    LaunchedEffect(uiState.screenState) {
        if (uiState.screenState == KycScreenState.DocumentSelected) {
            onDocumentSelected()
        }
    }

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Identity Verification",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onViewHistory) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "KYC History",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item {
                Spacer(modifier = Modifier.height(Spacing.xs))
                // Security Guarantee Banner
                Surface(
                    shape = ShapeTokens.Card,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Spacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(Spacing.sm))

                        Column {
                            Text(
                                text = "Zero-Knowledge Encryption",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Your document is encrypted on-device with AES-256-GCM before transmission. Only you control the encryption keys.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Spacing.sm))

                Text(
                    text = "Select Document Type",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Choose an officially issued government ID to verify your identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
            }

            // Error display if validation failed
            if (uiState.errorMessage != null && uiState.screenState == KycScreenState.Error) {
                item {
                    Surface(
                        shape = ShapeTokens.Card,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "An error occurred",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(Spacing.cardPadding),
                        )
                    }
                    Spacer(modifier = Modifier.height(Spacing.xs))
                }
            }

            val availableTypes = listOf(
                DocumentType.AADHAAR,
                DocumentType.PAN,
                DocumentType.PASSPORT,
                DocumentType.DRIVING_LICENCE,
                DocumentType.VOTER_ID,
                DocumentType.OTHER,
            )

            items(availableTypes) { docType ->
                DocumentTypeOption(
                    documentType = docType,
                    isSelected = uiState.selectedDocumentType == docType,
                    onSelect = {
                        viewModel.selectDocumentType(docType)
                    },
                )
            }

            item {
                Spacer(modifier = Modifier.height(Spacing.md))

                if (uiState.selectedDocumentType != null) {
                    BlockIDPrimaryButton(
                        text = "Choose File for ${uiState.selectedDocumentType?.displayName}",
                        onClick = {
                            val mimeTypes = uiState.selectedDocumentType?.allowedMimeTypes?.toTypedArray()
                                ?: arrayOf("application/pdf", "image/jpeg", "image/png")
                            filePickerLauncher.launch(mimeTypes)
                        },
                        isLoading = uiState.screenState == KycScreenState.Loading,
                    )
                } else {
                    BlockIDPrimaryButton(
                        text = "Select a Document Type Above",
                        onClick = { },
                        enabled = false,
                    )
                }

                Spacer(modifier = Modifier.height(Spacing.xl))
            }
        }
    }
}

@Composable
private fun DocumentTypeOption(
    documentType: DocumentType,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }

    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    val icon: ImageVector = when (documentType) {
        DocumentType.AADHAAR -> Icons.Default.Badge
        DocumentType.PAN -> Icons.Default.CreditCard
        DocumentType.PASSPORT -> Icons.Default.Public
        DocumentType.DRIVING_LICENCE -> Icons.Default.DriveEta
        DocumentType.VOTER_ID -> Icons.Default.HowToVote
        DocumentType.OTHER -> Icons.Default.Description
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeTokens.Card)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = ShapeTokens.Card,
            )
            .clickable(onClick = onSelect),
        color = backgroundColor,
        shape = ShapeTokens.Card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.cardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(Spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = documentType.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = documentType.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary),
                    )
                }
            }
        }
    }
}
