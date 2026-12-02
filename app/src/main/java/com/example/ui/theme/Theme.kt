package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
  SYSTEM("System"),
  DARK("Dark"),
  LIGHT("Light"),
}

private val ColorPaletteTextLight = androidx.compose.ui.graphics.Color(0xFFF1F5FB)
private val ColorPaletteSubtleLight = androidx.compose.ui.graphics.Color(0xFFA2B1CC)
private val ColorPaletteTextDark = androidx.compose.ui.graphics.Color(0xFF0E1629)
private val ColorPaletteSubtleDark = androidx.compose.ui.graphics.Color(0xFF52627D)

private val StudioDarkColorScheme = darkColorScheme(
  primary = CyanPrimaryDark,
  onPrimary = CyanOnPrimaryDark,
  primaryContainer = CyanContainerDark,
  onPrimaryContainer = CyanOnContainerDark,
  secondary = VioletSecondaryDark,
  onSecondary = VioletOnSecondaryDark,
  secondaryContainer = VioletContainerDark,
  onSecondaryContainer = VioletOnContainerDark,
  tertiary = MintTertiaryDark,
  onTertiary = MintOnTertiaryDark,
  tertiaryContainer = MintContainerDark,
  onTertiaryContainer = MintOnContainerDark,
  background = StudioDarkBg,
  onBackground = ColorPaletteTextLight,
  surface = StudioDarkSurface,
  onSurface = ColorPaletteTextLight,
  surfaceVariant = StudioDarkSurfaceVariant,
  onSurfaceVariant = ColorPaletteSubtleLight,
  surfaceContainerLowest = StudioDarkBg,
  surfaceContainerLow = StudioDarkSurface,
  surfaceContainer = StudioDarkSurfaceHigh,
  surfaceContainerHigh = StudioDarkSurfaceVariant,
  outline = StudioDarkOutline,
  outlineVariant = StudioDarkOutline.copy(alpha = 0.55f),
  error = ErrorDark,
  onError = OnErrorDark,
  errorContainer = ErrorContainerDark,
)

private val StudioLightColorScheme = lightColorScheme(
  primary = CyanPrimaryLight,
  onPrimary = CyanOnPrimaryLight,
  primaryContainer = CyanContainerLight,
  onPrimaryContainer = CyanOnContainerLight,
  secondary = VioletSecondaryLight,
  onSecondary = VioletOnSecondaryLight,
  secondaryContainer = VioletContainerLight,
  onSecondaryContainer = VioletOnContainerLight,
  tertiary = MintTertiaryLight,
  onTertiary = MintOnTertiaryLight,
  tertiaryContainer = MintContainerLight,
  onTertiaryContainer = MintOnContainerLight,
  background = StudioLightBg,
  onBackground = ColorPaletteTextDark,
  surface = StudioLightSurface,
  onSurface = ColorPaletteTextDark,
  surfaceVariant = StudioLightSurfaceVariant,
  onSurfaceVariant = ColorPaletteSubtleDark,
  surfaceContainerLowest = StudioLightSurface,
  surfaceContainerLow = StudioLightBg,
  surfaceContainer = StudioLightSurfaceHigh,
  surfaceContainerHigh = StudioLightSurfaceVariant,
  outline = StudioLightOutline,
  outlineVariant = StudioLightOutline.copy(alpha = 0.6f),
  error = ErrorLight,
  onError = OnErrorLight,
  errorContainer = ErrorContainerLight,
)

val StudioShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AiStudioProTheme(
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
  }
  val colorScheme = if (useDark) StudioDarkColorScheme else StudioLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = StudioShapes,
    content = content,
  )
}
