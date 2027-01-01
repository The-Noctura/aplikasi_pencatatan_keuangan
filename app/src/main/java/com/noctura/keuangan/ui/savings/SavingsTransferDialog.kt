package com.noctura.keuangan.ui.savings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedPopupEntry
import com.noctura.keuangan.ui.components.DateTimePickerField
import com.noctura.keuangan.ui.components.MoneyTextField
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary

@Composable
fun SavingsTransferDialog(
    mode: TransferMode,
    item: SavingsCardItem,
    mainBalance: Long,
    prefillAmount: Long?,
    errorMessage: String?,
    onConsumePrefill: () -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long?, occurredAt: Long) -> Unit
) {
    var rawAmount by remember(item.savings.id, mode) { mutableStateOf("") }
    var occurredAt by remember(item.savings.id, mode) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(prefillAmount) {
        if (prefillAmount != null) {
            rawAmount = prefillAmount.toString()
            onConsumePrefill()
        }
    }

    val isDeposit = mode == TransferMode.DEPOSIT

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedPopupEntry {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = BgPage,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isDeposit) "Setor ke Tabungan" else "Tarik dari Tabungan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBlue,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.savings.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (isDeposit) {
                            Text(
                                text = "Saldo Utama tersedia: ${Formatters.formatRupiah(mainBalance)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = "Sisa target: ${Formatters.formatRupiah(item.remainingToTarget)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        } else {
                            Text(
                                text = "Isi tabungan tersedia: ${Formatters.formatRupiah(item.rawBalance)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Dana yang ditarik kembali ke Saldo Utama dan tidak membuat tabungan selesai.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                MoneyTextField(
                    label = if (isDeposit) "Nominal setor (wajib)" else "Nominal tarik (wajib)",
                    rawDigits = rawAmount,
                    onRawDigitsChange = {
                        rawAmount = it
                        onClearError()
                    },
                    placeholder = "Contoh: 100.000",
                    helperText = if (isDeposit) {
                        "Nominal bebas (tidak harus sama dengan rencana setor)."
                    } else null
                )

                DateTimePickerField(
                    label = "Tanggal & jam",
                    epochMillis = occurredAt,
                    onDateTimeChange = { occurredAt = it }
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ExpenseText
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Batal", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            onSubmit(Formatters.parseAmountInput(rawAmount), occurredAt)
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentButton,
                            contentColor = TextPrimary
                        )
                    ) {
                        Text("Simpan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        }
    }
}
