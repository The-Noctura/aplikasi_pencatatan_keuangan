package com.noctura.keuangan.ui.reports

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.ConfirmationPopup
import com.noctura.keuangan.ui.components.EmptyStateCard
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.AccentButton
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
import com.noctura.keuangan.ui.theme.TransferText

@Composable
fun TransactionDetailScreen(
    viewModel: TransactionDetailViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val latest = state.latest

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top bar (no Delete button anywhere per spec section 5 & Flow 6)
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
                text = "Detail Transaksi",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        if (latest == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyStateCard(
                    title = "Transaksi tidak ditemukan",
                    description = "Data transaksi ini tidak tersedia."
                )
            }
        } else {
            val savingsName = latest.savingsId?.let { state.allSavingsById[it]?.name } ?: "Tabungan"
            val categoryLabel = when (latest.type) {
                TransactionType.INCOME -> latest.categoryId?.let { state.categoriesById[it]?.name } ?: "Pemasukan"
                TransactionType.EXPENSE -> latest.categoryId?.let { state.categoriesById[it]?.name } ?: "Pengeluaran"
                TransactionType.TRANSFER_TO_SAVINGS -> "Transfer · Setor Tabungan $savingsName"
                TransactionType.TRANSFER_FROM_SAVINGS -> "Transfer · Tarik Tabungan $savingsName"
                TransactionType.GOAL_COMPLETED -> "Target Tercapai $savingsName"
            }
            val categoryColor = when (latest.type) {
                TransactionType.INCOME, TransactionType.EXPENSE ->
                    Color(latest.categoryId?.let { state.categoriesById[it]?.color } ?: 0xFF161616)
                TransactionType.TRANSFER_TO_SAVINGS, TransactionType.TRANSFER_FROM_SAVINGS -> TransferText
                TransactionType.GOAL_COMPLETED -> ExpenseText
            }
            val typeLabel = when (latest.type) {
                TransactionType.INCOME -> "Pemasukan"
                TransactionType.EXPENSE -> "Pengeluaran"
                TransactionType.TRANSFER_TO_SAVINGS -> "Transfer (Setor Tabungan)"
                TransactionType.TRANSFER_FROM_SAVINGS -> "Transfer (Tarik Tabungan)"
                TransactionType.GOAL_COMPLETED -> "Pengeluaran Otomatis (Target Tercapai)"
            }
            val sourceLabel = when (latest.source) {
                MoneySource.MAIN -> "Saldo Utama"
                MoneySource.SAVINGS -> "Tabungan ($savingsName)"
            }
            val amountPrefix = when (latest.type) {
                TransactionType.INCOME -> "+"
                TransactionType.EXPENSE, TransactionType.GOAL_COMPLETED -> "−"
                TransactionType.TRANSFER_TO_SAVINGS, TransactionType.TRANSFER_FROM_SAVINGS -> "⇄"
            }
            val amountColor = when (latest.type) {
                TransactionType.INCOME -> IncomeText
                TransactionType.EXPENSE, TransactionType.GOAL_COMPLETED -> ExpenseText
                TransactionType.TRANSFER_TO_SAVINGS, TransactionType.TRANSFER_FROM_SAVINGS -> TransferText
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CardBlue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = latest.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (latest.revision > 0) {
                                    Text(
                                        text = "(revisi)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TransferText
                                    )
                                }
                            }
                            Text(
                                text = "$amountPrefix ${Formatters.formatRupiah(latest.amount)}",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = amountColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            DetailInfoRow("Nama", latest.name)
                            DetailInfoRow("Keterangan", latest.note.ifBlank { "—" })
                            DetailInfoRow("Tipe", typeLabel)
                            DetailInfoRow("Kategori", categoryLabel, valueColor = categoryColor)
                            DetailInfoRow("Sumber Saldo", sourceLabel)
                            DetailInfoRow("Waktu Transaksi", Formatters.formatDateTime(latest.occurredAt))
                            DetailInfoRow("Waktu Dicatat", Formatters.formatDateTime(latest.createdAt))
                        }
                    }
                }

                if (!state.canRevise) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardGreen,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_lock),
                                    contentDescription = "Terkunci",
                                    tint = IncomeText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Transaksi target tercapai (GOAL_COMPLETED) tidak dapat direvisi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                } else if (state.isAmountLocked) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardCream,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nominal terkunci karena transaksi milik tabungan yang sudah selesai atau dihapus. Keterangan dan waktu masih bisa direvisi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardPurple,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Catatan: Transaksi tidak dapat dihapus agar semua perubahan tetap terlacak. Untuk memperbaiki kesalahan, gunakan Edit (revisi) atau tambahkan transaksi penyesuaian.",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                item {
                    Text(
                        text = "Histori Versi (${state.revisions.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(
                    items = state.revisions,
                    key = { it.id }
                ) { rev ->
                    val isNewest = rev.id == latest.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isNewest) CardGreen.copy(alpha = 0.45f) else BgPage,
                        border = BorderStroke(1.dp, BorderSoft),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(AppMotion.LIST_FADE_IN_MS),
                                placementSpec = tween(AppMotion.LIST_PLACEMENT_MS),
                                fadeOutSpec = tween(AppMotion.LIST_FADE_OUT_MS)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (rev.revision == 0) {
                                        "Asli"
                                    } else {
                                        "Revisi #${rev.revision} (revisi)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (rev.revision > 0) TransferText else TextPrimary
                                )
                                if (isNewest) {
                                    Text(
                                        text = "Aktif dihitung",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IncomeText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = "${rev.name} · ${Formatters.formatRupiah(rev.amount)}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            if (rev.note.isNotBlank()) {
                                Text(
                                    text = "Keterangan: ${rev.note}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Waktu transaksi: ${Formatters.formatDateTime(rev.occurredAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "Dicatat: ${Formatters.formatDateTime(rev.createdAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (state.canRevise) {
                val reviseInteraction = remember { MutableInteractionSource() }
                Surface(color = BgPage, modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = viewModel::openReviseDialog,
                        interactionSource = reviseInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .heightIn(min = 52.dp)
                            .pressScale(reviseInteraction),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentButton,
                            contentColor = TextPrimary
                        )
                    ) {
                        Text("Edit (Buat Revisi)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (state.showReviseDialog && latest != null) {
        ReviseTransactionDialog(
            latest = latest,
            categories = state.selectableCategories,
            isAmountLocked = state.isAmountLocked,
            newlyCreatedCategoryId = state.newlyCreatedCategoryId,
            errorMessage = state.dialogError,
            onClearError = viewModel::clearDialogError,
            onConsumeNewCategory = viewModel::consumeNewlyCreatedCategory,
            onCreateCategory = viewModel::createCategory,
            onDismiss = viewModel::dismissReviseDialog,
            onSave = viewModel::saveRevision
        )
    }

    state.confirmationMessage?.let { msg ->
        ConfirmationPopup(
            title = "Revisi Tersimpan",
            message = msg,
            onDismiss = viewModel::dismissConfirmation
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color = TextPrimary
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
