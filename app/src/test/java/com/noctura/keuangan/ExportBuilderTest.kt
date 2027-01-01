package com.noctura.keuangan

import com.noctura.keuangan.data.export.ExportBuilder
import com.noctura.keuangan.data.export.ExportPeriod
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ExportBuilderTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun buildFileName_matchesFlow8Convention() {
        assertEquals(
            "export_harian_2026-12-31.json",
            ExportBuilder.buildFileName(ExportPeriod.HARIAN, LocalDate.of(2026, 12, 31))
        )
        assertEquals(
            "export_mingguan_2026-12-29.json",
            ExportBuilder.buildFileName(ExportPeriod.MINGGUAN, LocalDate.of(2026, 12, 29))
        )
        assertEquals(
            "export_bulanan_2026-12.json",
            ExportBuilder.buildFileName(ExportPeriod.BULANAN, LocalDate.of(2026, 12, 1))
        )
    }

    @Test
    fun buildExport_usesLatestRevisionsExcludesTransfersFromTotalsAndFiltersActiveSavings() {
        val day = LocalDate.of(2026, 12, 31)
        val ts = day.atTime(10, 30).atZone(zone).toInstant().toEpochMilli()
        val otherDayTs = LocalDate.of(2026, 12, 20).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()

        val categories = listOf(
            CategoryEntity(id = 1, name = "Gaji", color = 0xFF1B5E20, kind = CategoryKind.INCOME),
            CategoryEntity(id = 2, name = "Makan", color = 0xFFBF360C, kind = CategoryKind.EXPENSE)
        )
        val savings = listOf(
            SavingsEntity(
                id = 10,
                name = "Laptop",
                target = 5_000_000L,
                period = SavingsPeriod.MONTHLY,
                amountPerPeriod = 500_000L,
                status = SavingsStatus.ACTIVE,
                deletedAt = null
            ),
            SavingsEntity(
                id = 11,
                name = "HP Lama",
                target = 1_000_000L,
                period = SavingsPeriod.MONTHLY,
                amountPerPeriod = 500_000L,
                status = SavingsStatus.COMPLETED,
                deletedAt = null
            ),
            SavingsEntity(
                id = 12,
                name = "Dihapus",
                target = 500_000L,
                period = SavingsPeriod.WEEKLY,
                amountPerPeriod = 100_000L,
                status = SavingsStatus.ACTIVE,
                deletedAt = 99999L
            )
        )
        val transactions = listOf(
            // Original income revised once
            TransactionEntity(
                id = 1, rootId = 1, revision = 0,
                type = TransactionType.INCOME, amount = 500_000L,
                name = "Gaji awal", categoryId = 1, source = MoneySource.MAIN,
                savingsId = null, occurredAt = ts, createdAt = ts
            ),
            TransactionEntity(
                id = 2, rootId = 1, revision = 1,
                type = TransactionType.INCOME, amount = 1_000_000L,
                name = "Gaji revisi", note = "Bonus lembur 2 hari", categoryId = 1, source = MoneySource.MAIN,
                savingsId = null, occurredAt = ts, createdAt = ts + 1000
            ),
            TransactionEntity(
                id = 3, rootId = 3, revision = 0,
                type = TransactionType.EXPENSE, amount = 200_000L,
                name = "Makan bersama", categoryId = 2, source = MoneySource.MAIN,
                savingsId = null, occurredAt = ts + 2000, createdAt = ts + 2000
            ),
            TransactionEntity(
                id = 4, rootId = 4, revision = 0,
                type = TransactionType.TRANSFER_TO_SAVINGS, amount = 500_000L,
                name = "Setor Tabungan Laptop", categoryId = null, source = MoneySource.MAIN,
                savingsId = 10, occurredAt = ts + 3000, createdAt = ts + 3000
            ),
            // Outside period
            TransactionEntity(
                id = 5, rootId = 5, revision = 0,
                type = TransactionType.INCOME, amount = 9_999_999L,
                name = "Bulan lain", categoryId = 1, source = MoneySource.MAIN,
                savingsId = null, occurredAt = otherDayTs, createdAt = otherDayTs
            )
        )

        val built = ExportBuilder.buildExport(
            period = ExportPeriod.HARIAN,
            startDate = day,
            endDate = day,
            allTransactions = transactions,
            categories = categories,
            allSavings = savings,
            zoneId = zone,
            exportedAt = LocalDateTime.of(2026, 12, 31, 18, 0, 0)
        )

        assertEquals("export_harian_2026-12-31.json", built.fileName)
        assertEquals(1_000_000L, built.payload.ringkasan.totalPemasukan)
        assertEquals(200_000L, built.payload.ringkasan.totalPengeluaran)
        assertEquals(800_000L, built.payload.ringkasan.selisihNet)
        assertEquals(3, built.payload.transaksi.size)
        assertEquals(1, built.payload.tabunganAktif.size)
        assertEquals("Laptop", built.payload.tabunganAktif.first().nama)
        assertEquals(500_000L, built.payload.tabunganAktif.first().terkumpulSaatIni)
        assertEquals(10, built.payload.tabunganAktif.first().persentaseProgres)
        assertTrue(built.jsonString.contains("\"total_pemasukan\": 1000000"))
        assertTrue(built.jsonString.contains("\"nama_keperluan\": \"Gaji revisi\""))
        assertTrue(built.jsonString.contains("\"keterangan\": \"Bonus lembur 2 hari\""))
        assertTrue(built.jsonString.contains("\"status_revisi\": \"revisi\""))
        assertTrue(built.jsonString.contains("\"tabungan_aktif\""))
    }
}
