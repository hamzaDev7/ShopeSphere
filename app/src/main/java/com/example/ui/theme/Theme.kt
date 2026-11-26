package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ShopSphereExtendedColors(
    val coralAccent: Color,
    val coralSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val adminIndigo: Color,
    val adminIndigoSoft: Color,
    val mintSurface: Color,
    val mintHighlight: Color
)

private val LightExtendedColors = ShopSphereExtendedColors(
    coralAccent = CoralFlame,
    coralSoft = CoralSoft,
    success = SuccessGreen,
    successSoft = SuccessSoft,
    warning = WarningAmber,
    warningSoft = WarningSoft,
    adminIndigo = AdminIndigo,
    adminIndigoSoft = AdminIndigoSoft,
    mintSurface = MintSurface,
    mintHighlight = MintMist
)

private val DarkExtendedColors = ShopSphereExtendedColors(
    coralAccent = CoralFlameDark,
    coralSoft = CoralContainerDark,
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF133322),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF3A290D),
    adminIndigo = Color(0xFF8C8DF8),
    adminIndigoSoft = Color(0xFF1F204D),
    mintSurface = MintContainerDark,
    mintHighlight = Color(0xFF235859)
)

val LocalShopSphereColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = MintMist,
    onPrimaryContainer = EmeraldDeep,
    secondary = CoralFlame,
    onSecondary = Color.White,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = Color(0xFF5A1D06),
    tertiary = AdminIndigo,
    onTertiary = Color.White,
    tertiaryContainer = AdminIndigoSoft,
    onTertiaryContainer = Color(0xFF1E1F6B),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = MintMist,
    onPrimary = EmeraldDeep,
    primaryContainer = EmeraldMedium,
    onPrimaryContainer = MintSurface,
    secondary = CoralFlameDark,
    onSecondary = Color(0xFF2D0E03),
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = CoralSoft,
    tertiary = Color(0xFF9EA0FF),
    onTertiary = Color(0xFF161754),
    tertiaryContainer = Color(0xFF26276E),
    onTertiaryContainer = AdminIndigoSoft,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5B1414),
    onErrorContainer = ErrorSoft
)

object ShopSphereThemeTokens {
    val extended: ShopSphereExtendedColors
        @Composable get() = LocalShopSphereColors.current
}

@Composable
fun ShopSphereTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalShopSphereColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
