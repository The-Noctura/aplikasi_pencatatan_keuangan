package com.noctura.keuangan.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.data.repository.FinanceRepository
import com.noctura.keuangan.data.repository.RepoResult
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.ReportSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class DailyReportUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val summary: ReportSummary = ReportSummary(0L, 0L, 0L),
    val transactions: List<TransactionEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val savingsById: Map<Long, SavingsEntity> = emptyMap()
)

data class WeeklyDaySummary(
    val date: LocalDate,
    val summary: ReportSummary,
    val transactionCount: Int
)

data class WeeklyReportUiState(
    val weekStart: LocalDate = currentMonday(),
    val weekEnd: LocalDate = currentMonday().plusDays(6),
    val summary: ReportSummary = ReportSummary(0L, 0L, 0L),
    val days: List<WeeklyDaySummary> = emptyList()
)

data class TransactionDetailUiState(
    val revisions: List<TransactionEntity> = emptyList(),
    val latest: TransactionEntity? = null,
    val linkedSavings: SavingsEntity? = null,
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val allSavingsById: Map<Long, SavingsEntity> = emptyMap(),
    val selectableCategories: List<CategoryEntity> = emptyList(),
    val canRevise: Boolean = false,
    val isAmountLocked: Boolean = false,
    val showReviseDialog: Boolean = false,
    val dialogError: String? = null,
    val newlyCreatedCategoryId: Long? = null,
    val confirmationMessage: String? = null
)

fun currentMonday(date: LocalDate = LocalDate.now()): LocalDate {
    return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

class DailyReportViewModel(
    repository: FinanceRepository,
    initialDate: LocalDate
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(initialDate)
    private val zoneId = ZoneId.systemDefault()

    val uiState: StateFlow<DailyReportUiState> = combine(
        selectedDateFlow,
        repository.observeAllTransactions(),
        repository.observeCategories(),
        repository.observeAllSavingsIncludingDeleted()
    ) { date, transactions, categories, savings ->
        val dayTx = FinanceRules.latestRevisions(transactions)
            .filter { tx ->
                Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDate() == date
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.occurredAt }.thenByDescending { it.id })

        DailyReportUiState(
            selectedDate = date,
            summary = FinanceRules.calculateReportSummary(dayTx),
            transactions = dayTx,
            categoriesById = categories.associateBy { it.id },
            savingsById = savings.associateBy { it.id }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DailyReportUiState(selectedDate = initialDate)
    )

    fun previousDay() {
        selectedDateFlow.update { it.minusDays(1) }
    }

    fun nextDay() {
        selectedDateFlow.update { it.plusDays(1) }
    }

    fun setDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    class Factory(
        private val repository: FinanceRepository,
        private val initialDate: LocalDate
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DailyReportViewModel(repository, initialDate) as T
        }
    }
}

class WeeklyReportViewModel(
    repository: FinanceRepository
) : ViewModel() {

    private val weekStartFlow = MutableStateFlow(currentMonday())
    private val zoneId = ZoneId.systemDefault()

    val uiState: StateFlow<WeeklyReportUiState> = combine(
        weekStartFlow,
        repository.observeAllTransactions()
    ) { weekStart, transactions ->
        val weekEnd = weekStart.plusDays(6)
        val latest = FinanceRules.latestRevisions(transactions)
        val txByDate = latest.groupBy { tx ->
            Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDate()
        }
        val days = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            val list = txByDate[date].orEmpty()
            WeeklyDaySummary(
                date = date,
                summary = FinanceRules.calculateReportSummary(list),
                transactionCount = list.size
            )
        }
        val allWeekTx = days.flatMap { txByDate[it.date].orEmpty() }
        WeeklyReportUiState(
            weekStart = weekStart,
            weekEnd = weekEnd,
            summary = FinanceRules.calculateReportSummary(allWeekTx),
            days = days
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WeeklyReportUiState()
    )

    fun previousWeek() {
        weekStartFlow.update { it.minusWeeks(1) }
    }

    fun nextWeek() {
        weekStartFlow.update { it.plusWeeks(1) }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WeeklyReportViewModel(repository) as T
        }
    }
}

private data class DetailOverlayState(
    val showReviseDialog: Boolean = false,
    val dialogError: String? = null,
    val newlyCreatedCategoryId: Long? = null,
    val confirmationMessage: String? = null
)

class TransactionDetailViewModel(
    private val repository: FinanceRepository,
    private val rootId: Long
) : ViewModel() {

    private val overlay = MutableStateFlow(DetailOverlayState())

    val uiState: StateFlow<TransactionDetailUiState> = combine(
        repository.observeRevisions(rootId),
        repository.observeCategories(),
        repository.observeAllSavingsIncludingDeleted(),
        overlay
    ) { revisions, categories, allSavings, ov ->
        val sorted = revisions.sortedByDescending { it.revision }
        val latest = sorted.firstOrNull()
        val savingsMap = allSavings.associateBy { it.id }
        val linkedSavings = latest?.savingsId?.let { savingsMap[it] }
        val selectableCategories = when (latest?.type) {
            TransactionType.INCOME -> categories.filter { it.kind == CategoryKind.INCOME }
            TransactionType.EXPENSE -> categories.filter { it.kind == CategoryKind.EXPENSE }
            else -> emptyList()
        }
        val canRevise = latest != null && latest.type != TransactionType.GOAL_COMPLETED
        val isAmountLocked = if (latest != null) {
            FinanceRules.isAmountLockedForRevision(latest, linkedSavings)
        } else {
            false
        }
        TransactionDetailUiState(
            revisions = sorted,
            latest = latest,
            linkedSavings = linkedSavings,
            categoriesById = categories.associateBy { it.id },
            allSavingsById = savingsMap,
            selectableCategories = selectableCategories,
            canRevise = canRevise,
            isAmountLocked = isAmountLocked,
            showReviseDialog = ov.showReviseDialog,
            dialogError = ov.dialogError,
            newlyCreatedCategoryId = ov.newlyCreatedCategoryId,
            confirmationMessage = ov.confirmationMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TransactionDetailUiState()
    )

    fun openReviseDialog() {
        overlay.update {
            it.copy(
                showReviseDialog = true,
                dialogError = null,
                newlyCreatedCategoryId = null
            )
        }
    }

    fun dismissReviseDialog() {
        overlay.update { it.copy(showReviseDialog = false, dialogError = null) }
    }

    fun clearDialogError() {
        overlay.update { it.copy(dialogError = null) }
    }

    fun consumeNewlyCreatedCategory() {
        overlay.update { it.copy(newlyCreatedCategoryId = null) }
    }

    fun dismissConfirmation() {
        overlay.update { it.copy(confirmationMessage = null) }
    }

    fun createCategory(name: String, color: Long, kind: CategoryKind) {
        viewModelScope.launch {
            when (val result = repository.addCategory(name, color, kind)) {
                is RepoResult.Success -> {
                    overlay.update { it.copy(newlyCreatedCategoryId = result.data.id, dialogError = null) }
                }
                is RepoResult.Error -> {
                    overlay.update { it.copy(dialogError = result.message) }
                }
            }
        }
    }

    fun saveRevision(
        newAmount: Long?,
        newName: String,
        newNote: String,
        newCategoryId: Long?,
        newOccurredAt: Long
    ) {
        if (newName.isBlank()) {
            overlay.update { it.copy(dialogError = "Nama transaksi wajib diisi.") }
            return
        }
        if (newAmount == null || newAmount <= 0L) {
            overlay.update { it.copy(dialogError = "Nominal revisi harus angka lebih dari 0.") }
            return
        }
        viewModelScope.launch {
            when (
                val result = repository.reviseTransaction(
                    rootId = rootId,
                    newAmount = newAmount,
                    newName = newName,
                    newNote = newNote,
                    newCategoryId = newCategoryId,
                    newOccurredAt = newOccurredAt
                )
            ) {
                is RepoResult.Success -> {
                    overlay.update {
                        it.copy(
                            showReviseDialog = false,
                            dialogError = null,
                            confirmationMessage = result.message
                        )
                    }
                }
                is RepoResult.Error -> {
                    overlay.update { it.copy(dialogError = result.message) }
                }
            }
        }
    }

    class Factory(
        private val repository: FinanceRepository,
        private val rootId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionDetailViewModel(repository, rootId) as T
        }
    }
}
