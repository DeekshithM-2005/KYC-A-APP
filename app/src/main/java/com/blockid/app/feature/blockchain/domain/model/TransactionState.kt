package com.blockid.app.feature.blockchain.domain.model

/**
 * Controlled state machine representing the lifecycle of an on-chain transaction.
 * Strictly avoids showing success before real blockchain receipt confirmation.
 */
sealed interface TransactionState {
    data object Idle : TransactionState

    data object Preparing : TransactionState

    data class AwaitingWallet(
        val documentType: String,
        val documentHash: String,
        val ipfsCid: String,
        val networkName: String,
    ) : TransactionState

    data class UserRejected(
        val message: String = "Transaction cancelled by user.",
    ) : TransactionState

    data class Submitted(
        val transactionHash: String,
    ) : TransactionState {
        val shortenedHash: String
            get() = if (transactionHash.length > 10) "${transactionHash.take(6)}...${transactionHash.takeLast(4)}" else transactionHash
    }

    data class Pending(
        val transactionHash: String,
        val confirmations: Int = 0,
    ) : TransactionState {
        val shortenedHash: String
            get() = if (transactionHash.length > 10) "${transactionHash.take(6)}...${transactionHash.takeLast(4)}" else transactionHash
    }

    data class Confirmed(
        val transactionHash: String,
        val blockNumber: Long,
        val gasUsed: Long? = null,
        val explorerUrl: String,
    ) : TransactionState {
        val shortenedHash: String
            get() = if (transactionHash.length > 10) "${transactionHash.take(6)}...${transactionHash.takeLast(4)}" else transactionHash
    }

    data class Failed(
        val errorMessage: String,
        val isRetryable: Boolean = true,
    ) : TransactionState
}
