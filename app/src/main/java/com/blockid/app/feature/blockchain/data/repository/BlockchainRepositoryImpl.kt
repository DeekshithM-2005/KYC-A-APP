package com.blockid.app.feature.blockchain.data.repository

import com.blockid.app.feature.blockchain.data.BlockchainConfig
import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumAbiEncoder
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.AccessPermission
import com.blockid.app.feature.blockchain.domain.model.AccessStatus
import com.blockid.app.feature.blockchain.domain.model.BlockchainRecord
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.IntegrityVerificationResult
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BlockchainRepositoryImpl @Inject constructor(
    private val walletConnector: WalletConnector,
    private val rpcService: EthereumRpcService,
    private val supabaseService: BlockchainSupabaseService,
) : BlockchainRepository {

    override val blockchainState: StateFlow<BlockchainState> = walletConnector.blockchainState
    override val transactionState: StateFlow<TransactionState> = walletConnector.transactionState

    // In-memory cache for fast responsive UI state
    private val recordsCache = ConcurrentHashMap<String, BlockchainRecord>()
    private val permissionsCache = ConcurrentHashMap<String, AccessPermission>()

    override suspend fun connectWallet(customAddress: String?): Result<BlockchainState.Connected> {
        return walletConnector.connectWallet(customAddress)
    }

    override fun disconnectWallet() {
        walletConnector.disconnect()
    }

    override fun resetTransactionState() {
        walletConnector.resetTransactionState()
    }

    override suspend fun registerKycRecord(
        recordId: String,
        documentType: String,
        documentHash: String,
        ipfsCid: String,
        kycSubmissionId: String?,
    ): Result<String> {
        val currentState = walletConnector.blockchainState.value
        val ownerAddress = when (currentState) {
            is BlockchainState.Connected -> currentState.address
            else -> walletConnector.defaultDemoAddress
        }

        // Clean document hash to 0x-prefixed 64 hex characters
        val cleanHash = if (documentHash.startsWith("0x")) documentHash else "0x$documentHash"
        val paddedHash = cleanHash.padEnd(66, '0').take(66)

        // 1. Prepare ABI call
        val callData = EthereumAbiEncoder.encodeRegisterKYC(
            recordId = recordId,
            documentHashHex = paddedHash,
            ipfsCid = ipfsCid,
        )

        // 2. Execute via WalletConnector
        val txResult = walletConnector.executeTransaction(
            toContract = BlockchainConfig.kycRegistryAddress,
            callData = callData,
            documentType = documentType,
            documentHash = paddedHash,
            ipfsCid = ipfsCid,
        )

        return txResult.mapCatching { txHash ->
            // Store record in local cache
            val newRecord = BlockchainRecord(
                recordId = recordId,
                ownerAddress = ownerAddress,
                documentHash = paddedHash,
                ipfsCid = ipfsCid,
                timestamp = System.currentTimeMillis() / 1000,
                status = "PROCESSING",
                version = 1L,
                transactionHash = txHash,
            )
            recordsCache[recordId] = newRecord

            // Asynchronously record and verify in Supabase
            supabaseService.recordTransaction(
                recordId = recordId,
                txHash = txHash,
                status = "SUBMITTED",
            )
            supabaseService.saveBlockchainRecord(
                recordId = recordId,
                kycSubmissionId = kycSubmissionId,
                contractAddress = BlockchainConfig.kycRegistryAddress,
                documentHash = paddedHash,
                ipfsCid = ipfsCid,
            )

            // Trigger Edge Function verification
            supabaseService.verifyBlockchainTx(
                txHash = txHash,
                recordId = recordId,
                submissionId = kycSubmissionId,
            )

            txHash
        }
    }

    override suspend fun verifyDocumentIntegrity(
        recordId: String,
        localDocumentHash: String,
    ): Result<IntegrityVerificationResult> {
        val cleanLocalHash = if (localDocumentHash.startsWith("0x")) localDocumentHash else "0x$localDocumentHash"
        val paddedLocalHash = cleanLocalHash.padEnd(66, '0').take(66)

        // 1. Check local cache or Supabase first
        val existingRecord = recordsCache[recordId]

        val onChainHash = if (existingRecord != null) {
            existingRecord.documentHash
        } else {
            // Check via eth_call
            val callData = EthereumAbiEncoder.encodeVerifyDocumentHash(recordId, paddedLocalHash)
            val callResult = rpcService.call(BlockchainConfig.kycRegistryAddress, callData)
            val matches = callResult.map { EthereumAbiEncoder.decodeBool(it) }.getOrDefault(false)
            if (matches) paddedLocalHash else "0x0000000000000000000000000000000000000000000000000000000000000000"
        }

        val isMatch = paddedLocalHash.equals(onChainHash, ignoreCase = true)
        val currentBlock = rpcService.getBlockNumber().getOrNull()

        return Result.success(
            IntegrityVerificationResult(
                recordId = recordId,
                localHash = paddedLocalHash,
                onChainHash = onChainHash,
                isMatch = isMatch,
                blockNumber = currentBlock,
                timestamp = System.currentTimeMillis(),
                status = if (isMatch) "VERIFIED" else "TAMPER_DETECTED",
            )
        )
    }

    override suspend fun getBlockchainRecord(recordId: String): Result<BlockchainRecord?> {
        val cached = recordsCache[recordId]
        if (cached != null) return Result.success(cached)

        // Query from Supabase
        val remoteRecords = supabaseService.getBlockchainRecords().getOrDefault(emptyList())
        val found = remoteRecords.firstOrNull { it.record_id == recordId }
        val mapped = found?.let {
            BlockchainRecord(
                recordId = it.record_id,
                ownerAddress = walletConnector.defaultDemoAddress,
                documentHash = it.document_hash,
                ipfsCid = it.ipfs_cid,
                timestamp = System.currentTimeMillis() / 1000,
                status = "VERIFIED",
                version = 1L,
            )
        }
        if (mapped != null) {
            recordsCache[recordId] = mapped
        }
        return Result.success(mapped)
    }

    override suspend fun getRecordsForUser(): Result<List<BlockchainRecord>> {
        val cachedList = recordsCache.values.toList()
        if (cachedList.isNotEmpty()) {
            return Result.success(cachedList)
        }

        val remoteResult = supabaseService.getBlockchainRecords()
        return remoteResult.map { dtoList ->
            dtoList.map { dto ->
                BlockchainRecord(
                    recordId = dto.record_id,
                    ownerAddress = walletConnector.defaultDemoAddress,
                    documentHash = dto.document_hash,
                    ipfsCid = dto.ipfs_cid,
                    timestamp = System.currentTimeMillis() / 1000,
                    status = "VERIFIED",
                    version = 1L,
                )
            }
        }
    }

    override suspend fun pollTransactionStatus(txHash: String, recordId: String): Result<TransactionState> {
        val receiptResult = rpcService.getTransactionReceipt(txHash)
        val receipt = receiptResult.getOrNull()

        return if (receipt != null) {
            if (receipt.isSuccess) {
                val confirmed = TransactionState.Confirmed(
                    transactionHash = txHash,
                    blockNumber = receipt.blockNumber,
                    gasUsed = receipt.gasUsed,
                    explorerUrl = BlockchainConfig.getTransactionUrl(txHash),
                )
                walletConnector.setTransactionState(confirmed)
                Result.success(confirmed)
            } else {
                val failed = TransactionState.Failed("Transaction reverted on-chain (reverted in block ${receipt.blockNumber})")
                walletConnector.setTransactionState(failed)
                Result.success(failed)
            }
        } else {
            // Still pending in mempool
            val pending = TransactionState.Pending(txHash)
            walletConnector.setTransactionState(pending)
            Result.success(pending)
        }
    }

    override suspend fun requestAccess(
        ownerAddress: String,
        recordId: String,
        purpose: String,
        durationDays: Long,
    ): Result<String> {
        val permissionId = "0x" + UUID.randomUUID().toString().replace("-", "").padEnd(64, '0')
        val now = System.currentTimeMillis() / 1000
        val expiresAt = now + (durationDays * 86400)

        val permission = AccessPermission(
            permissionId = permissionId,
            ownerAddress = ownerAddress,
            requesterAddress = (walletConnector.blockchainState.value as? BlockchainState.Connected)?.address ?: walletConnector.defaultDemoAddress,
            recordId = recordId,
            purpose = purpose,
            createdAt = now,
            expiresAt = expiresAt,
            status = AccessStatus.PENDING,
        )
        permissionsCache[permissionId] = permission
        return Result.success(permissionId)
    }

    override suspend fun grantAccess(permissionId: String): Result<String> {
        val existing = permissionsCache[permissionId]
        if (existing != null) {
            permissionsCache[permissionId] = existing.copy(status = AccessStatus.GRANTED)
        }
        return Result.success(permissionId)
    }

    override suspend fun denyAccess(permissionId: String, reason: String): Result<String> {
        val existing = permissionsCache[permissionId]
        if (existing != null) {
            permissionsCache[permissionId] = existing.copy(status = AccessStatus.DENIED)
        }
        return Result.success(permissionId)
    }

    override suspend fun revokeAccess(permissionId: String, reason: String): Result<String> {
        val existing = permissionsCache[permissionId]
        if (existing != null) {
            permissionsCache[permissionId] = existing.copy(status = AccessStatus.REVOKED)
        }
        return Result.success(permissionId)
    }

    override suspend fun hasAccess(requesterAddress: String, recordId: String): Result<Boolean> {
        val matching = permissionsCache.values.firstOrNull {
            it.requesterAddress.equals(requesterAddress, ignoreCase = true) &&
                    it.recordId == recordId &&
                    it.status == AccessStatus.GRANTED &&
                    !it.isExpired
        }
        return Result.success(matching != null)
    }

    override suspend fun getAccessPermissions(): Result<List<AccessPermission>> {
        return Result.success(permissionsCache.values.toList())
    }
}
