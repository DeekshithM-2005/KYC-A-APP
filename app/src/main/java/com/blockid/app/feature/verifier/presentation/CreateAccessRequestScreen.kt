package com.blockid.app.feature.verifier.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blockid.app.core.designsystem.component.BlockIDElevatedGlassCard
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.theme.SemanticColors
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.feature.access.domain.model.DurationOption
import com.blockid.app.feature.access.domain.model.PurposeOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateAccessRequestScreen(
    onNavigateBack: () -> Unit,
    onNavigateToScanQr: () -> Unit,
    viewModel: CreateAccessRequestViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenVertical),
    ) {
        // ─── Header ──────────────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Request KYC Access",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // Success View
        if (uiState.successRequest != null) {
            BlockIDElevatedGlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SemanticColors.success,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = "Access Request Submitted",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "The request has been securely delivered to the citizen for biometric review. Access will be active once approved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Return to Dashboard")
                    }
                }
            }
            return
        }

        // ─── Target Identifier ───────────────────────────────────────
        Text(
            text = "Citizen Identifier",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        OutlinedTextField(
            value = uiState.targetIdentifier,
            onValueChange = viewModel::onTargetIdentifierChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Enter BlockID (e.g. BID-94A2B81F) or User ID") },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = onNavigateToScanQr) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = "Scan QR Token",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── Requested Information Scope ─────────────────────────────
        Text(
            text = "Requested Information",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Select only the specific credential attributes required for verification.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        BlockIDGlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ScopeToggleRow(
                    title = "Basic Identity",
                    description = "Full legal name, birth date, and verification tier.",
                    checked = uiState.scope.identity,
                    onCheckedChange = viewModel::onToggleIdentity,
                )
                ScopeToggleRow(
                    title = "KYC Verification Status",
                    description = "Official verification seal and status timestamps.",
                    checked = uiState.scope.kycStatus,
                    onCheckedChange = viewModel::onToggleKycStatus,
                )
                ScopeToggleRow(
                    title = "Document Authenticity",
                    description = "Canonical SHA-256 hash and on-chain Ethereum anchor proof.",
                    checked = uiState.scope.documentAuthenticity,
                    onCheckedChange = viewModel::onToggleAuthenticity,
                )
                ScopeToggleRow(
                    title = "Residential Address",
                    description = "Verified residential postal address details.",
                    checked = uiState.scope.address,
                    onCheckedChange = viewModel::onToggleAddress,
                )
                ScopeToggleRow(
                    title = "Original Identity Document (High Sensitivity)",
                    description = "Direct viewing access to the original encrypted identity document.",
                    checked = uiState.scope.rawDocument,
                    onCheckedChange = viewModel::onToggleRawDocument,
                )
            }
        }

        // High sensitivity warning banner
        AnimatedVisibility(visible = uiState.scope.rawDocument) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SemanticColors.warning.copy(alpha = 0.15f))
                    .padding(Spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Warning",
                        tint = SemanticColors.warning,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "High Sensitivity Notice",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.warning,
                        )
                        Text(
                            text = "This request includes access to the original identity document. Citizens are strongly cautioned before approving raw document access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── Purpose ─────────────────────────────────────────────────
        Text(
            text = "Purpose of Access",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            PurposeOption.values().forEach { purpose ->
                FilterChip(
                    selected = uiState.selectedPurpose == purpose,
                    onClick = { viewModel.onSelectPurpose(purpose) },
                    label = { Text(purpose.title) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        OutlinedTextField(
            value = uiState.customMessage,
            onValueChange = viewModel::onCustomMessageChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Optional message or application reference (e.g. Loan #84920)") },
            shape = RoundedCornerShape(12.dp),
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── Duration ────────────────────────────────────────────────
        Text(
            text = "Access Duration",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Access automatically expires when duration lapses. Access is never permanent.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            DurationOption.values().forEach { duration ->
                FilterChip(
                    selected = uiState.selectedDuration == duration,
                    onClick = { viewModel.onSelectDuration(duration) },
                    label = { Text(duration.label) },
                    modifier = Modifier.weight(1f),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }

        // Error message
        if (uiState.errorMessage != null) {
            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = uiState.errorMessage ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.error,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Submit Button ───────────────────────────────────────────
        Button(
            onClick = viewModel::submitRequest,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !uiState.isSubmitting,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = "Submit KYC Access Request",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.bottomNavHeight + Spacing.md))
    }
}

@Composable
private fun ScopeToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(Spacing.sm))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        )
    }
}
