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
import com.example.data.BoardSkin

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

// Warm classic maple/oak wooden board inside the dark slate UI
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

// Deep Walnut board
val LightBoardColors =
  MillsBoardColors(
    boardSurfaceTop = Color(0xFF473327),
    boardSurfaceBottom = Color(0xFF261A14),
    boardBorder = Color(0xFF6B4C38),
    boardInnerFrame = Color(0xFF9C724D),
    lineColor = Color(0xFFE0B36B),
    nodeSocketFill = Color(0xFF1D130E),
    nodeSocketStroke = Color(0xFFB48844),
    millGlow = MillGoldGlow,
    validMove = ValidMoveSage,
    captureHighlight = CaptureCrimson,
    isDark = false,
  )

val EmeraldFeltBoardColors =
  MillsBoardColors(
    boardSurfaceTop = Color(0xFF265E43),
    boardSurfaceBottom = Color(0xFF143625),
    boardBorder = Color(0xFF5D4024),
    boardInnerFrame = Color(0xFFD8B872),
    lineColor = Color(0xFFECDFC4),
    nodeSocketFill = Color(0xFF0E261A),
    nodeSocketStroke = Color(0xFFCBB07A),
    millGlow = MillGoldGlow,
    validMove = Color(0xFF81E0A0),
    captureHighlight = CaptureCrimson,
    isDark = true,
  )

val ObsidianGoldBoardColors =
  MillsBoardColors(
    boardSurfaceTop = Color(0xFF34373F),
    boardSurfaceBottom = Color(0xFF1D1F25),
    boardBorder = Color(0xFF876B32),
    boardInnerFrame = Color(0xFFE6BE6A),
    lineColor = Color(0xFFF2C14E),
    nodeSocketFill = Color(0xFF121317),
    nodeSocketStroke = Color(0xFFD0A347),
    millGlow = Color(0xFFFFD86B),
    validMove = Color(0xFF5ED493),
    captureHighlight = CaptureCrimson,
    isDark = true,
  )

fun boardColorsFor(skin: BoardSkin): MillsBoardColors =
  when (skin) {
    BoardSkin.CLASSIC_OAK -> DarkBoardColors
    BoardSkin.DARK_WALNUT -> LightBoardColors
    BoardSkin.EMERALD_FELT -> EmeraldFeltBoardColors
    BoardSkin.OBSIDIAN_GOLD -> ObsidianGoldBoardColors
  }

enum class AppThemeMode(
  val id: String,
  val label: String,
) {
  SAFFRON("saffron", "Bhagwa Saffron"),
  DARK("dark", "Dark"),
  LIGHT("light", "Warm Light");

  companion object {
    fun fromId(id: String?): AppThemeMode =
      entries.firstOrNull { it.id == id } ?: SAFFRON
  }
}

val LocalMillsBoardColors = staticCompositionLocalOf { DarkBoardColors }
val LocalMillsBackgroundBrush = staticCompositionLocalOf {
  androidx.compose.ui.graphics.Brush.verticalGradient(
    listOf(Color(0xFF5D5D5D), Color(0xFF4A4A4A), Color(0xFF393939))
  )
}

private val SaffronColorScheme =
  darkColorScheme(
    primary = AccentAmberGold,
    onPrimary = Color(0xFF241403),
    primaryContainer = SaffronButton,
    onPrimaryContainer = TextOnDark,
    secondary = Color(0xFF8E5B3A),
    onSecondary = TextOnDark,
    secondaryContainer = SaffronElevated,
    onSecondaryContainer = TextOnDark,
    tertiary = ValidMoveSage,
    onTertiary = Color.White,
    error = CaptureCrimson,
    onError = Color.White,
    background = SaffronBgMid,
    onBackground = TextOnDark,
    surface = SaffronSurface,
    onSurface = TextOnDark,
    surfaceVariant = SaffronElevated,
    onSurfaceVariant = Color(0xFFE0C8B8),
    outline = Color(0xFF9C765C),
    outlineVariant = Color(0xFF5D4232),
  )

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
  themeMode: AppThemeMode = AppThemeMode.DARK,
  darkThemeOverride: Boolean? = null,
  boardSkin: BoardSkin = BoardSkin.CLASSIC_OAK,
  content: @Composable () -> Unit,
) {
  val resolvedMode =
    when {
      darkThemeOverride == false -> AppThemeMode.LIGHT
      else -> themeMode
    }
  val colorScheme =
    when (resolvedMode) {
      AppThemeMode.SAFFRON -> SaffronColorScheme
      AppThemeMode.DARK -> DarkColorScheme
      AppThemeMode.LIGHT -> LightColorScheme
    }
  val backgroundBrush =
    when (resolvedMode) {
      AppThemeMode.SAFFRON ->
        androidx.compose.ui.graphics.Brush.verticalGradient(
          listOf(SaffronBgTop, SaffronBgMid, SaffronBgBottom)
        )
      AppThemeMode.DARK ->
        androidx.compose.ui.graphics.Brush.verticalGradient(
          listOf(Color(0xFF5D5D5D), Color(0xFF4A4A4A), Color(0xFF393939))
        )
      AppThemeMode.LIGHT ->
        androidx.compose.ui.graphics.Brush.verticalGradient(
          listOf(Color(0xFFF6EFE6), Color(0xFFEDE2D4))
        )
    }
  val boardColors = boardColorsFor(boardSkin)

  CompositionLocalProvider(
    LocalMillsBoardColors provides boardColors,
    LocalMillsBackgroundBrush provides backgroundBrush,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MillsTypography,
      content = content,
    )
  }
}
