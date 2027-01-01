package com.noctura.keuangan.ui.theme

import androidx.compose.ui.graphics.Color

// Palette from docs/design.md
val BgPage = Color(0xFFFFFFFF)
val BgSoftOuter = Color(0xFFE5F1FD)
val DarkSurface = Color(0xFF202020)
val TextPrimary = Color(0xFF161616)
val TextSecondary = Color(0xFF4A4A4A)
val TextOnDark = Color(0xFFFFFFFF)
val TextMutedOnDark = Color(0xFFB8B8B8)

val CardBlue = Color(0xFFE3EFFB)
val CardPurple = Color(0xFFE9E1F8)
val CardGreen = Color(0xFFD4EBD7)
val CardCream = Color(0xFFF6F0D8)
val AccentButton = Color(0xFFC0DEFF)
val BorderSoft = Color(0xFFD0DCE8)

// Darker high-contrast text colors for income/expense/transfer/error on light & pastel backgrounds
val IncomeText = Color(0xFF1B5E20)
val ExpenseText = Color(0xFFB71C1C)
val TransferText = Color(0xFF0D47A1)
val WarningText = Color(0xFF8D4E00)

// Curated high-contrast category color options (no pastels for text on light background)
val CustomCategoryColors: List<Long> = listOf(
    0xFF1B5E20, // Dark green
    0xFF006064, // Dark cyan
    0xFF1565C0, // Dark blue
    0xFF283593, // Dark indigo
    0xFF6A1B9A, // Dark purple
    0xFFAD1457, // Dark pink
    0xFFB71C1C, // Dark red
    0xFFBF360C, // Dark deep orange
    0xFF4E342E, // Dark brown
    0xFF37474F  // Dark blue grey
)
