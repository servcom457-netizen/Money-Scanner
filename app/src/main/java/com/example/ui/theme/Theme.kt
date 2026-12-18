package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MasseillanDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = NavyVoid,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = PureWhite,
    secondary = ElectricBlue,
    onSecondary = PureWhite,
    secondaryContainer = NavyCardElevated,
    onSecondaryContainer = MistText,
    tertiary = AuthenticEmerald,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = PureWhite,
    surface = NavySurface,
    onSurface = PureWhite,
    surfaceVariant = NavyCard,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    surfaceContainerHighest = ElectricBlueSoft,
    outline = NavyBorder,
    outlineVariant = NavyBorder,
    error = SuspiciousCrimson,
    onError = PureWhite,
    errorContainer = SuspiciousCrimsonContainer,
    onErrorContainer = PureWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MasseillanScannerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MasseillanDarkColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
