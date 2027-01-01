package com.noctura.keuangan.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val KeuanganLightColorScheme = lightColorScheme(
    primary = AccentButton,
    onPrimary = TextPrimary,
    primaryContainer = CardBlue,
    onPrimaryContainer = TextPrimary,
    secondary = CardPurple,
    onSecondary = TextPrimary,
    secondaryContainer = BgSoftOuter,
    onSecondaryContainer = TextPrimary,
    tertiary = CardGreen,
    onTertiary = TextPrimary,
    tertiaryContainer = CardCream,
    onTertiaryContainer = TextPrimary,
    background = BgPage,
    onBackground = TextPrimary,
    surface = BgPage,
    onSurface = TextPrimary,
    surfaceVariant = BgSoftOuter,
    onSurfaceVariant = TextSecondary,
    outline = BorderSoft,
    error = ExpenseText,
    onError = TextOnDark
)

@Composable
fun KeuanganTheme(
    content: @Composable () -> Unit
) {
    // Always uses the light pastel theme defined in docs/design.md (no dynamic color override)
    MaterialTheme(
        colorScheme = KeuanganLightColorScheme,
        typography = Typography,
        content = content
    )
}
