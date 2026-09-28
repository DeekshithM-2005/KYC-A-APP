package com.blockid.app.feature.accounting.data.repository

import com.blockid.app.feature.accounting.data.remote.AccountingSupabaseService
import com.blockid.app.feature.accounting.domain.repository.AccountingRepository
import com.blockid.app.feature.accounting.model.AccountingTransaction
import com.blockid.app.feature.accounting.model.CompanyAccount
import com.blockid.app.feature.accounting.model.Invoice
import com.blockid.app.feature.auth.domain.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountingRepositoryImpl @Inject constructor(
    private val remoteService: AccountingSupabaseService,
    private val sessionManager: SessionManager,
) : AccountingRepository {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _accountFlow = MutableStateFlow(
        CompanyAccount(
            id = "acc-demo-001",
            userId = "user-demo-id",
            institutionId = "33333333-3333-3333-3333-333333333333",
            accountNumber = "ACC-BID-889124",
            companyName = "Nova Fintech Corporation",
            registrationId = "FIN-NOVA-89100",
            balanceCents = 48500L,
            creditBalance = 485,
            currency = "USD",
            billingPlan = "ENTERPRISE_PAYG",
            totalSpentCents = 1500L,
            totalVerificationsCount = 15,
        )
    )

    private val _transactionsFlow = MutableStateFlow<List<AccountingTransaction>>(emptyList())
    private val _invoicesFlow = MutableStateFlow<List<Invoice>>(emptyList())

    override fun getCompanyAccount(userId: String): Flow<CompanyAccount> {
        refreshAccount(userId)
        return _accountFlow.asStateFlow()
    }

    override fun getTransactions(accountId: String): Flow<List<AccountingTransaction>> {
        refreshTransactions(accountId)
        return _transactionsFlow.asStateFlow()
    }

    override fun getInvoices(accountId: String): Flow<List<Invoice>> {
        refreshInvoices(accountId)
        return _invoicesFlow.asStateFlow()
    }

    private fun refreshAccount(userId: String) {
        scope.launch {
            val res = remoteService.getCompanyAccount(userId)
            res.getOrNull()?.let { account ->
                _accountFlow.value = account
            }
        }
    }

    private fun refreshTransactions(accountId: String) {
        scope.launch {
            val res = remoteService.getTransactions(accountId)
            res.getOrNull()?.let { list ->
                _transactionsFlow.value = list
            }
        }
    }

    private fun refreshInvoices(accountId: String) {
        scope.launch {
            val res = remoteService.getInvoices(accountId)
            res.getOrNull()?.let { list ->
                _invoicesFlow.value = list
            }
        }
    }

    override suspend fun topUpCredits(
        accountId: String,
        credits: Int,
        priceCents: Long,
        packageName: String,
    ): Result<CompanyAccount> {
        val current = _accountFlow.value
        val newBalance = current.balanceCents + priceCents
        val newCredits = current.creditBalance + credits

        val updatedAccount = current.copy(
            balanceCents = newBalance,
            creditBalance = newCredits,
        )
        _accountFlow.value = updatedAccount

        // Record deposit transaction
        val txId = "tx-${UUID.randomUUID().toString().take(8)}"
        val refId = "PAY-TOPUP-${System.currentTimeMillis() % 100000}"
        val newTx = AccountingTransaction(
            id = txId,
            companyAccountId = accountId,
            type = "DEPOSIT",
            amountCents = priceCents,
            creditsChange = credits,
            balanceAfterCents = newBalance,
            description = "Top-Up: $packageName ($credits Credits)",
            referenceId = refId,
            status = "COMPLETED",
            createdAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()),
        )
        _transactionsFlow.value = listOf(newTx) + _transactionsFlow.value

        // Also create invoice for purchase
        val newInv = Invoice(
            id = "inv-${UUID.randomUUID().toString().take(8)}",
            companyAccountId = accountId,
            invoiceNumber = "INV-2026-${(1000..9999).random()}",
            amountCents = priceCents,
            itemsCount = credits,
            status = "PAID",
            periodStart = "2026-09-01T00:00:00Z",
            periodEnd = "2026-10-01T00:00:00Z",
            pdfUrl = "https://blockid.network/invoices/receipt-$refId.pdf",
            createdAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()),
        )
        _invoicesFlow.value = listOf(newInv) + _invoicesFlow.value

        // Sync with Supabase remote if configured
        val userId = sessionManager.currentSession?.user?.id ?: current.userId
        remoteService.recordTransaction(
            accountId = accountId,
            userId = userId,
            type = "DEPOSIT",
            amountCents = priceCents,
            creditsChange = credits,
            newBalanceCents = newBalance,
            description = "Top-Up: $packageName ($credits Credits)",
            referenceId = refId,
        )
        remoteService.updateAccountBalance(
            accountId = accountId,
            newBalanceCents = newBalance,
            newCreditBalance = newCredits,
            totalSpentCents = current.totalSpentCents,
            totalVerifications = current.totalVerificationsCount,
        )

        return Result.success(updatedAccount)
    }

    override suspend fun deductVerificationFee(
        accountId: String,
        requestId: String,
        customerBlockId: String,
    ): Result<CompanyAccount> {
        val current = _accountFlow.value
        val feeCents = 100L // $1.00 per check
        val creditsDeduction = 1

        val newCredits = (current.creditBalance - creditsDeduction).coerceAtLeast(0)
        val newSpent = current.totalSpentCents + feeCents
        val newVerifications = current.totalVerificationsCount + 1

        val updated = current.copy(
            creditBalance = newCredits,
            totalSpentCents = newSpent,
            totalVerificationsCount = newVerifications,
        )
        _accountFlow.value = updated

        // Record fee transaction
        val newTx = AccountingTransaction(
            id = "tx-${UUID.randomUUID().toString().take(8)}",
            companyAccountId = accountId,
            type = "VERIFICATION_FEE",
            amountCents = -feeCents,
            creditsChange = -creditsDeduction,
            balanceAfterCents = updated.balanceCents,
            description = "Instant KYC Check - $customerBlockId",
            referenceId = requestId,
            status = "COMPLETED",
            createdAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()),
        )
        _transactionsFlow.value = listOf(newTx) + _transactionsFlow.value

        val userId = sessionManager.currentSession?.user?.id ?: current.userId
        remoteService.recordTransaction(
            accountId = accountId,
            userId = userId,
            type = "VERIFICATION_FEE",
            amountCents = -feeCents,
            creditsChange = -creditsDeduction,
            newBalanceCents = updated.balanceCents,
            description = "Instant KYC Check - $customerBlockId",
            referenceId = requestId,
        )
        remoteService.updateAccountBalance(
            accountId = accountId,
            newBalanceCents = updated.balanceCents,
            newCreditBalance = newCredits,
            totalSpentCents = newSpent,
            totalVerifications = newVerifications,
        )

        return Result.success(updated)
    }
}
