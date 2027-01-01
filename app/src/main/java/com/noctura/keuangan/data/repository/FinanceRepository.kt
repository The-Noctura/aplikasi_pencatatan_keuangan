package com.noctura.keuangan.data.repository

import androidx.room.withTransaction
import com.noctura.keuangan.data.local.AppDatabase
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.ValidationResult
import kotlinx.coroutines.flow.Flow

sealed class RepoResult<out T> {
    data class Success<T>(val data: T, val message: String) : RepoResult<T>()
    data class Error(
        val message: String,
        val exactAmountToComplete: Long? = null
    ) : RepoResult<Nothing>()
}

class FinanceRepository(
    private val database: AppDatabase
) {
    private val categoryDao = database.categoryDao()
    private val savingsDao = database.savingsDao()
    private val transactionDao = database.transactionDao()

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeCategoriesByKind(kind: CategoryKind): Flow<List<CategoryEntity>> =
        categoryDao.observeByKind(kind)

    fun observeSavingsNotDeleted(): Flow<List<SavingsEntity>> = savingsDao.observeNotDeleted()

    fun observeActiveSavings(): Flow<List<SavingsEntity>> = savingsDao.observeActive()

    fun observeAllSavingsIncludingDeleted(): Flow<List<SavingsEntity>> =
        savingsDao.observeAllIncludingDeleted()

    fun observeSavingsById(id: Long): Flow<SavingsEntity?> = savingsDao.observeById(id)

    fun observeAllTransactions(): Flow<List<TransactionEntity>> = transactionDao.observeAll()

    fun observeRevisions(rootId: Long): Flow<List<TransactionEntity>> =
        transactionDao.observeRevisionsByRootId(rootId)

    suspend fun getAllTransactions(): List<TransactionEntity> = transactionDao.getAll()

    suspend fun getAllCategories(): List<CategoryEntity> = categoryDao.getAll()

    suspend fun getAllSavings(): List<SavingsEntity> = savingsDao.getAll()

    suspend fun addCategory(name: String, color: Long, kind: CategoryKind): RepoResult<CategoryEntity> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return RepoResult.Error("Nama kategori wajib diisi.")
        }
        val existing = categoryDao.findByNameAndKind(trimmed, kind)
        if (existing != null) {
            return RepoResult.Error("Kategori \"$trimmed\" sudah ada.")
        }
        val entity = CategoryEntity(name = trimmed, color = color, kind = kind)
        val id = categoryDao.insert(entity)
        return RepoResult.Success(
            data = entity.copy(id = id),
            message = "Kategori \"$trimmed\" berhasil ditambahkan."
        )
    }

    suspend fun addIncome(
        amount: Long,
        categoryId: Long,
        name: String,
        note: String,
        occurredAt: Long
    ): RepoResult<Long> {
        return database.withTransaction {
            val validation = FinanceRules.validateIncome(amount, categoryId)
            if (validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(validation.message)
            }
            val category = categoryDao.getById(categoryId)
                ?: return@withTransaction RepoResult.Error("Kategori tidak ditemukan.")
            val displayName = name.trim().ifEmpty { category.name }
            val trimmedNote = note.trim()
            val now = System.currentTimeMillis()
            val id = insertOriginalTransaction(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amount = amount,
                    name = displayName,
                    note = trimmedNote,
                    categoryId = categoryId,
                    source = MoneySource.MAIN,
                    savingsId = null,
                    occurredAt = occurredAt,
                    createdAt = now
                )
            )
            RepoResult.Success(
                data = id,
                message = "Pemasukan \"$displayName\" berhasil disimpan dan Saldo Utama bertambah."
            )
        }
    }

    suspend fun addExpense(
        name: String,
        note: String,
        amount: Long,
        categoryId: Long,
        source: MoneySource,
        savingsId: Long?,
        occurredAt: Long
    ): RepoResult<Long> {
        return database.withTransaction {
            val allTx = transactionDao.getAll()
            val mainBalance = FinanceRules.calculateMainBalance(allTx)
            val savings = if (source == MoneySource.SAVINGS && savingsId != null) {
                savingsDao.getById(savingsId)
            } else {
                null
            }
            val savingsBalance = if (savings != null) {
                FinanceRules.calculateSavingsRawBalance(allTx, savings.id)
            } else {
                0L
            }

            val validation = FinanceRules.validateExpense(
                name = name,
                amount = amount,
                categoryId = categoryId,
                source = source,
                mainBalance = mainBalance,
                savings = savings,
                savingsBalance = savingsBalance
            )
            if (validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(validation.message)
            }

            val now = System.currentTimeMillis()
            val trimmedName = name.trim()
            val trimmedNote = note.trim()
            val id = insertOriginalTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amount = amount,
                    name = trimmedName,
                    note = trimmedNote,
                    categoryId = categoryId,
                    source = source,
                    savingsId = if (source == MoneySource.SAVINGS) savings?.id else null,
                    occurredAt = occurredAt,
                    createdAt = now
                )
            )
            val sourceLabel = if (source == MoneySource.SAVINGS && savings != null) {
                "tabungan \"${savings.name}\""
            } else {
                "Saldo Utama"
            }
            RepoResult.Success(
                data = id,
                message = "Pengeluaran \"$trimmedName\" berhasil disimpan dari $sourceLabel."
            )
        }
    }

    suspend fun createSavings(
        name: String,
        target: Long,
        period: SavingsPeriod,
        amountPerPeriod: Long
    ): RepoResult<Long> {
        val validation = FinanceRules.validateCreateSavings(name, target, amountPerPeriod)
        if (validation is ValidationResult.Invalid) {
            return RepoResult.Error(validation.message)
        }
        val trimmed = name.trim()
        val id = savingsDao.insert(
            SavingsEntity(
                name = trimmed,
                target = target,
                period = period,
                amountPerPeriod = amountPerPeriod,
                status = SavingsStatus.ACTIVE,
                deletedAt = null
            )
        )
        return RepoResult.Success(
            data = id,
            message = "Tabungan \"$trimmed\" berhasil dibuat."
        )
    }

    suspend fun updateSavings(
        savingsId: Long,
        name: String,
        newTarget: Long,
        newPeriod: SavingsPeriod,
        newAmountPerPeriod: Long
    ): RepoResult<Boolean> {
        return database.withTransaction {
            val savings = savingsDao.getById(savingsId)
                ?: return@withTransaction RepoResult.Error("Tabungan tidak ditemukan.")
            val allTx = transactionDao.getAll()
            val currentRawBalance = FinanceRules.calculateSavingsRawBalance(allTx, savingsId)
            val result = FinanceRules.validateEditSavings(
                savings = savings,
                name = name,
                newTarget = newTarget,
                newAmountPerPeriod = newAmountPerPeriod,
                currentRawBalance = currentRawBalance
            )
            if (result.validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(result.validation.message)
            }

            val trimmed = name.trim()
            val updatedStatus = if (result.completesGoal) SavingsStatus.COMPLETED else savings.status
            savingsDao.update(
                savings.copy(
                    name = trimmed,
                    target = newTarget,
                    period = newPeriod,
                    amountPerPeriod = newAmountPerPeriod,
                    status = updatedStatus
                )
            )
            if (result.completesGoal) {
                val now = System.currentTimeMillis()
                insertOriginalTransaction(
                    TransactionEntity(
                        type = TransactionType.GOAL_COMPLETED,
                        amount = newTarget,
                        name = "Target Tercapai $trimmed",
                        categoryId = null,
                        source = MoneySource.SAVINGS,
                        savingsId = savingsId,
                        occurredAt = now,
                        createdAt = now
                    )
                )
                RepoResult.Success(
                    data = true,
                    message = "Tabungan \"$trimmed\" diperbarui dan langsung selesai karena target sudah tercapai!"
                )
            } else {
                RepoResult.Success(
                    data = false,
                    message = "Tabungan \"$trimmed\" berhasil diperbarui."
                )
            }
        }
    }

    suspend fun depositToSavings(
        savingsId: Long,
        amount: Long,
        occurredAt: Long
    ): RepoResult<Boolean> {
        return database.withTransaction {
            val savings = savingsDao.getById(savingsId)
                ?: return@withTransaction RepoResult.Error("Tabungan tidak ditemukan.")
            val allTx = transactionDao.getAll()
            val mainBalance = FinanceRules.calculateMainBalance(allTx)
            val currentSavingsBalance = FinanceRules.calculateSavingsRawBalance(allTx, savingsId)

            val plan = FinanceRules.validateDepositToSavings(
                savings = savings,
                amount = amount,
                mainBalance = mainBalance,
                currentSavingsBalance = currentSavingsBalance
            )
            if (plan.validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(
                    message = plan.validation.message,
                    exactAmountToComplete = plan.validation.exactAmountToComplete
                )
            }

            val now = System.currentTimeMillis()
            insertOriginalTransaction(
                TransactionEntity(
                    type = TransactionType.TRANSFER_TO_SAVINGS,
                    amount = amount,
                    name = "Setor Tabungan ${savings.name}",
                    categoryId = null,
                    source = MoneySource.MAIN,
                    savingsId = savingsId,
                    occurredAt = occurredAt,
                    createdAt = now
                )
            )
            if (plan.completesGoal) {
                savingsDao.update(savings.copy(status = SavingsStatus.COMPLETED))
                insertOriginalTransaction(
                    TransactionEntity(
                        type = TransactionType.GOAL_COMPLETED,
                        amount = savings.target,
                        name = "Target Tercapai ${savings.name}",
                        categoryId = null,
                        source = MoneySource.SAVINGS,
                        savingsId = savingsId,
                        occurredAt = occurredAt,
                        createdAt = now
                    )
                )
                RepoResult.Success(
                    data = true,
                    message = "Setoran berhasil! Target tabungan \"${savings.name}\" tercapai (100%) dan sekarang terkunci."
                )
            } else {
                RepoResult.Success(
                    data = false,
                    message = "Setoran ke tabungan \"${savings.name}\" berhasil disimpan."
                )
            }
        }
    }

    suspend fun withdrawFromSavings(
        savingsId: Long,
        amount: Long,
        occurredAt: Long
    ): RepoResult<Long> {
        return database.withTransaction {
            val savings = savingsDao.getById(savingsId)
                ?: return@withTransaction RepoResult.Error("Tabungan tidak ditemukan.")
            val allTx = transactionDao.getAll()
            val currentSavingsBalance = FinanceRules.calculateSavingsRawBalance(allTx, savingsId)

            val validation = FinanceRules.validateWithdrawFromSavings(
                savings = savings,
                amount = amount,
                currentSavingsBalance = currentSavingsBalance
            )
            if (validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(validation.message)
            }

            val now = System.currentTimeMillis()
            val id = insertOriginalTransaction(
                TransactionEntity(
                    type = TransactionType.TRANSFER_FROM_SAVINGS,
                    amount = amount,
                    name = "Tarik Tabungan ${savings.name}",
                    categoryId = null,
                    source = MoneySource.SAVINGS,
                    savingsId = savingsId,
                    occurredAt = occurredAt,
                    createdAt = now
                )
            )
            RepoResult.Success(
                data = id,
                message = "Penarikan dari tabungan \"${savings.name}\" berhasil dikembalikan ke Saldo Utama."
            )
        }
    }

    suspend fun deleteSavings(savingsId: Long): RepoResult<Long> {
        return database.withTransaction {
            val savings = savingsDao.getById(savingsId)
                ?: return@withTransaction RepoResult.Error("Tabungan tidak ditemukan.")
            if (savings.deletedAt != null) {
                return@withTransaction RepoResult.Error("Tabungan sudah dihapus sebelumnya.")
            }

            val now = System.currentTimeMillis()
            var refundedAmount = 0L
            if (savings.status == SavingsStatus.ACTIVE) {
                val allTx = transactionDao.getAll()
                val currentBalance = FinanceRules.calculateSavingsRawBalance(allTx, savingsId)
                if (currentBalance > 0L) {
                    refundedAmount = currentBalance
                    insertOriginalTransaction(
                        TransactionEntity(
                            type = TransactionType.TRANSFER_FROM_SAVINGS,
                            amount = currentBalance,
                            name = "Tarik Tabungan ${savings.name}",
                            categoryId = null,
                            source = MoneySource.SAVINGS,
                            savingsId = savingsId,
                            occurredAt = now,
                            createdAt = now
                        )
                    )
                }
            }
            savingsDao.update(savings.copy(deletedAt = now))
            val message = when {
                savings.status == SavingsStatus.COMPLETED ->
                    "Tabungan selesai \"${savings.name}\" dihapus. Tidak ada dana yang dikembalikan."
                refundedAmount > 0L ->
                    "Tabungan \"${savings.name}\" dihapus. Dana sebesar Rp ${String.format(java.util.Locale.forLanguageTag("id-ID"), "%,d", refundedAmount).replace(',', '.')} dikembalikan ke Saldo Utama."
                else ->
                    "Tabungan \"${savings.name}\" berhasil dihapus."
            }
            RepoResult.Success(data = refundedAmount, message = message)
        }
    }

    suspend fun reviseTransaction(
        rootId: Long,
        newAmount: Long,
        newName: String,
        newNote: String,
        newCategoryId: Long?,
        newOccurredAt: Long
    ): RepoResult<Long> {
        return database.withTransaction {
            val revisions = transactionDao.getRevisionsByRootId(rootId)
            val latest = revisions.maxWithOrNull(compareBy({ it.revision }, { it.id }))
                ?: return@withTransaction RepoResult.Error("Transaksi tidak ditemukan.")
            val allTx = transactionDao.getAll()
            val allSavings = savingsDao.getAll().associateBy { it.id }

            val result = FinanceRules.validateRevision(
                originalLatest = latest,
                newAmount = newAmount,
                newName = newName,
                newCategoryId = newCategoryId,
                allTransactions = allTx,
                allSavings = allSavings
            )
            if (result.validation is ValidationResult.Invalid) {
                return@withTransaction RepoResult.Error(
                    message = result.validation.message,
                    exactAmountToComplete = result.validation.exactAmountToComplete
                )
            }

            val now = System.currentTimeMillis()
            val newId = transactionDao.insert(
                latest.copy(
                    id = 0L,
                    rootId = latest.rootId,
                    revision = latest.revision + 1,
                    amount = newAmount,
                    name = newName.trim(),
                    note = newNote.trim(),
                    categoryId = newCategoryId,
                    occurredAt = newOccurredAt,
                    createdAt = now
                )
            )
            val completedSavings = result.completesSavingsGoal
            if (completedSavings != null) {
                savingsDao.update(completedSavings.copy(status = SavingsStatus.COMPLETED))
                insertOriginalTransaction(
                    TransactionEntity(
                        type = TransactionType.GOAL_COMPLETED,
                        amount = completedSavings.target,
                        name = "Target Tercapai ${completedSavings.name}",
                        categoryId = null,
                        source = MoneySource.SAVINGS,
                        savingsId = completedSavings.id,
                        occurredAt = newOccurredAt,
                        createdAt = now
                    )
                )
                RepoResult.Success(
                    data = newId,
                    message = "Revisi tersimpan. Target tabungan \"${completedSavings.name}\" tercapai (100%) dan sekarang terkunci!"
                )
            } else {
                RepoResult.Success(
                    data = newId,
                    message = "Revisi transaksi berhasil disimpan."
                )
            }
        }
    }

    private suspend fun insertOriginalTransaction(tx: TransactionEntity): Long {
        val id = transactionDao.insert(tx.copy(id = 0L, rootId = 0L, revision = 0))
        transactionDao.updateRootId(id, id)
        return id
    }
}
