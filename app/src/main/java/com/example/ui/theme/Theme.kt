package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MishmishDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepNavy,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricBlue,
    onSecondary = StarWhite,
    secondaryContainer = ElectricBlueContainer,
    onSecondaryContainer = StarWhite,
    tertiary = VividPurple,
    onTertiary = StarWhite,
    tertiaryContainer = PurpleContainer,
    onTertiaryContainer = StarWhite,
    background = DeepNavy,
    onBackground = StarWhite,
    surface = MidnightVoid,
    onSurface = StarWhite,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = SoftIce,
    surfaceContainerLowest = DeepNavy,
    surfaceContainerLow = MidnightVoid,
    surfaceContainer = ElevatedNavy,
    surfaceContainerHigh = SurfaceNavyHigh,
    surfaceContainerHighest = SurfaceNavyHighest,
    outline = BorderGlow,
    outlineVariant = ElevatedNavy,
    error = CoralRed,
    onError = StarWhite,
    errorContainer = CoralContainer,
    onErrorContainer = CoralRed,
)

private val MishmishShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun MishmishTheme(
    isArabic: Boolean = true,
    content: @Composable () -> Unit,
) {
    val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = MishmishDarkColorScheme,
            typography = MishmishTypography,
            shapes = MishmishShapes,
            content = content,
        )
    }
}
