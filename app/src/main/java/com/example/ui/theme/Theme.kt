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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class PilotSemanticColors(
    val profit: Color,
    val profitBg: Color,
    val warning: Color,
    val warningBg: Color,
    val info: Color,
    val infoBg: Color,
    val loss: Color,
    val lossBg: Color,
    val navyHeroStart: Color,
    val navyHeroEnd: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalPilotColors = staticCompositionLocalOf {
    PilotSemanticColors(
        profit = ProfitGreenLight,
        profitBg = ProfitBgLight,
        warning = WarningAmberLight,
        warningBg = WarningBgLight,
        info = InfoSteelLight,
        infoBg = InfoBgLight,
        loss = CrimsonPrimary,
        lossBg = CrimsonSoftLight,
        navyHeroStart = NavyPrimary,
        navyHeroEnd = NavyElevated,
        cardBorder = SlateOutlineLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = PureWhite,
    primaryContainer = NavyElevated,
    onPrimaryContainer = PureWhite,
    secondary = CrimsonPrimary,
    onSecondary = PureWhite,
    secondaryContainer = CrimsonSoftLight,
    onSecondaryContainer = CrimsonDark,
    tertiary = ProfitGreenLight,
    onTertiary = PureWhite,
    background = SlateCanvasLight,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SlateOutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = CrimsonPrimary,
    onError = PureWhite,
    errorContainer = CrimsonSoftLight,
    onErrorContainer = CrimsonDark
)

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = NavyPrimary,
    primaryContainer = NavyElevated,
    onPrimaryContainer = TextPrimaryDark,
    secondary = CrimsonBright,
    onSecondary = PureWhite,
    secondaryContainer = CrimsonSoftDark,
    onSecondaryContainer = Color(0xFFFCA5A5),
    tertiary = ProfitGreenDark,
    onTertiary = NavyDeep,
    background = NavyDeep,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = NavyBorder,
    error = Color(0xFFF87171),
    onError = NavyDeep,
    errorContainer = CrimsonSoftDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

val PilotShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PilotLightTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        PilotSemanticColors(
            profit = ProfitGreenDark,
            profitBg = ProfitBgDark,
            warning = WarningAmberDark,
            warningBg = WarningBgDark,
            info = InfoSteelDark,
            infoBg = InfoBgDark,
            loss = Color(0xFFF87171),
            lossBg = CrimsonSoftDark,
            navyHeroStart = Color(0xFF0C1A30),
            navyHeroEnd = Color(0xFF1A2F50),
            cardBorder = OutlineDark,
            isDark = true
        )
    } else {
        PilotSemanticColors(
            profit = ProfitGreenLight,
            profitBg = ProfitBgLight,
            warning = WarningAmberLight,
            warningBg = WarningBgLight,
            info = InfoSteelLight,
            infoBg = InfoBgLight,
            loss = CrimsonPrimary,
            lossBg = CrimsonSoftLight,
            navyHeroStart = NavyPrimary,
            navyHeroEnd = NavyElevated,
            cardBorder = Color(0xFFE2E8F0),
            isDark = false
        )
    }

    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalPilotColors provides semanticColors,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isArabic),
            shapes = PilotShapes,
            content = content
        )
    }
}

object PilotThemeExtras {
    val colors: PilotSemanticColors
        @Composable
        get() = LocalPilotColors.current
}
