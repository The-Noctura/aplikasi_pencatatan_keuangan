package com.noctura.keuangan.ui.savings

import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedPopupEntry
import com.noctura.keuangan.ui.components.AnimatedRupiahText
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.CircularProgressRing
import com.noctura.keuangan.ui.components.ConfirmationPopup
import com.noctura.keuangan.ui.components.EmptyStateCard
import com.noctura.keuangan.ui.components.ErrorPopup
import com.noctura.keuangan.ui.components.GoalCelebrationBurst
import com.noctura.keuangan.ui.components.TransactionRowCard
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary
import com.noctura.keuangan.ui.theme.TransferText

@Composable
fun SavingsDetailScreen(
    savingsId: Long,
    viewModel: SavingsViewModel,
    onBack: () -> Unit,
    onOpenTransaction: (rootId: Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.items.firstOrNull { it.savings.id == savingsId }
    val savingsTx = state.latestTransactions.filter { it.savingsId == savingsId }

    var celebrationKey by remember(savingsId) { mutableIntStateOf(0) }
    var previousStatus by remember(savingsId) { mutableStateOf<SavingsStatus?>(null) }
    val currentStatus = item?.savings?.status
    LaunchedEffect(currentStatus) {
        if (previousStatus == SavingsStatus.ACTIVE && currentStatus == SavingsStatus.COMPLETED) {
            celebrationKey += 1
        }
        if (currentStatus != null) {
            previousStatus = currentStatus
        }
    }

    LaunchedEffect(state.deletedNavigateBack) {
        if (state.deletedNavigateBack && state.confirmationMessage == null) {
            viewModel.consumeDeletedNavigateBack()
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top bar (Edit & Delete are less frequent / risky actions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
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
                text = "Detail Tabungan",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            if (item != null) {
                IconButton(
                    onClick = { viewModel.openEditDialog(savingsId) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = "Edit tabungan",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = { viewModel.openDeleteDialog(savingsId) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = "Hapus tabungan",
                        tint = ExpenseText
                    )
                }
            }
        }

        if (item == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                EmptyStateCard(
                    title = "Tabungan tidak tersedia",
                    description = "Tabungan ini sudah dihapus atau tidak ditemukan."
                )
            }
        } else {
            val isCompleted = item.savings.status == SavingsStatus.COMPLETED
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
                        color = if (isCompleted) CardGreen else CardBlue,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.savings.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                    AnimatedRupiahText(
                                        amount = item.displayFilled,
                                        formatter = { filled ->
                                            "${Formatters.formatRupiah(filled)} / ${Formatters.formatRupiah(item.savings.target)}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isCompleted) {
                                            "Selesai · Terkunci 100%"
                                        } else {
                                            "Sisa target: ${Formatters.formatRupiah(item.remainingToTarget)}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isCompleted) IncomeText else TextSecondary
                                    )
                                }
                                CircularProgressRing(
                                    progress = item.progress,
                                    color = if (isCompleted) IncomeText else DarkSurface,
                                    trackColor = Color.White.copy(alpha = 0.7f),
                                    size = 76.dp,
                                    strokeWidth = 8.dp
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CardPurple,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Rencana setor: ${Formatters.formatRupiah(item.savings.amountPerPeriod)} / ${Formatters.periodUnit(item.savings.period)} (${Formatters.periodLabel(item.savings.period)})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isCompleted) {
                                            "Target tercapai! Tabungan sudah dikunci dan tercatat sebagai pengeluaran."
                                        } else {
                                            "Estimasi waktu tersisa: ${item.estimatedPeriodsRemaining} ${Formatters.periodUnit(item.savings.period)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCompleted) IncomeText else TransferText
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Riwayat Tabungan",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (savingsTx.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Belum ada transaksi",
                            description = "Tekan \"Setor\" di bawah untuk mulai memindahkan dana dari Saldo Utama ke tabungan ini."
                        )
                    }
                } else {
                    items(
                        items = savingsTx,
                        key = { it.id }
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            category = tx.categoryId?.let { state.categoriesById[it] },
                            savingsMap = state.allSavingsById,
                            showDate = true,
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

            // Bottom thumb-zone actions (Setor / Tarik for ACTIVE only)
            if (!isCompleted) {
                val depositInteraction = remember { MutableInteractionSource() }
                val withdrawInteraction = remember { MutableInteractionSource() }
                Surface(color = BgPage, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.openDepositDialog(savingsId) },
                            interactionSource = depositInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .pressScale(depositInteraction),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentButton,
                                contentColor = TextPrimary
                            )
                        ) {
                            Text("Setor", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { viewModel.openWithdrawDialog(savingsId) },
                            interactionSource = withdrawInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .pressScale(withdrawInteraction),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurface,
                                contentColor = BgPage
                            )
                        ) {
                            Text(
                                text = "Tarik",
                                style = MaterialTheme.typography.labelLarge,
                                color = BgPage
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = CardGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = "Terkunci",
                            tint = IncomeText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Tabungan terkunci (100% tercapai) — tidak ada setor atau tarik.",
                            style = MaterialTheme.typography.labelLarge,
                            color = IncomeText
                        )
                    }
                }
            }
        }
    }

    // Edit Dialog
    state.editingSavings?.let { editing ->
        SavingsFormDialog(
            editingItem = editing,
            errorMessage = state.formError,
            onClearError = viewModel::clearFormError,
            onDismiss = viewModel::dismissDialogs,
            onSave = { name, target, period, amountPerPeriod ->
                viewModel.updateSavings(editing.savings.id, name, target, period, amountPerPeriod)
            }
        )
    }

    // Deposit / Withdraw Dialog
    val mode = state.transferDialogMode
    val target = state.transferTarget
    if (mode != null && target != null) {
        SavingsTransferDialog(
            mode = mode,
            item = target,
            mainBalance = state.mainBalance,
            prefillAmount = state.prefillTransferAmount,
            errorMessage = state.formError,
            onConsumePrefill = viewModel::consumePrefillTransferAmount,
            onClearError = viewModel::clearFormError,
            onDismiss = viewModel::dismissDialogs,
            onSubmit = { amount, occurredAt ->
                if (mode == TransferMode.DEPOSIT) {
                    viewModel.deposit(target.savings.id, amount, occurredAt)
                } else {
                    viewModel.withdraw(target.savings.id, amount, occurredAt)
                }
            }
        )
    }

    // Delete confirmation dialog (spec section 4)
    state.deletingSavings?.let { deleting ->
        val isCompleted = deleting.savings.status == SavingsStatus.COMPLETED
        val message = when {
            isCompleted ->
                "Tabungan selesai \"${deleting.savings.name}\" akan dihapus. Tidak ada dana yang dikembalikan ke Saldo Utama. Riwayat transaksi tetap tersimpan."
            deleting.rawBalance > 0L ->
                "Tabungan \"${deleting.savings.name}\" akan dihapus. Isi tabungan sebesar ${Formatters.formatRupiah(deleting.rawBalance)} akan otomatis dikembalikan ke Saldo Utama. Riwayat transaksi tetap tersimpan."
            else ->
                "Tabungan \"${deleting.savings.name}\" akan dihapus. Saat ini isinya Rp 0 sehingga tidak ada pengembalian dana."
        }
        Dialog(onDismissRequest = viewModel::dismissDialogs) {
            AnimatedPopupEntry {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = BgPage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Hapus Tabungan?", style = MaterialTheme.typography.titleLarge, color = ExpenseText)
                        Text(message, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = viewModel::dismissDialogs,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Batal", color = TextSecondary)
                            }
                            Button(
                                onClick = { viewModel.deleteSavings(deleting.savings.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ExpenseText,
                                    contentColor = BgPage
                                )
                            ) {
                                Text("Hapus")
                            }
                        }
                    }
                }
            }
        }
    }

    // Error popup (including exact remaining amount when deposit exceeds remaining target)
    state.errorPopupMessage?.let { err ->
        val exact = state.errorPopupExactRemaining
        ErrorPopup(
            title = "Setoran Melebihi Target",
            message = err,
            actionLabel = exact?.let { "Pakai ${Formatters.formatRupiah(it)}" },
            onAction = exact?.let { amount -> { viewModel.applyExactRemainingAmount(amount) } },
            onDismiss = viewModel::dismissErrorPopup
        )
    }

    state.confirmationMessage?.let { msg ->
        ConfirmationPopup(
            title = "Berhasil",
            message = msg,
            onDismiss = {
                viewModel.dismissConfirmation()
                if (state.deletedNavigateBack) {
                    viewModel.consumeDeletedNavigateBack()
                    onBack()
                }
            }
        )
    }

    // One-shot brief celebration burst when savings hits 100%
    GoalCelebrationBurst(triggerKey = celebrationKey)
    }
}
