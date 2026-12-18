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
      if (style == DesignStyle.MATERIAL_3 &&
          settings.dynamicColors &&
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
      ) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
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
            if (isDark)
                listOf(
                    Color(0xFF050814),
                    Color(0xFF0D1730),
                    Color(0xFF070C1B),
                )
            else
                listOf(
                    Color(0xFFE3EEFC),
                    Color(0xFFF0F5FF),
                    Color(0xFFE6EEFA),
                )
        DesignStyle.FLUENT ->
            if (isDark) listOf(FluentDarkBg, FluentDarkBg)
            else listOf(FluentLightBg, FluentLightBg)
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

private fun buildStyledColorScheme(
    style: DesignStyle,
    isDark: Boolean,
    accent: Color,
): ColorScheme {
  val primaryColor =
      if (style == DesignStyle.FLUENT && accent == AccentCrimson) AccentFluentAzure else accent
  val secondaryColor =
      when (style) {
        DesignStyle.MATERIAL_3 -> Color(0xFF7A5AF8)
        DesignStyle.LIQUID_GLASS -> Color(0xFF38BDF8)
        DesignStyle.FLUENT -> Color(0xFF00B7C3)
      }
  val tertiaryColor =
      when (style) {
        DesignStyle.MATERIAL_3 -> Color(0xFF00BFA5)
        DesignStyle.LIQUID_GLASS -> Color(0xFFA855F7)
        DesignStyle.FLUENT -> Color(0xFF8764B8)
      }
  return if (isDark) {
    val bg =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3DarkBg
          DesignStyle.LIQUID_GLASS -> GlassDarkBg
          DesignStyle.FLUENT -> FluentDarkBg
        }
    val surface =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3DarkSurface
          DesignStyle.LIQUID_GLASS -> GlassDarkSurface
          DesignStyle.FLUENT -> FluentDarkSurface
        }
    val surfaceVar =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3DarkSurfaceVariant
          DesignStyle.LIQUID_GLASS -> Color(0xFF1A2947)
          DesignStyle.FLUENT -> FluentDarkSurfaceVariant
        }
    darkColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = Color(0xFF3E222B),
        onPrimaryContainer = Color(0xFFFFD9E2),
        secondary = secondaryColor,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF2D2842),
        onSecondaryContainer = Color(0xFFE5DEFF),
        tertiary = tertiaryColor,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFF143832),
        onTertiaryContainer = Color(0xFFB5F2E6),
        background = bg,
        onBackground = Color(0xFFECEAEF),
        surface = surface,
        onSurface = Color(0xFFECEAEF),
        surfaceVariant = surfaceVar,
        onSurfaceVariant = Color(0xFFC5C2CE),
        surfaceContainerLowest = Color(0xFF0C0C10),
        surfaceContainerLow = surface,
        surfaceContainer = Color(0xFF212028),
        surfaceContainerHigh = surfaceVar,
        surfaceContainerHighest = Color(0xFF2E2D37),
        outline = Color(0xFF5C5968),
        outlineVariant = Color(0xFF353440),
        error = Color(0xFFFFB4AB),
    )
  } else {
    val bg =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3LightBg
          DesignStyle.LIQUID_GLASS -> GlassLightBg
          DesignStyle.FLUENT -> FluentLightBg
        }
    val surface =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3LightSurface
          DesignStyle.LIQUID_GLASS -> GlassLightSurface
          DesignStyle.FLUENT -> FluentLightSurface
        }
    val surfaceVar =
        when (style) {
          DesignStyle.MATERIAL_3 -> M3LightSurfaceVariant
          DesignStyle.LIQUID_GLASS -> Color(0xFFDDE8F8)
          DesignStyle.FLUENT -> FluentLightSurfaceVariant
        }
    lightColorScheme(
        primary = primaryColor,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9E2),
        onPrimaryContainer = Color(0xFF3A071A),
        secondary = secondaryColor,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE7E0FF),
        onSecondaryContainer = Color(0xFF1F1647),
        tertiary = tertiaryColor,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFC2F5EC),
        onTertiaryContainer = Color(0xFF00201B),
        background = bg,
        onBackground = Color(0xFF1C1B20),
        surface = surface,
        onSurface = Color(0xFF1C1B20),
        surfaceVariant = surfaceVar,
        onSurfaceVariant = Color(0xFF4B4954),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surface,
        surfaceContainer = Color(0xFFEEE9F1),
        surfaceContainerHigh = surfaceVar,
        surfaceContainerHighest = Color(0xFFE1DBE6),
        outline = Color(0xFF7B7784),
        outlineVariant = Color(0xFFCAC5D0),
        error = Color(0xFFBA1A1A),
    )
  }
}
