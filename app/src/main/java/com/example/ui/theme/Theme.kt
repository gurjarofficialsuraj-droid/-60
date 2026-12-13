package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Life60DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = TextIce,
    primaryContainer = NavyElevated,
    onPrimaryContainer = CyanGlow,
    secondary = CyanGlow,
    onSecondary = NavyDeep,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = TextIce,
    tertiary = EmeraldOk,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = TextIce,
    surface = NavySurface,
    onSurface = TextIce,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextSlate,
    outline = NavyBorder,
    error = RoseAlert,
    onError = TextIce
)

private object ColorTokens {
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFF132C4E)
}

val Life60Shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Life60Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Life60DarkColorScheme,
        typography = Life60Typography,
        shapes = Life60Shapes,
        content = content
    )
}
