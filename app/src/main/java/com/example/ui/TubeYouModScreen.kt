package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.model.AudioQualityMode
import com.example.model.CaptionSize
import com.example.model.DesignStyle
import com.example.model.DeviceLayoutOverride
import com.example.model.NavMode
import com.example.model.ThemeMode
import com.example.model.ThumbnailQuality
import com.example.model.ThumbnailSize
import com.example.model.UserSettings
import com.example.model.VisualDensity
import com.example.ui.theme.AccentPresetHexes
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

enum class ModSection(val title: String, val icon: ImageVector) {
  INTERFACE("Interfaz", Icons.Default.Palette),
  DEVICE_ADAPTIVE("Teléfono y tablet", Icons.Default.Devices),
  HOME("Inicio", Icons.Default.Home),
  VIDEOS("Vídeos", Icons.Default.VideoLibrary),
  PLAYER("Reproductor", Icons.Default.PlayCircle),
  SHORTS("Shorts", Icons.Default.SmartDisplay),
  NAV_BAR("Barra de navegación", Icons.Default.Navigation),
  PERFORMANCE("Rendimiento", Icons.Default.Bolt),
  PRIVACY("Privacidad", Icons.Default.PrivacyTip),
  ABOUT("Acerca del mod", Icons.Default.Info),
}

@Composable
fun TubeYouModScreen(
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    cacheCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClearCache: (Boolean) -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onBack: () -> Unit,
) {
  BackHandler { onBack() }
  var selectedSection by remember { mutableStateOf<ModSection?>(null) }

  Column(modifier = Modifier.fillMaxSize().testTag("tubeyou_mod_screen")) {
    // Top Header
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("mod_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Ajustes")
      }
      Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text("TubeYou Mod", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("v2.4.0-Mod • Personalización en tiempo real", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      OutlinedButton(
          onClick = { onUpdateSettings { UserSettings() } },
          modifier = Modifier.testTag("mod_reset_button"),
      ) {
        Text("Restablecer")
      }
    }

    if (adaptive.useDualPaneSettings) {
      val activeSec = selectedSection ?: ModSection.INTERFACE
      Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(0.36f).fillMaxHeight(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(ModSection.entries) { sec ->
            TubeYouCard(
                highlighted = sec == activeSec,
                modifier = Modifier.fillMaxWidth().clickable { selectedSection = sec },
            ) {
              Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(sec.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(sec.title, style = MaterialTheme.typography.titleSmall)
              }
            }
          }
        }
        LazyColumn(
            modifier = Modifier.weight(0.64f).fillMaxHeight(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            ModSectionContent(
                section = activeSec,
                settings = settings,
                adaptive = adaptive,
                cacheCount = cacheCount,
                onUpdateSettings = onUpdateSettings,
                onClearCache = onClearCache,
                onClearWatchHistory = onClearWatchHistory,
                onClearSearchHistory = onClearSearchHistory,
            )
          }
        }
      }
    } else {
      LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        items(ModSection.entries) { sec ->
          TubeYouCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(sec.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(sec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              HorizontalDivider()
              ModSectionContent(
                  section = sec,
                  settings = settings,
                  adaptive = adaptive,
                  cacheCount = cacheCount,
                  onUpdateSettings = onUpdateSettings,
                  onClearCache = onClearCache,
                  onClearWatchHistory = onClearWatchHistory,
                  onClearSearchHistory = onClearSearchHistory,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ModSectionContent(
    section: ModSection,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    cacheCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClearCache: (Boolean) -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    when (section) {
      ModSection.INTERFACE -> {
        Text("Estilo visual global", style = MaterialTheme.typography.labelLarge)
        DesignStyle.entries.forEach { style ->
          val selected = settings.resolvedDesignStyle == style
          TubeYouCard(
              highlighted = selected,
              modifier =
                  Modifier.fillMaxWidth()
                      .clickable { onUpdateSettings { it.copy(designStyle = style.name) } }
                      .testTag("mod_style_${style.name}"),
          ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(style.label, style = MaterialTheme.typography.titleSmall)
                Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (selected) Text("Activo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
          }
        }

        Text("Tema", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ThemeMode.entries) { mode ->
            FilterChip(
                selected = settings.resolvedThemeMode == mode,
                onClick = { onUpdateSettings { it.copy(themeMode = mode.name) } },
                label = { Text(mode.label) },
            )
          }
        }

        ModSwitchRow(
            title = "Colores dinámicos (Material You)",
            subtitle = "Usa la paleta del sistema en Android 12+",
            checked = settings.dynamicColors,
            onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColors = v) } },
        )

        Text("Color personalizado de acento", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(AccentPresetHexes) { (hex, label) ->
            val selected = settings.customAccentHex.equals(hex, ignoreCase = true)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable {
                  onUpdateSettings { it.copy(customAccentHex = hex, dynamicColors = false) }
                },
            ) {
              Box(
                  modifier =
                      Modifier.size(38.dp)
                          .clip(CircleShape)
                          .background(parseHexColor(hex))
                          .then(
                              if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                              else Modifier
                          )
              )
              Spacer(Modifier.height(4.dp))
              Text(label.split(" ").first(), style = MaterialTheme.typography.labelSmall)
            }
          }
        }

        ModSliderRow(
            title = "Transparencia Liquid Glass",
            valueLabel = "${(settings.glassTransparency * 100).roundToInt()}%",
            value = settings.glassTransparency.toFloat(),
            range = 0.1f..0.75f,
            onValueChange = { v -> onUpdateSettings { it.copy(glassTransparency = v.toDouble()) } },
        )
        ModSliderRow(
            title = "Desenfoque visual",
            valueLabel = "${settings.glassBlurDp.roundToInt()} dp",
            value = settings.glassBlurDp.toFloat(),
            range = 0f..32f,
            onValueChange = { v -> onUpdateSettings { it.copy(glassBlurDp = v.toDouble()) } },
        )
        ModSliderRow(
            title = "Redondeado de tarjetas",
            valueLabel = "${settings.cardCornerRadiusDp} dp",
            value = settings.cardCornerRadiusDp.toFloat(),
            range = 4f..32f,
            onValueChange = { v -> onUpdateSettings { it.copy(cardCornerRadiusDp = v.roundToInt()) } },
        )
        ModSwitchRow(
            title = "Animaciones fluidas",
            subtitle = "Transiciones elásticas entre pantallas y menús",
            checked = settings.animationsEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(animationsEnabled = v) } },
        )
        Text("Densidad visual", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(VisualDensity.entries) { d ->
            FilterChip(
                selected = settings.resolvedDensity == d,
                onClick = { onUpdateSettings { it.copy(visualDensity = d.name) } },
                label = { Text(d.label) },
            )
          }
        }
      }

      ModSection.DEVICE_ADAPTIVE -> {
        TubeYouCard(highlighted = true) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Telemetría adaptativa detectada", style = MaterialTheme.typography.titleSmall)
            Text("Modo actual: ${adaptive.deviceCategoryLabel}", style = MaterialTheme.typography.bodySmall)
            Text(
                "Dimensiones: ${adaptive.availableWidthDp.value.roundToInt()} × ${adaptive.availableHeightDp.value.roundToInt()} dp • Clase: ${adaptive.widthSizeClass}",
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                "Densidad: ${adaptive.densityDpi} dpi • Relación: ${String.format(java.util.Locale.US, "%.2f", adaptive.aspectRatio)} • Plegable: ${if (adaptive.isFoldable) "Sí" else "No"}",
                style = MaterialTheme.typography.labelSmall,
            )
          }
        }
        ModSwitchRow(
            title = "Adaptación automática (recomendado)",
            subtitle = "Adapta teléfono, tablet horizontal/vertical y plegables automáticamente",
            checked = settings.autoAdaptDevice,
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoAdaptDevice = v) } },
        )
        Text("Distribución de dispositivo", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(DeviceLayoutOverride.entries) { opt ->
            FilterChip(
                selected = settings.resolvedDeviceOverride == opt,
                onClick = { onUpdateSettings { it.copy(forceDeviceLayout = opt.name) } },
                label = { Text(opt.label) },
            )
          }
        }
        ModSwitchRow(
            title = "Compatibilidad con pantallas plegables",
            subtitle = "Modo Tabletop (vídeo arriba, controles abajo) y Modo Libro",
            checked = settings.foldableSupport,
            onCheckedChange = { v -> onUpdateSettings { it.copy(foldableSupport = v) } },
        )
        ModSliderRow(
            title = "Columnas predeterminadas en tablet",
            valueLabel = "${settings.tabletColumns} cols",
            value = settings.tabletColumns.toFloat(),
            range = 2f..5f,
            onValueChange = { v -> onUpdateSettings { it.copy(tabletColumns = v.roundToInt()) } },
        )
      }

      ModSection.HOME -> {
        ModSliderRow(
            title = "Columnas de Inicio (0 = Automático)",
            valueLabel = if (settings.homeColumns == 0) "Auto" else "${settings.homeColumns}",
            value = settings.homeColumns.toFloat(),
            range = 0f..5f,
            onValueChange = { v -> onUpdateSettings { it.copy(homeColumns = v.roundToInt()) } },
        )
        Text("Tamaño de miniaturas", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ThumbnailSize.entries) { sz ->
            FilterChip(
                selected = settings.resolvedThumbnailSize == sz,
                onClick = { onUpdateSettings { it.copy(homeThumbnailSize = sz.name) } },
                label = { Text(sz.label) },
            )
          }
        }
        ModSwitchRow("Mostrar información del canal", null, settings.homeShowChannel) { v ->
          onUpdateSettings { it.copy(homeShowChannel = v) }
        }
        ModSwitchRow("Mostrar visualizaciones", null, settings.homeShowViews) { v ->
          onUpdateSettings { it.copy(homeShowViews = v) }
        }
        ModSwitchRow("Mostrar fechas de publicación", null, settings.homeShowDate) { v ->
          onUpdateSettings { it.copy(homeShowDate = v) }
        }
        ModSwitchRow("Mostrar duración en miniatura", null, settings.homeShowDuration) { v ->
          onUpdateSettings { it.copy(homeShowDuration = v) }
        }
        ModSwitchRow("Vista previa en miniatura", null, settings.homeMiniPreview) { v ->
          onUpdateSettings { it.copy(homeMiniPreview = v) }
        }
      }

      ModSection.VIDEOS -> {
        Text("Calidad y fidelidad de audio", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(AudioQualityMode.entries) { mode ->
            FilterChip(
                selected = settings.resolvedAudioQualityMode == mode,
                onClick = { onUpdateSettings { it.copy(audioQualityMode = mode.name) } },
                label = { Text(mode.label) },
                shape = CircleShape,
            )
          }
        }
        ModSliderRow(
            title = "Nivel de volumen del reproductor",
            valueLabel = "${settings.audioVolumePercent}%",
            value = settings.audioVolumePercent.toFloat(),
            range = 20f..100f,
            onValueChange = { v -> onUpdateSettings { it.copy(audioVolumePercent = v.roundToInt()) } },
        )
        Text("Calidad preferida en Wi-Fi", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("AUTO", "2160P", "1440P", "1080P", "720P", "480P")) { q ->
            FilterChip(
                selected = settings.preferredQualityWifi == q,
                onClick = { onUpdateSettings { it.copy(preferredQualityWifi = q) } },
                label = { Text(q) },
                shape = CircleShape,
            )
          }
        }
        Text("Calidad preferida en datos móviles", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("AUTO", "720P", "480P", "360P", "240P")) { q ->
            FilterChip(
                selected = settings.preferredQualityCellular == q,
                onClick = { onUpdateSettings { it.copy(preferredQualityCellular = q) } },
                label = { Text(q) },
                shape = CircleShape,
            )
          }
        }
        ModSwitchRow("Reproducción automática", null, settings.autoplayEnabled) { v ->
          onUpdateSettings { it.copy(autoplayEnabled = v) }
        }
        ModSliderRow(
            title = "Velocidad predeterminada",
            valueLabel = "${String.format(java.util.Locale.US, "%.2f", settings.defaultSpeed)}x",
            value = settings.defaultSpeed.toFloat(),
            range = 0.5f..2.0f,
            onValueChange = { v ->
              val snapped = ((v * 4).roundToInt() / 4.0).coerceIn(0.5, 2.0)
              onUpdateSettings { it.copy(defaultSpeed = snapped) }
            },
        )
        ModSwitchRow("Subtítulos activados por defecto", null, settings.captionsEnabled) { v ->
          onUpdateSettings { it.copy(captionsEnabled = v) }
        }
        Text("Tamaño de subtítulos", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(CaptionSize.entries) { c ->
            FilterChip(
                selected = settings.resolvedCaptionSize == c,
                onClick = { onUpdateSettings { it.copy(captionSize = c.name) } },
                label = { Text(c.label) },
            )
          }
        }
        ModSwitchRow(
            title = "Picture-in-Picture (segundo plano permitido)",
            subtitle = "Mantiene la reproducción flotante oficial al salir del reproductor",
            checked = settings.backgroundPlayPip,
            onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundPlayPip = v) } },
        )
      }

      ModSection.PLAYER -> {
        ModSwitchRow("Gestos táctiles y doble toque", "Avanza o retrocede con doble toque", settings.gesturesEnabled) { v ->
          onUpdateSettings { it.copy(gesturesEnabled = v) }
        }
        ModSliderRow(
            title = "Intervalo de doble toque",
            valueLabel = "${settings.doubleTapSeekSec}s",
            value = settings.doubleTapSeekSec.toFloat(),
            range = 5f..30f,
            onValueChange = { v -> onUpdateSettings { it.copy(doubleTapSeekSec = v.roundToInt()) } },
        )
        ModSliderRow(
            title = "Tiempo de ocultación de controles",
            valueLabel = "${settings.controlsHideDelayMs / 1000.0}s",
            value = settings.controlsHideDelayMs.toFloat(),
            range = 1500f..8000f,
            onValueChange = { v -> onUpdateSettings { it.copy(controlsHideDelayMs = v.roundToInt()) } },
        )
        ModSwitchRow("Modo cine predeterminado", null, settings.cinemaModeDefault) { v ->
          onUpdateSettings { it.copy(cinemaModeDefault = v) }
        }
        ModSwitchRow("Orientación automática del reproductor", null, settings.autoRotatePlayer) { v ->
          onUpdateSettings { it.copy(autoRotatePlayer = v) }
        }
      }

      ModSection.SHORTS -> {
        ModSwitchRow("Reproducción automática en Shorts", null, settings.shortsAutoplay) { v ->
          onUpdateSettings { it.copy(shortsAutoplay = v) }
        }
        ModSwitchRow("Interfaz compacta en Shorts", "Reduce el texto superpuesto en pantalla", settings.shortsCompactUi) { v ->
          onUpdateSettings { it.copy(shortsCompactUi = v) }
        }
        ModSwitchRow("Mostrar información del creador", null, settings.shortsShowCreator) { v ->
          onUpdateSettings { it.copy(shortsShowCreator = v) }
        }
      }

      ModSection.NAV_BAR -> {
        Text("Posición de navegación", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(NavMode.entries) { nav ->
            FilterChip(
                selected = settings.resolvedNavMode == nav,
                onClick = { onUpdateSettings { it.copy(navMode = nav.name) } },
                label = { Text(nav.label) },
            )
          }
        }
        ModSwitchRow("Mostrar etiquetas de pestañas", null, settings.navShowLabels) { v ->
          onUpdateSettings { it.copy(navShowLabels = v) }
        }
      }

      ModSection.PERFORMANCE -> {
        Text("Calidad de miniaturas", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ThumbnailQuality.entries) { tq ->
            FilterChip(
                selected = settings.resolvedThumbnailQuality == tq,
                onClick = { onUpdateSettings { it.copy(thumbnailQuality = tq.name) } },
                label = { Text(tq.label) },
            )
          }
        }
        ModSwitchRow("Precarga inteligente permitida", null, settings.preloadEnabled) { v ->
          onUpdateSettings { it.copy(preloadEnabled = v) }
        }
        ModSwitchRow("Ahorro de batería", "Reduce animaciones y precarga en segundo plano", settings.batterySaverMode) { v ->
          onUpdateSettings { it.copy(batterySaverMode = v, animationsEnabled = if (v) false else it.animationsEnabled) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { onClearCache(false) }) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Limpiar caché ($cacheCount)")
          }
        }
      }

      ModSection.PRIVACY -> {
        ModSwitchRow("Guardar historial de reproducción", null, settings.saveWatchHistory) { v ->
          onUpdateSettings { it.copy(saveWatchHistory = v) }
        }
        ModSwitchRow("Guardar historial de búsqueda", null, settings.saveSearchHistory) { v ->
          onUpdateSettings { it.copy(saveSearchHistory = v) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onClearWatchHistory) { Text("Borrar historial vídeos") }
          OutlinedButton(onClick = onClearSearchHistory) { Text("Borrar búsquedas") }
        }
      }

      ModSection.ABOUT -> {
        Text("TubeYou", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Versión: 2.5.0-Mod • Android 16 Material 3 Expressive", style = MaterialTheme.typography.bodyMedium)
        Text(
            "Cliente adaptable construido con Kotlin, Jetpack Compose, Material 3 Expressive (MotionScheme), Liquid Glass, Fluent Design, audio con AudioFocus de alta fidelidad, Room, Retrofit, Credential Manager, OAuth 2.0, Firebase Firestore y YouTube Data API v3 / IFrame Player API.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Registro de cambios v2.5.0: Interfaz completa adaptada a Material 3 Expressive con formas orgánicas y física elástica, mejora de calidad y enfoque de audio multimedia, y detección automática para tablets y plegables.",
            style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  }
}

@Composable
fun ModSwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
  Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
fun ModSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(title, style = MaterialTheme.typography.bodyMedium)
      Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
    Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
  }
}
