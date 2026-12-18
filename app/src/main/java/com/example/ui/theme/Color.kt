package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & Accent Presets
val AccentCrimson = Color(0xFFFF3B5C)
val AccentFluentAzure = Color(0xFF0078D4)
val AccentElectricViolet = Color(0xFF7C4DFF)
val AccentEmeraldTeal = Color(0xFF00BFA5)
val AccentAmberGold = Color(0xFFFF8F00)
val AccentNeonRose = Color(0xFFE91E63)

val AccentPresetHexes = listOf(
    "#FF3B5C" to "Carmesí TubeYou",
    "#0078D4" to "Azul Fluent",
    "#7C4DFF" to "Violeta Expressive",
    "#00BFA5" to "Turquesa Cristal",
    "#FF8F00" to "Ámbar Dorado",
    "#E91E63" to "Rosa Neón",
)

fun parseHexColor(hex: String, fallback: Color = AccentCrimson): Color =
    try {
      val clean = hex.trim().removePrefix("#")
      val colorLong = clean.toLong(16)
      if (clean.length <= 6) Color(0xFF000000L or colorLong) else Color(colorLong)
    } catch (_: Exception) {
      fallback
    }

// Material 3 Expressive Palettes (Google Pixel tonal system)
val M3LightBg = Color(0xFFFBF8FC)
val M3LightSurface = Color(0xFFF3EFF4)
val M3LightSurfaceVariant = Color(0xFFE8E2EC)
val M3DarkBg = Color(0xFF111115)
val M3DarkSurface = Color(0xFF1B1B21)
val M3DarkSurfaceVariant = Color(0xFF25242D)

// Liquid Glass Palettes
val GlassLightBg = Color(0xFFEEF3FA)
val GlassLightSurface = Color(0xFFFFFFFF)
val GlassDarkBg = Color(0xFF080D1A)
val GlassDarkSurface = Color(0xFF121C32)

// Fluent Design Palettes
val FluentLightBg = Color(0xFFF3F3F3)
val FluentLightSurface = Color(0xFFFAFAFA)
val FluentLightSurfaceVariant = Color(0xFFEAEAEA)
val FluentDarkBg = Color(0xFF141414)
val FluentDarkSurface = Color(0xFF1F1F1F)
val FluentDarkSurfaceVariant = Color(0xFF2B2B2B)
