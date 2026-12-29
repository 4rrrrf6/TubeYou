package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.model.DesignStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeDynamicColorTest {

  @Test
  fun `adaptDynamicSchemeForStyle preserves dynamic accent tokens across all three styles`() {
    val dynamicPrimary = Color(0xFF3E8E41)
    val dynamicSecondary = Color(0xFF5A9D5C)
    val dynamicTertiary = Color(0xFF2B7A78)
    val darkBase =
        darkColorScheme(
            primary = dynamicPrimary,
            secondary = dynamicSecondary,
            tertiary = dynamicTertiary,
        )
    val lightBase =
        lightColorScheme(
            primary = dynamicPrimary,
            secondary = dynamicSecondary,
            tertiary = dynamicTertiary,
        )

    DesignStyle.entries.forEach { style ->
      val adaptedDark = adaptDynamicSchemeForStyle(darkBase, style = style, isDark = true)
      val adaptedLight = adaptDynamicSchemeForStyle(lightBase, style = style, isDark = false)
      assertEquals("Dark primary for $style", dynamicPrimary, adaptedDark.primary)
      assertEquals("Dark secondary for $style", dynamicSecondary, adaptedDark.secondary)
      assertEquals("Dark tertiary for $style", dynamicTertiary, adaptedDark.tertiary)
      assertEquals("Light primary for $style", dynamicPrimary, adaptedLight.primary)
      assertEquals("Light secondary for $style", dynamicSecondary, adaptedLight.secondary)
      assertEquals("Light tertiary for $style", dynamicTertiary, adaptedLight.tertiary)
    }
  }

  @Test
  fun `buildStyledColorScheme derives tonal containers from chosen accent instead of hardcoded colors`() {
    val greenScheme = buildStyledColorScheme(DesignStyle.MATERIAL_3, isDark = true, accent = Color(0xFF00BFA5))
    val amberScheme = buildStyledColorScheme(DesignStyle.MATERIAL_3, isDark = true, accent = Color(0xFFFF8F00))

    assertNotEquals(greenScheme.primaryContainer, amberScheme.primaryContainer)
    assertNotEquals(greenScheme.secondaryContainer, amberScheme.secondaryContainer)
    assertNotEquals(greenScheme.tertiaryContainer, amberScheme.tertiaryContainer)
    assertNotEquals(greenScheme.secondary, amberScheme.secondary)
  }

  @Test
  fun `LIQUID_GLASS dark fallback adapts surfaces to chosen accent`() {
    val roseGlass = buildStyledColorScheme(DesignStyle.LIQUID_GLASS, isDark = true, accent = Color(0xFFE91E63))
    val tealGlass = buildStyledColorScheme(DesignStyle.LIQUID_GLASS, isDark = true, accent = Color(0xFF00BFA5))

    assertNotEquals(roseGlass.primaryContainer, tealGlass.primaryContainer)
    assertNotEquals(roseGlass.surfaceVariant, tealGlass.surfaceVariant)
  }
}
