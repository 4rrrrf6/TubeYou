package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.data.firebase.AuthManager
import com.example.model.AudioQualityMode
import com.example.model.DesignStyle
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.ui.theme.LocalTubeYouTokens

enum class StandardSettingsCategory(val title: String, val icon: ImageVector) {
  GENERAL("General", Icons.Default.Tune),
  PLAYBACK("Reproducción y rendimiento", Icons.Default.PlayCircle),
  NOTIFICATIONS("Notificaciones", Icons.Default.Notifications),
  PRIVACY("Privacidad y datos", Icons.Default.Security),
  ACCOUNT("Cuenta", Icons.Default.AccountCircle),
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    userProfile: UserProfile?,
    adaptive: DeviceAdaptiveProfile,
    cacheCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenTubeYouMod: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onConnectYouTubeOAuth: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearCache: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onSignOutOverride: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler { onBack() }
  }
  val tokens = LocalTubeYouTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var selectedCategory by remember { mutableStateOf(StandardSettingsCategory.GENERAL) }

  val notificationPermLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onUpdateSettings { it.copy(notifySubscriptions = granted) }
      }

  // Featured TubeYou Mod Entry (MUST APPEAR IN THE FIRST ROW)
  val tubeYouModRow: @Composable () -> Unit = {
    TubeYouCard(
        highlighted = true,
        modifier =
            Modifier.fillMaxWidth()
                .clickable(onClick = onOpenTubeYouMod)
                .testTag("tubeyou_mod_entry_card"),
    ) {
      Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
            color = tokens.accent,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(50.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = "TubeYou Mod",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TubeYou Mod", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = CircleShape,
            ) {
              Text(
                  "M3 Expressive",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Text(
              "Estilos M3 / Liquid Glass / Fluent, tablet, plegables, reproductor y ajustes avanzados",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Abrir TubeYou Mod",
        )
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      if (onBack != null) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
      }
      Text(
          "Ajustes",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }

    if (adaptive.useDualPaneSettings) {
      // Two-pane Tablet Settings Layout
      Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(0.42f).fillMaxHeight(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // FIRST ROW: TubeYou Mod
          item { tubeYouModRow() }
          item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
          items(StandardSettingsCategory.entries) { cat ->
            TubeYouCard(
                highlighted = cat == selectedCategory,
                modifier = Modifier.fillMaxWidth().clickable { selectedCategory = cat },
            ) {
              Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(cat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(cat.title, style = MaterialTheme.typography.titleSmall)
              }
            }
          }
        }
        LazyColumn(
            modifier = Modifier.weight(0.58f).fillMaxHeight(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            StandardCategoryContent(
                category = selectedCategory,
                settings = settings,
                userProfile = userProfile,
                cacheCount = cacheCount,
                onUpdateSettings = onUpdateSettings,
                onOpenProfileSwitcher = onOpenProfileSwitcher,
                onConnectYouTubeOAuth = onConnectYouTubeOAuth,
                onClearWatchHistory = onClearWatchHistory,
                onClearSearchHistory = onClearSearchHistory,
                onClearCache = onClearCache,
                onRequestNotificationPermission = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
                onSwitchAccount = {
                  AuthManager.onGoogleSignInClicked(
                      context = context,
                      credentialManager = credentialManager,
                      onAuthSuccess = { onShowMessage("Cuenta actualizada") },
                      onAuthError = { err -> onShowMessage(err) },
                      scope = scope,
                  )
                },
                onSignOut = {
                  if (onSignOutOverride != null) onSignOutOverride()
                  else AuthManager.signOut(credentialManager, scope)
                },
            )
          }
        }
      }
    } else {
      // Phone Single-Column Settings Layout
      LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // FIRST ROW: TubeYou Mod
        item { tubeYouModRow() }
        items(StandardSettingsCategory.entries) { cat ->
          TubeYouCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(cat.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(cat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              HorizontalDivider()
              StandardCategoryContent(
                  category = cat,
                  settings = settings,
                  userProfile = userProfile,
                  cacheCount = cacheCount,
                  onUpdateSettings = onUpdateSettings,
                  onOpenProfileSwitcher = onOpenProfileSwitcher,
                  onConnectYouTubeOAuth = onConnectYouTubeOAuth,
                  onClearWatchHistory = onClearWatchHistory,
                  onClearSearchHistory = onClearSearchHistory,
                  onClearCache = onClearCache,
                  onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                  },
                  onSwitchAccount = {
                    AuthManager.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { onShowMessage("Cuenta actualizada") },
                        onAuthError = { err -> onShowMessage(err) },
                        scope = scope,
                    )
                  },
                  onSignOut = {
                    if (onSignOutOverride != null) onSignOutOverride()
                    else AuthManager.signOut(credentialManager, scope)
                  },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StandardCategoryContent(
    category: StandardSettingsCategory,
    settings: UserSettings,
    userProfile: UserProfile?,
    cacheCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onConnectYouTubeOAuth: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearCache: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    when (category) {
      StandardSettingsCategory.GENERAL -> {
        Text("Apariencia", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ThemeMode.entries) { mode ->
            FilterChip(
                selected = settings.resolvedThemeMode == mode,
                onClick = { onUpdateSettings { it.copy(themeMode = mode.name) } },
                label = { Text(mode.label) },
            )
          }
        }
        Text("Estilo de diseño", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(DesignStyle.entries) { style ->
            FilterChip(
                selected = settings.resolvedDesignStyle == style,
                onClick = { onUpdateSettings { it.copy(designStyle = style.name) } },
                label = { Text(style.label) },
                modifier = Modifier.testTag("settings_style_${style.name.lowercase()}"),
            )
          }
        }
        ModSwitchRow(
            "Colores dinámicos del sistema",
            "Aplica el acento de tu fondo de pantalla en Android 12+ en todos los estilos",
            settings.dynamicColors,
        ) { enabled ->
          onUpdateSettings { it.copy(dynamicColors = enabled) }
        }
        Text("Ubicación / Región del catálogo", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("ES", "US", "MX", "AR", "CO", "GB", "JP")) { region ->
            FilterChip(
                selected = settings.preferredRegion == region,
                onClick = { onUpdateSettings { it.copy(preferredRegion = region) } },
                label = { Text(region) },
            )
          }
        }
        Text("Idioma preferido", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("es" to "Español", "en" to "English", "pt" to "Português", "fr" to "Français")) { (code, name) ->
            FilterChip(
                selected = settings.preferredLanguage == code,
                onClick = { onUpdateSettings { it.copy(preferredLanguage = code) } },
                label = { Text(name) },
            )
          }
        }
        ModSwitchRow("Reproducción automática", null, settings.autoplayEnabled) { v ->
          onUpdateSettings { it.copy(autoplayEnabled = v) }
        }
      }

      StandardSettingsCategory.PLAYBACK -> {
        Text("Calidad de audio", style = MaterialTheme.typography.labelLarge)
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
        Text("Calidad de vídeo (Wi-Fi)", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf("AUTO", "2160P", "1080P", "720P", "480P")) { q ->
            FilterChip(
                selected = settings.preferredQualityWifi == q,
                onClick = { onUpdateSettings { it.copy(preferredQualityWifi = q) } },
                label = { Text(q) },
                shape = CircleShape,
            )
          }
        }
        ModSwitchRow("Subtítulos activados", null, settings.captionsEnabled) { v ->
          onUpdateSettings { it.copy(captionsEnabled = v) }
        }
        ModSwitchRow("Picture-in-Picture (reproducción continua)", null, settings.backgroundPlayPip) { v ->
          onUpdateSettings { it.copy(backgroundPlayPip = v) }
        }
      }

      StandardSettingsCategory.NOTIFICATIONS -> {
        ModSwitchRow("Suscripciones", "Avisos de nuevos vídeos de tus canales", settings.notifySubscriptions) { v ->
          onUpdateSettings { it.copy(notifySubscriptions = v) }
        }
        ModSwitchRow("Recomendaciones inteligentes", null, settings.notifyRecommendations) { v ->
          onUpdateSettings { it.copy(notifyRecommendations = v) }
        }
        ModSwitchRow("Respuestas y actividad", null, settings.notifyReplies) { v ->
          onUpdateSettings { it.copy(notifyReplies = v) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          OutlinedButton(onClick = onRequestNotificationPermission) {
            Text("Conceder permiso de notificaciones Android")
          }
        }
      }

      StandardSettingsCategory.PRIVACY -> {
        ModSwitchRow("Pausar historial de reproducción", null, !settings.saveWatchHistory) { paused ->
          onUpdateSettings { it.copy(saveWatchHistory = !paused) }
        }
        ModSwitchRow("Pausar historial de búsqueda", null, !settings.saveSearchHistory) { paused ->
          onUpdateSettings { it.copy(saveSearchHistory = !paused) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onClearWatchHistory) { Text("Borrar historial") }
          OutlinedButton(onClick = onClearSearchHistory) { Text("Borrar búsquedas") }
        }
        OutlinedButton(onClick = { onClearCache(false) }) {
          Text("Limpiar caché Room ($cacheCount elementos)")
        }
      }

      StandardSettingsCategory.ACCOUNT -> {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          if (!userProfile?.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = userProfile.photoUrl,
                contentDescription = "Avatar",
                modifier = Modifier.size(44.dp).clip(CircleShape),
            )
          }
          Column {
            Text(userProfile?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google", style = MaterialTheme.typography.titleSmall)
            Text(userProfile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        OutlinedButton(
            onClick = onConnectYouTubeOAuth,
            modifier = Modifier.fillMaxWidth().testTag("settings_youtube_oauth_button"),
        ) {
          Text("Autorizar / sincronizar YouTube (OAuth 2.0)")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onOpenProfileSwitcher) { Text("Perfiles") }
          OutlinedButton(onClick = onSwitchAccount) { Text("Cambiar cuenta") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) { Text("Cerrar sesión") }
        }
      }
    }
  }
}
