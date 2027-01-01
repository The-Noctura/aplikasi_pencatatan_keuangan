package com.noctura.keuangan.ui.savings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noctura.keuangan.data.local.SavingsPeriod
import com.noctura.keuangan.data.local.SavingsStatus
import com.noctura.keuangan.domain.FinanceRules
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedPopupEntry
import com.noctura.keuangan.ui.components.MoneyTextField
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CardGreen
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary

@Composable
fun SavingsFormDialog(
    editingItem: SavingsCardItem? = null,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, target: Long?, period: SavingsPeriod, amountPerPeriod: Long?) -> Unit
) {
    val isEdit = editingItem != null
    val isCompleted = editingItem?.savings?.status == SavingsStatus.COMPLETED
    val currentFilled = editingItem?.displayFilled ?: 0L

    var name by remember(editingItem) { mutableStateOf(editingItem?.savings?.name.orEmpty()) }
    var rawTarget by remember(editingItem) {
        mutableStateOf(editingItem?.savings?.target?.toString().orEmpty())
    }
    var selectedPeriod by remember(editingItem) {
        mutableStateOf(editingItem?.savings?.period ?: SavingsPeriod.MONTHLY)
    }
    var rawAmountPerPeriod by remember(editingItem) {
        mutableStateOf(editingItem?.savings?.amountPerPeriod?.toString().orEmpty())
    }

    val parsedTarget = Formatters.parseAmountInput(rawTarget)
    val parsedPerPeriod = Formatters.parseAmountInput(rawAmountPerPeriod)
    val estimatedPeriods = if (parsedTarget != null && parsedPerPeriod != null && parsedPerPeriod > 0L) {
        FinanceRules.calculateEstimatedPeriodsRemaining(
            target = parsedTarget,
            currentFilled = if (isEdit) currentFilled else 0L,
            amountPerPeriod = parsedPerPeriod
        )
    } else {
        null
    }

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
                    text = if (isEdit) "Edit Tabungan" else "Tambah Tabungan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nama tabungan (wajib)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            onClearError()
                        },
                        singleLine = true,
                        placeholder = { Text("Contoh: Laptop baru") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkSurface,
                            unfocusedBorderColor = BorderSoft
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                MoneyTextField(
                    label = "Target tabungan (wajib)",
                    rawDigits = rawTarget,
                    onRawDigitsChange = {
                        rawTarget = it
                        onClearError()
                    },
                    enabled = !isCompleted,
                    placeholder = "Contoh: 5.000.000",
                    helperText = when {
                        isCompleted -> "Tabungan selesai — target tidak dapat diubah."
                        isEdit -> "Minimal sebesar isi saat ini (${Formatters.formatRupiah(currentFilled)})."
                        else -> null
                    }
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Jangka waktu setor (rencana)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SavingsPeriod.entries.forEach { period ->
                            val isSelected = selectedPeriod == period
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
                                    .clickable {
                                        selectedPeriod = period
                                        onClearError()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = Formatters.periodLabel(period),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                MoneyTextField(
                    label = "Jumlah setor per ${Formatters.periodUnit(selectedPeriod)} (rencana)",
                    rawDigits = rawAmountPerPeriod,
                    onRawDigitsChange = {
                        rawAmountPerPeriod = it
                        onClearError()
                    },
                    placeholder = "Contoh: 250.000",
                    helperText = "Hanya rencana/acuan, tidak memotong Saldo Utama secara otomatis."
                )

                // Live estimation box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Estimasi waktu tercapai",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = when {
                                isCompleted -> "Target sudah tercapai (100%)"
                                estimatedPeriods == null -> "Isi target dan rencana setor untuk melihat estimasi"
                                estimatedPeriods == 0L -> "Langsung selesai (target = isi saat ini)"
                                else -> "$estimatedPeriods ${Formatters.periodUnit(selectedPeriod)}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }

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
                            onSave(name, parsedTarget, selectedPeriod, parsedPerPeriod)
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
