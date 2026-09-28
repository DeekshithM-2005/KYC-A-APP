package com.blockid.app.feature.blockchain.domain.repository

import com.blockid.app.feature.blockchain.domain.model.AccessPermission
import com.blockid.app.feature.blockchain.domain.model.BlockchainRecord
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.IntegrityVerificationResult
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Domain repository interface for Ethereum blockchain operations.
 */
interface BlockchainRepository {
    val blockchainState: StateFlow<BlockchainState>
    val transactionState: StateFlow<TransactionState>

    suspend fun connectWallet(customAddress: String? = null): Result<BlockchainState.Connected>
    fun disconnectWallet()
    fun resetTransactionState()

    suspend fun registerKycRecord(
        recordId: String,
        documentType: String,
        documentHash: String,
        ipfsCid: String,
        kycSubmissionId: String? = null,
    ): Result<String>

    suspend fun verifyDocumentIntegrity(
        recordId: String,
        localDocumentHash: String,
    ): Result<IntegrityVerificationResult>

    suspend fun getBlockchainRecord(recordId: String): Result<BlockchainRecord?>
    suspend fun getRecordsForUser(): Result<List<BlockchainRecord>>
    suspend fun pollTransactionStatus(txHash: String, recordId: String): Result<TransactionState>

    suspend fun requestAccess(
        ownerAddress: String,
        recordId: String,
        purpose: String,
        durationDays: Long,
    ): Result<String>

    suspend fun grantAccess(permissionId: String): Result<String>
    suspend fun denyAccess(permissionId: String, reason: String): Result<String>
    suspend fun revokeAccess(permissionId: String, reason: String): Result<String>
    suspend fun hasAccess(requesterAddress: String, recordId: String): Result<Boolean>
    suspend fun getAccessPermissions(): Result<List<AccessPermission>>
}
