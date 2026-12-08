package com.lavanderiapro.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Esquema claro único de la app. */
val AppColorScheme = lightColorScheme(
    primary = BpElectricBlue,
    onPrimary = BpWhite,
    primaryContainer = BpInfoContainer,
    onPrimaryContainer = BpDeepBlueOnInfo,
    inversePrimary = BpDeepBlue,
    secondary = BpTurquoise,
    onSecondary = BpWhite,
    secondaryContainer = BpTurquoiseContainer,
    onSecondaryContainer = BpTurquoiseOnContainer,
    tertiary = BpGold,
    onTertiary = BpGraphite,
    tertiaryContainer = BpGoldContainer,
    onTertiaryContainer = BpGoldOnContainer,
    background = BpLightBg,
    onBackground = BpTextPrimary,
    surface = BpWhite,
    onSurface = BpTextPrimary,
    surfaceVariant = BpSurfaceVariant,
    onSurfaceVariant = BpTextSecondary,
    surfaceTint = BpElectricBlue,
    inverseSurface = BpGraphite,
    inverseOnSurface = BpWhite,
    error = BpErrorRed,
    onError = BpWhite,
    errorContainer = BpErrorSoft,
    onErrorContainer = BpErrorRed,
    outline = BpOutline,
    outlineVariant = BpOutlineVariant,
    scrim = BpGraphite,
)

/** Sin bordes vivos: esquinas generosas en cards y botones. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LavanderiaProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
