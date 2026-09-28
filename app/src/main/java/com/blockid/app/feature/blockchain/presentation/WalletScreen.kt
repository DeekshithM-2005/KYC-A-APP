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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    viewModel: WalletViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.blockchainState.collectAsState()
    val customAddress by viewModel.customAddressInput.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            BlockIDTopBar(
                title = "Sepolia Wallet",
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
            // Testnet Disclaimer Banner
            SepoliaDisclaimerCard()

            // Main Connection Card
            when (val s = state) {
                is BlockchainState.Connected -> {
                    ConnectedWalletCard(
                        state = s,
                        onCopyAddress = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Wallet Address", s.address))
                            Toast.makeText(context, "Address copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onViewExplorer = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getAddressUrl(s.address)))
                            context.startActivity(intent)
                        },
                        onDisconnect = { viewModel.disconnectWallet() },
                    )

                    SmartContractsInfoCard(context = context)
                }

                is BlockchainState.Connecting -> {
                    ConnectingCard()
                }

                is BlockchainState.Disconnected, is BlockchainState.Unavailable, is BlockchainState.WrongNetwork -> {
                    DisconnectedWalletCard(
                        customAddress = customAddress,
                        errorMessage = errorMessage,
                        onCustomAddressChanged = viewModel::updateCustomAddress,
                        onConnectDemo = viewModel::connectDemoWallet,
                        onConnectCustom = { viewModel.connectWallet() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SepoliaDisclaimerCard() {
    BlockIDGlassCard {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ethereum Sepolia Testnet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Chain ID: 11155111. All transactions use Sepolia testnet ether (SEP) and have no real financial value. Raw identity documents, personal data, and private keys are never transmitted to the blockchain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                )
            }
        }
    }
}

@Composable
private fun ConnectedWalletCard(
    state: BlockchainState.Connected,
    onCopyAddress: () -> Unit,
    onViewExplorer: () -> Unit,
    onDisconnect: () -> Unit,
) {
    BlockIDElevatedGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            // Status Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(SemanticColors.success),
                    )
                    Text(
                        text = "Connected to Sepolia",
                        style = MaterialTheme.typography.labelLarge,
                        color = SemanticColors.success,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Text(
                    text = "Chain 11155111",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                )
            }

            // Balance
            Column {
                Text(
                    text = "Testnet Balance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = state.balanceFormatted ?: "0.0500 SEP",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Address Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Account Address",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = state.address,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onCopyAddress) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Address",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                BlockIDButton(
                    text = "View on Etherscan",
                    onClick = onViewExplorer,
                    modifier = Modifier.weight(1f),
                )
                BlockIDOutlinedButton(
                    text = "Disconnect",
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DisconnectedWalletCard(
    customAddress: String,
    errorMessage: String?,
    onCustomAddressChanged: (String) -> Unit,
    onConnectDemo: () -> Unit,
    onConnectCustom: () -> Unit,
) {
    BlockIDElevatedGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Column {
                    Text(
                        text = "Connect Web3 Wallet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Supports MetaMask, Rainbow, or any Sepolia wallet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (errorMessage != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SemanticColors.error.copy(alpha = 0.1f))
                        .padding(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = SemanticColors.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.error,
                    )
                }
            }

            // Fast 1-click connect button
            BlockIDButton(
                text = "Connect Demo Sepolia Wallet",
                onClick = onConnectDemo,
                modifier = Modifier.fillMaxWidth(),
            )

            // Divider or custom input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Text(
                    text = "OR ENTER ADDRESS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }

            OutlinedTextField(
                value = customAddress,
                onValueChange = onCustomAddressChanged,
                placeholder = {
                    Text(
                        text = "0x71C80746e5Ffa6c39247169f4460A7426A59f635",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                },
                label = { Text("Ethereum Address (0x...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )

            BlockIDOutlinedButton(
                text = "Connect Custom Address",
                onClick = onConnectCustom,
                enabled = customAddress.trim().startsWith("0x") && customAddress.trim().length == 42,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ConnectingCard() {
    BlockIDElevatedGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = "Connecting to Sepolia RPC...",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Validating network and querying account balance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SmartContractsInfoCard(context: Context) {
    BlockIDGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = "Deployed Smart Contracts",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            ContractRow(
                label = "KYCRegistry",
                address = BlockchainConfig.kycRegistryAddress,
                onOpen = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getContractUrl(BlockchainConfig.kycRegistryAddress)))
                    context.startActivity(intent)
                },
            )

            ContractRow(
                label = "KYCAccessControl",
                address = BlockchainConfig.kycAccessControlAddress,
                onOpen = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getContractUrl(BlockchainConfig.kycAccessControlAddress)))
                    context.startActivity(intent)
                },
            )

            ContractRow(
                label = "AuditTrail",
                address = BlockchainConfig.auditTrailAddress,
                onOpen = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BlockchainConfig.getContractUrl(BlockchainConfig.auditTrailAddress)))
                    context.startActivity(intent)
                },
            )
        }
    }
}

@Composable
private fun ContractRow(
    label: String,
    address: String,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = address,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )
        }
        IconButton(onClick = onOpen) {
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "View Contract on Etherscan",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
