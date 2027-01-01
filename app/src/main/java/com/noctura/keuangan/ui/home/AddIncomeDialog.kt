package com.noctura.keuangan.ui.home

import androidx.compose.foundation.layout.Arrangement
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
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.components.AnimatedPopupEntry
import com.noctura.keuangan.ui.components.CategorySelector
import com.noctura.keuangan.ui.components.DateTimePickerField
import com.noctura.keuangan.ui.components.MoneyTextField
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary

@Composable
fun AddIncomeDialog(
    categories: List<CategoryEntity>,
    newlyCreatedCategoryId: Long?,
    errorMessage: String?,
    onClearError: () -> Unit,
    onConsumeNewCategory: () -> Unit,
    onCreateCategory: (name: String, color: Long, kind: CategoryKind) -> Unit,
    onDismiss: () -> Unit,
    onSave: (amount: Long?, categoryId: Long?, name: String, note: String, occurredAt: Long) -> Unit
) {
    var rawAmount by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var occurredAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(categories) {
        if (selectedCategoryId == null && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }
    LaunchedEffect(newlyCreatedCategoryId) {
        if (newlyCreatedCategoryId != null) {
            selectedCategoryId = newlyCreatedCategoryId
            onConsumeNewCategory()
        }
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
                    text = "Tambah Saldo",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                MoneyTextField(
                    label = "Jumlah (wajib)",
                    rawDigits = rawAmount,
                    onRawDigitsChange = {
                        rawAmount = it
                        onClearError()
                    },
                    placeholder = "Contoh: 500.000",
                    isError = errorMessage != null && (Formatters.parseAmountInput(rawAmount) ?: 0L) <= 0L
                )

                CategorySelector(
                    label = "Kategori pemasukan (wajib)",
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    kind = CategoryKind.INCOME,
                    onSelectCategory = {
                        selectedCategoryId = it
                        onClearError()
                    },
                    onCreateCategory = onCreateCategory
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nama pemasukan (opsional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        placeholder = { Text("Contoh: Gaji bulanan (kosong = nama kategori)") },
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
                        placeholder = { Text("Contoh: Transfer dari kantor / catatan tambahan") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DarkSurface,
                            unfocusedBorderColor = BorderSoft
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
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
                                Formatters.parseAmountInput(rawAmount),
                                selectedCategoryId,
                                name,
                                note,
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
