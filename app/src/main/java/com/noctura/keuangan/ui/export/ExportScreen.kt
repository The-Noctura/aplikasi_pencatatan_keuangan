package com.noctura.keuangan.ui.export

import android.app.DatePickerDialog
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.data.export.ExportFileSaver
import com.noctura.keuangan.data.export.ExportPeriod
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.ConfirmationPopup
import com.noctura.keuangan.ui.components.ErrorPopup
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary
import java.time.LocalDate

@Composable
fun ExportScreen(
    viewModel: ExportViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Kembali",
                    tint = TextPrimary
                )
            }
            Text(
                text = "Pengaturan & Export",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Export Data JSON",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "File JSON berisi nama field deskriptif untuk backup data atau analisis keuangan dengan AI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Period type selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pilih periode export",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportPeriod.entries.forEach { period ->
                            val isSelected = state.selectedPeriod == period
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) CardBlue else BgPage,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) DarkSurface else BorderSoft
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.selectPeriod(period) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = period.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Date / Week / Month picker card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CardPurple,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (state.selectedPeriod) {
                        ExportPeriod.HARIAN -> {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Tanggal yang diexport",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, BorderSoft),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = BgPage,
                                        contentColor = TextPrimary
                                    )
                                ) {
                                    Text(
                                        text = Formatters.formatDateFull(state.selectedDate),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                        ExportPeriod.MINGGUAN -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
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
                                        text = "Minggu (Senin – Minggu)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${Formatters.formatDateShort(state.startDate)} – ${Formatters.formatDateShort(state.endDate)}",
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
                        ExportPeriod.BULANAN -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = viewModel::previousMonth,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_chevron_left),
                                        contentDescription = "Bulan sebelumnya",
                                        tint = TextPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Bulan & Tahun",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = Formatters.formatMonthYear(
                                            state.selectedYearMonth.year,
                                            state.selectedYearMonth.monthValue
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::nextMonth,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_chevron_right),
                                        contentDescription = "Bulan berikutnya",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Export summary preview
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = CardGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ringkasan yang akan diexport",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        PreviewRow("Nama file", state.previewFileName)
                        PreviewRow("Transaksi", "${state.previewTransactionCount} entri")
                        PreviewRow(
                            "Pemasukan",
                            "+ ${Formatters.formatRupiah(state.previewSummary.totalIncome)}",
                            valueColor = IncomeText
                        )
                        PreviewRow(
                            "Pengeluaran",
                            "− ${Formatters.formatRupiah(state.previewSummary.totalExpense)}",
                            valueColor = ExpenseText
                        )
                        val net = state.previewSummary.net
                        PreviewRow(
                            "Selisih (Net)",
                            (if (net >= 0) "+" else "−") + " " + Formatters.formatRupiah(kotlin.math.abs(net)),
                            valueColor = if (net >= 0) IncomeText else ExpenseText
                        )
                        PreviewRow("Tabungan aktif", "${state.activeSavingsCount} tabungan")
                    }
                }
            }

            // Share last exported file button
            if (state.lastShareUri != null && state.lastFileName != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            val shareIntent = ExportFileSaver.createShareIntent(
                                state.lastShareUri!!,
                                state.lastFileName!!
                            )
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Bagikan ${state.lastFileName}")
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, DarkSurface),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BgPage,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = "Bagikan JSON",
                            modifier = Modifier.size(18.dp),
                            tint = TextPrimary
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Bagikan ${state.lastFileName}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Bottom Export button
        val exportInteraction = remember { MutableInteractionSource() }
        Surface(color = BgPage, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.exportJson(context) },
                enabled = !state.isExporting,
                interactionSource = exportInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(min = 52.dp)
                    .pressScale(exportInteraction),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentButton,
                    contentColor = TextPrimary
                )
            ) {
                Text(
                    text = if (state.isExporting) "Membuat file JSON..." else "Export Data",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    state.confirmationMessage?.let { msg ->
        ConfirmationPopup(
            title = "Export Berhasil",
            message = msg,
            onDismiss = viewModel::dismissConfirmation
        )
    }

    state.errorMessage?.let { err ->
        ErrorPopup(
            title = "Export Gagal",
            message = err,
            onDismiss = viewModel::dismissError
        )
    }
}

@Composable
private fun PreviewRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
