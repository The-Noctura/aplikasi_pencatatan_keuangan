package com.noctura.keuangan.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.noctura.keuangan.R
import com.noctura.keuangan.data.local.CategoryEntity
import com.noctura.keuangan.data.local.CategoryKind
import com.noctura.keuangan.data.local.SavingsEntity
import com.noctura.keuangan.data.local.TransactionEntity
import com.noctura.keuangan.data.local.TransactionType
import com.noctura.keuangan.domain.Formatters
import com.noctura.keuangan.ui.theme.AccentButton
import com.noctura.keuangan.ui.theme.BgPage
import com.noctura.keuangan.ui.theme.BgSoftOuter
import com.noctura.keuangan.ui.theme.BorderSoft
import com.noctura.keuangan.ui.theme.CardBlue
import com.noctura.keuangan.ui.theme.CustomCategoryColors
import com.noctura.keuangan.ui.theme.DarkSurface
import com.noctura.keuangan.ui.theme.ExpenseText
import com.noctura.keuangan.ui.theme.IncomeText
import com.noctura.keuangan.ui.theme.TextMutedOnDark
import com.noctura.keuangan.ui.theme.TextOnDark
import com.noctura.keuangan.ui.theme.TextPrimary
import com.noctura.keuangan.ui.theme.TextSecondary
import com.noctura.keuangan.ui.theme.TransferText
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Confirmation popup with message + OK button (not Toast), per docs/flow & docs/design.md.
 */
@Composable
fun ConfirmationPopup(
    title: String = "Berhasil",
    message: String,
    onDismiss: () -> Unit
) {
    val okInteraction = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss) {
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onDismiss,
                            interactionSource = okInteraction,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(okInteraction),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentButton,
                                contentColor = TextPrimary
                            )
                        ) {
                            Text("OK", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Error popup (optionally with a quick action button, e.g., fill exact remaining amount for savings).
 */
@Composable
fun ErrorPopup(
    title: String = "Tidak dapat diproses",
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val actionInteraction = remember { MutableInteractionSource() }
    Dialog(onDismissRequest = onDismiss) {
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = ExpenseText
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (actionLabel != null && onAction != null) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Tutup", color = TextSecondary)
                            }
                            Button(
                                onClick = onAction,
                                interactionSource = actionInteraction,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .pressScale(actionInteraction),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentButton,
                                    contentColor = TextPrimary
                                )
                            ) {
                                Text(actionLabel)
                            }
                        } else {
                            Button(
                                onClick = onDismiss,
                                interactionSource = actionInteraction,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .pressScale(actionInteraction),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentButton,
                                    contentColor = TextPrimary
                                )
                            ) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rupiah numeric input with automatic thousands separator formatting.
 */
@Composable
fun MoneyTextField(
    label: String,
    rawDigits: String,
    onRawDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "Contoh: 50.000",
    helperText: String? = null,
    isError: Boolean = false
) {
    val formatted = remember(rawDigits) { Formatters.formatNumberInput(rawDigits) }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = formatted,
            onValueChange = { input ->
                val digitsOnly = input.filter { it.isDigit() }.take(15)
                onRawDigitsChange(digitsOnly)
            },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            prefix = {
                Text(
                    text = "Rp ",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) TextPrimary else TextSecondary
                )
            },
            placeholder = {
                Text(placeholder, color = TextSecondary)
            },
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = DarkSurface,
                unfocusedBorderColor = BorderSoft,
                focusedContainerColor = BgPage,
                unfocusedContainerColor = BgPage,
                disabledContainerColor = BgSoftOuter
            )
        )
        if (!helperText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = helperText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) ExpenseText else TextSecondary
            )
        }
    }
}

/**
 * Combined Date & Time single field (one focus point per docs/design.md).
 */
@Composable
fun DateTimePickerField(
    label: String,
    epochMillis: Long,
    onDateTimeChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val current = remember(epochMillis) {
        LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, year, monthZeroBased, dayOfMonth ->
                        TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val picked = LocalDateTime.of(
                                    year,
                                    monthZeroBased + 1,
                                    dayOfMonth,
                                    hourOfDay,
                                    minute
                                )
                                onDateTimeChange(picked.atZone(zone).toInstant().toEpochMilli())
                            },
                            current.hour,
                            current.minute,
                            true
                        ).show()
                    },
                    current.year,
                    current.monthValue - 1,
                    current.dayOfMonth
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatDateTime(epochMillis, zone),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Ubah",
                    style = MaterialTheme.typography.labelLarge,
                    color = TransferText
                )
            }
        }
    }
}

/**
 * Category selector showing colored text only (no icons, per docs/design.md & docs/flow),
 * plus an option to create a new custom category inline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySelector(
    label: String,
    categories: List<CategoryEntity>,
    selectedCategoryId: Long?,
    kind: CategoryKind,
    onSelectCategory: (Long) -> Unit,
    onCreateCategory: (name: String, color: Long, kind: CategoryKind) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
            TextButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "+ Kategori Baru",
                    style = MaterialTheme.typography.labelLarge,
                    color = TransferText
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            categories.forEach { category ->
                val isSelected = category.id == selectedCategoryId
                val textColor = Color(category.color)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) CardBlue else BgPage,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) DarkSurface else BorderSoft
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectCategory(category.id) }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCategoryDialog(
            kind = kind,
            onDismiss = { showCreateDialog = false },
            onSave = { name, color ->
                onCreateCategory(name, color, kind)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCategoryDialog(
    kind: CategoryKind,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableLongStateOf(CustomCategoryColors.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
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
                    Text(
                        text = if (kind == CategoryKind.INCOME) "Kategori Pemasukan Baru" else "Kategori Pengeluaran Baru",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Column {
                        Text("Nama kategori", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                error = null
                            },
                            singleLine = true,
                            placeholder = { Text("Contoh: Freelance") },
                            isError = error != null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = error!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = ExpenseText
                            )
                        }
                    }
                    Column {
                        Text("Pilih warna teks", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomCategoryColors.forEach { colorHex ->
                                val isSelected = selectedColor == colorHex
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) CardBlue else Color.Transparent)
                                        .clickable { selectedColor = colorHex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorHex))
                                            .border(
                                                width = if (isSelected) 2.dp else 0.dp,
                                                color = if (isSelected) DarkSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = name.ifBlank { "Pratinjau warna teks kategori" },
                            color = Color(selectedColor),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Batal", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                if (name.isBlank()) {
                                    error = "Nama kategori wajib diisi."
                                } else {
                                    onSave(name.trim(), selectedColor)
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentButton,
                                contentColor = TextPrimary
                            )
                        ) {
                            Text("Simpan")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable transaction list row showing time, name, colored category text (no icon), revision badge, and signed amount.
 */
@Composable
fun TransactionRowCard(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    savingsMap: Map<Long, SavingsEntity>,
    showDate: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savingsName = transaction.savingsId?.let { savingsMap[it]?.name } ?: "Tabungan"
    val (categoryLabel, categoryColor) = when (transaction.type) {
        TransactionType.INCOME -> (category?.name ?: "Pemasukan") to Color(category?.color ?: 0xFF1B5E20)
        TransactionType.EXPENSE -> (category?.name ?: "Pengeluaran") to Color(category?.color ?: 0xFFB71C1C)
        TransactionType.TRANSFER_TO_SAVINGS -> "Transfer · Setor $savingsName" to TransferText
        TransactionType.TRANSFER_FROM_SAVINGS -> "Transfer · Tarik $savingsName" to TransferText
        TransactionType.GOAL_COMPLETED -> "Target Tercapai $savingsName" to ExpenseText
    }
    val (amountPrefix, amountColor) = when (transaction.type) {
        TransactionType.INCOME -> "+" to IncomeText
        TransactionType.EXPENSE, TransactionType.GOAL_COMPLETED -> "−" to ExpenseText
        TransactionType.TRANSFER_TO_SAVINGS -> "⇄" to TransferText
        TransactionType.TRANSFER_FROM_SAVINGS -> "⇄" to TransferText
    }

    val timeLabel = if (showDate) {
        Formatters.formatDateTime(transaction.occurredAt)
    } else {
        Formatters.formatTime(transaction.occurredAt)
    }

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BgPage,
        border = BorderStroke(1.dp, BorderSoft),
        modifier = modifier
            .fillMaxWidth()
            .pressScale(cardInteraction, pressedScale = 0.975f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = cardInteraction,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (transaction.revision > 0) {
                        Text(
                            text = "(revisi)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TransferText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (transaction.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = categoryColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            Text(
                text = "$amountPrefix ${Formatters.formatRupiah(transaction.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

/**
 * Circular progress graphic for Savings cards.
 */
@Composable
fun CircularProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color = Color(0xFFDCE6F2),
    size: Dp = 64.dp,
    strokeWidth: Dp = 7.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            durationMillis = AppMotion.PROGRESS_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "savingsProgressRing"
    )
    val percent = if (animatedProgress >= 0.999f && clamped >= 1f) {
        100
    } else {
        (animatedProgress * 100f).toInt()
    }
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    backgroundColor: Color = BgSoftOuter,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

data class BottomNavItem(
    val route: String,
    val label: String,
    @param:DrawableRes val iconRes: Int
)

/**
 * Floating dark pill bottom navigation bar per docs/design.md.
 * Active menu shows icon + label with accent highlight.
 */
@Composable
fun FloatingPillBottomBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = DarkSurface,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                val itemInteraction = remember(item.route) { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(itemInteraction, pressedScale = 0.93f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isSelected) AccentButton else Color.Transparent)
                        .clickable(
                            interactionSource = itemInteraction,
                            indication = LocalIndication.current
                        ) { onNavigate(item.route) }
                        .padding(
                            horizontal = if (isSelected) 16.dp else 14.dp,
                            vertical = 12.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = item.label,
                            tint = if (isSelected) TextPrimary else TextMutedOnDark,
                            modifier = Modifier.size(22.dp)
                        )
                        if (isSelected) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

val DefaultBottomNavItems: List<BottomNavItem> = listOf(
    BottomNavItem(route = "home", label = "Beranda", iconRes = R.drawable.ic_home),
    BottomNavItem(route = "daily", label = "Harian", iconRes = R.drawable.ic_today),
    BottomNavItem(route = "weekly", label = "Mingguan", iconRes = R.drawable.ic_calendar_week),
    BottomNavItem(route = "savings", label = "Tabungan", iconRes = R.drawable.ic_savings)
)
