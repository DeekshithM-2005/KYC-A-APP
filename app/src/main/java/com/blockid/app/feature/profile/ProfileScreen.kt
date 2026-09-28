package com.blockid.app.feature.profile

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blockid.app.core.designsystem.component.BlockIDButton
import com.blockid.app.core.designsystem.component.BlockIDGlassCard
import com.blockid.app.core.designsystem.component.BlockIDOutlinedButton
import com.blockid.app.core.designsystem.component.BlockIDSecureActionSheet
import com.blockid.app.core.designsystem.component.BlockIDSettingRow
import com.blockid.app.core.designsystem.component.glassEffect
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.preferences.ThemeMode

/**
 * Premium Profile and Settings Screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateToSecurity: () -> Unit,
    onLogoutSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    var showLogoutSheet by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(top = Spacing.screenVertical),
    ) {
        // Title
        Text(
            text = "Profile & Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Profile Header Card ────────────────────────────
        BlockIDGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                // Avatar Circle with Initials
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(ShapeTokens.Circle)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.fullName.take(2).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            text = state.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit name",
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { viewModel.startEditName() },
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (state.phone.isNotBlank()) {
                        Text(
                            text = state.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = state.blockId,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Security & Authentication Section ──────────────
        Text(
            text = "Security & Privacy",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = ShapeTokens.Card,
        ) {
            Column {
                BlockIDSettingRow(
                    title = "Security Settings",
                    subtitle = if (state.isBiometricsActive) "Biometrics active • Keystore AES-256" else "Biometrics inactive",
                    icon = Icons.Rounded.Security,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToSecurity,
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── App Preferences Section ────────────────────────
        Text(
            text = "Preferences",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = ShapeTokens.Card,
        ) {
            Column {
                BlockIDSettingRow(
                    title = "Appearance",
                    subtitle = when (state.themeMode) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light mode"
                        ThemeMode.DARK -> "Dark mode"
                    },
                    icon = Icons.Rounded.Palette,
                    onClick = { showThemeDialog = true },
                )
                BlockIDSettingRow(
                    title = "Notifications",
                    subtitle = "KYC and security alerts",
                    icon = Icons.Rounded.Notifications,
                    trailingText = "Enabled",
                    onClick = { /* Notifications settings */ },
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        // ─── Support & About Section ────────────────────────
        Text(
            text = "About",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = ShapeTokens.Card,
        ) {
            Column {
                BlockIDSettingRow(
                    title = "About BlockID",
                    subtitle = "Version 1.0.0 (Phase 2)",
                    icon = Icons.Rounded.Info,
                    onClick = { showAboutDialog = true },
                )
                BlockIDSettingRow(
                    title = "Privacy & Data Policy",
                    subtitle = "Decentralized permission control",
                    icon = Icons.Rounded.Policy,
                    onClick = { /* Privacy info */ },
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        // ─── Logout Row ─────────────────────────────────────
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = ShapeTokens.Card,
        ) {
            BlockIDSettingRow(
                title = "Sign Out",
                subtitle = "Sign out of your current session",
                icon = Icons.AutoMirrored.Rounded.Logout,
                isDestructive = true,
                onClick = { showLogoutSheet = true },
            )
        }

        Spacer(modifier = Modifier.height(Spacing.bottomNavHeight + Spacing.md))
    }

    // ─── Theme Selection Dialog ─────────────────────────────
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = {
                Text(
                    text = "Select Theme",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = state.themeMode == mode,
                                onClick = {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(Spacing.sm))
                            Text(
                                text = when (mode) {
                                    ThemeMode.SYSTEM -> "Follow system default"
                                    ThemeMode.LIGHT -> "Light theme"
                                    ThemeMode.DARK -> "Dark theme"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    // ─── Edit Name Dialog ───────────────────────────────────
    if (state.isEditingName) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelEditName() },
            title = {
                Text(
                    text = "Edit Profile Name",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                OutlinedTextField(
                    value = state.editNameText,
                    onValueChange = { viewModel.onEditNameChange(it) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.saveName() }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelEditName() }) {
                    Text("Cancel")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    // ─── About BlockID Dialog ───────────────────────────────
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    text = "BlockID Architecture",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = "BlockID is a production-grade decentralized KYC verification and secure identity platform.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = "• Android Keystore AES-256 local security\n• AndroidX BiometricPrompt\n• Supabase GoTrue Phone Authentication\n• Zero raw biometric telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    // ─── Logout Confirmation Sheet ──────────────────────────
    if (showLogoutSheet) {
        BlockIDSecureActionSheet(
            title = "Sign out of BlockID?",
            message = "You will need your phone number to sign back in. Your encrypted local session will be securely cleared.",
            confirmLabel = "Sign Out",
            onConfirm = {
                showLogoutSheet = false
                viewModel.signOut(onSuccess = onLogoutSuccess)
            },
            onDismiss = { showLogoutSheet = false },
            isLoading = state.isLoggingOut,
            isDestructive = true,
        )
    }
}
