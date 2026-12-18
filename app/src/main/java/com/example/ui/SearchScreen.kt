package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.data.remote.SearchBundle
import com.example.model.SearchFilterType
import com.example.model.SearchHistoryEntry
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.model.YouTubeVideo
import com.example.ui.theme.LocalTubeYouTokens

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchScreen(
    query: String,
    selectedFilter: SearchFilterType,
    searchState: UiState<SearchBundle>,
    searchSuggestions: List<String>,
    showSuggestions: Boolean,
    searchHistory: List<SearchHistoryEntry>,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilterType) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onSelectShort: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit = { _, _ -> },
    onWatchLater: (YouTubeVideo) -> Unit,
    onSaveOffline: (YouTubeVideo) -> Unit,
    onAddToPlaylist: (YouTubeVideo) -> Unit,
    onSubscribeChannel: (id: String, title: String, avatar: String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
  if (onBack != null) {
    BackHandler { onBack() }
  }
  val tokens = LocalTubeYouTokens.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val quickSuggestions = listOf(
      "Música nueva 2026",
      "Jetpack Compose",
      "Lofi beats live",
      "NASA 4K documental",
      "Podcast tecnología",
      "Shorts virales",
  )

  val submitQuery: (String) -> Unit = { q ->
    keyboardController?.hide()
    onSearchSubmit(q)
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (onBack != null) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
      }
      OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          placeholder = { Text("Buscar en todo YouTube...") },
          singleLine = true,
          shape = CircleShape,
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
              if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                  Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                }
              }
              FilledTonalIconButton(
                  onClick = { submitQuery(query) },
                  enabled = query.isNotBlank(),
                  modifier = Modifier.testTag("global_search_submit_button"),
              ) {
                Icon(Icons.Default.Search, contentDescription = "Ejecutar búsqueda")
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { submitQuery(query) }),
          modifier = Modifier.weight(1f).testTag("global_search_input"),
      )
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(SearchFilterType.entries) { filter ->
        FilterChip(
            selected = filter == selectedFilter,
            onClick = { onFilterChange(filter) },
            label = { Text(filter.label) },
            shape = CircleShape,
        )
      }
    }

    val matchingHistory =
        if (query.isBlank()) searchHistory.map { it.query }
        else searchHistory.map { it.query }.filter { it.contains(query, ignoreCase = true) }

    val combinedRecommendations =
        (matchingHistory + searchSuggestions)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

    if (showSuggestions && query.isNotBlank() && combinedRecommendations.isNotEmpty()) {
      LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("search_autocomplete_list"),
          contentPadding = PaddingValues(vertical = 6.dp),
      ) {
        items(combinedRecommendations, key = { "sug_$it" }) { itemText ->
          val isFromHistory = matchingHistory.any { it.equals(itemText, ignoreCase = true) }
          SearchSuggestionRow(
              text = itemText,
              isHistory = isFromHistory,
              onSearchClick = {
                onQueryChange(itemText)
                submitQuery(itemText)
              },
              onFillClick = { onQueryChange(itemText) },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        }
      }
      return
    }

    when (searchState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ContainedLoadingIndicator()
            Text("Buscando en YouTube...", style = MaterialTheme.typography.bodyMedium)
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
              Text(searchState.message, style = MaterialTheme.typography.bodyMedium)
              Button(onClick = { submitQuery(query) }) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Reintentar")
              }
            }
          }
        }
      }
      is UiState.Success -> {
        val bundle = searchState.data
        val hasResults =
            bundle.videos.isNotEmpty() || bundle.channels.isNotEmpty() || bundle.playlists.isNotEmpty()

        if (!hasResults && query.isBlank()) {
          LazyColumn(
              modifier = Modifier.fillMaxSize().testTag("search_recommendations_list"),
              contentPadding = PaddingValues(vertical = 8.dp),
          ) {
            if (searchHistory.isNotEmpty()) {
              item {
                Text(
                    "Búsquedas recientes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
              }
              items(searchHistory.take(8), key = { "hist_${it.id}" }) { entry ->
                SearchSuggestionRow(
                    text = entry.query,
                    isHistory = true,
                    onSearchClick = {
                      onQueryChange(entry.query)
                      submitQuery(entry.query)
                    },
                    onFillClick = { onQueryChange(entry.query) },
                )
              }
            }

            item {
              Text(
                  "Recomendaciones de búsqueda",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
            items(quickSuggestions, key = { "pop_$it" }) { sug ->
              SearchSuggestionRow(
                  text = sug,
                  isHistory = false,
                  isTrending = true,
                  onSearchClick = {
                    onQueryChange(sug)
                    submitQuery(sug)
                  },
                  onFillClick = { onQueryChange(sug) },
              )
            }
          }
        } else if (!hasResults) {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            TubeYouCard {
              Column(
                  modifier = Modifier.padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                    "No se encontraron resultados para \"$query\".",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Pulsa buscar o prueba con otro término o filtro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = { submitQuery(query) }) {
                  Icon(Icons.Default.Search, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Buscar en YouTube")
                }
              }
            }
          }
        } else {
          LazyVerticalGrid(
              columns = GridCells.Fixed(adaptive.homeGridColumns),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
              horizontalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
              modifier = Modifier.fillMaxSize().testTag("search_results_grid"),
          ) {
            if (bundle.channels.isNotEmpty()) {
              item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Canales", style = MaterialTheme.typography.titleMedium)
              }
              items(bundle.channels, key = { "ch_${it.id}" }) { ch ->
                TubeYouCard(
                    modifier =
                        Modifier.fillMaxWidth().clickable {
                          onOpenChannel(ch.id, ch.title)
                        }
                ) {
                  Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                      AsyncImage(
                          model = ch.avatarUrl,
                          contentDescription = ch.title,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.size(44.dp).clip(CircleShape),
                      )
                      Spacer(Modifier.width(10.dp))
                      Column {
                        Text(ch.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(ch.subscriberCountText, style = MaterialTheme.typography.labelSmall)
                      }
                    }
                    FilterChip(
                        selected = false,
                        onClick = { onSubscribeChannel(ch.id, ch.title, ch.avatarUrl) },
                        label = { Text("Suscribirse") },
                    )
                  }
                }
              }
            }

            if (bundle.playlists.isNotEmpty()) {
              item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Listas de reproducción", style = MaterialTheme.typography.titleMedium)
              }
              items(bundle.playlists, key = { "pl_${it.id}" }) { pl ->
                TubeYouCard(
                    modifier =
                        Modifier.fillMaxWidth().clickable {
                          onQueryChange(pl.title)
                          submitQuery(pl.title)
                        }
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text(pl.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                    Text(pl.channelTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
              }
            }

            items(bundle.videos, key = { "vid_${it.id}" }) { video ->
              val openAsShort = selectedFilter == SearchFilterType.SHORTS || video.isShort
              VideoFeedCard(
                  video = if (openAsShort && !video.isShort) video.copy(isShort = true, aspectRatio = 9f / 16f) else video,
                  settings = settings,
                  onClick = {
                    if (openAsShort) onSelectShort(video)
                    else onSelectVideo(video)
                  },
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
}

@Composable
private fun SearchSuggestionRow(
    text: String,
    isHistory: Boolean,
    isTrending: Boolean = false,
    onSearchClick: () -> Unit,
    onFillClick: () -> Unit,
) {
  Row(
      modifier =
          Modifier.fillMaxWidth()
              .clickable(onClick = onSearchClick)
              .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
        imageVector =
            when {
              isHistory -> Icons.Default.History
              isTrending -> Icons.AutoMirrored.Filled.TrendingUp
              else -> Icons.Default.Search
            },
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.width(16.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
    )
    IconButton(onClick = onFillClick) {
      Icon(
          Icons.Default.NorthWest,
          contentDescription = "Completar búsqueda",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
      )
    }
  }
}
