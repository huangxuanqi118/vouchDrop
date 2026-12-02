package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = ObsidianInk,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = ChampagneGoldBright,
    onSecondary = ObsidianInk,
    secondaryContainer = ChampagneContainerDark,
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = EmeraldMintBright,
    onTertiary = ObsidianInk,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = ObsidianInk,
    onBackground = Color(0xFFF1F5F9),
    surface = SlateSurfaceDark,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = SlateCardDark,
    onSurfaceVariant = MutedTextDark,
    outline = OutlineSubtleDark,
    outlineVariant = Color(0xFF1E293B),
    error = RoseErrorLight,
    onError = ObsidianInk,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = CrispWhite,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = ChampagneGold,
    onSecondary = CrispWhite,
    secondaryContainer = ChampagneContainerLight,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = EmeraldMint,
    onTertiary = CrispWhite,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF065F46),
    background = AlabasterBg,
    onBackground = ObsidianInk,
    surface = CrispWhite,
    onSurface = ObsidianInk,
    surfaceVariant = SoftTintSurface,
    onSurfaceVariant = MutedTextLight,
    outline = OutlineSubtleLight,
    outlineVariant = Color(0xFFF1F5F9),
    error = RoseError,
    onError = CrispWhite,
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun VouchDropTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
