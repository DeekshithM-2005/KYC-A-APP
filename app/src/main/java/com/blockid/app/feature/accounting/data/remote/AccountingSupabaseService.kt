package com.blockid.app.feature.accounting.data.remote

import com.blockid.app.feature.accounting.model.AccountingTransaction
import com.blockid.app.feature.accounting.model.CompanyAccount
import com.blockid.app.feature.accounting.model.Invoice
import com.blockid.app.feature.auth.data.SupabaseAuthConfig
import com.blockid.app.feature.auth.domain.SessionManager
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class CreateTransactionRequest(
    val company_account_id: String,
    val user_id: String,
    val type: String,
    val amount_cents: Long,
    val credits_change: Int,
    val balance_after_cents: Long,
    val description: String,
    val reference_id: String? = null,
    val status: String = "COMPLETED",
)

@Serializable
internal data class UpdateAccountBalanceRequest(
    val balance_cents: Long,
    val credit_balance: Int,
    val total_spent_cents: Long,
    val total_verifications_count: Int,
)

@Singleton
class AccountingSupabaseService @Inject constructor(
    private val httpClient: HttpClient,
    private val config: SupabaseAuthConfig,
    private val sessionManager: SessionManager,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun authHeaders(): Map<String, String> {
        val token = sessionManager.currentSession?.accessToken ?: config.supabaseAnonKey
        return mapOf(
            "apikey" to config.supabaseAnonKey,
            "Authorization" to "Bearer $token",
        )
    }

    suspend fun getCompanyAccount(userId: String): Result<CompanyAccount?> {
        return try {
            if (!config.isConfigured) {
                return Result.success(createDemoAccount(userId))
            }

            val response = httpClient.get("${config.supabaseUrl}/rest/v1/company_accounts?user_id=eq.$userId&select=*") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }

            if (response.status.isSuccess()) {
                val accounts = json.decodeFromString<List<CompanyAccount>>(response.bodyAsText())
                val account = accounts.firstOrNull() ?: createDemoAccount(userId)
                Result.success(account)
            } else {
                Result.success(createDemoAccount(userId))
            }
        } catch (e: Exception) {
            Result.success(createDemoAccount(userId))
        }
    }

    suspend fun getTransactions(accountId: String): Result<List<AccountingTransaction>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(createDemoTransactions(accountId))
            }

            val response = httpClient.get("${config.supabaseUrl}/rest/v1/accounting_transactions?company_account_id=eq.$accountId&select=*&order=created_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }

            if (response.status.isSuccess()) {
                val txs = json.decodeFromString<List<AccountingTransaction>>(response.bodyAsText())
                Result.success(if (txs.isEmpty()) createDemoTransactions(accountId) else txs)
            } else {
                Result.success(createDemoTransactions(accountId))
            }
        } catch (e: Exception) {
            Result.success(createDemoTransactions(accountId))
        }
    }

    suspend fun getInvoices(accountId: String): Result<List<Invoice>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(createDemoInvoices(accountId))
            }

            val response = httpClient.get("${config.supabaseUrl}/rest/v1/invoices?company_account_id=eq.$accountId&select=*&order=created_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }

            if (response.status.isSuccess()) {
                val list = json.decodeFromString<List<Invoice>>(response.bodyAsText())
                Result.success(if (list.isEmpty()) createDemoInvoices(accountId) else list)
            } else {
                Result.success(createDemoInvoices(accountId))
            }
        } catch (e: Exception) {
            Result.success(createDemoInvoices(accountId))
        }
    }

    suspend fun recordTransaction(
        accountId: String,
        userId: String,
        type: String,
        amountCents: Long,
        creditsChange: Int,
        newBalanceCents: Long,
        description: String,
        referenceId: String? = null,
    ): Result<Unit> {
        return try {
            if (!config.isConfigured) return Result.success(Unit)

            val payload = CreateTransactionRequest(
                company_account_id = accountId,
                user_id = userId,
                type = type,
                amount_cents = amountCents,
                credits_change = creditsChange,
                balance_after_cents = newBalanceCents,
                description = description,
                reference_id = referenceId,
            )

            val response = httpClient.post("${config.supabaseUrl}/rest/v1/accounting_transactions") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(payload)
            }

            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to record transaction: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAccountBalance(
        accountId: String,
        newBalanceCents: Long,
        newCreditBalance: Int,
        totalSpentCents: Long,
        totalVerifications: Int,
    ): Result<Unit> {
        return try {
            if (!config.isConfigured) return Result.success(Unit)

            val payload = UpdateAccountBalanceRequest(
                balance_cents = newBalanceCents,
                credit_balance = newCreditBalance,
                total_spent_cents = totalSpentCents,
                total_verifications_count = totalVerifications,
            )

            val response = httpClient.patch("${config.supabaseUrl}/rest/v1/company_accounts?id=eq.$accountId") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(payload)
            }

            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to update account balance: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createDemoAccount(userId: String): CompanyAccount {
        return CompanyAccount(
            id = "acc-demo-001",
            userId = userId,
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
            createdAt = "2026-09-01T10:00:00Z",
        )
    }

    private fun createDemoTransactions(accountId: String): List<AccountingTransaction> {
        return listOf(
            AccountingTransaction(
                id = "tx-001",
                companyAccountId = accountId,
                type = "DEPOSIT",
                amountCents = 50000L,
                creditsChange = 500,
                balanceAfterCents = 50000L,
                description = "Enterprise Verification Credits Pack (500 Credits)",
                referenceId = "PAY-STRIPE-8912",
                status = "COMPLETED",
                createdAt = "2026-09-20T14:30:00Z",
            ),
            AccountingTransaction(
                id = "tx-002",
                companyAccountId = accountId,
                type = "VERIFICATION_FEE",
                amountCents = -100L,
                creditsChange = -1,
                balanceAfterCents = 49900L,
                description = "Instant KYC Verification - BID-94A2B81F (PAN Verification)",
                referenceId = "REQ-88910-PAN",
                status = "COMPLETED",
                createdAt = "2026-09-24T09:15:00Z",
            ),
            AccountingTransaction(
                id = "tx-003",
                companyAccountId = accountId,
                type = "VERIFICATION_FEE",
                amountCents = -100L,
                creditsChange = -1,
                balanceAfterCents = 48500L,
                description = "Instant KYC Verification - BID-77C1E204 (Aadhaar Check)",
                referenceId = "REQ-88911-ADH",
                status = "COMPLETED",
                createdAt = "2026-09-27T16:45:00Z",
            ),
        )
    }

    private fun createDemoInvoices(accountId: String): List<Invoice> {
        return listOf(
            Invoice(
                id = "inv-001",
                companyAccountId = accountId,
                invoiceNumber = "INV-2026-0042",
                amountCents = 50000L,
                itemsCount = 500,
                status = "PAID",
                periodStart = "2026-08-25T00:00:00Z",
                periodEnd = "2026-09-25T00:00:00Z",
                pdfUrl = "https://blockid.network/invoices/INV-2026-0042.pdf",
                createdAt = "2026-09-20T14:30:00Z",
            ),
            Invoice(
                id = "inv-002",
                companyAccountId = accountId,
                invoiceNumber = "INV-2026-0038",
                amountCents = 25000L,
                itemsCount = 250,
                status = "PAID",
                periodStart = "2026-07-25T00:00:00Z",
                periodEnd = "2026-08-25T00:00:00Z",
                pdfUrl = "https://blockid.network/invoices/INV-2026-0038.pdf",
                createdAt = "2026-08-20T11:10:00Z",
            ),
        )
    }
}
