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
data class MillsBoardColors(
  val boardSurfaceTop: Color,
  val boardSurfaceBottom: Color,
  val boardBorder: Color,
  val boardInnerFrame: Color,
  val lineColor: Color,
  val nodeSocketFill: Color,
  val nodeSocketStroke: Color,
  val millGlow: Color,
  val validMove: Color,
  val captureHighlight: Color,
  val isDark: Boolean,
)

// Warm classic maple/oak wooden board inside the dark slate UI (matches screenshot!)
val DarkBoardColors =
  MillsBoardColors(
    boardSurfaceTop = WoodLight,
    boardSurfaceBottom = WoodMid,
    boardBorder = WoodDark,
    boardInnerFrame = Color(0xFFF3D5AC),
    lineColor = WoodLine,
    nodeSocketFill = Color(0xFF5A391C),
    nodeSocketStroke = WoodLine,
    millGlow = MillGoldGlow,
    validMove = Color(0xFF238644),
    captureHighlight = CaptureCrimson,
    isDark = true,
  )

// Deep Walnut alternative board for Light Mode
val LightBoardColors =
  MillsBoardColors(
    boardSurfaceTop = Color(0xFF3A2920),
    boardSurfaceBottom = Color(0xFF261A14),
    boardBorder = Color(0xFF634734),
    boardInnerFrame = Color(0xFF8C6645),
    lineColor = Color(0xFFE0B36B),
    nodeSocketFill = Color(0xFF1D130E),
    nodeSocketStroke = Color(0xFFB48844),
    millGlow = MillGoldGlow,
    validMove = ValidMoveSage,
    captureHighlight = CaptureCrimson,
    isDark = false,
  )

val LocalMillsBoardColors = staticCompositionLocalOf { DarkBoardColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = AccentAmberGold,
    onPrimary = Color(0xFF1F1606),
    primaryContainer = SlateButton,
    onPrimaryContainer = TextOnDark,
    secondary = Color(0xFF6B6B6B),
    onSecondary = TextOnDark,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = TextOnDark,
    tertiary = ValidMoveSage,
    onTertiary = Color.White,
    error = CaptureCrimson,
    onError = Color.White,
    background = SlateBackground,
    onBackground = TextOnDark,
    surface = SlateSurface,
    onSurface = TextOnDark,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextMutedOnDark,
    outline = Color(0xFF737373),
    outlineVariant = Color(0xFF5E5E5E),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = WoodDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3DEC0),
    onPrimaryContainer = Color(0xFF382408),
    secondary = Color(0xFF6E5137),
    onSecondary = Color.White,
    secondaryContainer = ParchmentContainer,
    onSecondaryContainer = TextOnLight,
    tertiary = Color(0xFF2E7D4F),
    onTertiary = Color.White,
    error = Color(0xFFC63D2B),
    onError = Color.White,
    background = WarmLinen,
    onBackground = TextOnLight,
    surface = ParchmentSurface,
    onSurface = TextOnLight,
    surfaceVariant = ParchmentContainer,
    onSurfaceVariant = TextMutedOnLight,
    outline = Color(0xFFB39B84),
    outlineVariant = Color(0xFFD8C7B4),
  )

@Composable
fun MillsTheme(
  darkThemeOverride: Boolean? = true,
  content: @Composable () -> Unit,
) {
  val useDark = darkThemeOverride ?: isSystemInDarkTheme()
  val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
  val boardColors = if (useDark) DarkBoardColors else LightBoardColors

  CompositionLocalProvider(LocalMillsBoardColors provides boardColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MillsTypography,
      content = content,
    )
  }
}
