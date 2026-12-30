package com.example.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.model.FeedCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.ViewingProfile
import com.example.model.YouTubeVideo
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.LocalTubeYouTokens

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    feedState: UiState<List<YouTubeVideo>>,
    selectedCategory: FeedCategory,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    userProfile: UserProfile?,
    activeViewingProfile: ViewingProfile?,
    notificationCount: Int,
    hasApiKey: Boolean,
    activeCastName: String?,
    onSelectCategory: (FeedCategory) -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenCast: () -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit = { _, _ -> },
    onWatchLater: (YouTubeVideo) -> Unit,
    onSaveOffline: (YouTubeVideo) -> Unit,
    onAddToPlaylist: (YouTubeVideo) -> Unit,
) {
  val tokens = LocalTubeYouTokens.current
  val colCount = adaptive.homeGridColumns.coerceIn(1, 5)
  val spacing = tokens.spacingUnit

  Column(modifier = Modifier.fillMaxSize()) {
    // Clean Pixel Material 3 Expressive Top Bar (Logo + Wordmark + Cast / Notifications / Search)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Image(
            painter = painterResource(id = R.drawable.tubeyou_icon_fg_1797563300376),
            contentDescription = "Logo de TubeYou",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
        )
        Text(
            text = "TubeYou",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(onClick = onOpenCast, modifier = Modifier.testTag("home_cast_button")) {
          Icon(
              imageVector = if (activeCastName != null) Icons.Default.CastConnected else Icons.Default.Cast,
              contentDescription = "Transmitir",
              tint =
                  if (activeCastName != null) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurface,
          )
        }
        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notifications_button")) {
          BadgedBox(
              badge = {
                if (notificationCount > 0) {
                  Badge { Text(notificationCount.coerceAtMost(9).toString()) }
                }
              }
          ) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = "Notificaciones",
                tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_button")) {
          Icon(
              Icons.Default.Search,
              contentDescription = "Buscar",
              tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    // Categories Pill Row
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(FeedCategory.entries) { cat ->
        FilterChip(
            selected = cat == selectedCategory,
            onClick = { onSelectCategory(cat) },
            label = { Text(cat.label) },
            shape = CircleShape,
            modifier = Modifier.testTag("category_chip_${cat.name}"),
        )
      }
    }

    when (feedState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ContainedLoadingIndicator()
            Text("Cargando catálogo real de YouTube...", style = MaterialTheme.typography.bodyMedium)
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
              Text(feedState.message, style = MaterialTheme.typography.bodyMedium)
              Button(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Reintentar")
              }
            }
          }
        }
      }
      is UiState.Success -> {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyVerticalGrid(
            columns = GridCells.Fixed(colCount),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 112.dp + navBottom),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier.fillMaxSize().testTag("home_video_grid"),
        ) {
          items(feedState.data, key = { it.id }) { video ->
            VideoFeedCard(
                video = video,
                settings = settings,
                onClick = { onSelectVideo(video) },
                onWatchLater = { onWatchLater(video) },
                onSaveOffline = { onSaveOffline(video) },
                onAddToPlaylist = { onAddToPlaylist(video) },
                onChannelClick = { onOpenChannel(video.channelId, video.channelTitle) },
            )
          }
        }
      }
    }
  }
}
