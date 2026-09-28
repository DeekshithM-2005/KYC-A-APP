package com.blockid.app.feature.accounting.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.NumberFormat
import java.util.Locale

@Serializable
data class CompanyAccount(
    val id: String = "acc-default",
    @SerialName("user_id") val userId: String = "",
    @SerialName("institution_id") val institutionId: String? = null,
    @SerialName("account_number") val accountNumber: String = "ACC-BID-889124",
    @SerialName("company_name") val companyName: String = "Nova Fintech Corporation",
    @SerialName("registration_id") val registrationId: String = "FIN-NOVA-89100",
    @SerialName("balance_cents") val balanceCents: Long = 48500L,
    @SerialName("credit_balance") val creditBalance: Int = 485,
    val currency: String = "USD",
    @SerialName("billing_plan") val billingPlan: String = "ENTERPRISE_PAYG",
    @SerialName("total_spent_cents") val totalSpentCents: Long = 1500L,
    @SerialName("total_verifications_count") val totalVerificationsCount: Int = 15,
    @SerialName("created_at") val createdAt: String? = null,
) {
    val formattedBalance: String
        get() = NumberFormat.getCurrencyInstance(Locale.US).format(balanceCents / 100.0)

    val formattedSpent: String
        get() = NumberFormat.getCurrencyInstance(Locale.US).format(totalSpentCents / 100.0)

    val planDisplayName: String
        get() = when (billingPlan) {
            "ENTERPRISE_PAYG" -> "Enterprise Pay-As-You-Go"
            "PRO_MONTHLY" -> "Pro Subscription ($199/mo)"
            else -> "Enterprise Tier"
        }
}

enum class TransactionType {
    DEPOSIT,
    VERIFICATION_FEE,
    REFUND,
    SUBSCRIPTION,
    PAYOUT;

    val isCredit: Boolean
        get() = this == DEPOSIT || this == REFUND
}

@Serializable
data class AccountingTransaction(
    val id: String,
    @SerialName("company_account_id") val companyAccountId: String,
    @SerialName("user_id") val userId: String? = null,
    val type: String, // DEPOSIT, VERIFICATION_FEE, REFUND, SUBSCRIPTION, PAYOUT
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("credits_change") val creditsChange: Int = 0,
    @SerialName("balance_after_cents") val balanceAfterCents: Long,
    val description: String,
    @SerialName("reference_id") val referenceId: String? = null,
    val status: String = "COMPLETED",
    @SerialName("created_at") val createdAt: String? = null,
) {
    val transactionType: TransactionType
        get() = try {
            TransactionType.valueOf(type.uppercase())
        } catch (_: Exception) {
            TransactionType.VERIFICATION_FEE
        }

    val formattedAmount: String
        get() {
            val absAmount = NumberFormat.getCurrencyInstance(Locale.US).format(Math.abs(amountCents) / 100.0)
            return if (amountCents >= 0) "+$absAmount" else "-$absAmount"
        }
}

@Serializable
data class Invoice(
    val id: String,
    @SerialName("company_account_id") val companyAccountId: String,
    @SerialName("invoice_number") val invoiceNumber: String,
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("items_count") val itemsCount: Int = 1,
    val status: String = "PAID",
    @SerialName("period_start") val periodStart: String? = null,
    @SerialName("period_end") val periodEnd: String? = null,
    @SerialName("pdf_url") val pdfUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
) {
    val formattedAmount: String
        get() = NumberFormat.getCurrencyInstance(Locale.US).format(amountCents / 100.0)
}

data class TopUpPackage(
    val id: String,
    val credits: Int,
    val priceCents: Long,
    val title: String,
    val discountPercent: Int = 0,
    val isPopular: Boolean = false,
) {
    val formattedPrice: String
        get() = NumberFormat.getCurrencyInstance(Locale.US).format(priceCents / 100.0)
}

val standardTopUpPackages = listOf(
    TopUpPackage(
        id = "pkg_starter",
        credits = 100,
        priceCents = 10000L, // $100.00
        title = "Starter Pack",
        discountPercent = 0,
        isPopular = false,
    ),
    TopUpPackage(
        id = "pkg_growth",
        credits = 500,
        priceCents = 45000L, // $450.00 ($0.90/verification)
        title = "Growth Pack",
        discountPercent = 10,
        isPopular = true,
    ),
    TopUpPackage(
        id = "pkg_enterprise",
        credits = 1200,
        priceCents = 96000L, // $960.00 ($0.80/verification)
        title = "Enterprise Volume",
        discountPercent = 20,
        isPopular = false,
    ),
)
