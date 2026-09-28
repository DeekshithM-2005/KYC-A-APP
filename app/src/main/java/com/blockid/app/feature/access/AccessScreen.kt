package com.blockid.app.feature.access

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blockid.app.core.designsystem.component.BlockIDElevatedGlassCard
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.theme.SemanticColors
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.security.BiometricAuthResult
import com.blockid.app.core.security.BiometricHelper
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.presentation.AccessViewModel
import com.blockid.app.feature.access.presentation.UserVerificationQrDialog

@Composable
fun AccessScreen(
    onNavigateToRequestDetails: (String) -> Unit,
    biometricHelper: BiometricHelper,
    viewModel: AccessViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    var permissionToRevoke by remember { mutableStateOf<AccessPermission?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadAccessData()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenVertical),
    ) {
        // ─── Header & QR Action ──────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Access Control",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "You control who can access your verified identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FilledTonalButton(
                onClick = viewModel::generateVerificationQr,
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Show QR")
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── Section 1: Pending Requests ─────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pending Requests (${uiState.pendingRequests.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        if (uiState.pendingRequests.isEmpty()) {
            BlockIDGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassEmpty,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "No access requests waiting for review.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                uiState.pendingRequests.forEach { req ->
                    UserPendingRequestCard(
                        request = req,
                        onViewDetails = { onNavigateToRequestDetails(req.id) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Section 2: Active Granted Permissions ───────────────────
        Text(
            text = "Active Granted Access (${uiState.activePermissions.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        if (uiState.activePermissions.isEmpty()) {
            BlockIDGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "No institutions currently have active access.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                uiState.activePermissions.forEach { perm ->
                    UserActivePermissionCard(
                        permission = perm,
                        onRevokeClick = { permissionToRevoke = perm },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Section 3: Rejected Company Requests ────────────────────
        if (uiState.rejectedRequests.isNotEmpty()) {         
            Text(
                text = "Rejected Company Requests (${uiState.rejectedRequests.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                uiState.rejectedRequests.forEach { req ->
                    UserRejectedRequestCard(
                        request = req,
                        onViewDetails = { onNavigateToRequestDetails(req.id) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))
        }

        // ─── Section 4: History (Expired & Revoked) ──────────────────
        val historyList = uiState.expiredPermissions + uiState.revokedPermissions
        if (historyList.isNotEmpty()) {
            Text(
                text = "Access History",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(Spacing.xs))

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                historyList.take(5).forEach { perm ->
                    UserPermissionHistoryCard(permission = perm)
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.bottomNavHeight + Spacing.md))
    }

    // ─── Verification QR Dialog ──────────────────────────────────────
    uiState.qrToken?.let { token ->
        UserVerificationQrDialog(
            token = token,
            onDismiss = viewModel::dismissQrDialog,
        )
    }

    // ─── Revoke Confirmation Dialog (Sections 27 & 28) ───────────────
    permissionToRevoke?.let { perm ->
        AlertDialog(
            onDismissRequest = { permissionToRevoke = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = SemanticColors.error,
                        modifier = Modifier.size(22.dp),
                    )
                    Text("Revoke access?")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text("Institution: ${perm.institutionName}", fontWeight = FontWeight.SemiBold)
                    Text("Scope: ${perm.scope.summaryText}", style = MaterialTheme.typography.bodySmall)
                    Text("Granted: ${perm.formattedGrantedAt}", style = MaterialTheme.typography.bodySmall)
                    Text("Expires: ${perm.formattedExpiresAt}", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "The institution will immediately lose all access to view your credentials. This action will be audited and broadcast on-chain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = permissionToRevoke
                        permissionToRevoke = null
                        if (target != null) {
                            if (activity != null) {
                                biometricHelper.authenticate(
                                    activity = activity,
                                    title = "Confirm Access Revocation",
                                    subtitle = "Biometric confirmation required to revoke access",
                                ) { result ->
                                    if (result is BiometricAuthResult.Success) {
                                        viewModel.revokePermission(target.id) {
                                            Toast.makeText(context, "Access for ${target.institutionName} revoked.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Authentication required to revoke access.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                viewModel.revokePermission(target.id) {
                                    Toast.makeText(context, "Access revoked.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SemanticColors.error),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("REVOKE ACCESS")
                }
            },
            dismissButton = {
                TextButton(onClick = { permissionToRevoke = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun UserPendingRequestCard(
    request: AccessRequest,
    onViewDetails: () -> Unit,
) {
    BlockIDElevatedGlassCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = request.institutionName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = SemanticColors.success,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "PENDING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text(
                text = "Purpose: ${request.purpose}",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text(
                text = "Requested: ${request.scope.summaryText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Expires: ${request.formattedExpiresAt}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.outline,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewDetails() },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Review Request",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun UserActivePermissionCard(
    permission: AccessPermission,
    onRevokeClick: () -> Unit,
) {
    BlockIDElevatedGlassCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = permission.institutionName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = SemanticColors.success,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SemanticColors.success.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.success,
                    )
                }
            }

            Text(
                text = "Scope: ${permission.scope.summaryText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Valid until: ${permission.formattedExpiresAt}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = onRevokeClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = SemanticColors.error,
                    ),
                ) {
                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Revoke Access")
                }
            }
        }
    }
}

@Composable
private fun UserPermissionHistoryCard(permission: AccessPermission) {
    BlockIDGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = permission.institutionName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${permission.scope.summaryText} • Expired ${permission.formattedExpiresAt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = permission.effectiveStatus.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun UserRejectedRequestCard(
    request: AccessRequest,
    onViewDetails: () -> Unit,
) {
    BlockIDGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = request.institutionName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SemanticColors.error.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "REJECTED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.error,
                    )
                }
            }

            Text(
                text = "Purpose: ${request.purpose}",
                style = MaterialTheme.typography.bodyMedium,
            )

            Text(
                text = "Registration: ${request.institutionRegistration}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Access rejected by citizen • Scope requested: ${request.scope.summaryText}",
                style = MaterialTheme.typography.labelSmall,
                color = SemanticColors.error.copy(alpha = 0.85f),
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onViewDetails() },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "View Rejection Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

