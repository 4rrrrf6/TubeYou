package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.DesignStyle
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.VisualDensity

@Immutable
data class TubeYouDesignTokens(
    val designStyle: DesignStyle,
    val isDark: Boolean,
    val accent: Color,
    val glassAlpha: Float,
    val glassBlurDp: Dp,
    val cardCornerRadius: Dp,
    val borderWidth: Dp,
    val borderColor: Color,
    val specularBorderColors: List<Color>,
    val glassSheenColors: List<Color>,
    val glassOrbColors: List<Color>,
    val surfaceBackdropBrushColors: List<Color>,
    val animationsEnabled: Boolean,
    val density: VisualDensity,
    val spacingUnit: Dp,
)

val LocalTubeYouTokens = staticCompositionLocalOf {
  TubeYouDesignTokens(
      designStyle = DesignStyle.MATERIAL_3,
      isDark = true,
      accent = AccentCrimson,
      glassAlpha = 0f,
      glassBlurDp = 0.dp,
      cardCornerRadius = 24.dp,
      borderWidth = 0.dp,
      borderColor = Color.Transparent,
      specularBorderColors = listOf(Color.Transparent, Color.Transparent),
      glassSheenColors = listOf(Color.Transparent, Color.Transparent),
      glassOrbColors = listOf(Color.Transparent, Color.Transparent, Color.Transparent),
      surfaceBackdropBrushColors = listOf(M3DarkBg, M3DarkBg),
      animationsEnabled = true,
      density = VisualDensity.STANDARD,
      spacingUnit = 12.dp,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TubeYouTheme(
    settings: UserSettings = UserSettings(),
    content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val style = settings.resolvedDesignStyle
  val isDark =
      when (settings.resolvedThemeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
      }
  val customAccent = parseHexColor(settings.customAccentHex, AccentCrimson)

  val colorScheme: ColorScheme =
      if (settings.dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamicBase =
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        adaptDynamicSchemeForStyle(dynamicBase, style = style, isDark = isDark)
      } else {
        buildStyledColorScheme(style = style, isDark = isDark, accent = customAccent)
      }

  // Android 16 edge-to-edge system bar icon contrast sync
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  val cornerRadiusDp =
      when (style) {
        DesignStyle.MATERIAL_3 -> settings.cardCornerRadiusDp.coerceIn(16, 34).dp
        DesignStyle.LIQUID_GLASS -> settings.cardCornerRadiusDp.coerceIn(22, 36).dp
        DesignStyle.FLUENT -> settings.cardCornerRadiusDp.coerceIn(6, 16).dp
      }

  val shapes =
      Shapes(
          extraSmall = RoundedCornerShape((cornerRadiusDp.value * 0.35f).dp),
          small = RoundedCornerShape((cornerRadiusDp.value * 0.62f).dp),
          medium = RoundedCornerShape(cornerRadiusDp),
          large = RoundedCornerShape((cornerRadiusDp.value * 1.25f).dp),
          extraLarge = RoundedCornerShape((cornerRadiusDp.value * 1.55f).dp),
      )

  val density = settings.resolvedDensity
  val spacingUnit =
      when (density) {
        VisualDensity.COMPACT -> 8.dp
        VisualDensity.STANDARD -> 14.dp
        VisualDensity.EXPANDED -> 18.dp
      }

  val glassAlpha =
      if (style == DesignStyle.LIQUID_GLASS) settings.glassTransparency.toFloat().coerceIn(0.12f, 0.85f)
      else 0f
  val borderWidth =
      when (style) {
        DesignStyle.MATERIAL_3 -> 0.dp
        DesignStyle.LIQUID_GLASS -> 1.15.dp
        DesignStyle.FLUENT -> 1.dp
      }
  val borderColor =
      when (style) {
        DesignStyle.MATERIAL_3 -> Color.Transparent
        DesignStyle.LIQUID_GLASS ->
            if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.82f)
        DesignStyle.FLUENT ->
            if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)
      }

  val specularBorderColors =
      when (style) {
        DesignStyle.LIQUID_GLASS ->
            if (isDark) {
              listOf(
                  Color.White.copy(alpha = 0.62f),
                  Color.White.copy(alpha = 0.14f),
                  colorScheme.secondary.copy(alpha = 0.42f),
                  Color.White.copy(alpha = 0.28f),
              )
            } else {
              listOf(
                  Color.White.copy(alpha = 0.95f),
                  Color.White.copy(alpha = 0.45f),
                  colorScheme.primary.copy(alpha = 0.25f),
                  Color.White.copy(alpha = 0.78f),
              )
            }
        else -> listOf(borderColor, borderColor)
      }

  val glassSheenColors =
      if (style == DesignStyle.LIQUID_GLASS) {
        if (isDark) {
          listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f), Color.Transparent)
        } else {
          listOf(Color.White.copy(alpha = 0.68f), Color.White.copy(alpha = 0.22f), Color.Transparent)
        }
      } else {
        listOf(Color.Transparent, Color.Transparent)
      }

  val glassOrbColors =
      if (style == DesignStyle.LIQUID_GLASS) {
        listOf(
            colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.26f),
            colorScheme.secondary.copy(alpha = if (isDark) 0.28f else 0.24f),
            colorScheme.tertiary.copy(alpha = if (isDark) 0.24f else 0.20f),
        )
      } else {
        listOf(Color.Transparent, Color.Transparent, Color.Transparent)
      }

  val backdropColors =
      when (style) {
        DesignStyle.MATERIAL_3 -> listOf(colorScheme.background, colorScheme.background)
        DesignStyle.LIQUID_GLASS ->
            if (isDark) {
              listOf(
                  blendColors(colorScheme.background, colorScheme.primaryContainer, 0.22f),
                  blendColors(colorScheme.surfaceContainerLow, colorScheme.secondaryContainer, 0.26f),
                  blendColors(colorScheme.background, colorScheme.tertiaryContainer, 0.20f),
              )
            } else {
              listOf(
                  blendColors(colorScheme.background, colorScheme.primaryContainer, 0.34f),
                  blendColors(colorScheme.surfaceContainerLowest, colorScheme.secondaryContainer, 0.28f),
                  blendColors(colorScheme.background, colorScheme.tertiaryContainer, 0.30f),
              )
            }
        DesignStyle.FLUENT -> listOf(colorScheme.background, colorScheme.background)
      }

  val tokens =
      TubeYouDesignTokens(
          designStyle = style,
          isDark = isDark,
          accent = colorScheme.primary,
          glassAlpha = glassAlpha,
          glassBlurDp =
              if (style == DesignStyle.LIQUID_GLASS) settings.glassBlurDp.toFloat().coerceIn(0f, 36f).dp
              else 0.dp,
          cardCornerRadius = cornerRadiusDp,
          borderWidth = borderWidth,
          borderColor = borderColor,
          specularBorderColors = specularBorderColors,
          glassSheenColors = glassSheenColors,
          glassOrbColors = glassOrbColors,
          surfaceBackdropBrushColors = backdropColors,
          animationsEnabled = settings.animationsEnabled,
          density = density,
          spacingUnit = spacingUnit,
      )

  val motionScheme =
      if (settings.animationsEnabled) MotionScheme.expressive()
      else MotionScheme.standard()

  CompositionLocalProvider(LocalTubeYouTokens provides tokens) {
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        typography = TubeYouTypography,
        shapes = shapes,
        content = content,
    )
  }
}

internal fun adaptDynamicSchemeForStyle(
    base: ColorScheme,
    style: DesignStyle,
    isDark: Boolean,
): ColorScheme =
    when (style) {
      DesignStyle.MATERIAL_3 -> base
      DesignStyle.LIQUID_GLASS ->
          base.copy(
              background =
                  if (isDark) blendColors(base.background, base.primary, 0.05f)
                  else blendColors(base.background, base.primary, 0.04f),
              surface =
                  if (isDark) blendColors(base.surface, base.primaryContainer, 0.14f)
                  else blendColors(base.surface, Color.White, 0.45f),
          )
      DesignStyle.FLUENT ->
          base.copy(
              background =
                  if (isDark) blendColors(FluentDarkBg, base.primary, 0.03f)
                  else blendColors(FluentLightBg, base.primary, 0.02f),
              surface =
                  if (isDark) blendColors(FluentDarkSurface, base.surfaceContainerLow, 0.35f)
                  else blendColors(FluentLightSurface, base.surfaceContainerLowest, 0.40f),
          )
    }

internal fun buildStyledColorScheme(
    style: DesignStyle,
    isDark: Boolean,
    accent: Color,
): ColorScheme {
  val primaryColor =
      if (style == DesignStyle.FLUENT && accent == AccentCrimson) AccentFluentAzure else accent
  val secondaryColor = shiftHue(primaryColor, 34f, saturationScale = 0.72f)
  val tertiaryColor = shiftHue(primaryColor, -52f, saturationScale = 0.78f)
  return if (isDark) {
    val baseBg =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3DarkBg
          DesignStyle.LIQUID_GLASS -> GlassDarkBg
          DesignStyle.FLUENT -> FluentDarkBg
        }
    val bg = blendColors(baseBg, primaryColor, 0.04f)
    val surface = blendColors(bg, Color.White, 0.045f)
    val surfaceVar = blendColors(surface, primaryColor, 0.08f)
    darkColorScheme(
        primary = primaryColor,
        onPrimary = readableOn(primaryColor),
        primaryContainer = blendColors(bg, primaryColor, 0.34f),
        onPrimaryContainer = blendColors(primaryColor, Color.White, 0.76f),
        secondary = secondaryColor,
        onSecondary = readableOn(secondaryColor),
        secondaryContainer = blendColors(bg, secondaryColor, 0.30f),
        onSecondaryContainer = blendColors(secondaryColor, Color.White, 0.78f),
        tertiary = tertiaryColor,
        onTertiary = readableOn(tertiaryColor),
        tertiaryContainer = blendColors(bg, tertiaryColor, 0.30f),
        onTertiaryContainer = blendColors(tertiaryColor, Color.White, 0.78f),
        background = bg,
        onBackground = Color(0xFFECEAEF),
        surface = surface,
        onSurface = Color(0xFFECEAEF),
        surfaceVariant = surfaceVar,
        onSurfaceVariant = Color(0xFFC5C2CE),
        surfaceContainerLowest = blendColors(bg, Color.Black, 0.25f),
        surfaceContainerLow = surface,
        surfaceContainer = blendColors(bg, Color.White, 0.075f),
        surfaceContainerHigh = surfaceVar,
        surfaceContainerHighest = blendColors(bg, Color.White, 0.13f),
        outline = Color(0xFF6B6878),
        outlineVariant = blendColors(bg, Color.White, 0.16f),
        error = Color(0xFFFFB4AB),
    )
  } else {
    val baseBg =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3LightBg
          DesignStyle.LIQUID_GLASS -> GlassLightBg
          DesignStyle.FLUENT -> FluentLightBg
        }
    val bg = blendColors(baseBg, primaryColor, 0.03f)
    val surface = blendColors(bg, Color.White, 0.55f)
    val surfaceVar = blendColors(bg, primaryColor, 0.11f)
    lightColorScheme(
        primary = primaryColor,
        onPrimary = readableOn(primaryColor),
        primaryContainer = blendColors(Color.White, primaryColor, 0.18f),
        onPrimaryContainer = blendColors(primaryColor, Color.Black, 0.65f),
        secondary = secondaryColor,
        onSecondary = readableOn(secondaryColor),
        secondaryContainer = blendColors(Color.White, secondaryColor, 0.16f),
        onSecondaryContainer = blendColors(secondaryColor, Color.Black, 0.65f),
        tertiary = tertiaryColor,
        onTertiary = readableOn(tertiaryColor),
        tertiaryContainer = blendColors(Color.White, tertiaryColor, 0.18f),
        onTertiaryContainer = blendColors(tertiaryColor, Color.Black, 0.65f),
        background = bg,
        onBackground = Color(0xFF1C1B20),
        surface = surface,
        onSurface = Color(0xFF1C1B20),
        surfaceVariant = surfaceVar,
        onSurfaceVariant = Color(0xFF4B4954),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surface,
        surfaceContainer = blendColors(bg, primaryColor, 0.06f),
        surfaceContainerHigh = surfaceVar,
        surfaceContainerHighest = blendColors(bg, primaryColor, 0.15f),
        outline = Color(0xFF7B7784),
        outlineVariant = blendColors(bg, Color.Black, 0.14f),
        error = Color(0xFFBA1A1A),
    )
  }
}

private fun blendColors(from: Color, to: Color, fraction: Float): Color {
  val t = fraction.coerceIn(0f, 1f)
  return Color(
      red = from.red + (to.red - from.red) * t,
      green = from.green + (to.green - from.green) * t,
      blue = from.blue + (to.blue - from.blue) * t,
      alpha = 1f,
  )
}

private fun readableOn(bg: Color): Color {
  val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
  return if (luminance > 0.62f) Color(0xFF16161B) else Color.White
}

private fun shiftHue(color: Color, degrees: Float, saturationScale: Float = 1f): Color {
  val r = color.red
  val g = color.green
  val b = color.blue
  val max = maxOf(r, g, b)
  val min = minOf(r, g, b)
  val delta = max - min
  var h =
      when {
        delta < 1e-5f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
      }
  if (h < 0f) h += 360f
  val s = if (max <= 1e-5f) 0f else ((delta / max) * saturationScale).coerceIn(0f, 1f)
  val v = max.coerceIn(0.25f, 0.96f)
  val shiftedH = ((h + degrees) % 360f + 360f) % 360f
  val c = v * s
  val x = c * (1f - kotlin.math.abs((shiftedH / 60f) % 2f - 1f))
  val m = v - c
  val (nr, ng, nb) =
      when {
        shiftedH < 60f -> Triple(c, x, 0f)
        shiftedH < 120f -> Triple(x, c, 0f)
        shiftedH < 180f -> Triple(0f, c, x)
        shiftedH < 240f -> Triple(0f, x, c)
        shiftedH < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
      }
  return Color(red = (nr + m).coerceIn(0f, 1f), green = (ng + m).coerceIn(0f, 1f), blue = (nb + m).coerceIn(0f, 1f), alpha = 1f)
}
