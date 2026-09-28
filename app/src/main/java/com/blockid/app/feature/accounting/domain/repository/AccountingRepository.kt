package com.blockid.app.feature.accounting.domain.repository

import com.blockid.app.feature.accounting.model.AccountingTransaction
import com.blockid.app.feature.accounting.model.CompanyAccount
import com.blockid.app.feature.accounting.model.Invoice
import kotlinx.coroutines.flow.Flow

interface AccountingRepository {
    fun getCompanyAccount(userId: String): Flow<CompanyAccount>
    fun getTransactions(accountId: String): Flow<List<AccountingTransaction>>
    fun getInvoices(accountId: String): Flow<List<Invoice>>
    suspend fun topUpCredits(accountId: String, credits: Int, priceCents: Long, packageName: String): Result<CompanyAccount>
    suspend fun deductVerificationFee(accountId: String, requestId: String, customerBlockId: String): Result<CompanyAccount>
}
