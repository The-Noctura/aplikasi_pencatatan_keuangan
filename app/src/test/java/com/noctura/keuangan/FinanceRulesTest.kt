package com.noctura.keuangan

import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.domain.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceRulesTest {

    private fun tx(
        id: Long,
        rootId: Long = id,
        revision: Int = 0,
        type: TransactionType,
        amount: Long,
        name: String = "Item $id",
        categoryId: Long? = 1L,
        source: MoneySource = MoneySource.MAIN,
        savingsId: Long? = null,
        occurredAt: Long = id * 1000L,
        createdAt: Long = id * 1000L
    ) = TransactionEntity(
        id = id,
        rootId = rootId,
        revision = revision,
        type = type,
        amount = amount,
        name = name,
        categoryId = categoryId,
        source = source,
        savingsId = savingsId,
        occurredAt = occurredAt,
        createdAt = createdAt
    )

    private fun savings(
        id: Long = 10L,
        name: String = "Laptop",
        target: Long = 1_000_000L,
        period: SavingsPeriod = SavingsPeriod.MONTHLY,
        amountPerPeriod: Long = 300_000L,
        status: SavingsStatus = SavingsStatus.ACTIVE,
        deletedAt: Long? = null
    ) = SavingsEntity(
        id = id,
        name = name,
        target = target,
        period = period,
        amountPerPeriod = amountPerPeriod,
        status = status,
        deletedAt = deletedAt
    )

    // --- Section 3: Aturan Saldo & Laporan ---

    @Test
    fun mainBalance_appliesFormulaCorrectly() {
        val list = listOf(
            tx(1, type = TransactionType.INCOME, amount = 1_000_000L),
            tx(2, type = TransactionType.EXPENSE, amount = 200_000L, source = MoneySource.MAIN),
            tx(3, type = TransactionType.TRANSFER_TO_SAVINGS, amount = 300_000L, savingsId = 10L),
            tx(4, type = TransactionType.EXPENSE, amount = 50_000L, source = MoneySource.SAVINGS, savingsId = 10L),
            tx(5, type = TransactionType.TRANSFER_FROM_SAVINGS, amount = 100_000L, savingsId = 10L),
            tx(6, type = TransactionType.GOAL_COMPLETED, amount = 1_000_000L, source = MoneySource.SAVINGS, savingsId = 10L)
        )
        // 1_000_000 - 200_000 - 300_000 + 100_000 = 600_000 (savings expense and GOAL_COMPLETED don't affect MAIN)
        assertEquals(600_000L, FinanceRules.calculateMainBalance(list))
    }

    @Test
    fun savingsBalance_appliesFormulaCorrectly() {
        val list = listOf(
            tx(1, type = TransactionType.TRANSFER_TO_SAVINGS, amount = 500_000L, savingsId = 10L),
            tx(2, type = TransactionType.TRANSFER_FROM_SAVINGS, amount = 100_000L, savingsId = 10L),
            tx(3, type = TransactionType.EXPENSE, amount = 50_000L, source = MoneySource.SAVINGS, savingsId = 10L),
            // Different savings should not affect id=10
            tx(4, type = TransactionType.TRANSFER_TO_SAVINGS, amount = 900_000L, savingsId = 20L)
        )
        assertEquals(350_000L, FinanceRules.calculateSavingsRawBalance(list, 10L))
    }

    @Test
    fun latestRevisions_onlyNewestPerRootIdCounts() {
        val list = listOf(
            tx(1, rootId = 1, revision = 0, type = TransactionType.INCOME, amount = 100_000L),
            tx(2, rootId = 1, revision = 1, type = TransactionType.INCOME, amount = 250_000L),
            tx(3, rootId = 3, revision = 0, type = TransactionType.EXPENSE, amount = 50_000L, source = MoneySource.MAIN)
        )
        val latest = FinanceRules.latestRevisions(list)
        assertEquals(2, latest.size)
        assertEquals(200_000L, FinanceRules.calculateMainBalance(list))
    }

    @Test
    fun reportSummary_excludesTransfersAndIncludesGoalCompletedInExpense() {
        val list = listOf(
            tx(1, type = TransactionType.INCOME, amount = 1_000_000L),
            tx(2, type = TransactionType.EXPENSE, amount = 150_000L, source = MoneySource.MAIN),
            tx(3, type = TransactionType.TRANSFER_TO_SAVINGS, amount = 400_000L, savingsId = 10L),
            tx(4, type = TransactionType.TRANSFER_FROM_SAVINGS, amount = 100_000L, savingsId = 10L),
            tx(5, type = TransactionType.GOAL_COMPLETED, amount = 300_000L, source = MoneySource.SAVINGS, savingsId = 10L)
        )
        val summary = FinanceRules.calculateReportSummary(list)
        assertEquals(1_000_000L, summary.totalIncome)
        assertEquals(450_000L, summary.totalExpense)
        assertEquals(550_000L, summary.net)
    }

    @Test
    fun expense_rejectsWhenMainBalanceInsufficient() {
        val res = FinanceRules.validateExpense(
            name = "Makan",
            amount = 50_000L,
            categoryId = 2L,
            source = MoneySource.MAIN,
            mainBalance = 30_000L,
            savings = null,
            savingsBalance = 0L
        )
        assertTrue(res is ValidationResult.Invalid)
    }

    @Test
    fun expense_fromSavings_rejectsCompletedOrDeletedSavings() {
        val completed = savings(status = SavingsStatus.COMPLETED)
        val resCompleted = FinanceRules.validateExpense(
            name = "Beli",
            amount = 10_000L,
            categoryId = 2L,
            source = MoneySource.SAVINGS,
            mainBalance = 500_000L,
            savings = completed,
            savingsBalance = 100_000L
        )
        assertTrue(resCompleted is ValidationResult.Invalid)

        val deleted = savings(deletedAt = 12345L)
        val resDeleted = FinanceRules.validateExpense(
            name = "Beli",
            amount = 10_000L,
            categoryId = 2L,
            source = MoneySource.SAVINGS,
            mainBalance = 500_000L,
            savings = deleted,
            savingsBalance = 100_000L
        )
        assertTrue(resDeleted is ValidationResult.Invalid)
    }

    // --- Section 4: Aturan Tabungan ---

    @Test
    fun deposit_exceedingRemainingTarget_rejectedWithExactRemainingAmount() {
        val s = savings(target = 1_000_000L)
        val plan = FinanceRules.validateDepositToSavings(
            savings = s,
            amount = 400_000L,
            mainBalance = 1_000_000L,
            currentSavingsBalance = 700_000L
        )
        val invalid = plan.validation as ValidationResult.Invalid
        assertEquals(300_000L, invalid.exactAmountToComplete)
        assertTrue(invalid.message.contains("300.000"))
        assertFalse(plan.completesGoal)
    }

    @Test
    fun deposit_exactRemainingTarget_marksGoalCompleted() {
        val s = savings(target = 1_000_000L)
        val plan = FinanceRules.validateDepositToSavings(
            savings = s,
            amount = 300_000L,
            mainBalance = 500_000L,
            currentSavingsBalance = 700_000L
        )
        assertTrue(plan.validation is ValidationResult.Valid)
        assertTrue(plan.completesGoal)
    }

    @Test
    fun deposit_differentFromPlan_acceptedAndEstimatesWithCeil() {
        val s = savings(target = 1_000_000L, amountPerPeriod = 300_000L)
        val plan = FinanceRules.validateDepositToSavings(
            savings = s,
            amount = 50_000L,
            mainBalance = 500_000L,
            currentSavingsBalance = 0L
        )
        assertTrue(plan.validation is ValidationResult.Valid)
        assertFalse(plan.completesGoal)
        // remaining = 950_000; ceil(950_000 / 300_000) = 4
        assertEquals(4L, FinanceRules.calculateEstimatedPeriodsRemaining(1_000_000L, 50_000L, 300_000L))
    }

    @Test
    fun deposit_rejectedWhenMainBalanceInsufficient() {
        val s = savings(target = 1_000_000L)
        val plan = FinanceRules.validateDepositToSavings(
            savings = s,
            amount = 200_000L,
            mainBalance = 150_000L,
            currentSavingsBalance = 0L
        )
        assertTrue(plan.validation is ValidationResult.Invalid)
    }

    @Test
    fun completedSavings_displays100PercentEvenWhenRawLedgerIsZero() {
        val s = savings(target = 1_000_000L, status = SavingsStatus.COMPLETED)
        val raw = 0L
        assertEquals(1_000_000L, FinanceRules.calculateSavingsDisplayFilled(s, raw))
        assertEquals(1f, FinanceRules.calculateSavingsProgress(s, raw), 0.0001f)
    }

    @Test
    fun withdraw_validatesBalanceAndDoesNotCompleteSavings() {
        val s = savings(target = 1_000_000L)
        assertTrue(
            FinanceRules.validateWithdrawFromSavings(s, 300_000L, 200_000L) is ValidationResult.Invalid
        )
        assertTrue(
            FinanceRules.validateWithdrawFromSavings(s, 200_000L, 200_000L) is ValidationResult.Valid
        )
    }

    @Test
    fun editSavingsTarget_rejectsBelowCurrentBalance_andCompletesWhenEqual() {
        val s = savings(target = 1_000_000L)
        val below = FinanceRules.validateEditSavings(
            savings = s,
            name = "Laptop",
            newTarget = 400_000L,
            newAmountPerPeriod = 100_000L,
            currentRawBalance = 500_000L
        )
        assertTrue(below.validation is ValidationResult.Invalid)

        val equal = FinanceRules.validateEditSavings(
            savings = s,
            name = "Laptop",
            newTarget = 500_000L,
            newAmountPerPeriod = 100_000L,
            currentRawBalance = 500_000L
        )
        assertTrue(equal.validation is ValidationResult.Valid)
        assertTrue(equal.completesGoal)
    }

    // --- Section 5: Revisi Transaksi ---

    @Test
    fun revise_goalCompleted_isRejected() {
        val goalTx = tx(
            id = 5,
            type = TransactionType.GOAL_COMPLETED,
            amount = 1_000_000L,
            categoryId = null,
            source = MoneySource.SAVINGS,
            savingsId = 10L
        )
        val res = FinanceRules.validateRevision(
            originalLatest = goalTx,
            newAmount = 1_000_000L,
            newName = "Ubah",
            newCategoryId = null,
            allTransactions = listOf(goalTx),
            allSavings = mapOf(10L to savings(status = SavingsStatus.COMPLETED))
        )
        assertTrue(res.validation is ValidationResult.Invalid)
    }

    @Test
    fun revise_incomeDownMakingMainNegative_isRejected() {
        val income = tx(1, type = TransactionType.INCOME, amount = 500_000L)
        val expense = tx(2, type = TransactionType.EXPENSE, amount = 400_000L, source = MoneySource.MAIN)
        val res = FinanceRules.validateRevision(
            originalLatest = income,
            newAmount = 300_000L,
            newName = "Gaji",
            newCategoryId = 1L,
            allTransactions = listOf(income, expense),
            allSavings = emptyMap()
        )
        assertTrue(res.validation is ValidationResult.Invalid)
    }

    @Test
    fun revise_depositMakingSavingsExceedTarget_isRejected() {
        val s = savings(id = 10L, target = 500_000L)
        val income = tx(1, type = TransactionType.INCOME, amount = 2_000_000L)
        val deposit = tx(
            2,
            type = TransactionType.TRANSFER_TO_SAVINGS,
            amount = 300_000L,
            categoryId = null,
            source = MoneySource.MAIN,
            savingsId = 10L
        )
        val res = FinanceRules.validateRevision(
            originalLatest = deposit,
            newAmount = 600_000L,
            newName = "Setor Tabungan Laptop",
            newCategoryId = null,
            allTransactions = listOf(income, deposit),
            allSavings = mapOf(10L to s)
        )
        assertTrue(res.validation is ValidationResult.Invalid)
    }

    @Test
    fun revise_depositMakingSavingsEqualTarget_completesGoal() {
        val s = savings(id = 10L, target = 500_000L)
        val income = tx(1, type = TransactionType.INCOME, amount = 2_000_000L)
        val deposit = tx(
            2,
            type = TransactionType.TRANSFER_TO_SAVINGS,
            amount = 300_000L,
            categoryId = null,
            source = MoneySource.MAIN,
            savingsId = 10L
        )
        val res = FinanceRules.validateRevision(
            originalLatest = deposit,
            newAmount = 500_000L,
            newName = "Setor Tabungan Laptop",
            newCategoryId = null,
            allTransactions = listOf(income, deposit),
            allSavings = mapOf(10L to s)
        )
        assertTrue(res.validation is ValidationResult.Valid)
        assertNotNull(res.completesSavingsGoal)
        assertEquals(10L, res.completesSavingsGoal?.id)
    }

    @Test
    fun revise_transactionOfCompletedOrDeletedSavings_locksAmountOnly() {
        val completed = savings(id = 10L, target = 500_000L, status = SavingsStatus.COMPLETED)
        val deposit = tx(
            2,
            type = TransactionType.TRANSFER_TO_SAVINGS,
            amount = 500_000L,
            categoryId = null,
            source = MoneySource.MAIN,
            savingsId = 10L
        )
        val income = tx(1, type = TransactionType.INCOME, amount = 1_000_000L)
        val goal = tx(
            3,
            type = TransactionType.GOAL_COMPLETED,
            amount = 500_000L,
            categoryId = null,
            source = MoneySource.SAVINGS,
            savingsId = 10L
        )

        val changedAmount = FinanceRules.validateRevision(
            originalLatest = deposit,
            newAmount = 400_000L,
            newName = "Setor Revisi",
            newCategoryId = null,
            allTransactions = listOf(income, deposit, goal),
            allSavings = mapOf(10L to completed)
        )
        assertTrue(changedAmount.validation is ValidationResult.Invalid)

        val sameAmount = FinanceRules.validateRevision(
            originalLatest = deposit,
            newAmount = 500_000L,
            newName = "Setor Revisi Nama",
            newCategoryId = null,
            allTransactions = listOf(income, deposit, goal),
            allSavings = mapOf(10L to completed)
        )
        assertTrue(sameAmount.validation is ValidationResult.Valid)
        assertNull(sameAmount.completesSavingsGoal)

        val deleted = savings(id = 20L, target = 500_000L, deletedAt = 9999L)
        val deletedTx = tx(
            4,
            type = TransactionType.TRANSFER_TO_SAVINGS,
            amount = 100_000L,
            categoryId = null,
            source = MoneySource.MAIN,
            savingsId = 20L
        )
        assertTrue(FinanceRules.isAmountLockedForRevision(deletedTx, deleted))
    }

    @Test
    fun formatters_formatRupiahAndParseCorrectly() {
        assertEquals("Rp 1.250.000", Formatters.formatRupiah(1_250_000L))
        assertEquals("-Rp 50.000", Formatters.formatRupiah(-50_000L))
        assertEquals("1.250.000", Formatters.formatNumberInput("1250000"))
        assertEquals(1_250_000L, Formatters.parseAmountInput("Rp 1.250.000"))
    }
}
