package com.noctura.keuangan.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedRupiahText
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.ConfirmationPopup
import com.noctura.keuangan.ui.components.EmptyStateCard
import com.noctura.keuangan.ui.components.TransactionRowCard
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenTransaction: (rootId: Long) -> Unit,
    onOpenExport: () -> Unit,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with Export shortcut (less-frequent action at top per docs/design.md)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Keuangan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Saldo persisten berjalan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenExport,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderSoft),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = BgPage,
                                contentColor = TextPrimary
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_export),
                                contentDescription = "Export JSON",
                                modifier = Modifier.size(18.dp),
                                tint = TextPrimary
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Export", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Main balance card (outer radius 24 = inner 16 + padding 8)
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
                            Text(
                                text = "Saldo Utama",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            AnimatedRupiahText(
                                amount = state.mainBalance,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CardPurple,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total di Tabungan Aktif",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    AnimatedRupiahText(
                                        amount = state.totalActiveSavings,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Transaksi Terbaru",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (state.recentTransactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Belum ada transaksi",
                            description = "Mulai dengan menekan tombol \"Tambah Saldo\" di bawah untuk mencatat pemasukan pertamamu.",
                            backgroundColor = CardGreen
                        )
                    }
                } else {
                    items(
                        items = state.recentTransactions,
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

            // Primary actions placed comfortably in the thumb zone above the floating bottom bar
            Surface(
                color = BgPage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = contentPadding.calculateBottomPadding() + 8.dp
                        ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val addIncomeInteraction = remember { MutableInteractionSource() }
                    val addExpenseInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = viewModel::openAddIncome,
                        interactionSource = addIncomeInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .pressScale(addIncomeInteraction),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentButton,
                            contentColor = TextPrimary
                        )
                    ) {
                        Text(
                            text = "+ Tambah Saldo",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = viewModel::openAddExpense,
                        interactionSource = addExpenseInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .pressScale(addExpenseInteraction),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = BgPage
                        )
                    ) {
                        Text(
                            text = "− Pengeluaran",
                            style = MaterialTheme.typography.labelLarge,
                            color = BgPage,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (state.showAddIncomeDialog) {
        AddIncomeDialog(
            categories = state.incomeCategories,
            newlyCreatedCategoryId = state.newlyCreatedIncomeCategoryId,
            errorMessage = state.dialogError,
            onClearError = viewModel::clearDialogError,
            onConsumeNewCategory = { viewModel.consumeNewlyCreatedCategory(com.noctura.keuangan.data.local.CategoryKind.INCOME) },
            onCreateCategory = viewModel::createCategory,
            onDismiss = viewModel::dismissDialogs,
            onSave = viewModel::saveIncome
        )
    }

    if (state.showAddExpenseDialog) {
        AddExpenseDialog(
            categories = state.expenseCategories,
            mainBalance = state.mainBalance,
            activeSavings = state.activeSavings,
            savingsBalances = state.savingsBalances,
            newlyCreatedCategoryId = state.newlyCreatedExpenseCategoryId,
            errorMessage = state.dialogError,
            onClearError = viewModel::clearDialogError,
            onConsumeNewCategory = { viewModel.consumeNewlyCreatedCategory(com.noctura.keuangan.data.local.CategoryKind.EXPENSE) },
            onCreateCategory = viewModel::createCategory,
            onDismiss = viewModel::dismissDialogs,
            onSave = viewModel::saveExpense
        )
    }

    state.confirmationMessage?.let { msg ->
        ConfirmationPopup(
            title = "Berhasil Disimpan",
            message = msg,
            onDismiss = viewModel::dismissConfirmation
        )
    }
}
