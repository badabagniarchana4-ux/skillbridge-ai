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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SkillBridgeExtendedColors(
    val mastery: Color,
    val masteryContainer: Color,
    val onMasteryContainer: Color,
    val focus: Color,
    val focusContainer: Color,
    val onFocusContainer: Color,
    val gap: Color,
    val gapContainer: Color,
    val onGapContainer: Color,
    val cardBorder: Color,
    val aiNoticeSurface: Color,
    val sidebarSurface: Color,
    val heroTintTop: Color,
    val heroTintBottom: Color,
    val primaryGradient: Brush,
    val bannerGradient: Brush,
    val subtleAccentGradient: Brush,
    val onGradientContent: Color,
    val bannerScrim: Color,
    val isDark: Boolean
)

private val LightExtendedColors = SkillBridgeExtendedColors(
    mastery = MasteryEmerald,
    masteryContainer = MasteryEmeraldContainerLight,
    onMasteryContainer = OnMasteryEmeraldContainerLight,
    focus = FocusAmber,
    focusContainer = FocusAmberContainerLight,
    onFocusContainer = OnFocusAmberContainerLight,
    gap = GapRose,
    gapContainer = GapRoseContainerLight,
    onGapContainer = OnGapRoseContainerLight,
    cardBorder = CardBorderLight,
    aiNoticeSurface = LavenderTintLight,
    sidebarSurface = LightSurface,
    heroTintTop = Color(0xFFEEF4FF),
    heroTintBottom = Color(0xFFF5F3FF),
    primaryGradient = Brush.linearGradient(listOf(CobaltBlue, RoyalPurple)),
    bannerGradient = Brush.linearGradient(listOf(DeepIndigo, CobaltBlueDark, RoyalPurple)),
    subtleAccentGradient = Brush.linearGradient(listOf(Color(0xFFEFF6FF), Color(0xFFF5F3FF))),
    onGradientContent = Color.White,
    bannerScrim = Color(0xB30F172A),
    isDark = false
)

private val DarkExtendedColors = SkillBridgeExtendedColors(
    mastery = MasteryEmeraldLight,
    masteryContainer = MasteryEmeraldContainerDark,
    onMasteryContainer = OnMasteryEmeraldContainerDark,
    focus = FocusAmberLight,
    focusContainer = FocusAmberContainerDark,
    onFocusContainer = OnFocusAmberContainerDark,
    gap = GapRoseLight,
    gapContainer = GapRoseContainerDark,
    onGapContainer = OnGapRoseContainerDark,
    cardBorder = CardBorderDark,
    aiNoticeSurface = LavenderTintDark,
    sidebarSurface = DarkSurface,
    heroTintTop = Color(0xFF101C3B),
    heroTintBottom = Color(0xFF1E1B4B),
    primaryGradient = Brush.linearGradient(listOf(CobaltBlue, RoyalPurple)),
    bannerGradient = Brush.linearGradient(listOf(MidnightNavy, DeepIndigo, RoyalPurpleDark)),
    subtleAccentGradient = Brush.linearGradient(listOf(Color(0xFF172554), Color(0xFF2E1065))),
    onGradientContent = Color.White,
    bannerScrim = Color(0xCC0B1120),
    isDark = true
)

val LocalSkillBridgeColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CobaltBlue,
    onPrimary = Color.White,
    primaryContainer = CobaltBlueContainer,
    onPrimaryContainer = OnCobaltBlueContainer,
    secondary = RoyalPurple,
    onSecondary = Color.White,
    secondaryContainer = RoyalPurpleContainer,
    onSecondaryContainer = OnRoyalPurpleContainer,
    tertiary = SkyCyan,
    onTertiary = Color.White,
    tertiaryContainer = SkyCyanContainer,
    onTertiaryContainer = OnSkyCyanContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = CobaltBlueLight,
    onPrimary = DeepIndigo,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = CobaltBlueContainer,
    secondary = RoyalPurpleLight,
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = RoyalPurpleContainer,
    tertiary = SkyCyanLight,
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = SkyCyanContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val SkillBridgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object SkillBridgeTheme {
    val colors: SkillBridgeExtendedColors
        @Composable
        get() = LocalSkillBridgeColors.current
}

@Composable
fun SkillBridgeAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSkillBridgeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SkillBridgeShapes,
            content = content
        )
    }
}
