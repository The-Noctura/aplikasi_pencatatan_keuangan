package com.noctura.keuangan.ui.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.repository.FinanceRepository
import com.noctura.keuangan.data.repository.RepoResult
import com.noctura.keuangan.domain.FinanceRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavingsCardItem(
    val savings: SavingsEntity,
    val rawBalance: Long,
    val displayFilled: Long,
    val progress: Float,
    val remainingToTarget: Long,
    val estimatedPeriodsRemaining: Long
)

enum class TransferMode { DEPOSIT, WITHDRAW }

data class SavingsUiState(
    val items: List<SavingsCardItem> = emptyList(),
    val mainBalance: Long = 0L,
    val allSavingsById: Map<Long, SavingsEntity> = emptyMap(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val latestTransactions: List<TransactionEntity> = emptyList(),
    val showCreateDialog: Boolean = false,
    val editingSavings: SavingsCardItem? = null,
    val transferDialogMode: TransferMode? = null,
    val transferTarget: SavingsCardItem? = null,
    val deletingSavings: SavingsCardItem? = null,
    val formError: String? = null,
    val errorPopupMessage: String? = null,
    val errorPopupExactRemaining: Long? = null,
    val prefillTransferAmount: Long? = null,
    val confirmationMessage: String? = null,
    val deletedNavigateBack: Boolean = false
)

private data class SavingsOverlayState(
    val showCreateDialog: Boolean = false,
    val editingSavingsId: Long? = null,
    val transferDialogMode: TransferMode? = null,
    val transferTargetId: Long? = null,
    val deletingSavingsId: Long? = null,
    val formError: String? = null,
    val errorPopupMessage: String? = null,
    val errorPopupExactRemaining: Long? = null,
    val prefillTransferAmount: Long? = null,
    val confirmationMessage: String? = null,
    val deletedNavigateBack: Boolean = false
)

class SavingsViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val overlay = MutableStateFlow(SavingsOverlayState())

    val uiState: StateFlow<SavingsUiState> = combine(
        repository.observeAllSavingsIncludingDeleted(),
        repository.observeAllTransactions(),
        repository.observeCategories(),
        overlay
    ) { allSavings, transactions, categories, ov ->
        val mainBalance = FinanceRules.calculateMainBalance(transactions)
        val latestTx = FinanceRules.latestRevisions(transactions)
            .sortedWith(compareByDescending<TransactionEntity> { it.occurredAt }.thenByDescending { it.id })

        val visibleItems = allSavings
            .filter { it.deletedAt == null }
            .map { s ->
                val raw = FinanceRules.calculateSavingsRawBalance(transactions, s.id).coerceAtLeast(0L)
                val filled = FinanceRules.calculateSavingsDisplayFilled(s, raw)
                val progress = FinanceRules.calculateSavingsProgress(s, raw)
                val remaining = (s.target - filled).coerceAtLeast(0L)
                val est = if (s.status == SavingsStatus.COMPLETED) {
                    0L
                } else {
                    FinanceRules.calculateEstimatedPeriodsRemaining(s.target, filled, s.amountPerPeriod)
                }
                SavingsCardItem(
                    savings = s,
                    rawBalance = raw,
                    displayFilled = filled,
                    progress = progress,
                    remainingToTarget = remaining,
                    estimatedPeriodsRemaining = est
                )
            }
            .sortedWith(
                compareBy<SavingsCardItem> { if (it.savings.status == SavingsStatus.ACTIVE) 0 else 1 }
                    .thenByDescending { it.savings.id }
            )

        val itemById = visibleItems.associateBy { it.savings.id }
        SavingsUiState(
            items = visibleItems,
            mainBalance = mainBalance,
            allSavingsById = allSavings.associateBy { it.id },
            categoriesById = categories.associateBy { it.id },
            latestTransactions = latestTx,
            showCreateDialog = ov.showCreateDialog,
            editingSavings = ov.editingSavingsId?.let { itemById[it] },
            transferDialogMode = ov.transferDialogMode,
            transferTarget = ov.transferTargetId?.let { itemById[it] },
            deletingSavings = ov.deletingSavingsId?.let { itemById[it] },
            formError = ov.formError,
            errorPopupMessage = ov.errorPopupMessage,
            errorPopupExactRemaining = ov.errorPopupExactRemaining,
            prefillTransferAmount = ov.prefillTransferAmount,
            confirmationMessage = ov.confirmationMessage,
            deletedNavigateBack = ov.deletedNavigateBack
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SavingsUiState()
    )

    fun openCreateDialog() {
        overlay.update { it.copy(showCreateDialog = true, formError = null) }
    }

    fun openEditDialog(savingsId: Long) {
        overlay.update { it.copy(editingSavingsId = savingsId, formError = null) }
    }

    fun openDepositDialog(savingsId: Long) {
        overlay.update {
            it.copy(
                transferDialogMode = TransferMode.DEPOSIT,
                transferTargetId = savingsId,
                formError = null,
                prefillTransferAmount = null
            )
        }
    }

    fun openWithdrawDialog(savingsId: Long) {
        overlay.update {
            it.copy(
                transferDialogMode = TransferMode.WITHDRAW,
                transferTargetId = savingsId,
                formError = null,
                prefillTransferAmount = null
            )
        }
    }

    fun openDeleteDialog(savingsId: Long) {
        overlay.update { it.copy(deletingSavingsId = savingsId) }
    }

    fun dismissDialogs() {
        overlay.update {
            it.copy(
                showCreateDialog = false,
                editingSavingsId = null,
                transferDialogMode = null,
                transferTargetId = null,
                deletingSavingsId = null,
                formError = null,
                prefillTransferAmount = null
            )
        }
    }

    fun clearFormError() {
        overlay.update { it.copy(formError = null) }
    }

    fun consumePrefillTransferAmount() {
        overlay.update { it.copy(prefillTransferAmount = null) }
    }

    fun dismissErrorPopup() {
        overlay.update { it.copy(errorPopupMessage = null, errorPopupExactRemaining = null) }
    }

    fun applyExactRemainingAmount(amount: Long) {
        overlay.update {
            it.copy(
                errorPopupMessage = null,
                errorPopupExactRemaining = null,
                prefillTransferAmount = amount,
                formError = null
            )
        }
    }

    fun dismissConfirmation() {
        overlay.update { it.copy(confirmationMessage = null) }
    }

    fun consumeDeletedNavigateBack() {
        overlay.update { it.copy(deletedNavigateBack = false) }
    }

    fun createSavings(
        name: String,
        target: Long?,
        period: SavingsPeriod,
        amountPerPeriod: Long?
    ) {
        if (name.isBlank()) {
            overlay.update { it.copy(formError = "Nama tabungan wajib diisi.") }
            return
        }
        if (target == null || target <= 0L) {
            overlay.update { it.copy(formError = "Target tabungan harus angka lebih dari 0.") }
            return
        }
        if (amountPerPeriod == null || amountPerPeriod <= 0L) {
            overlay.update { it.copy(formError = "Jumlah setor per jangka waktu harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.createSavings(name, target, period, amountPerPeriod)) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            showCreateDialog = false,
                            formError = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    overlay.update { it.copy(formError = result.message) }
                }
            }
        }
    }

    fun updateSavings(
        savingsId: Long,
        name: String,
        target: Long?,
        period: SavingsPeriod,
        amountPerPeriod: Long?
    ) {
        if (name.isBlank()) {
            overlay.update { it.copy(formError = "Nama tabungan wajib diisi.") }
            return
        }
        if (target == null || target <= 0L) {
            overlay.update { it.copy(formError = "Target tabungan harus angka lebih dari 0.") }
            return
        }
        if (amountPerPeriod == null || amountPerPeriod <= 0L) {
            overlay.update { it.copy(formError = "Jumlah setor per jangka waktu harus lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.updateSavings(savingsId, name, target, period, amountPerPeriod)) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            editingSavingsId = null,
                            formError = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    overlay.update { it.copy(formError = result.message) }
                }
            }
        }
    }

    fun deposit(savingsId: Long, amount: Long?, occurredAt: Long) {
        if (amount == null || amount <= 0L) {
            overlay.update { it.copy(formError = "Nominal setor harus angka lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.depositToSavings(savingsId, amount, occurredAt)) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            transferDialogMode = null,
                            transferTargetId = null,
                            formError = null,
                            prefillTransferAmount = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    if (result.exactAmountToComplete != null) {
                        // Spec section 4: popup containing exact nominal to complete
                        overlay.update {
                            it.copy(
                                errorPopupMessage = result.message,
                                errorPopupExactRemaining = result.exactAmountToComplete
                            )
                        }
                    } else {
                        overlay.update { it.copy(formError = result.message) }
                    }
                }
            }
        }
    }

    fun withdraw(savingsId: Long, amount: Long?, occurredAt: Long) {
        if (amount == null || amount <= 0L) {
            overlay.update { it.copy(formError = "Nominal tarik harus angka lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.withdrawFromSavings(savingsId, amount, occurredAt)) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            transferDialogMode = null,
                            transferTargetId = null,
                            formError = null,
                            prefillTransferAmount = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    overlay.update { it.copy(formError = result.message) }
                }
            }
        }
    }

    fun deleteSavings(savingsId: Long) {
        viewModelScope.launch {
            when (val result = repository.deleteSavings(savingsId)) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            deletingSavingsId = null,
                            confirmationMessage = result.message,
                            deletedNavigateBack = true
                        )
                    }
                }
                is RepoResult.Error -> {
                    overlay.update {
                        it.copy(
                            deletingSavingsId = null,
                            errorPopupMessage = result.message
                        )
                    }
                }
            }
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SavingsViewModel(repository) as T
        }
    }
}
