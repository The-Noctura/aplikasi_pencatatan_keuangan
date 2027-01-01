package com.noctura.keuangan.ui.savings

import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noctura.keuangan.R
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedRupiahText
import com.noctura.keuangan.ui.components.AppMotion
import com.noctura.keuangan.ui.components.CircularProgressRing
import com.noctura.keuangan.ui.components.ConfirmationPopup
import com.noctura.keuangan.ui.components.EmptyStateCard
import com.noctura.keuangan.ui.components.pressScale
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardCream
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.CardPurple
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary
import com.noctura.keuangan.ui.theme.TransferText

private val savingsCardColors = listOf(CardBlue, CardPurple, CardGreen, CardCream)

@Composable
fun SavingsListScreen(
    viewModel: SavingsViewModel,
    onOpenDetail: (savingsId: Long) -> Unit,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tabungan",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Saldo Utama tersedia: ${Formatters.formatRupiah(state.mainBalance)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (state.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Belum ada tabungan",
                        description = "Tekan \"Tambah Tabungan\" di bawah untuk membuat target tabungan pertamamu.",
                        backgroundColor = CardPurple
                    )
                }
            } else {
                itemsIndexed(
                    items = state.items,
                    key = { _, item -> item.savings.id }
                ) { index, item ->
                    val cardColor = savingsCardColors[index % savingsCardColors.size]
                    val isCompleted = item.savings.status == SavingsStatus.COMPLETED
                    val ringColor = if (isCompleted) IncomeText else DarkSurface

                    val cardInteraction = remember(item.savings.id) { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(AppMotion.LIST_FADE_IN_MS),
                                placementSpec = tween(AppMotion.LIST_PLACEMENT_MS),
                                fadeOutSpec = tween(AppMotion.LIST_FADE_OUT_MS)
                            )
                            .pressScale(cardInteraction, pressedScale = 0.975f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = LocalIndication.current
                            ) { onOpenDetail(item.savings.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.savings.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCompleted) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_lock),
                                            contentDescription = "Terkunci",
                                            tint = IncomeText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                AnimatedRupiahText(
                                    amount = item.displayFilled,
                                    formatter = { filled ->
                                        "${Formatters.formatRupiah(filled)} / ${Formatters.formatRupiah(item.savings.target)}"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )

                                Text(
                                    text = "Rencana: ${Formatters.formatRupiah(item.savings.amountPerPeriod)} / ${Formatters.periodUnit(item.savings.period)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = if (isCompleted) {
                                        "Selesai (100% · Terkunci)"
                                    } else {
                                        "Estimasi sisa: ${item.estimatedPeriodsRemaining} ${Formatters.periodUnit(item.savings.period)}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isCompleted) IncomeText else TransferText
                                )
                            }

                            CircularProgressRing(
                                progress = item.progress,
                                color = ringColor,
                                trackColor = Color.White.copy(alpha = 0.7f),
                                size = 68.dp,
                                strokeWidth = 7.dp
                            )
                        }
                    }
                }
            }
        }

        // Thumb-zone create button above floating pill bar
        val createInteraction = remember { MutableInteractionSource() }
        Surface(color = BgPage, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = viewModel::openCreateDialog,
                interactionSource = createInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 8.dp
                    )
                    .heightIn(min = 52.dp)
                    .pressScale(createInteraction),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentButton,
                    contentColor = TextPrimary
                )
            ) {
                Text("+ Tambah Tabungan", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (state.showCreateDialog) {
        SavingsFormDialog(
            editingItem = null,
            errorMessage = state.formError,
            onClearError = viewModel::clearFormError,
            onDismiss = viewModel::dismissDialogs,
            onSave = viewModel::createSavings
        )
    }

    state.confirmationMessage?.let { msg ->
        ConfirmationPopup(
            title = "Berhasil",
            message = msg,
            onDismiss = viewModel::dismissConfirmation
        )
    }
}
