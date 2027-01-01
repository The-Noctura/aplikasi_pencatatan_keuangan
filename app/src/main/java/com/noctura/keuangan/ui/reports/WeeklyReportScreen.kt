package com.noctura.keuangan.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.theme.BgPage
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
                    amount = "+ ${Formatters.formatRupiah(state.summary.totalIncome)}",
                    backgroundColor = CardGreen,
                    amountColor = IncomeText,
                    modifier = Modifier.weight(1f)
                )
                SummaryMiniCard(
                    label = "Pengeluaran",
                    amount = "− ${Formatters.formatRupiah(state.summary.totalExpense)}",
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
                    Text(
                        text = (if (net >= 0) "+" else "−") + " " + Formatters.formatRupiah(kotlin.math.abs(net)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (net >= 0) IncomeText else ExpenseText
                    )
                }
            }
        }

        item {
            Text(
                text = "Rekap per Hari (Ketuk untuk detail)",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(
            items = state.days,
            key = { it.date.toString() }
        ) { day ->
            val net = day.summary.net
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BgPage,
                border = BorderStroke(1.dp, BorderSoft),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenDaily(day.date) }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Formatters.formatDateFull(day.date),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = (if (net >= 0) "+" else "−") + " " + Formatters.formatRupiah(kotlin.math.abs(net)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (net >= 0) IncomeText else ExpenseText
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Masuk: + ${Formatters.formatRupiah(day.summary.totalIncome)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IncomeText
                        )
                        Text(
                            text = "Keluar: − ${Formatters.formatRupiah(day.summary.totalExpense)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ExpenseText
                        )
                    }
                }
            }
        }
    }
}
