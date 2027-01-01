package com.noctura.keuangan.ui.reports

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
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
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
fun ReviseTransactionDialog(
    latest: TransactionEntity,
    categories: List<CategoryEntity>,
    isAmountLocked: Boolean,
    newlyCreatedCategoryId: Long?,
    errorMessage: String?,
    onClearError: () -> Unit,
    onConsumeNewCategory: () -> Unit,
    onCreateCategory: (name: String, color: Long, kind: CategoryKind) -> Unit,
    onDismiss: () -> Unit,
    onSave: (newAmount: Long?, newName: String, newNote: String, newCategoryId: Long?, newOccurredAt: Long) -> Unit
) {
    var name by remember(latest) { mutableStateOf(latest.name) }
    var note by remember(latest) { mutableStateOf(latest.note) }
    var rawAmount by remember(latest) { mutableStateOf(latest.amount.toString()) }
    var selectedCategoryId by remember(latest) { mutableStateOf(latest.categoryId) }
    var occurredAt by remember(latest) { mutableLongStateOf(latest.occurredAt) }

    LaunchedEffect(newlyCreatedCategoryId) {
        if (newlyCreatedCategoryId != null) {
            selectedCategoryId = newlyCreatedCategoryId
            onConsumeNewCategory()
        }
    }

    val categoryKind = when (latest.type) {
        TransactionType.INCOME -> CategoryKind.INCOME
        TransactionType.EXPENSE -> CategoryKind.EXPENSE
        else -> null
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
                    text = "Revisi Transaksi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Perubahan tidak menimpa data asli. Versi baru akan disimpan dengan label \"(revisi)\" dan data lama tetap tercatat di histori.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nama (wajib)",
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
                        placeholder = { Text("Catatan tambahan (opsional)") },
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
                    enabled = !isAmountLocked,
                    helperText = if (isAmountLocked) {
                        "Nominal terkunci karena transaksi milik tabungan yang sudah selesai atau dihapus."
                    } else null
                )

                if (categoryKind != null) {
                    CategorySelector(
                        label = "Kategori",
                        categories = categories,
                        selectedCategoryId = selectedCategoryId,
                        kind = categoryKind,
                        onSelectCategory = {
                            selectedCategoryId = it
                            onClearError()
                        },
                        onCreateCategory = onCreateCategory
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
                            val amount = if (isAmountLocked) latest.amount else Formatters.parseAmountInput(rawAmount)
                            onSave(amount, name, note, selectedCategoryId, occurredAt)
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
                        Text("Simpan Revisi", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        }
    }
}
