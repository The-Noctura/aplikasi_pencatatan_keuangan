package com.noctura.keuangan.ui.reports

import android.app.DatePickerDialog
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedRupiahText
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.EmptyStateCard
import com.noctura.keuangan.ui.components.TransactionRowCard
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
fun DailyReportScreen(
    viewModel: DailyReportViewModel,
    onOpenTransaction: (rootId: Long) -> Unit,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
                text = "Catatan Harian",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // Date navigation bar (prev / picker / next)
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
                        onClick = viewModel::previousDay,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Hari sebelumnya",
                            tint = TextPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, monthZeroBased, day ->
                                    viewModel.setDate(LocalDate.of(year, monthZeroBased + 1, day))
                                },
                                state.selectedDate.year,
                                state.selectedDate.monthValue - 1,
                                state.selectedDate.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSoft),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BgPage,
                            contentColor = TextPrimary
                        )
                    ) {
                        Text(
                            text = Formatters.formatDateFull(state.selectedDate),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    IconButton(
                        onClick = viewModel::nextDay,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "Hari berikutnya",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Summary cards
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
                            text = "Selisih (Net)",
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
            Text(
                text = "Daftar Transaksi (${state.transactions.size})",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Tidak ada transaksi pada tanggal ini",
                    description = "Pilih tanggal lain atau tambahkan pemasukan/pengeluaran dari halaman Beranda."
                )
            }
        } else {
            items(
                items = state.transactions,
                key = { it.id }
            ) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    category = tx.categoryId?.let { state.categoriesById[it] },
                    savingsMap = state.savingsById,
                    showDate = false,
                    onClick = { onOpenTransaction(tx.rootId) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(AppMotion.LIST_FADE_IN_MS),
                        placementSpec = tween(AppMotion.LIST_PLACEMENT_MS),
                        fadeOutSpec = tween(AppMotion.LIST_FADE_OUT_MS)
                    )
                )
            }
        }
    }
}

@Composable
internal fun SummaryMiniCard(
    label: String,
    amountValue: Long,
    formatter: (Long) -> String,
    backgroundColor: androidx.compose.ui.graphics.Color,
    amountColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            AnimatedRupiahText(
                amount = amountValue,
                formatter = formatter,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}
