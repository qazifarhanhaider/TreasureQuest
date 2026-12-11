package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TreasureColorScheme = darkColorScheme(
    primary = GoldRich,
    onPrimary = DeepNavy,
    primaryContainer = CardSurfaceElevated,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldGlow,
    onSecondary = DeepNavy,
    secondaryContainer = EmeraldDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = SapphireGlow,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = TextPrimary,
    surface = RoyalSlate,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = GoldBorderGlow,
    error = RubyAlert,
    onError = TextPrimary
)

private val TreasureShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun TreasureQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TreasureColorScheme,
        typography = TreasureTypography,
        shapes = TreasureShapes,
        content = content
    )
}
