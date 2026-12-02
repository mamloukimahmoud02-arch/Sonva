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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.SonvaThemeMode
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.i18n.stringsFor

@Immutable
data class SonvaGlassTokens(
  val themeMode: SonvaThemeMode,
  val isLight: Boolean,
  val cardFill: Color,
  val cardElevatedFill: Color,
  val cardBorder: Color,
  val pillFill: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val scrimOverlay: Color,
)

val LocalSonvaGlass = staticCompositionLocalOf {
  SonvaGlassTokens(
    themeMode = SonvaThemeMode.COLORFUL,
    isLight = false,
    cardFill = Color.White.copy(alpha = 0.12f),
    cardElevatedFill = Color.White.copy(alpha = 0.18f),
    cardBorder = Color.White.copy(alpha = 0.20f),
    pillFill = Color.White.copy(alpha = 0.14f),
    textPrimary = Color(0xFFF6F8FC),
    textSecondary = Color(0xFFB8C2D4),
    textMuted = Color(0xFF8390A7),
    scrimOverlay = Color.Black.copy(alpha = 0.36f),
  )
}

private val SonvaShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SonvaTheme(
  themeMode: SonvaThemeMode = SonvaThemeMode.COLORFUL,
  accentColorArgb: Long = 0xFFFF9D2EL,
  language: AppLanguage = AppLanguage.AR,
  content: @Composable () -> Unit,
) {
  val accent = Color(accentColorArgb.toInt())
  val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0A0D14) else Color.White
  val isLight = themeMode == SonvaThemeMode.LIGHT

  val colorScheme = if (isLight) {
    lightColorScheme(
      primary = accent,
      onPrimary = onAccent,
      secondary = SonvaAccentTeal,
      onSecondary = Color(0xFF061316),
      tertiary = SonvaAccentViolet,
      background = SonvaLightBgStart,
      onBackground = Color(0xFF0F172A),
      surface = Color(0xFFFFFFFF),
      onSurface = Color(0xFF0F172A),
      surfaceVariant = Color(0xFFE7EEF8),
      onSurfaceVariant = Color(0xFF475569),
      outline = Color(0x260F172A),
      error = Color(0xFFDC2626),
    )
  } else {
    darkColorScheme(
      primary = accent,
      onPrimary = onAccent,
      secondary = SonvaAccentTeal,
      onSecondary = Color(0xFF041417),
      tertiary = SonvaAccentViolet,
      background = SonvaDarkBgStart,
      onBackground = Color(0xFFF4F7FB),
      surface = SonvaDarkBgMid,
      onSurface = Color(0xFFF4F7FB),
      surfaceVariant = Color(0xFF1A2233),
      onSurfaceVariant = Color(0xFFA9B4C7),
      outline = Color(0x33FFFFFF),
      error = Color(0xFFFF5C77),
    )
  }

  val glass = when (themeMode) {
    SonvaThemeMode.LIGHT -> SonvaGlassTokens(
      themeMode = themeMode,
      isLight = true,
      cardFill = Color.White.copy(alpha = 0.72f),
      cardElevatedFill = Color.White.copy(alpha = 0.88f),
      cardBorder = Color(0xFF0F172A).copy(alpha = 0.10f),
      pillFill = Color(0xFF0F172A).copy(alpha = 0.07f),
      textPrimary = Color(0xFF0F172A),
      textSecondary = Color(0xFF475569),
      textMuted = Color(0xFF64748B),
      scrimOverlay = Color.White.copy(alpha = 0.55f),
    )
    SonvaThemeMode.DARK -> SonvaGlassTokens(
      themeMode = themeMode,
      isLight = false,
      cardFill = Color(0xFF141B29).copy(alpha = 0.78f),
      cardElevatedFill = Color(0xFF1D2638).copy(alpha = 0.88f),
      cardBorder = Color.White.copy(alpha = 0.12f),
      pillFill = Color.White.copy(alpha = 0.10f),
      textPrimary = Color(0xFFF6F8FC),
      textSecondary = Color(0xFFB5C0D2),
      textMuted = Color(0xFF7D899E),
      scrimOverlay = Color.Black.copy(alpha = 0.58f),
    )
    SonvaThemeMode.COLORFUL -> SonvaGlassTokens(
      themeMode = themeMode,
      isLight = false,
      cardFill = Color.White.copy(alpha = 0.12f),
      cardElevatedFill = Color(0xFF101725).copy(alpha = 0.62f),
      cardBorder = Color.White.copy(alpha = 0.22f),
      pillFill = Color.White.copy(alpha = 0.16f),
      textPrimary = Color(0xFFFFFFFF),
      textSecondary = Color(0xFFDDE5F4),
      textMuted = Color(0xFFAEBBD1),
      scrimOverlay = Color.Black.copy(alpha = 0.36f),
    )
  }

  val layoutDir = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
  val strings = stringsFor(language)

  CompositionLocalProvider(
    LocalLayoutDirection provides layoutDir,
    LocalSonvaStrings provides strings,
    LocalSonvaGlass provides glass,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = sonvaTypography(language == AppLanguage.AR),
      shapes = SonvaShapes,
      content = content,
    )
  }
}
