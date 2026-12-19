package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    LIGHT,
    DIM_NIGHT,
    SYSTEM,
}

@Immutable
data class SmileExtendedColors(
    val isNight: Boolean,
    val cardSurface: Color,
    val mutedPill: Color,
    val blueSoft: Color,
    val blueStrip: Color,
    val divider: Color,
    val alertBg: Color,
    val alertBadge: Color,
    val alertText: Color,
    val infoBg: Color,
    val infoBadge: Color,
    val infoText: Color,
    val coralSoft: Color,
    val coralIcon: Color,
    val successSoft: Color,
    val successIcon: Color,
    val amberSoft: Color,
    val amberIcon: Color,
    val navInactive: Color,
)

private val LightExtendedColors = SmileExtendedColors(
    isNight = false,
    cardSurface = LightCard,
    mutedPill = LightSurfaceMuted,
    blueSoft = LightBlueSoft,
    blueStrip = LightBlueStrip,
    divider = LightDivider,
    alertBg = LightAlertBg,
    alertBadge = LightAlertBadge,
    alertText = LightAlertText,
    infoBg = LightInfoBg,
    infoBadge = LightInfoBadge,
    infoText = LightInfoText,
    coralSoft = LightCoralSoft,
    coralIcon = LightCoralIcon,
    successSoft = LightSuccessSoft,
    successIcon = LightSuccessIcon,
    amberSoft = LightAmberSoft,
    amberIcon = LightAmberIcon,
    navInactive = LightNavInactive,
)

private val NightExtendedColors = SmileExtendedColors(
    isNight = true,
    cardSurface = NightCard,
    mutedPill = NightSurfaceMuted,
    blueSoft = NightBlueSoft,
    blueStrip = NightBlueStrip,
    divider = NightDivider,
    alertBg = NightAlertBg,
    alertBadge = NightAlertBadge,
    alertText = NightAlertText,
    infoBg = NightInfoBg,
    infoBadge = NightInfoBadge,
    infoText = NightInfoText,
    coralSoft = NightCoralSoft,
    coralIcon = NightCoralIcon,
    successSoft = NightSuccessSoft,
    successIcon = NightSuccessIcon,
    amberSoft = NightAmberSoft,
    amberIcon = NightAmberIcon,
    navInactive = NightNavInactive,
)

val LocalSmileColors = staticCompositionLocalOf { LightExtendedColors }

private val SmilesleepLightScheme = lightColorScheme(
    primary = LightPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = LightBlueSoft,
    onPrimaryContainer = LightPrimaryBlueDark,
    secondary = LightCoralIcon,
    onSecondary = Color.White,
    secondaryContainer = LightCoralSoft,
    onSecondaryContainer = LightAlertText,
    tertiary = LightSuccessIcon,
    onTertiary = Color.White,
    tertiaryContainer = LightSuccessSoft,
    onTertiaryContainer = LightTextPrimary,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceMuted,
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider,
    outlineVariant = LightDivider,
    error = LightCoralIcon,
    onError = Color.White,
    errorContainer = LightAlertBg,
    onErrorContainer = LightAlertText,
)

private val SmilesleepNightScheme = darkColorScheme(
    primary = NightPrimaryBlue,
    onPrimary = Color(0xFF071B33),
    primaryContainer = NightBlueSoft,
    onPrimaryContainer = NightPrimaryBlue,
    secondary = NightCoralIcon,
    onSecondary = Color(0xFF2B0E12),
    secondaryContainer = NightCoralSoft,
    onSecondaryContainer = NightAlertText,
    tertiary = NightSuccessIcon,
    onTertiary = Color(0xFF072617),
    tertiaryContainer = NightSuccessSoft,
    onTertiaryContainer = NightTextPrimary,
    background = NightCanvas,
    onBackground = NightTextPrimary,
    surface = NightCard,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceMuted,
    onSurfaceVariant = NightTextSecondary,
    outline = NightDivider,
    outlineVariant = NightDivider,
    error = NightCoralIcon,
    onError = Color(0xFF2B0E12),
    errorContainer = NightAlertBg,
    onErrorContainer = NightAlertText,
)

val SmilesleepShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SmilesleepTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DIM_NIGHT -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) SmilesleepNightScheme else SmilesleepLightScheme
    val extendedColors = if (useDark) NightExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSmileColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SmilesleepShapes,
            content = content,
        )
    }
}

object SmileTheme {
    val colors: SmileExtendedColors
        @Composable get() = LocalSmileColors.current
}
