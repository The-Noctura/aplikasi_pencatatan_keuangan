package com.noctura.keuangan.ui.home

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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.MoneySource
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedPopupEntry
import com.noctura.keuangan.ui.components.CategorySelector
import com.noctura.keuangan.ui.components.DateTimePickerField
import com.noctura.keuangan.ui.components.MoneyTextField
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BgSoftOuter
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary

@Composable
fun AddExpenseDialog(
    categories: List<CategoryEntity>,
    mainBalance: Long,
    activeSavings: List<SavingsEntity>,
    savingsBalances: Map<Long, Long>,
    newlyCreatedCategoryId: Long?,
    errorMessage: String?,
    onClearError: () -> Unit,
    onConsumeNewCategory: () -> Unit,
    onCreateCategory: (name: String, color: Long, kind: CategoryKind) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        note: String,
        amount: Long?,
        categoryId: Long?,
        source: MoneySource,
        savingsId: Long?,
        occurredAt: Long
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var rawAmount by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var selectedSource by remember { mutableStateOf(MoneySource.MAIN) }
    var selectedSavingsId by remember { mutableStateOf(activeSavings.firstOrNull()?.id) }
    var showSavingsDropdown by remember { mutableStateOf(false) }
    var occurredAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(categories) {
        if (selectedCategoryId == null && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }
    LaunchedEffect(activeSavings) {
        if (selectedSavingsId == null && activeSavings.isNotEmpty()) {
            selectedSavingsId = activeSavings.first().id
        }
    }
    LaunchedEffect(newlyCreatedCategoryId) {
        if (newlyCreatedCategoryId != null) {
            selectedCategoryId = newlyCreatedCategoryId
            onConsumeNewCategory()
        }
    }

    val selectedSavings = activeSavings.firstOrNull { it.id == selectedSavingsId }
    val selectedSavingsBalance = selectedSavings?.let { savingsBalances[it.id] ?: 0L } ?: 0L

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
                    text = "Tambah Pengeluaran",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nama barang / keperluan (wajib)",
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
                        placeholder = { Text("Contoh: Makan siang") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkSurface,
                            unfocusedBorderColor = BorderSoft
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Keterangan (opsional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        maxLines = 3,
                        placeholder = { Text("Contoh: Beli di warung depan / catatan tambahan") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkSurface,
                            unfocusedBorderColor = BorderSoft
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                MoneyTextField(
                    label = "Nominal (wajib)",
                    rawDigits = rawAmount,
                    onRawDigitsChange = {
                        rawAmount = it
                        onClearError()
                    },
                    placeholder = "Contoh: 25.000",
                    helperText = if (selectedSource == MoneySource.MAIN) {
                        "Saldo Utama tersedia: ${Formatters.formatRupiah(mainBalance)}"
                    } else if (selectedSavings != null) {
                        "Isi \"${selectedSavings.name}\": ${Formatters.formatRupiah(selectedSavingsBalance)}"
                    } else {
                        "Belum ada tabungan aktif."
                    }
                )

                CategorySelector(
                    label = "Kategori pengeluaran (wajib)",
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    kind = CategoryKind.EXPENSE,
                    onSelectCategory = {
                        selectedCategoryId = it
                        onClearError()
                    },
                    onCreateCategory = onCreateCategory
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Sumber saldo (wajib)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            MoneySource.MAIN to "Saldo Utama",
                            MoneySource.SAVINGS to "Tabungan"
                        ).forEach { (source, label) ->
                            val isSelected = selectedSource == source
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
                                        selectedSource = source
                                        onClearError()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (selectedSource == MoneySource.SAVINGS) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (activeSavings.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = BgSoftOuter,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada tabungan aktif. Buat tabungan dulu di menu Tabungan atau pilih Saldo Utama.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showSavingsDropdown = true },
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedSavings?.let {
                                                "${it.name} (${Formatters.formatRupiah(selectedSavingsBalance)})"
                                            } ?: "Pilih tabungan aktif",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Pilih",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSavingsDropdown,
                                    onDismissRequest = { showSavingsDropdown = false }
                                ) {
                                    activeSavings.forEach { savings ->
                                        val balance = savingsBalances[savings.id] ?: 0L
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = savings.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "Isi: ${Formatters.formatRupiah(balance)}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TextSecondary
                                                    )
                                                }
                                            },
                                            onClick = {
                                                selectedSavingsId = savings.id
                                                showSavingsDropdown = false
                                                onClearError()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
                            onSave(
                                name,
                                note,
                                Formatters.parseAmountInput(rawAmount),
                                selectedCategoryId,
                                selectedSource,
                                if (selectedSource == MoneySource.SAVINGS) selectedSavingsId else null,
                                occurredAt
                            )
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
