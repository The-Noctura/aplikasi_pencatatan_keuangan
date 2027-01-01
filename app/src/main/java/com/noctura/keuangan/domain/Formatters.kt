package com.noctura.keuangan.domain

import com.noctura.keuangan.data.local.SavingsPeriod
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val localeId: Locale = Locale.forLanguageTag("id-ID")
    private val numberFormat: NumberFormat
        get() = NumberFormat.getNumberInstance(localeId).apply {
            maximumFractionDigits = 0
            isGroupingUsed = true
        }

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeId)
    private val dateShortFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", localeId)
    private val dateFullFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", localeId)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", localeId)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", localeId)
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val isoYearMonthFormatter = DateTimeFormatter.ofPattern("yyyy-MM", localeId)

    fun formatRupiah(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val formatted = numberFormat.format(abs)
        return if (amount < 0) "-Rp $formatted" else "Rp $formatted"
    }

    fun formatNumberInput(digits: String): String {
        val cleaned = digits.filter { it.isDigit() }.trimStart('0')
        if (cleaned.isEmpty()) return ""
        val parsed = cleaned.toLongOrNull() ?: return ""
        return numberFormat.format(parsed)
    }

    fun parseAmountInput(input: String): Long? {
        val cleaned = input.filter { it.isDigit() }
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()
    }

    fun formatTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalTime().format(timeFormatter)
    }

    fun formatDateShort(date: LocalDate): String = date.format(dateShortFormatter)

    fun formatDateFull(date: LocalDate): String = date.format(dateFullFormatter)

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)
            .format(dateTimeFormatter)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        return LocalDate.of(year, month, 1).format(monthYearFormatter)
    }

    fun formatIsoDate(date: LocalDate): String = date.format(isoDateFormatter)

    fun formatIsoYearMonth(year: Int, month: Int): String {
        return LocalDate.of(year, month, 1).format(isoYearMonthFormatter)
    }

    fun periodLabel(period: SavingsPeriod): String = when (period) {
        SavingsPeriod.DAILY -> "Harian"
        SavingsPeriod.WEEKLY -> "Mingguan"
        SavingsPeriod.MONTHLY -> "Bulanan"
    }

    fun periodUnit(period: SavingsPeriod): String = when (period) {
        SavingsPeriod.DAILY -> "hari"
        SavingsPeriod.WEEKLY -> "minggu"
        SavingsPeriod.MONTHLY -> "bulan"
    }
}
