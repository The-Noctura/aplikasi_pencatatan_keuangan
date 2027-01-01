package com.noctura.keuangan.data.export

import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.Formatters
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class BuiltExport(
    val fileName: String,
    val payload: ExportPayload,
    val jsonString: String
)

object ExportBuilder {
    private val jsonFormatter = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val isoDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    private val readableDateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Exact filename convention per Flow 8:
     * export_harian_2026-12-31.json
     * export_mingguan_2026-12-29.json
     * export_bulanan_2026-12.json
     */
    fun buildFileName(period: ExportPeriod, startDate: LocalDate): String {
        val datePart = when (period) {
            ExportPeriod.HARIAN -> Formatters.formatIsoDate(startDate)
            ExportPeriod.MINGGUAN -> Formatters.formatIsoDate(startDate)
            ExportPeriod.BULANAN -> Formatters.formatIsoYearMonth(startDate.year, startDate.monthValue)
        }
        return "export_${period.fileSlug}_$datePart.json"
    }

    fun filterPeriodTransactions(
        allTransactions: List<TransactionEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TransactionEntity> {
        return FinanceRules.latestRevisions(allTransactions)
            .filter { tx ->
                val date = Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDate()
                !date.isBefore(startDate) && !date.isAfter(endDate)
            }
            .sortedWith(compareByDescending<TransactionEntity> { it.occurredAt }.thenByDescending { it.id })
    }

    fun buildExport(
        period: ExportPeriod,
        startDate: LocalDate,
        endDate: LocalDate,
        allTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        allSavings: List<SavingsEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        exportedAt: LocalDateTime = LocalDateTime.now(zoneId)
    ): BuiltExport {
        val categoriesById = categories.associateBy { it.id }
        val savingsById = allSavings.associateBy { it.id }
        val periodTransactions = filterPeriodTransactions(allTransactions, startDate, endDate, zoneId)
        val summary = FinanceRules.calculateReportSummary(periodTransactions)

        val transactionItems = periodTransactions.map { tx ->
            val localDateTime = Instant.ofEpochMilli(tx.occurredAt).atZone(zoneId).toLocalDateTime()
            val savingsName = tx.savingsId?.let { savingsById[it]?.name }
            val categoryLabel = when (tx.type) {
                TransactionType.INCOME -> tx.categoryId?.let { categoriesById[it]?.name } ?: "Pemasukan"
                TransactionType.EXPENSE -> tx.categoryId?.let { categoriesById[it]?.name } ?: "Pengeluaran"
                TransactionType.TRANSFER_TO_SAVINGS -> "Setor Tabungan ${savingsName ?: ""}".trim()
                TransactionType.TRANSFER_FROM_SAVINGS -> "Tarik Tabungan ${savingsName ?: ""}".trim()
                TransactionType.GOAL_COMPLETED -> "Target Tercapai ${savingsName ?: ""}".trim()
            }
            val typeLabel = when (tx.type) {
                TransactionType.INCOME -> "PEMASUKAN"
                TransactionType.EXPENSE -> "PENGELUARAN"
                TransactionType.TRANSFER_TO_SAVINGS -> "TRANSFER_SETOR_TABUNGAN"
                TransactionType.TRANSFER_FROM_SAVINGS -> "TRANSFER_TARIK_TABUNGAN"
                TransactionType.GOAL_COMPLETED -> "PENGELUARAN_TARGET_TERCAPAI"
            }
            val sourceLabel = when (tx.source) {
                MoneySource.MAIN -> "Saldo Utama"
                MoneySource.SAVINGS -> if (savingsName != null) "Tabungan ($savingsName)" else "Tabungan"
            }

            ExportTransactionItem(
                waktuTransaksi = localDateTime.format(readableDateTimeFormatter),
                jam = localDateTime.format(timeFormatter),
                namaKeperluan = tx.name,
                keterangan = tx.note,
                kategori = categoryLabel,
                nominal = tx.amount,
                tipe = typeLabel,
                sumberSaldo = sourceLabel,
                namaTabungan = savingsName,
                statusRevisi = if (tx.revision > 0) "revisi" else "asli",
                nomorRevisi = tx.revision
            )
        }

        val activeSavingsItems = allSavings
            .filter { it.deletedAt == null && it.status == SavingsStatus.ACTIVE }
            .map { s ->
                val raw = FinanceRules.calculateSavingsRawBalance(allTransactions, s.id).coerceAtLeast(0L)
                val filled = FinanceRules.calculateSavingsDisplayFilled(s, raw)
                val percent = (FinanceRules.calculateSavingsProgress(s, raw) * 100f).toInt()
                ExportSavingsItem(
                    nama = s.name,
                    target = s.target,
                    terkumpulSaatIni = filled,
                    persentaseProgres = percent,
                    rencanaJangkaWaktu = s.period.name,
                    rencanaNominalPerPeriode = s.amountPerPeriod
                )
            }

        val payload = ExportPayload(
            periode = ExportPeriodInfo(
                jenis = period.fileSlug,
                tanggalMulai = Formatters.formatIsoDate(startDate),
                tanggalSelesai = Formatters.formatIsoDate(endDate)
            ),
            dieksportPada = exportedAt.format(isoDateTimeFormatter),
            ringkasan = ExportSummaryInfo(
                totalPemasukan = summary.totalIncome,
                totalPengeluaran = summary.totalExpense,
                selisihNet = summary.net
            ),
            transaksi = transactionItems,
            tabunganAktif = activeSavingsItems
        )

        val fileName = buildFileName(period, startDate)
        val jsonString = jsonFormatter.encodeToString(payload)
        return BuiltExport(fileName = fileName, payload = payload, jsonString = jsonString)
    }
}
