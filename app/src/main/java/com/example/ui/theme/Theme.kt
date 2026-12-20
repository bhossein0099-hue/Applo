package com.example.ui.theme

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
data class ExtendedColors(
  val cardBorder: Color,
  val subtleSurface: Color,
  val mutedText: Color,
  val success: Color,
  val goldAccent: Color,
  val swatchRing: Color,
)

private val LightExtendedColors =
  ExtendedColors(
    cardBorder = SoftBorder,
    subtleSurface = SubtleSurfaceLight,
    mutedText = MutedStone,
    success = SuccessForest,
    goldAccent = GoldAccent,
    swatchRing = InkDark,
  )

private val DarkExtendedColors =
  ExtendedColors(
    cardBorder = ObsidianBorder,
    subtleSurface = ObsidianSurfaceElevated,
    mutedText = MutedAsh,
    success = SuccessMint,
    goldAccent = GoldButton,
    swatchRing = GoldButton,
  )

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme =
  lightColorScheme(
    primary = GoldButton,
    onPrimary = InkDark,
    primaryContainer = Color(0xFFF0E4CC),
    onPrimaryContainer = InkDark,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = SubtleSurfaceLight,
    onSecondaryContainer = InkDark,
    background = CreamBackground,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark,
    surfaceVariant = SubtleSurfaceLight,
    onSurfaceVariant = MutedStone,
    outline = SoftBorder,
    outlineVariant = SoftBorder,
    error = ErrorCrimson,
    onError = Color.White,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = GoldButton,
    onPrimary = Color(0xFF1A1B1E),
    primaryContainer = Color(0xFF3A3224),
    onPrimaryContainer = GoldButton,
    secondary = GoldAccent,
    onSecondary = Color(0xFF1A1B1E),
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = IvoryText,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MutedAsh,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = ErrorCoral,
    onError = Color(0xFF1A1B1E),
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

@Composable
fun SiteToAppTheme(
  darkTheme: Boolean,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalExtendedColors provides extendedColors,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}

object SiteToAppThemeTokens {
  val colors: ExtendedColors
    @Composable get() = LocalExtendedColors.current
}
