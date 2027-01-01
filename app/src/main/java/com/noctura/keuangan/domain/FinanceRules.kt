package com.noctura.keuangan.domain

import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType

data class ReportSummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val net: Long
)

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(
        val message: String,
        val exactAmountToComplete: Long? = null
    ) : ValidationResult()
}

data class DepositPlanResult(
    val validation: ValidationResult,
    val completesGoal: Boolean = false
)

data class EditSavingsValidation(
    val validation: ValidationResult,
    val completesGoal: Boolean = false
)

data class RevisionValidationResult(
    val validation: ValidationResult,
    val completesSavingsGoal: SavingsEntity? = null
)

object FinanceRules {

    /**
     * Only the latest revision per rootId is counted in balances and reports.
     */
    fun latestRevisions(transactions: List<TransactionEntity>): List<TransactionEntity> {
        if (transactions.isEmpty()) return emptyList()
        return transactions
            .groupBy { if (it.rootId != 0L) it.rootId else it.id }
            .values
            .mapNotNull { group -> group.maxWithOrNull(compareBy({ it.revision }, { it.id })) }
    }

    /**
     * Saldo Utama = INCOME - EXPENSE(MAIN) - TRANSFER_TO_SAVINGS + TRANSFER_FROM_SAVINGS
     */
    fun calculateMainBalance(transactions: List<TransactionEntity>): Long {
        val latest = latestRevisions(transactions)
        var balance = 0L
        for (tx in latest) {
            when (tx.type) {
                TransactionType.INCOME -> balance += tx.amount
                TransactionType.EXPENSE -> if (tx.source == MoneySource.MAIN) balance -= tx.amount
                TransactionType.TRANSFER_TO_SAVINGS -> balance -= tx.amount
                TransactionType.TRANSFER_FROM_SAVINGS -> balance += tx.amount
                TransactionType.GOAL_COMPLETED -> Unit
            }
        }
        return balance
    }

    /**
     * Raw ledger balance:
     * Isi tabungan = TRANSFER_TO_SAVINGS - TRANSFER_FROM_SAVINGS - EXPENSE(tabungan itu) - GOAL_COMPLETED
     */
    fun calculateSavingsRawBalance(transactions: List<TransactionEntity>, savingsId: Long): Long {
        val latest = latestRevisions(transactions)
        var balance = 0L
        for (tx in latest) {
            if (tx.savingsId != savingsId) continue
            when (tx.type) {
                TransactionType.TRANSFER_TO_SAVINGS -> balance += tx.amount
                TransactionType.TRANSFER_FROM_SAVINGS -> balance -= tx.amount
                TransactionType.EXPENSE -> if (tx.source == MoneySource.SAVINGS) balance -= tx.amount
                TransactionType.GOAL_COMPLETED -> balance -= tx.amount
                TransactionType.INCOME -> Unit
            }
        }
        return balance
    }

    /**
     * Display filled amount for UI/export:
     * COMPLETED savings are displayed at 100% (target), because GOAL_COMPLETED zeroes the raw ledger balance.
     */
    fun calculateSavingsDisplayFilled(savings: SavingsEntity, rawBalance: Long): Long {
        return if (savings.status == SavingsStatus.COMPLETED) {
            savings.target
        } else {
            rawBalance.coerceAtLeast(0L)
        }
    }

    /**
     * Progress fraction in [0f, 1f].
     */
    fun calculateSavingsProgress(savings: SavingsEntity, rawBalance: Long): Float {
        if (savings.target <= 0L) return 0f
        val filled = calculateSavingsDisplayFilled(savings, rawBalance)
        return (filled.toFloat() / savings.target.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * ceil((target - isi) / amountPerPeriod)
     */
    fun calculateEstimatedPeriodsRemaining(
        target: Long,
        currentFilled: Long,
        amountPerPeriod: Long
    ): Long {
        if (amountPerPeriod <= 0L) return 0L
        val remaining = (target - currentFilled).coerceAtLeast(0L)
        if (remaining == 0L) return 0L
        return (remaining + amountPerPeriod - 1L) / amountPerPeriod
    }

    /**
     * Total laporan:
     * - Pemasukan = INCOME
     * - Pengeluaran = EXPENSE + GOAL_COMPLETED
     * - Transfer (TRANSFER_TO_SAVINGS, TRANSFER_FROM_SAVINGS) tidak masuk total
     */
    fun calculateReportSummary(transactions: List<TransactionEntity>): ReportSummary {
        val latest = latestRevisions(transactions)
        var income = 0L
        var expense = 0L
        for (tx in latest) {
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE,
                TransactionType.GOAL_COMPLETED -> expense += tx.amount
                TransactionType.TRANSFER_TO_SAVINGS,
                TransactionType.TRANSFER_FROM_SAVINGS -> Unit
            }
        }
        return ReportSummary(
            totalIncome = income,
            totalExpense = expense,
            net = income - expense
        )
    }

    fun isTransfer(type: TransactionType): Boolean {
        return type == TransactionType.TRANSFER_TO_SAVINGS ||
            type == TransactionType.TRANSFER_FROM_SAVINGS
    }

    fun validateIncome(amount: Long?, categoryId: Long?): ValidationResult {
        if (amount == null || amount <= 0L) {
            return ValidationResult.Invalid("Nominal pemasukan harus angka lebih dari 0.")
        }
        if (categoryId == null) {
            return ValidationResult.Invalid("Pilih kategori pemasukan terlebih dahulu.")
        }
        return ValidationResult.Valid
    }

    fun validateExpense(
        name: String,
        amount: Long?,
        categoryId: Long?,
        source: MoneySource,
        mainBalance: Long,
        savings: SavingsEntity?,
        savingsBalance: Long
    ): ValidationResult {
        if (name.isBlank()) {
            return ValidationResult.Invalid("Nama barang atau keperluan wajib diisi.")
        }
        if (amount == null || amount <= 0L) {
            return ValidationResult.Invalid("Nominal pengeluaran harus angka lebih dari 0.")
        }
        if (categoryId == null) {
            return ValidationResult.Invalid("Pilih kategori pengeluaran terlebih dahulu.")
        }
        return when (source) {
            MoneySource.MAIN -> {
                if (amount > mainBalance) {
                    ValidationResult.Invalid(
                        "Saldo Utama tidak cukup. Saldo tersedia: ${Formatters.formatRupiah(mainBalance)}."
                    )
                } else {
                    ValidationResult.Valid
                }
            }
            MoneySource.SAVINGS -> {
                if (savings == null || savings.deletedAt != null || savings.status != SavingsStatus.ACTIVE) {
                    ValidationResult.Invalid("Pilih tabungan aktif sebagai sumber saldo.")
                } else if (amount > savingsBalance) {
                    ValidationResult.Invalid(
                        "Saldo tabungan \"${savings.name}\" tidak cukup. Saldo tersedia: ${Formatters.formatRupiah(savingsBalance)}."
                    )
                } else {
                    ValidationResult.Valid
                }
            }
        }
    }

    fun validateCreateSavings(
        name: String,
        target: Long?,
        amountPerPeriod: Long?
    ): ValidationResult {
        if (name.isBlank()) {
            return ValidationResult.Invalid("Nama tabungan wajib diisi.")
        }
        if (target == null || target <= 0L) {
            return ValidationResult.Invalid("Target tabungan harus lebih dari 0.")
        }
        if (amountPerPeriod == null || amountPerPeriod <= 0L) {
            return ValidationResult.Invalid("Jumlah setor per jangka waktu harus lebih dari 0.")
        }
        return ValidationResult.Valid
    }

    fun validateEditSavings(
        savings: SavingsEntity,
        name: String,
        newTarget: Long?,
        newAmountPerPeriod: Long?,
        currentRawBalance: Long
    ): EditSavingsValidation {
        if (savings.deletedAt != null) {
            return EditSavingsValidation(
                ValidationResult.Invalid("Tabungan yang sudah dihapus tidak dapat diubah.")
            )
        }
        val base = validateCreateSavings(name, newTarget, newAmountPerPeriod)
        if (base is ValidationResult.Invalid) {
            return EditSavingsValidation(base)
        }
        val targetValue = newTarget!!
        val currentCheck = if (savings.status == SavingsStatus.COMPLETED) {
            savings.target
        } else {
            currentRawBalance
        }
        if (targetValue < currentCheck) {
            return EditSavingsValidation(
                ValidationResult.Invalid(
                    "Target tidak boleh di bawah isi saat ini (${Formatters.formatRupiah(currentCheck)})."
                )
            )
        }
        if (savings.status == SavingsStatus.COMPLETED && targetValue != savings.target) {
            return EditSavingsValidation(
                ValidationResult.Invalid("Target tabungan yang sudah selesai tidak dapat diubah.")
            )
        }
        val completes = savings.status == SavingsStatus.ACTIVE && targetValue == currentRawBalance
        return EditSavingsValidation(ValidationResult.Valid, completesGoal = completes)
    }

    fun validateDepositToSavings(
        savings: SavingsEntity,
        amount: Long?,
        mainBalance: Long,
        currentSavingsBalance: Long
    ): DepositPlanResult {
        if (savings.deletedAt != null || savings.status != SavingsStatus.ACTIVE) {
            return DepositPlanResult(
                ValidationResult.Invalid("Tabungan sudah selesai atau dihapus sehingga tidak bisa disetor.")
            )
        }
        if (amount == null || amount <= 0L) {
            return DepositPlanResult(
                ValidationResult.Invalid("Nominal setor harus angka lebih dari 0.")
            )
        }
        if (amount > mainBalance) {
            return DepositPlanResult(
                ValidationResult.Invalid(
                    "Saldo Utama tidak cukup. Saldo tersedia: ${Formatters.formatRupiah(mainBalance)}."
                )
            )
        }
        val remaining = (savings.target - currentSavingsBalance).coerceAtLeast(0L)
        if (amount > remaining) {
            return DepositPlanResult(
                ValidationResult.Invalid(
                    message = "Nominal setor melebihi sisa target. Nominal pas untuk menyelesaikan tabungan ini adalah ${Formatters.formatRupiah(remaining)}.",
                    exactAmountToComplete = remaining
                )
            )
        }
        return DepositPlanResult(
            validation = ValidationResult.Valid,
            completesGoal = amount == remaining
        )
    }

    fun validateWithdrawFromSavings(
        savings: SavingsEntity,
        amount: Long?,
        currentSavingsBalance: Long
    ): ValidationResult {
        if (savings.deletedAt != null || savings.status != SavingsStatus.ACTIVE) {
            return ValidationResult.Invalid("Tabungan sudah selesai atau dihapus sehingga tidak bisa ditarik.")
        }
        if (amount == null || amount <= 0L) {
            return ValidationResult.Invalid("Nominal tarik harus angka lebih dari 0.")
        }
        if (amount > currentSavingsBalance) {
            return ValidationResult.Invalid(
                "Saldo tabungan \"${savings.name}\" tidak cukup. Saldo tersedia: ${Formatters.formatRupiah(currentSavingsBalance)}."
            )
        }
        return ValidationResult.Valid
    }

    fun isAmountLockedForRevision(
        transaction: TransactionEntity,
        linkedSavings: SavingsEntity?
    ): Boolean {
        if (transaction.type == TransactionType.GOAL_COMPLETED) return true
        if (linkedSavings != null &&
            (linkedSavings.status == SavingsStatus.COMPLETED || linkedSavings.deletedAt != null)
        ) {
            return true
        }
        return false
    }

    fun validateRevision(
        originalLatest: TransactionEntity,
        newAmount: Long?,
        newName: String,
        newCategoryId: Long?,
        allTransactions: List<TransactionEntity>,
        allSavings: Map<Long, SavingsEntity>
    ): RevisionValidationResult {
        if (originalLatest.type == TransactionType.GOAL_COMPLETED) {
            return RevisionValidationResult(
                ValidationResult.Invalid("Transaksi target tercapai tidak dapat direvisi.")
            )
        }
        if (newName.isBlank()) {
            return RevisionValidationResult(
                ValidationResult.Invalid("Nama/keterangan transaksi wajib diisi.")
            )
        }
        if (newAmount == null || newAmount <= 0L) {
            return RevisionValidationResult(
                ValidationResult.Invalid("Nominal revisi harus angka lebih dari 0.")
            )
        }
        if ((originalLatest.type == TransactionType.INCOME || originalLatest.type == TransactionType.EXPENSE) &&
            newCategoryId == null
        ) {
            return RevisionValidationResult(
                ValidationResult.Invalid("Pilih kategori terlebih dahulu.")
            )
        }

        val linkedSavings = originalLatest.savingsId?.let { allSavings[it] }
        if (isAmountLockedForRevision(originalLatest, linkedSavings) && newAmount != originalLatest.amount) {
            return RevisionValidationResult(
                ValidationResult.Invalid(
                    "Nominal transaksi milik tabungan selesai/terhapus terkunci dan tidak dapat diubah."
                )
            )
        }

        // Simulate replacing the latest revision of this rootId with the proposed transaction
        val simulated = originalLatest.copy(
            id = Long.MAX_VALUE,
            revision = originalLatest.revision + 1,
            amount = newAmount,
            name = newName.trim(),
            categoryId = newCategoryId
        )
        val simulatedList = allTransactions + simulated

        val newMainBalance = calculateMainBalance(simulatedList)
        if (newMainBalance < 0L) {
            return RevisionValidationResult(
                ValidationResult.Invalid(
                    "Revisi ditolak karena membuat Saldo Utama menjadi minus (${Formatters.formatRupiah(newMainBalance)})."
                )
            )
        }

        var completesGoal: SavingsEntity? = null
        if (linkedSavings != null) {
            val newSavingsBalance = calculateSavingsRawBalance(simulatedList, linkedSavings.id)
            if (newSavingsBalance < 0L) {
                return RevisionValidationResult(
                    ValidationResult.Invalid(
                        "Revisi ditolak karena membuat isi tabungan \"${linkedSavings.name}\" menjadi minus (${Formatters.formatRupiah(newSavingsBalance)})."
                    )
                )
            }
            if (linkedSavings.status == SavingsStatus.ACTIVE && linkedSavings.deletedAt == null) {
                if (newSavingsBalance > linkedSavings.target) {
                    val maxAllowed = newAmount - (newSavingsBalance - linkedSavings.target)
                    return RevisionValidationResult(
                        ValidationResult.Invalid(
                            message = "Revisi ditolak karena membuat isi tabungan melebihi target (${Formatters.formatRupiah(linkedSavings.target)}).",
                            exactAmountToComplete = if (maxAllowed > 0L) maxAllowed else null
                        )
                    )
                }
                if (newSavingsBalance == linkedSavings.target) {
                    completesGoal = linkedSavings
                }
            }
        }

        return RevisionValidationResult(
            validation = ValidationResult.Valid,
            completesSavingsGoal = completesGoal
        )
    }
}
