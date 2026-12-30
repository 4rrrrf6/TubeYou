package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.model.ChannelSubscription
import com.example.model.LibraryEntry
import com.example.model.UserPlaylist
import com.example.model.UserProfile
import com.example.model.ViewingProfile
import com.example.model.YouTubeChannel
import com.example.model.YouTubePlaylistSummary
import com.example.model.YouTubeVideo
import com.example.player.CompactVideoRow
import com.example.ui.theme.LocalTubeYouTokens

@Composable
fun LibraryScreen(
    userProfile: UserProfile?,
    viewingProfiles: List<ViewingProfile>,
    activeProfileId: String,
    libraryEntries: List<LibraryEntry>,
    offlineSaved: List<YouTubeVideo>,
    playlists: List<UserPlaylist>,
    subscriptions: List<ChannelSubscription>,
    oauthPlaylists: List<YouTubePlaylistSummary>,
    oauthChannels: List<YouTubeChannel>,
    youtubeOAuthConnected: Boolean = false,
    youtubeLikedVideos: List<YouTubeVideo> = emptyList(),
    adaptive: DeviceAdaptiveProfile,
    onOpenSettings: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit = { _, _ -> },
    onOpenYouTubePlaylist: (YouTubePlaylistSummary) -> Unit = {},
    onCreatePlaylist: (title: String, desc: String) -> Unit,
    onConnectYouTubeOAuth: () -> Unit,
) {
  val tokens = LocalTubeYouTokens.current
  val activeProf = viewingProfiles.firstOrNull { it.id == activeProfileId }
  val historyItems = libraryEntries.filter { it.watched }
  val mergedLikedVideos =
      remember(libraryEntries, youtubeLikedVideos) {
        (youtubeLikedVideos + libraryEntries.filter { it.liked }.map { it.toYouTubeVideo() })
            .distinctBy { it.id }
      }
  val watchLaterItems = libraryEntries.filter { it.watchLater }

  var showNewPlaylistDialog by remember { mutableStateOf(false) }

  val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  LazyVerticalGrid(
      columns = GridCells.Fixed(adaptive.libraryGridColumns),
      contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp + navBottom),
      verticalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
      horizontalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
      modifier = Modifier.fillMaxSize().testTag("library_grid"),
  ) {
    // Google Profile & Multiple Viewing Profiles Header
    item(span = { GridItemSpan(maxLineSpan) }) {
      TubeYouCard(highlighted = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (!userProfile?.photoUrl.isNullOrBlank()) {
              AsyncImage(
                  model = userProfile.photoUrl,
                  contentDescription = "Avatar de perfil",
                  modifier = Modifier.size(52.dp).clip(CircleShape),
              )
            } else {
              Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(32.dp))
              }
            }
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                  text = userProfile?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
              )
              Text(
                  text = "Perfil activo: ${activeProf?.name ?: "Principal"}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
              )
              if (!userProfile?.email.isNullOrBlank()) {
                Text(
                    text = userProfile.email,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onOpenProfileSwitcher, shape = CircleShape) {
              Text("Perfiles")
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = onOpenSettings,
                shape = CircleShape,
                colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                modifier = Modifier.testTag("library_settings_button"),
            ) {
              Icon(Icons.Default.Settings, contentDescription = "Ajustes")
            }
          }
        }
      }
    }

    if (!youtubeOAuthConnected) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        TubeYouCard(highlighted = true) {
          Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
                "Sincroniza tu cuenta real de YouTube (OAuth 2.0)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Conecta los permisos oficiales de YouTube Data API v3 para cargar tus listas, suscripciones y vídeos con Me gusta reales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onConnectYouTubeOAuth,
                shape = CircleShape,
                modifier = Modifier.testTag("library_connect_youtube_oauth_button"),
            ) {
              Text("Conectar YouTube")
            }
          }
        }
      }
    }

    // History Section (honest local-only disclaimer)
    item(span = { GridItemSpan(maxLineSpan) }) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SectionHeader(icon = Icons.Default.History, title = "Historial local en TubeYou (${historyItems.size})")
        Text(
            "YouTube Data API v3 no ofrece acceso oficial al historial completo de reproducción de tu cuenta.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (historyItems.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHintCard("Aún no has reproducido vídeos en este perfil.")
      }
    } else {
      items(historyItems.take(8), key = { "hist_${it.id}" }) { entry ->
        CompactVideoRow(video = entry.toYouTubeVideo(), onClick = { onSelectVideo(entry.toYouTubeVideo()) })
      }
    }

    // Watch Later Section
    item(span = { GridItemSpan(maxLineSpan) }) {
      SectionHeader(icon = Icons.Default.WatchLater, title = "Ver más tarde (${watchLaterItems.size})")
    }
    if (watchLaterItems.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHintCard("Guarda vídeos para verlos luego desde cualquier tarjeta.")
      }
    } else {
      items(watchLaterItems, key = { "wl_${it.id}" }) { entry ->
        CompactVideoRow(video = entry.toYouTubeVideo(), onClick = { onSelectVideo(entry.toYouTubeVideo()) })
      }
    }

    // Liked Videos Section (real OAuth YouTube likes + local likes)
    item(span = { GridItemSpan(maxLineSpan) }) {
      SectionHeader(icon = Icons.Default.ThumbUp, title = "Vídeos que me gustan (${mergedLikedVideos.size})")
    }
    if (mergedLikedVideos.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHintCard("Los vídeos y Shorts a los que des 'Me gusta' aparecerán aquí.")
      }
    } else {
      items(mergedLikedVideos.take(10), key = { "like_${it.id}" }) { video ->
        CompactVideoRow(video = video, onClick = { onSelectVideo(video) })
      }
    }

    // Offline Cached Metadata Section
    item(span = { GridItemSpan(maxLineSpan) }) {
      SectionHeader(
          icon = Icons.Default.DownloadDone,
          title = "Guardados sin conexión — Metadatos (${offlineSaved.size})",
      )
    }
    if (offlineSaved.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        EmptyHintCard("Guarda fichas de vídeos en Room para consultarlos sin conexión (respetando Términos de YouTube).")
      }
    } else {
      items(offlineSaved, key = { "off_${it.id}" }) { video ->
        CompactVideoRow(video = video, onClick = { onSelectVideo(video) })
      }
    }

    // Playlists Section
    item(span = { GridItemSpan(maxLineSpan) }) {
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
      ) {
        SectionHeader(
            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
            title = "Listas de reproducción (${playlists.size + oauthPlaylists.size})",
        )
        FilledTonalIconButton(onClick = { showNewPlaylistDialog = true }, shape = CircleShape) {
          Icon(Icons.Default.Add, contentDescription = "Crear lista")
        }
      }
    }
    items(playlists, key = { "pl_${it.id}" }) { pl ->
      TubeYouCard {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(pl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text("${pl.videoIds.size} vídeos • Sincronizada", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
    items(oauthPlaylists, key = { "ytpl_${it.id}" }) { pl ->
      TubeYouCard(
          modifier = Modifier.fillMaxWidth().clickable { onOpenYouTubePlaylist(pl) }
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(pl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text("${pl.itemCount} vídeos • YouTube OAuth • Ver", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
      }
    }

    // Subscriptions Section
    item(span = { GridItemSpan(maxLineSpan) }) {
      SectionHeader(
          icon = Icons.Default.Subscriptions,
          title = "Suscripciones (${subscriptions.size + oauthChannels.size})",
      )
    }
    items(subscriptions, key = { "sub_${it.id}" }) { sub ->
      TubeYouCard(
          modifier = Modifier.fillMaxWidth().clickable { onOpenChannel(sub.channelId, sub.channelTitle) }
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(sub.channelTitle, style = MaterialTheme.typography.titleSmall)
          Text(if (sub.notificationsEnabled) "Avisos activos • Abrir canal" else "Silenciado • Abrir canal", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
    items(oauthChannels, key = { "ytsub_${it.id}" }) { ch ->
      TubeYouCard(
          modifier = Modifier.fillMaxWidth().clickable { onOpenChannel(ch.id, ch.title) }
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(ch.title, style = MaterialTheme.typography.titleSmall)
          Text(ch.subscriberCountText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
      }
    }
  }

  if (showNewPlaylistDialog) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { showNewPlaylistDialog = false },
        title = { Text("Nueva lista de reproducción") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true)
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción") })
          }
        },
        confirmButton = {
          Button(
              onClick = {
                if (title.isNotBlank()) {
                  onCreatePlaylist(title, desc)
                  showNewPlaylistDialog = false
                }
              },
              enabled = title.isNotBlank(),
          ) { Text("Crear") }
        },
        dismissButton = {
          TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancelar") }
        },
    )
  }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(top = 8.dp),
  ) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(32.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
        )
      }
    }
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun EmptyHintCard(text: String) {
  TubeYouCard {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(12.dp),
    )
  }
}
