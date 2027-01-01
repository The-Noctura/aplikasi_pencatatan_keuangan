package com.noctura.keuangan.ui.export

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctura.keuangan.data.export.ExportBuilder
import com.noctura.keuangan.data.export.ExportFileSaver
import com.noctura.keuangan.data.export.ExportPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.repository.FinanceRepository
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.ReportSummary
import com.noctura.keuangan.ui.reports.currentMonday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ExportUiState(
    val selectedPeriod: ExportPeriod = ExportPeriod.HARIAN,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedWeekStart: LocalDate = currentMonday(),
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now(),
    val previewFileName: String = "",
    val previewSummary: ReportSummary = ReportSummary(0L, 0L, 0L),
    val previewTransactionCount: Int = 0,
    val activeSavingsCount: Int = 0,
    val isExporting: Boolean = false,
    val lastShareUri: Uri? = null,
    val lastFileName: String? = null,
    val confirmationMessage: String? = null,
    val errorMessage: String? = null
)

private data class ExportControlState(
    val selectedPeriod: ExportPeriod = ExportPeriod.HARIAN,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedWeekStart: LocalDate = currentMonday(),
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val isExporting: Boolean = false,
    val lastShareUri: Uri? = null,
    val lastFileName: String? = null,
    val confirmationMessage: String? = null,
    val errorMessage: String? = null
)

class ExportViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val control = MutableStateFlow(ExportControlState())
    private val zoneId = ZoneId.systemDefault()

    val uiState: StateFlow<ExportUiState> = combine(
        control,
        repository.observeAllTransactions(),
        repository.observeAllSavingsIncludingDeleted()
    ) { ctrl, transactions, savings ->
        val (startDate, endDate) = computeRange(ctrl)
        val periodTx = ExportBuilder.filterPeriodTransactions(transactions, startDate, endDate, zoneId)
        val summary = FinanceRules.calculateReportSummary(periodTx)
        val activeCount = savings.count { it.deletedAt == null && it.status == SavingsStatus.ACTIVE }
        val fileName = ExportBuilder.buildFileName(ctrl.selectedPeriod, startDate)

        ExportUiState(
            selectedPeriod = ctrl.selectedPeriod,
            selectedDate = ctrl.selectedDate,
            selectedWeekStart = ctrl.selectedWeekStart,
            selectedYearMonth = ctrl.selectedYearMonth,
            startDate = startDate,
            endDate = endDate,
            previewFileName = fileName,
            previewSummary = summary,
            previewTransactionCount = periodTx.size,
            activeSavingsCount = activeCount,
            isExporting = ctrl.isExporting,
            lastShareUri = ctrl.lastShareUri,
            lastFileName = ctrl.lastFileName,
            confirmationMessage = ctrl.confirmationMessage,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExportUiState()
    )

    private fun computeRange(ctrl: ExportControlState): Pair<LocalDate, LocalDate> = when (ctrl.selectedPeriod) {
        ExportPeriod.HARIAN -> ctrl.selectedDate to ctrl.selectedDate
        ExportPeriod.MINGGUAN -> ctrl.selectedWeekStart to ctrl.selectedWeekStart.plusDays(6)
        ExportPeriod.BULANAN -> ctrl.selectedYearMonth.atDay(1) to ctrl.selectedYearMonth.atEndOfMonth()
    }

    fun selectPeriod(period: ExportPeriod) {
        control.update { it.copy(selectedPeriod = period, errorMessage = null) }
    }

    fun setDate(date: LocalDate) {
        control.update { it.copy(selectedDate = date) }
    }

    fun previousWeek() {
        control.update { it.copy(selectedWeekStart = it.selectedWeekStart.minusWeeks(1)) }
    }

    fun nextWeek() {
        control.update { it.copy(selectedWeekStart = it.selectedWeekStart.plusWeeks(1)) }
    }

    fun previousMonth() {
        control.update { it.copy(selectedYearMonth = it.selectedYearMonth.minusMonths(1)) }
    }

    fun nextMonth() {
        control.update { it.copy(selectedYearMonth = it.selectedYearMonth.plusMonths(1)) }
    }

    fun dismissConfirmation() {
        control.update { it.copy(confirmationMessage = null) }
    }

    fun dismissError() {
        control.update { it.copy(errorMessage = null) }
    }

    fun exportJson(context: Context) {
        val current = control.value
        val (startDate, endDate) = computeRange(current)
        control.update { it.copy(isExporting = true, errorMessage = null) }

        viewModelScope.launch {
            runCatching {
                val allTx = repository.getAllTransactions()
                val allCategories = repository.getAllCategories()
                val allSavings = repository.getAllSavings()
                val built = ExportBuilder.buildExport(
                    period = current.selectedPeriod,
                    startDate = startDate,
                    endDate = endDate,
                    allTransactions = allTx,
                    categories = allCategories,
                    allSavings = allSavings,
                    zoneId = zoneId
                )
                withContext(Dispatchers.IO) {
                    ExportFileSaver.saveAndPrepareShare(
                        context = context.applicationContext,
                        fileName = built.fileName,
                        jsonContent = built.jsonString
                    )
                }
            }.onSuccess { saved ->
                control.update {
                    it.copy(
                        isExporting = false,
                        lastShareUri = saved.shareUri,
                        lastFileName = saved.fileName,
                        confirmationMessage = "File JSON berhasil dibuat:\n${saved.fileName}\n\nLokasi simpan:\n${saved.displayLocation}"
                    )
                }
            }.onFailure { err ->
                control.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = "Gagal membuat file JSON: ${err.message ?: "Terjadi kesalahan."}"
                    )
                }
            }
        }
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExportViewModel(repository) as T
        }
    }
}
