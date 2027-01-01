package com.noctura.keuangan.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedRupiahText
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BgSoftOuter
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardCream
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val idLocale: Locale = Locale.forLanguageTag("id-ID")
private val dayNameFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", idLocale)
private val dayMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", idLocale)

private fun formatCompactSigned(amount: Long, showPlusForPositive: Boolean = true): String {
    if (amount == 0L) return "0"
    val abs = kotlin.math.abs(amount)
    val digits = String.format(idLocale, "%,d", abs).replace(',', '.')
    return when {
        amount < 0L -> "−$digits"
        showPlusForPositive -> "+$digits"
        else -> digits
    }
}

@Composable
fun WeeklyReportScreen(
    viewModel: WeeklyReportViewModel,
    onOpenDaily: (LocalDate) -> Unit,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Catatan Mingguan",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // Week navigation bar (Monday - Sunday)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = viewModel::previousWeek,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Minggu sebelumnya",
                            tint = TextPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Senin – Minggu",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${Formatters.formatDateShort(state.weekStart)} – ${Formatters.formatDateShort(state.weekEnd)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                    IconButton(
                        onClick = viewModel::nextWeek,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "Minggu berikutnya",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Weekly totals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMiniCard(
                    label = "Pemasukan",
                    amountValue = state.summary.totalIncome,
                    formatter = { "+ ${Formatters.formatRupiah(it)}" },
                    backgroundColor = CardGreen,
                    amountColor = IncomeText,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniCard(
                    label = "Pengeluaran",
                    amountValue = state.summary.totalExpense,
                    formatter = { "− ${Formatters.formatRupiah(it)}" },
                    backgroundColor = CardCream,
                    amountColor = ExpenseText,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardPurple,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Selisih (Net) Mingguan",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Text(
                            text = "Transfer tabungan tidak masuk total",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    val net = state.summary.net
                    AnimatedRupiahText(
                        amount = net,
                        formatter = { value ->
                            (if (value >= 0) "+" else "−") + " " + Formatters.formatRupiah(kotlin.math.abs(value))
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (net >= 0) IncomeText else ExpenseText
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Rekap per Hari",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Nominal dalam Rupiah · Ketuk baris untuk detail",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // Single clean table with thin soft hairline borders
        item {
            val hairlineColor = BorderSoft.copy(alpha = 0.55f)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BgPage,
                border = BorderStroke(0.5.dp, hairlineColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgSoftOuter.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hari",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            modifier = Modifier.weight(1.1f)
                        )
                        Text(
                            text = "Masuk",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Keluar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Net",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    state.days.forEach { day ->
                        HorizontalDivider(thickness = 0.5.dp, color = hairlineColor)
                        val income = day.summary.totalIncome
                        val expense = day.summary.totalExpense
                        val net = day.summary.net
                        val isToday = day.date == LocalDate.now()
                        val rowInteraction = remember(day.date) { MutableInteractionSource() }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .pressScale(rowInteraction, pressedScale = 0.985f)
                                .background(
                                    if (isToday) CardBlue.copy(alpha = 0.35f) else BgPage
                                )
                                .clickable(
                                    interactionSource = rowInteraction,
                                    indication = LocalIndication.current
                                ) { onOpenDaily(day.date) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.1f)) {
                                Text(
                                    text = day.date.format(dayNameFormatter),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 13.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = day.date.format(dayMonthFormatter),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = formatCompactSigned(income),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.5.sp,
                                fontWeight = if (income > 0L) FontWeight.Medium else FontWeight.Normal,
                                color = if (income > 0L) IncomeText else TextSecondary,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (expense == 0L) "0" else formatCompactSigned(-expense),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.5.sp,
                                fontWeight = if (expense > 0L) FontWeight.Medium else FontWeight.Normal,
                                color = if (expense > 0L) ExpenseText else TextSecondary,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatCompactSigned(net),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.5.sp,
                                fontWeight = if (net != 0L) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    net > 0L -> IncomeText
                                    net < 0L -> ExpenseText
                                    else -> TextSecondary
                                },
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
