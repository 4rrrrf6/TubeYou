package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.data.remote.ChannelPageBundle
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.model.YouTubeVideo
import com.example.ui.theme.LocalTubeYouTokens

private enum class ChannelSectionTab(val label: String) {
  VIDEOS("Vídeos"),
  SHORTS("Shorts"),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelScreen(
    channelState: UiState<ChannelPageBundle>,
    channelTitleFallback: String,
    isSubscribed: Boolean,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onToggleSubscribe: (channelId: String, title: String, avatarUrl: String) -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onSelectShort: (YouTubeVideo) -> Unit,
    onWatchLater: (YouTubeVideo) -> Unit,
    onSaveOffline: (YouTubeVideo) -> Unit,
    onAddToPlaylist: (YouTubeVideo) -> Unit,
) {
  BackHandler { onBack() }
  val tokens = LocalTubeYouTokens.current
  var activeTab by remember { mutableStateOf(ChannelSectionTab.VIDEOS) }

  Column(modifier = Modifier.fillMaxSize().testTag("channel_screen")) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("channel_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
      }
      val headerTitle =
          (channelState as? UiState.Success)?.data?.channel?.title?.ifBlank { channelTitleFallback }
              ?: channelTitleFallback
      Text(
          text = headerTitle.ifBlank { "Canal" },
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
      )
    }

    when (channelState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ContainedLoadingIndicator()
            Text("Cargando canal de YouTube...", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          TubeYouCard {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(channelState.message, style = MaterialTheme.typography.bodyMedium)
              Button(onClick = onRetry, shape = CircleShape) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Reintentar")
              }
            }
          }
        }
      }
      is UiState.Success -> {
        val bundle = channelState.data
        val ch = bundle.channel
        val effectiveTab =
            if (activeTab == ChannelSectionTab.SHORTS && bundle.shorts.isEmpty() && bundle.videos.isNotEmpty()) {
              ChannelSectionTab.VIDEOS
            } else if (activeTab == ChannelSectionTab.VIDEOS && bundle.videos.isEmpty() && bundle.shorts.isNotEmpty()) {
              ChannelSectionTab.SHORTS
            } else {
              activeTab
            }

        LazyVerticalGrid(
            columns = GridCells.Fixed(adaptive.homeGridColumns),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
            horizontalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
            modifier = Modifier.fillMaxSize(),
        ) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            TubeYouCard(highlighted = true) {
              Column(modifier = Modifier.fillMaxWidth()) {
                if (bundle.bannerUrl.isNotBlank()) {
                  AsyncImage(
                      model = bundle.bannerUrl,
                      contentDescription = "Banner de ${ch.title}",
                      contentScale = ContentScale.Crop,
                      modifier =
                          Modifier.fillMaxWidth()
                              .height(116.dp)
                              .clip(
                                  RoundedCornerShape(
                                      topStart = tokens.cardCornerRadius,
                                      topEnd = tokens.cardCornerRadius,
                                  )
                              ),
                  )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  if (ch.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = ch.avatarUrl,
                        contentDescription = ch.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(CircleShape),
                    )
                  } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(32.dp))
                      }
                    }
                  }
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ch.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    val meta = listOfNotNull(
                        ch.subscriberCountText.takeIf { it.isNotBlank() },
                        ch.videoCountText.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                      Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (ch.description.isNotBlank()) {
                      Text(
                          ch.description,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                  if (isSubscribed) {
                    FilledTonalButton(
                        onClick = { onToggleSubscribe(ch.id, ch.title, ch.avatarUrl) },
                        shape = CircleShape,
                    ) {
                      Text("Suscrito")
                    }
                  } else {
                    Button(
                        onClick = { onToggleSubscribe(ch.id, ch.title, ch.avatarUrl) },
                        shape = CircleShape,
                    ) {
                      Text("Suscribirse")
                    }
                  }
                  FilterChip(
                      selected = effectiveTab == ChannelSectionTab.VIDEOS,
                      onClick = { activeTab = ChannelSectionTab.VIDEOS },
                      label = { Text("Vídeos (${bundle.videos.size})") },
                      shape = CircleShape,
                  )
                  FilterChip(
                      selected = effectiveTab == ChannelSectionTab.SHORTS,
                      onClick = { activeTab = ChannelSectionTab.SHORTS },
                      label = { Text("Shorts (${bundle.shorts.size})") },
                      shape = CircleShape,
                  )
                }
              }
            }
          }

          val list = if (effectiveTab == ChannelSectionTab.SHORTS) bundle.shorts else bundle.videos
          if (list.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
              TubeYouCard {
                Text(
                    "Este canal aún no muestra publicaciones en esta sección.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
              }
            }
          } else if (effectiveTab == ChannelSectionTab.SHORTS) {
            items(list, key = { "ch_sh_${it.id}" }) { shortItem ->
              TubeYouCard(
                  modifier =
                      Modifier.fillMaxWidth()
                          .clickable { onSelectShort(shortItem) }
              ) {
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(tokens.cardCornerRadius))
                ) {
                  AsyncImage(
                      model = shortItem.thumbnailUrl,
                      contentDescription = shortItem.title,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                  )
                  Box(
                      modifier =
                          Modifier.fillMaxSize()
                              .background(
                                  Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
                              )
                              .padding(10.dp),
                      contentAlignment = Alignment.BottomStart,
                  ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.SmartDisplay, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("SHORT", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                      }
                      Text(
                          shortItem.title,
                          style = MaterialTheme.typography.labelLarge,
                          color = Color.White,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          } else {
            items(list, key = { "ch_vid_${it.id}" }) { video ->
              VideoFeedCard(
                  video = video,
                  settings = settings,
                  onClick = { onSelectVideo(video) },
                  onWatchLater = { onWatchLater(video) },
                  onSaveOffline = { onSaveOffline(video) },
                  onAddToPlaylist = { onAddToPlaylist(video) },
              )
            }
          }
        }
      }
    }
  }
}
