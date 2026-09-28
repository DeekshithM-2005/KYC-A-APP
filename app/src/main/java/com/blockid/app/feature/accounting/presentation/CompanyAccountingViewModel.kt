package com.blockid.app.feature.accounting.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.accounting.domain.repository.AccountingRepository
import com.blockid.app.feature.accounting.model.AccountingTransaction
import com.blockid.app.feature.accounting.model.CompanyAccount
import com.blockid.app.feature.accounting.model.Invoice
import com.blockid.app.feature.accounting.model.TopUpPackage
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountingUiState(
    val isLoading: Boolean = false,
    val account: CompanyAccount? = null,
    val transactions: List<AccountingTransaction> = emptyList(),
    val invoices: List<Invoice> = emptyList(),
    val selectedFilter: String = "ALL", // ALL, FEES, DEPOSITS
    val showTopUpModal: Boolean = false,
    val selectedInvoice: Invoice? = null,
    val isProcessingPayment: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class CompanyAccountingViewModel @Inject constructor(
    private val accountingRepository: AccountingRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountingUiState(isLoading = true))
    val uiState: StateFlow<AccountingUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        val userId = sessionManager.currentSession?.user?.id ?: "user-demo-id"
        viewModelScope.launch {
            accountingRepository.getCompanyAccount(userId)
                .catch { emit(CompanyAccount(userId = userId)) }
                .collect { account ->
                    _uiState.value = _uiState.value.copy(
                        account = account,
                        isLoading = false,
                    )
                    // Stream transactions & invoices
                    launch {
                        accountingRepository.getTransactions(account.id)
                            .catch { emit(emptyList()) }
                            .collect { txs ->
                                _uiState.value = _uiState.value.copy(transactions = txs)
                            }
                    }
                    launch {
                        accountingRepository.getInvoices(account.id)
                            .catch { emit(emptyList()) }
                            .collect { invs ->
                                _uiState.value = _uiState.value.copy(invoices = invs)
                            }
                    }
                }
        }
    }

    fun setFilter(filter: String) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
    }

    fun openTopUpModal() {
        _uiState.value = _uiState.value.copy(showTopUpModal = true, errorMessage = null)
    }

    fun dismissTopUpModal() {
        _uiState.value = _uiState.value.copy(showTopUpModal = false)
    }

    fun selectInvoice(invoice: Invoice?) {
        _uiState.value = _uiState.value.copy(selectedInvoice = invoice)
    }

    fun purchasePackage(pkg: TopUpPackage) {
        val account = _uiState.value.account ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingPayment = true, errorMessage = null)
            val result = accountingRepository.topUpCredits(
                accountId = account.id,
                credits = pkg.credits,
                priceCents = pkg.priceCents,
                packageName = pkg.title,
            )
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    showTopUpModal = false,
                    successMessage = "Successfully credited ${pkg.credits} KYC verifications to ${account.accountNumber}!",
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Transaction failed",
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }
}
