package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaGreen,
    onPrimary = NovaBgDeep,
    primaryContainer = NovaGreenContainer,
    onPrimaryContainer = NovaGreen,
    secondary = NovaGold,
    onSecondary = NovaBgDeep,
    secondaryContainer = NovaGoldContainer,
    onSecondaryContainer = NovaGold,
    tertiary = NovaBlue,
    onTertiary = NovaBgDeep,
    tertiaryContainer = NovaBlueContainer,
    onTertiaryContainer = NovaText,
    background = NovaBg,
    onBackground = NovaText,
    surface = NovaPanel,
    onSurface = NovaText,
    surfaceVariant = NovaPanelElevated,
    onSurfaceVariant = NovaTextSecondary,
    surfaceContainerLowest = NovaBgDeep,
    surfaceContainerLow = NovaBg,
    surfaceContainer = NovaPanel,
    surfaceContainerHigh = NovaPanelElevated,
    surfaceContainerHighest = NovaPanelHighlight,
    outline = NovaBorder,
    outlineVariant = NovaBorderSubtle,
    error = NovaRed,
    onError = NovaText,
    errorContainer = NovaRedContainer,
    onErrorContainer = NovaRed,
)

private val NovaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun NovaTradeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content,
    )
}
