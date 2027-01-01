package com.noctura.keuangan.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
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

data class HomeUiState(
    val mainBalance: Long = 0L,
    val totalActiveSavings: Long = 0L,
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val activeSavings: List<SavingsEntity> = emptyList(),
    val savingsBalances: Map<Long, Long> = emptyMap(),
    val allSavingsById: Map<Long, SavingsEntity> = emptyMap(),
    val showAddIncomeDialog: Boolean = false,
    val showAddExpenseDialog: Boolean = false,
    val dialogError: String? = null,
    val newlyCreatedIncomeCategoryId: Long? = null,
    val newlyCreatedExpenseCategoryId: Long? = null,
    val confirmationMessage: String? = null
)

private data class HomeDialogsState(
    val showAddIncomeDialog: Boolean = false,
    val showAddExpenseDialog: Boolean = false,
    val dialogError: String? = null,
    val newlyCreatedIncomeCategoryId: Long? = null,
    val newlyCreatedExpenseCategoryId: Long? = null,
    val confirmationMessage: String? = null
)

class HomeViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val dialogState = MutableStateFlow(HomeDialogsState())

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllTransactions(),
        repository.observeCategories(),
        repository.observeAllSavingsIncludingDeleted(),
        dialogState
    ) { transactions, categories, allSavings, dialogs ->
        val latest = FinanceRules.latestRevisions(transactions)
            .sortedWith(compareByDescending<TransactionEntity> { it.occurredAt }.thenByDescending { it.id })
        val mainBalance = FinanceRules.calculateMainBalance(transactions)
        val activeSavings = allSavings.filter { it.deletedAt == null && it.status == com.noctura.keuangan.data.local.SavingsStatus.ACTIVE }
        val balancesMap = activeSavings.associate { s ->
            s.id to FinanceRules.calculateSavingsRawBalance(transactions, s.id).coerceAtLeast(0L)
        }
        HomeUiState(
            mainBalance = mainBalance,
            totalActiveSavings = balancesMap.values.sum(),
            recentTransactions = latest.take(15),
            incomeCategories = categories.filter { it.kind == CategoryKind.INCOME },
            expenseCategories = categories.filter { it.kind == CategoryKind.EXPENSE },
            categoriesById = categories.associateBy { it.id },
            activeSavings = activeSavings,
            savingsBalances = balancesMap,
            allSavingsById = allSavings.associateBy { it.id },
            showAddIncomeDialog = dialogs.showAddIncomeDialog,
            showAddExpenseDialog = dialogs.showAddExpenseDialog,
            dialogError = dialogs.dialogError,
            newlyCreatedIncomeCategoryId = dialogs.newlyCreatedIncomeCategoryId,
            newlyCreatedExpenseCategoryId = dialogs.newlyCreatedExpenseCategoryId,
            confirmationMessage = dialogs.confirmationMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun openAddIncome() {
        dialogState.update {
            it.copy(
                showAddIncomeDialog = true,
                dialogError = null,
                newlyCreatedIncomeCategoryId = null
            )
        }
    }

    fun openAddExpense() {
        dialogState.update {
            it.copy(
                showAddExpenseDialog = true,
                dialogError = null,
                newlyCreatedExpenseCategoryId = null
            )
        }
    }

    fun dismissDialogs() {
        dialogState.update {
            it.copy(
                showAddIncomeDialog = false,
                showAddExpenseDialog = false,
                dialogError = null
            )
        }
    }

    fun dismissConfirmation() {
        dialogState.update { it.copy(confirmationMessage = null) }
    }

    fun clearDialogError() {
        dialogState.update { it.copy(dialogError = null) }
    }

    fun consumeNewlyCreatedCategory(kind: CategoryKind) {
        dialogState.update {
            if (kind == CategoryKind.INCOME) it.copy(newlyCreatedIncomeCategoryId = null)
            else it.copy(newlyCreatedExpenseCategoryId = null)
        }
    }

    fun createCategory(name: String, color: Long, kind: CategoryKind) {
        viewModelScope.launch {
            when (val result = repository.addCategory(name, color, kind)) {
                is RepoResult.Success -> {
                    dialogState.update {
                        if (kind == CategoryKind.INCOME) {
                            it.copy(newlyCreatedIncomeCategoryId = result.data.id, dialogError = null)
                        } else {
                            it.copy(newlyCreatedExpenseCategoryId = result.data.id, dialogError = null)
                        }
                    }
                }
                is RepoResult.Error -> {
                    dialogState.update { it.copy(dialogError = result.message) }
                }
            }
        }
    }

    fun saveIncome(amount: Long?, categoryId: Long?, name: String, note: String, occurredAt: Long) {
        if (amount == null || amount <= 0L) {
            dialogState.update { it.copy(dialogError = "Nominal pemasukan harus angka lebih dari 0.") }
            return
        }
        if (categoryId == null) {
            dialogState.update { it.copy(dialogError = "Pilih kategori pemasukan terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            when (val result = repository.addIncome(amount, categoryId, name, note, occurredAt)) {
                is RepoResult.Success -> {
                    dialogState.update {
                        it.copy(
                            showAddIncomeDialog = false,
                            dialogError = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    dialogState.update { it.copy(dialogError = result.message) }
                }
            }
        }
    }

    fun saveExpense(
        name: String,
        note: String,
        amount: Long?,
        categoryId: Long?,
        source: MoneySource,
        savingsId: Long?,
        occurredAt: Long
    ) {
        if (name.isBlank()) {
            dialogState.update { it.copy(dialogError = "Nama barang atau keperluan wajib diisi.") }
            return
        }
        if (amount == null || amount <= 0L) {
            dialogState.update { it.copy(dialogError = "Nominal pengeluaran harus angka lebih dari 0.") }
            return
        }
        if (categoryId == null) {
            dialogState.update { it.copy(dialogError = "Pilih kategori pengeluaran terlebih dahulu.") }
            return
        }
        viewModelScope.launch {
            when (
                val result = repository.addExpense(
                    name = name,
                    note = note,
                    amount = amount,
                    categoryId = categoryId,
                    source = source,
                    savingsId = savingsId,
                    occurredAt = occurredAt
                )
            ) {
                is RepoResult.Success -> {
                    dialogState.update {
                        it.copy(
                            showAddExpenseDialog = false,
                            dialogError = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    dialogState.update { it.copy(dialogError = result.message) }
                }
            }
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
