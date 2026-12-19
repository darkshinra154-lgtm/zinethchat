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
data class ZenithExtendedColors(
  val outgoingBubble: Color,
  val incomingBubble: Color,
  val systemBubble: Color,
  val chatWallpaper: Color,
  val readReceipt: Color,
  val goldAccent: Color,
  val onlineGreen: Color,
  val headerGradientStart: Color,
  val headerGradientEnd: Color,
)

private val LightExtendedColors = ZenithExtendedColors(
  outgoingBubble = OutgoingBubbleLight,
  incomingBubble = IncomingBubbleLight,
  systemBubble = SystemBubbleLight,
  chatWallpaper = ChatWallpaperLight,
  readReceipt = ZenithAccentRead,
  goldAccent = ZenithAccentGold,
  onlineGreen = ZenithPrimaryLight,
  headerGradientStart = ZenithPrimary,
  headerGradientEnd = ZenithPrimaryDeep,
)

private val DarkExtendedColors = ZenithExtendedColors(
  outgoingBubble = OutgoingBubbleDark,
  incomingBubble = IncomingBubbleDark,
  systemBubble = SystemBubbleDark,
  chatWallpaper = ChatWallpaperDark,
  readReceipt = ZenithAccentRead,
  goldAccent = ZenithAccentGold,
  onlineGreen = ZenithPrimaryBright,
  headerGradientStart = DarkSurface,
  headerGradientEnd = DarkBackground,
)

val LocalZenithColors = staticCompositionLocalOf { LightExtendedColors }

enum class ZenithAccent(val labelAr: String, val labelEn: String, val primary: Color, val light: Color) {
  EMERALD("زمردي", "Emerald", ZenithPrimary, ZenithPrimaryLight),
  OCEAN("محيطي", "Ocean", Color(0xFF0A6C8E), Color(0xFF0FA3B1)),
  INDIGO("نيلي", "Indigo", Color(0xFF3E4EB8), Color(0xFF6370F0)),
  AMBER("عنبر", "Amber", Color(0xFFB45309), Color(0xFFD97706)),
}

private fun buildLightScheme(accent: ZenithAccent) = lightColorScheme(
  primary = accent.primary,
  onPrimary = ZenithOnPrimary,
  primaryContainer = ZenithPrimaryContainerLight,
  onPrimaryContainer = ZenithOnPrimaryContainerLight,
  secondary = ZenithSecondary,
  onSecondary = Color.White,
  secondaryContainer = ZenithSecondaryContainerLight,
  onSecondaryContainer = LightOnSurface,
  tertiary = ZenithAccentRead,
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerHigh = LightSurfaceHigh,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = ZenithDanger,
  onError = Color.White,
)

private fun buildDarkScheme(accent: ZenithAccent) = darkColorScheme(
  primary = accent.light,
  onPrimary = Color(0xFF00211A),
  primaryContainer = ZenithPrimaryContainerDark,
  onPrimaryContainer = ZenithOnPrimaryContainerDark,
  secondary = ZenithAccentRead,
  onSecondary = Color(0xFF001E28),
  secondaryContainer = ZenithSecondaryContainerDark,
  onSecondaryContainer = DarkOnSurface,
  tertiary = ZenithPrimaryBright,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerHigh = DarkSurfaceHigh,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = ZenithDanger,
  onError = Color.White,
)

val ZenithShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZenithTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  isArabic: Boolean = true,
  accent: ZenithAccent = ZenithAccent.EMERALD,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) buildDarkScheme(accent) else buildLightScheme(accent)
  val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
  val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalZenithColors provides extended,
    LocalLayoutDirection provides direction,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = ZenithTypography,
      shapes = ZenithShapes,
      content = content,
    )
  }
}

object ZenithThemeExtras {
  val colors: ZenithExtendedColors
    @Composable get() = LocalZenithColors.current
}
