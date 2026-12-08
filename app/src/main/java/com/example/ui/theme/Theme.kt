package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    primaryContainer = IndigoRich,
    onPrimaryContainer = Color.White,
    secondary = RoyalGold,
    onSecondary = DeepNavyDark,
    secondaryContainer = RoyalGoldSoft,
    onSecondaryContainer = DeepNavyDark,
    tertiary = EmeraldVerified,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFF064E3B),
    background = WarmCream,
    onBackground = SlateInk,
    surface = CardWhite,
    onSurface = SlateInk,
    surfaceVariant = WarmCreamContainer,
    onSurfaceVariant = SlateMuted,
    outline = OutlineSubtle,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGold,
    onPrimary = DeepNavyDark,
    primaryContainer = IndigoRich,
    onPrimaryContainer = DarkCreamText,
    secondary = RoyalGoldSoft,
    onSecondary = DeepNavyDark,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkGold,
    tertiary = EmeraldVerified,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkCreamText,
    surface = DarkSurface,
    onSurface = DarkCreamText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = DeepNavyDark,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val CardiffShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CardiffSchoolTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CardiffTypography,
        shapes = CardiffShapes,
        content = content
    )
}
