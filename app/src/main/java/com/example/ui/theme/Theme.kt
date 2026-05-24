package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PaceFlexColorScheme = lightColorScheme(
    primary = VoltGreen,
    onPrimary = OnVoltBlack,
    secondary = ElectricTeal,
    onSecondary = Color.Black,
    tertiary = PremiumRuby,
    onTertiary = Color.White,
    background = SlateDarkBg,
    onBackground = CrispWhite,
    surface = CardDarkSurface,
    onSurface = CrispWhite,
    surfaceVariant = CardOutline,
    onSurfaceVariant = SoftTextGrey,
    error = PremiumRuby,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PaceFlexColorScheme,
        typography = Typography,
        content = content
    )
}
