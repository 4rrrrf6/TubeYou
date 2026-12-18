package com.example.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.mediarouter.media.MediaRouter
import coil.compose.AsyncImage
import com.example.model.DesignStyle
import com.example.model.ThumbnailSize
import com.example.model.UserPlaylist
import com.example.model.UserSettings
import com.example.model.ViewingProfile
import com.example.model.YouTubeVideo
import com.example.ui.theme.LocalTubeYouTokens
import com.example.ui.theme.parseHexColor

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Shape
import com.example.model.YouTubePlaylistSummary

@Composable
fun TubeYouBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
  val tokens = LocalTubeYouTokens.current
  val isGlass = tokens.designStyle == DesignStyle.LIQUID_GLASS
  Box(
      modifier =
          if (isGlass) {
            modifier.background(Brush.verticalGradient(colors = tokens.surfaceBackdropBrushColors))
          } else {
            modifier.background(MaterialTheme.colorScheme.background)
          }
  ) {
    if (isGlass && tokens.glassOrbColors.size >= 3) {
      Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier.align(Alignment.TopStart)
                    .offset(x = (-60).dp, y = 20.dp)
                    .size(320.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0.0f to tokens.glassOrbColors[0],
                            0.42f to tokens.glassOrbColors[0].copy(alpha = tokens.glassOrbColors[0].alpha * 0.55f),
                            0.74f to tokens.glassOrbColors[0].copy(alpha = tokens.glassOrbColors[0].alpha * 0.16f),
                            1.0f to Color.Transparent,
                        )
                    )
        )
        Box(
            modifier =
                Modifier.align(Alignment.CenterEnd)
                    .offset(x = 80.dp, y = (-70).dp)
                    .size(360.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0.0f to tokens.glassOrbColors[1],
                            0.42f to tokens.glassOrbColors[1].copy(alpha = tokens.glassOrbColors[1].alpha * 0.55f),
                            0.74f to tokens.glassOrbColors[1].copy(alpha = tokens.glassOrbColors[1].alpha * 0.16f),
                            1.0f to Color.Transparent,
                        )
                    )
        )
        Box(
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 60.dp)
                    .size(310.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0.0f to tokens.glassOrbColors[2],
                            0.42f to tokens.glassOrbColors[2].copy(alpha = tokens.glassOrbColors[2].alpha * 0.55f),
                            0.74f to tokens.glassOrbColors[2].copy(alpha = tokens.glassOrbColors[2].alpha * 0.16f),
                            1.0f to Color.Transparent,
                        )
                    )
        )
      }
    }
    content()
  }
}

@Composable
fun LiquidGlassBarSurface(
    shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
  val tokens = LocalTubeYouTokens.current
  val isGlass = tokens.designStyle == DesignStyle.LIQUID_GLASS
  val container =
      if (isGlass) {
        MaterialTheme.colorScheme.surface.copy(alpha = (1f - tokens.glassAlpha * 0.88f).coerceIn(0.32f, 0.78f))
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      }
  val border =
      if (isGlass) {
        BorderStroke(1.15.dp, Brush.linearGradient(tokens.specularBorderColors))
      } else {
        null
      }
  Surface(
      modifier = modifier,
      shape = shape,
      color = container,
      border = border,
      shadowElevation = if (isGlass) 14.dp else 0.dp,
      tonalElevation = if (isGlass) 0.dp else 3.dp,
  ) {
    Box(
        modifier =
            if (isGlass) {
              Modifier.background(Brush.verticalGradient(tokens.glassSheenColors))
            } else Modifier
    ) {
      content()
    }
  }
}

@Composable
fun FloatingTubeYouNavBar(
    tabs: List<TubeYouTab>,
    selectedTab: TubeYouTab?,
    onSelectTab: (TubeYouTab) -> Unit,
    modifier: Modifier = Modifier,
) {
  val tokens = LocalTubeYouTokens.current
  val isGlass = tokens.designStyle == DesignStyle.LIQUID_GLASS
  val barColor =
      if (isGlass) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = (1f - tokens.glassAlpha * 0.65f).coerceIn(0.45f, 0.86f)
        )
      } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
      }
  val barBorder =
      if (isGlass) {
        BorderStroke(1.1.dp, Brush.linearGradient(tokens.specularBorderColors))
      } else {
        null
      }

  Surface(
      modifier = modifier,
      shape = CircleShape,
      color = barColor,
      border = barBorder,
      shadowElevation = if (isGlass) 16.dp else 6.dp,
      tonalElevation = if (isGlass) 0.dp else 4.dp,
  ) {
    Row(
        modifier =
            Modifier.then(
                    if (isGlass) Modifier.background(Brush.verticalGradient(tokens.glassSheenColors))
                    else Modifier
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEach { tab ->
        val isSelected = selectedTab == tab
        val pillBg =
            if (isSelected) MaterialTheme.colorScheme.primary
            else Color.Transparent
        val contentTint =
            if (isSelected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant

        Surface(
            onClick = { onSelectTab(tab) },
            shape = CircleShape,
            color = pillBg,
            modifier = Modifier.testTag("nav_${tab.route}"),
        ) {
          Row(
              modifier =
                  Modifier.height(48.dp)
                      .padding(horizontal = if (isSelected) 14.dp else 13.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = contentTint,
                modifier = Modifier.size(22.dp),
            )
            androidx.compose.animation.AnimatedVisibility(visible = isSelected) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    color = contentTint,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun TubeYouCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalTubeYouTokens.current
  val isGlass = tokens.designStyle == DesignStyle.LIQUID_GLASS
  val containerColor =
      when (tokens.designStyle) {
        DesignStyle.MATERIAL_3 ->
            if (highlighted) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        DesignStyle.LIQUID_GLASS ->
            if (highlighted) tokens.accent.copy(alpha = 0.24f)
            else MaterialTheme.colorScheme.surface.copy(alpha = (1f - tokens.glassAlpha).coerceIn(0.28f, 0.76f))
        DesignStyle.FLUENT ->
            if (highlighted) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
      }

  val shape = RoundedCornerShape(tokens.cardCornerRadius)
  val border =
      when {
        isGlass -> BorderStroke(tokens.borderWidth, Brush.linearGradient(tokens.specularBorderColors))
        tokens.designStyle == DesignStyle.FLUENT && tokens.borderWidth > 0.dp ->
            BorderStroke(tokens.borderWidth, tokens.borderColor)
        else -> null
      }

  Surface(
      modifier = modifier,
      shape = shape,
      color = containerColor,
      border = border,
      tonalElevation = if (tokens.designStyle == DesignStyle.MATERIAL_3) 2.dp else 0.dp,
      shadowElevation = if (isGlass) 10.dp else 0.dp,
  ) {
    Column(
        modifier =
            if (isGlass) {
              Modifier.background(Brush.verticalGradient(tokens.glassSheenColors))
            } else Modifier,
        content = content,
    )
  }
}

@Composable
fun VideoFeedCard(
    video: YouTubeVideo,
    settings: UserSettings,
    onClick: () -> Unit,
    onWatchLater: () -> Unit,
    onSaveOffline: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onChannelClick: (() -> Unit)? = null,
) {
  var menuOpen by remember { mutableStateOf(false) }
  val ratio =
      when (settings.resolvedThumbnailSize) {
        ThumbnailSize.COMPACT -> 16f / 9f
        ThumbnailSize.STANDARD -> 16f / 9f
        ThumbnailSize.LARGE -> 16f / 10f
      }
  val tokens = LocalTubeYouTokens.current

  TubeYouCard(
      modifier =
          Modifier.fillMaxWidth()
              .clickable(onClick = onClick)
              .testTag("video_card_${video.id}")
  ) {
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .aspectRatio(ratio)
                .clip(
                    RoundedCornerShape(
                        topStart = tokens.cardCornerRadius,
                        topEnd = tokens.cardCornerRadius,
                    )
                )
    ) {
      AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
      )
      if (video.isShort) {
        Surface(
            color = tokens.accent.copy(alpha = 0.92f),
            shape = CircleShape,
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        ) {
          Text(
              "SHORT",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      if (settings.homeShowDuration && video.durationText.isNotBlank()) {
        Surface(
            color = if (video.isLive) MaterialTheme.colorScheme.error else Color.Black.copy(alpha = 0.80f),
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
        ) {
          Text(
              video.durationText,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
      if (settings.homeShowChannel && video.channelAvatarUrl.isNotBlank()) {
        AsyncImage(
            model = video.channelAvatarUrl,
            contentDescription = video.channelTitle,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.padding(end = 10.dp, top = 2.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .then(
                        if (onChannelClick != null) Modifier.clickable { onChannelClick() }
                        else Modifier
                    ),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = video.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val metaParts = buildList {
          if (settings.homeShowChannel && video.channelTitle.isNotBlank()) add(video.channelTitle)
          if (settings.homeShowViews && video.viewCountText.isNotBlank()) add(video.viewCountText)
          if (settings.homeShowDate && video.publishedAtText.isNotBlank()) add(video.publishedAtText)
        }
        if (metaParts.isNotEmpty()) {
          Text(
              text = metaParts.joinToString(" • "),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier =
                  if (onChannelClick != null) Modifier.clickable { onChannelClick() } else Modifier,
          )
        }
      }
      Box {
        IconButton(onClick = { menuOpen = true }) {
          Icon(Icons.Default.MoreVert, contentDescription = "Opciones del vídeo")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
          DropdownMenuItem(
              text = { Text("Guardar en Ver más tarde") },
              onClick = {
                menuOpen = false
                onWatchLater()
              },
          )
          DropdownMenuItem(
              text = { Text("Añadir a lista de reproducción") },
              onClick = {
                menuOpen = false
                onAddToPlaylist()
              },
          )
          DropdownMenuItem(
              text = { Text("Guardar metadatos sin conexión") },
              onClick = {
                menuOpen = false
                onSaveOffline()
              },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayerBar(
    playerState: PlayerSessionState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit,
) {
  val video = playerState.currentVideo ?: return
  val playCorner by animateDpAsState(
      targetValue = if (playerState.isPlaying) 12.dp else 24.dp,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "miniPlayMorph",
  )
  val progress =
      if (playerState.durationSec > 0) {
        (playerState.currentPositionSec.toFloat() / playerState.durationSec.toFloat()).coerceIn(0f, 1f)
      } else 0f

  TubeYouCard(
      highlighted = true,
      modifier =
          Modifier.fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .clickable(onClick = onExpand)
              .testTag("mini_player_bar"),
  ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.width(68.dp).height(42.dp).clip(RoundedCornerShape(12.dp)),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
            video.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            video.channelTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
      }
      FilledTonalIconButton(
          onClick = onTogglePlay,
          shape = RoundedCornerShape(playCorner),
      ) {
        Icon(
            imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
        )
      }
      IconButton(onClick = onClose) {
        Icon(Icons.Default.Close, contentDescription = "Cerrar reproductor")
      }
    }
    if (progress > 0f) {
      LinearWavyProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 6.dp),
      )
    }
  }
}

@Composable
fun CastPickerDialog(
    routes: List<MediaRouter.RouteInfo>,
    activeRouteName: String?,
    onSelectRoute: (MediaRouter.RouteInfo) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
              if (activeRouteName != null) Icons.Default.CastConnected else Icons.Default.Cast,
              contentDescription = null,
          )
          Spacer(Modifier.width(8.dp))
          Text("Transmitir a dispositivo")
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (activeRouteName != null) {
            Text("Conectado actualmente a: $activeRouteName", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
              Text("Desconectar")
            }
            HorizontalDivider()
          }
          if (routes.isEmpty()) {
            Text(
                "No se detectaron receptores Chromecast/DLNA cercanos en la red actual. Puedes abrir la configuración de pantalla inalámbrica de Android.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            routes.forEach { route ->
              Surface(
                  onClick = {
                    onSelectRoute(route)
                    onDismiss()
                  },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Default.Tv, contentDescription = null)
                  Spacer(Modifier.width(10.dp))
                  Text(route.name, style = MaterialTheme.typography.bodyMedium)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
            onClick = {
              try {
                context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS))
              } catch (_: Exception) {
              }
              onDismiss()
            }
        ) {
          Text("Ajustes Cast Android")
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text("Cerrar") }
      },
  )
}

@Composable
fun PlaylistPickerDialog(
    video: YouTubeVideo,
    playlists: List<UserPlaylist>,
    oauthPlaylists: List<YouTubePlaylistSummary> = emptyList(),
    isYouTubeOAuthConnected: Boolean = false,
    isWatchLater: Boolean = false,
    onToggleWatchLater: (() -> Unit)? = null,
    onSelectPlaylist: (UserPlaylist) -> Unit,
    onSelectOAuthPlaylist: ((YouTubePlaylistSummary) -> Unit)? = null,
    onConnectYouTubeOAuth: (() -> Unit)? = null,
    onCreatePlaylist: (title: String, desc: String) -> Unit,
    onDismiss: () -> Unit,
) {
  var newTitle by remember { mutableStateOf("") }
  AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text("Guardar en lista") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
              text = video.title,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
          )
          LazyColumn(
              modifier = Modifier.fillMaxWidth().height(230.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (onToggleWatchLater != null) {
              item(key = "wl_row") {
                Surface(
                    onClick = {
                      onToggleWatchLater()
                      onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color =
                        if (isWatchLater) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                      modifier = Modifier.padding(12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Icon(Icons.Default.WatchLater, contentDescription = null, modifier = Modifier.size(20.dp))
                      Text("Ver más tarde", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    if (isWatchLater) {
                      Icon(Icons.Default.CheckCircle, contentDescription = "Guardado", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                  }
                }
              }
            }

            if (oauthPlaylists.isNotEmpty()) {
              item(key = "yt_pl_header") {
                Text(
                    "Tus listas de YouTube",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
              }
              items(oauthPlaylists, key = { "ytpl_${it.id}" }) { pl ->
                Surface(
                    onClick = {
                      onSelectOAuthPlaylist?.invoke(pl)
                      onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                      modifier = Modifier.padding(12.dp),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(pl.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text("${pl.itemCount} vídeos • YouTube", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            } else if (!isYouTubeOAuthConnected && onConnectYouTubeOAuth != null) {
              item(key = "yt_connect_row") {
                Surface(
                    onClick = {
                      onDismiss()
                      onConnectYouTubeOAuth()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                      modifier = Modifier.padding(12.dp),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text("Cargar mis listas de YouTube", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                      Text("Conecta OAuth 2.0 para ver y guardar en tus listas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                  }
                }
              }
            }

            if (playlists.isNotEmpty()) {
              item(key = "ty_pl_header") {
                Text(
                    "Listas en TubeYou",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
              }
              items(playlists, key = { "typl_${it.id}" }) { pl ->
                val alreadyIn = pl.videoIds.contains(video.id)
                Surface(
                    onClick = {
                      onSelectPlaylist(pl)
                      onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color =
                        if (alreadyIn) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                      modifier = Modifier.padding(12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(pl.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text("${pl.videoIds.size} vídeos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (alreadyIn) {
                      Icon(Icons.Default.CheckCircle, contentDescription = "En la lista", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                  }
                }
              }
            }
          }
          HorizontalDivider()
          OutlinedTextField(
              value = newTitle,
              onValueChange = { newTitle = it },
              label = { Text("Nueva lista de reproducción") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
            onClick = {
              if (newTitle.isNotBlank()) {
                onCreatePlaylist(newTitle.trim(), "")
                onDismiss()
              }
            },
            enabled = newTitle.isNotBlank(),
        ) {
          Text("Crear y guardar")
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text("Cerrar") }
      },
  )
}

@Composable
fun ProfileSwitcherDialog(
    profiles: List<ViewingProfile>,
    activeProfileId: String,
    onSelectProfile: (ViewingProfile) -> Unit,
    onCreateProfile: (name: String, colorHex: String, kidsSafe: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
  var newName by remember { mutableStateOf("") }
  var kidsSafe by remember { mutableStateOf(false) }

  AlertDialog(
      onDismissRequest = onDismiss,
      title = { Text("Perfiles de visualización") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          profiles.forEach { profile ->
            val selected = profile.id == activeProfileId
            Surface(
                onClick = {
                  onSelectProfile(profile)
                  onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                      modifier =
                          Modifier.size(32.dp)
                              .clip(CircleShape)
                              .background(parseHexColor(profile.avatarColorHex)),
                      contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                  }
                  Spacer(Modifier.width(10.dp))
                  Column {
                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                    if (profile.kidsSafeMode) {
                      Text("Modo Seguro", style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
                if (selected) Text("Activo", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
          HorizontalDivider()
          OutlinedTextField(
              value = newName,
              onValueChange = { newName = it },
              label = { Text("Crear nuevo perfil") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
          )
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Filtro de seguridad (SafeSearch)", style = MaterialTheme.typography.bodySmall)
            Switch(checked = kidsSafe, onCheckedChange = { kidsSafe = it })
          }
        }
      },
      confirmButton = {
        Button(
            onClick = {
              if (newName.isNotBlank()) {
                onCreateProfile(newName, "#7C4DFF", kidsSafe)
                onDismiss()
              }
            },
            enabled = newName.isNotBlank(),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Crear perfil")
        }
      },
      dismissButton = {
        TextButton(onClick = onDismiss) { Text("Cerrar") }
      },
  )
}

@Composable
fun NotificationsDialog(
    notifications: List<SmartNotificationItem>,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onDismiss: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf("Todo") }
  val tabs = listOf("Todo", "Suscripciones", "Recomendados")
  val filtered =
      when (selectedTab) {
        "Suscripciones" -> notifications.filter { it.category.contains("Suscrip", ignoreCase = true) }
        "Recomendados" -> notifications.filter { !it.category.contains("Suscrip", ignoreCase = true) }
        else -> notifications
      }

  AlertDialog(
      onDismissRequest = onDismiss,
      title = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Notificaciones", fontWeight = FontWeight.Bold)
          }
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tabs) { tab ->
              FilterChip(
                  selected = selectedTab == tab,
                  onClick = { selectedTab = tab },
                  label = { Text(tab) },
                  shape = CircleShape,
              )
            }
          }
          if (filtered.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                  Icons.Outlined.NotificationsNone,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(42.dp),
              )
              Text(
                  "Tus notificaciones de YouTube aparecerán aquí",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                  "Suscríbete a canales para recibir avisos reales cuando suban nuevos vídeos.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(filtered, key = { it.id }) { item ->
                val v = item.video
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = v != null) {
                              v?.let {
                                onSelectVideo(it)
                                onDismiss()
                              }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                      modifier =
                          Modifier.size(6.dp)
                              .clip(CircleShape)
                              .background(MaterialTheme.colorScheme.primary)
                  )
                  val avatarUrl = item.avatarUrl.ifBlank { v?.channelAvatarUrl.orEmpty() }
                  if (avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(36.dp).clip(CircleShape),
                    )
                  } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.title.take(1).uppercase().ifBlank { "Y" },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            item.title,
                            item.timeText.ifBlank { v?.publishedAtText.orEmpty() }.takeIf { it.isNotBlank() },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (v != null && v.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = v.thumbnailUrl,
                        contentDescription = v.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.width(86.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = onDismiss) { Text("Cerrar") }
      },
  )
}
