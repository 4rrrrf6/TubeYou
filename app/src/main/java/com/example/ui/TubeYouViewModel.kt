package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.LocalSearchDao
import com.example.data.local.LocalSearchEntity
import com.example.data.remote.ChannelPageBundle
import com.example.data.remote.SearchBundle
import com.example.data.remote.YouTubeRepository
import com.example.model.ChannelSubscription
import com.example.model.FeedCategory
import com.example.model.LibraryEntry
import com.example.model.MyYouTubeChannelInfo
import com.example.model.SearchFilterType
import com.example.model.SearchHistoryEntry
import com.example.model.UiState
import com.example.model.UserPlaylist
import com.example.model.UserProfile
import com.example.model.UserSettings
import com.example.model.ViewingProfile
import com.example.model.YouTubeChannel
import com.example.model.YouTubeComment
import com.example.model.YouTubePlaylistSummary
import com.example.model.YouTubeVideo
import com.example.player.PlaybackCoordinator
import com.example.player.PlaybackEngine
import com.example.player.PlaybackSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerSessionState(
    val currentVideo: YouTubeVideo? = null,
    val isMinimized: Boolean = false,
    val isFullscreen: Boolean = false,
    val isCinemaMode: Boolean = false,
    val isPlaying: Boolean = true,
    val currentPositionSec: Int = 0,
    val durationSec: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val selectedQuality: String = "AUTO",
    val availableQualities: List<String> = listOf("AUTO", "1080P", "720P", "480P", "360P"),
    val captionsEnabled: Boolean = false,
    val controlsLocked: Boolean = false,
    val isInPipMode: Boolean = false,
)

data class SmartNotificationItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val video: YouTubeVideo? = null,
    val category: String,
    val avatarUrl: String = "",
    val timeText: String = "",
)

data class ChannelRouteTarget(
    val channelId: String,
    val channelTitle: String,
)

class TubeYouViewModel(
    private val currentUserId: String,
    private val firestoreRepo: FirestoreRepository?,
    private val youTubeRepo: YouTubeRepository,
    private val prefsStore: LocalPreferencesStore,
    private val localSearchDao: LocalSearchDao,
    private val appContext: Context,
    private val isGuestMode: Boolean = false,
) : ViewModel() {

  private val useCloud: Boolean get() = !isGuestMode && firestoreRepo != null

  private val _localUserProfile =
      MutableStateFlow<UserProfile?>(
          if (isGuestMode) {
            UserProfile(
                id = "guest",
                userId = "guest",
                displayName = "Invitado",
                email = "Modo local (sin cuenta)",
                activeProfileName = "Principal",
            )
          } else {
            null
          }
      )
  private val _localViewingProfiles =
      MutableStateFlow(
          if (isGuestMode) listOf(ViewingProfile(id = "default", userId = "guest", name = "Principal"))
          else emptyList()
      )
  private val _localLibraryEntries = MutableStateFlow<List<LibraryEntry>>(emptyList())
  private val _localPlaylists = MutableStateFlow<List<UserPlaylist>>(emptyList())
  private val _localSubscriptions = MutableStateFlow<List<ChannelSubscription>>(emptyList())
  private val _localSearchHistory = MutableStateFlow<List<SearchHistoryEntry>>(emptyList())

  private val _selectedCategory = MutableStateFlow(FeedCategory.ALL)
  val selectedCategory: StateFlow<FeedCategory> = _selectedCategory.asStateFlow()

  private val _feedState = MutableStateFlow<UiState<List<YouTubeVideo>>>(UiState.Loading)
  val feedState: StateFlow<UiState<List<YouTubeVideo>>> = _feedState.asStateFlow()

  private val _shortsState = MutableStateFlow<UiState<List<YouTubeVideo>>>(UiState.Loading)
  val shortsState: StateFlow<UiState<List<YouTubeVideo>>> = _shortsState.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _searchFilter = MutableStateFlow(SearchFilterType.ALL)
  val searchFilter: StateFlow<SearchFilterType> = _searchFilter.asStateFlow()

  private val _searchState = MutableStateFlow<UiState<SearchBundle>>(UiState.Success(SearchBundle()))
  val searchState: StateFlow<UiState<SearchBundle>> = _searchState.asStateFlow()

  private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
  val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

  private val _showSearchSuggestions = MutableStateFlow(false)
  val showSearchSuggestions: StateFlow<Boolean> = _showSearchSuggestions.asStateFlow()

  private val _openShortsEvent = MutableStateFlow(0)
  val openShortsEvent: StateFlow<Int> = _openShortsEvent.asStateFlow()

  private var suggestionJob: Job? = null

  private val _comments = MutableStateFlow<List<YouTubeComment>>(emptyList())
  val comments: StateFlow<List<YouTubeComment>> = _comments.asStateFlow()

  private val _commentsLoading = MutableStateFlow(false)
  val commentsLoading: StateFlow<Boolean> = _commentsLoading.asStateFlow()

  private val _relatedVideos = MutableStateFlow<List<YouTubeVideo>>(emptyList())
  val relatedVideos: StateFlow<List<YouTubeVideo>> = _relatedVideos.asStateFlow()

  private val localCommentsByVideo = mutableMapOf<String, MutableList<YouTubeComment>>()

  private val _activeChannel = MutableStateFlow<ChannelRouteTarget?>(null)
  val activeChannel: StateFlow<ChannelRouteTarget?> = _activeChannel.asStateFlow()

  private val _channelState = MutableStateFlow<UiState<ChannelPageBundle>>(UiState.Loading)
  val channelState: StateFlow<UiState<ChannelPageBundle>> = _channelState.asStateFlow()

  private val _playerState = MutableStateFlow(PlayerSessionState())
  val playerState: StateFlow<PlayerSessionState> = _playerState.asStateFlow()

  private val _activeProfileId = MutableStateFlow("default")
  val activeProfileId: StateFlow<String> = _activeProfileId.asStateFlow()

  val playbackCoordinator = PlaybackCoordinator()

  private val _activeDirectMedia = MutableStateFlow<PlaybackSource.DirectMedia?>(null)
  val activeDirectMedia: StateFlow<PlaybackSource.DirectMedia?> = _activeDirectMedia.asStateFlow()

  private val _youtubeOAuthConnected = MutableStateFlow(false)
  val youtubeOAuthConnected: StateFlow<Boolean> = _youtubeOAuthConnected.asStateFlow()

  private val _youtubeOAuthLoading = MutableStateFlow(false)
  val youtubeOAuthLoading: StateFlow<Boolean> = _youtubeOAuthLoading.asStateFlow()

  private val _myYouTubeChannel = MutableStateFlow<MyYouTubeChannelInfo?>(null)
  val myYouTubeChannel: StateFlow<MyYouTubeChannelInfo?> = _myYouTubeChannel.asStateFlow()

  private val _youtubeOAuthPlaylists = MutableStateFlow<List<YouTubePlaylistSummary>>(emptyList())
  val youtubeOAuthPlaylists: StateFlow<List<YouTubePlaylistSummary>> = _youtubeOAuthPlaylists.asStateFlow()

  private val _youtubeOAuthChannels = MutableStateFlow<List<YouTubeChannel>>(emptyList())
  val youtubeOAuthChannels: StateFlow<List<YouTubeChannel>> = _youtubeOAuthChannels.asStateFlow()

  private val _youtubeLikedVideos = MutableStateFlow<List<YouTubeVideo>>(emptyList())
  val youtubeLikedVideos: StateFlow<List<YouTubeVideo>> = _youtubeLikedVideos.asStateFlow()

  private val _youtubeMyUploads = MutableStateFlow<List<YouTubeVideo>>(emptyList())
  val youtubeMyUploads: StateFlow<List<YouTubeVideo>> = _youtubeMyUploads.asStateFlow()

  private val _selectedYouTubePlaylist = MutableStateFlow<YouTubePlaylistSummary?>(null)
  val selectedYouTubePlaylist: StateFlow<YouTubePlaylistSummary?> = _selectedYouTubePlaylist.asStateFlow()

  private val _selectedPlaylistVideosState = MutableStateFlow<UiState<List<YouTubeVideo>>>(UiState.Success(emptyList()))
  val selectedPlaylistVideosState: StateFlow<UiState<List<YouTubeVideo>>> = _selectedPlaylistVideosState.asStateFlow()

  val persistedYouTubeOAuthLinked: StateFlow<Boolean> =
      prefsStore.youtubeOAuthLinked
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  private val _isGoogleYouTubeLinked = MutableStateFlow(false)
  val isGoogleYouTubeLinked: StateFlow<Boolean> = _isGoogleYouTubeLinked.asStateFlow()

  private val _sessionRefreshNonce = MutableStateFlow(0)
  val sessionRefreshNonce: StateFlow<Int> = _sessionRefreshNonce.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _castRoutes = MutableStateFlow<List<MediaRouter.RouteInfo>>(emptyList())
  val castRoutes: StateFlow<List<MediaRouter.RouteInfo>> = _castRoutes.asStateFlow()

  private val _activeCastRouteName = MutableStateFlow<String?>(null)
  val activeCastRouteName: StateFlow<String?> = _activeCastRouteName.asStateFlow()

  private val _subscriptionUploads = MutableStateFlow<List<YouTubeVideo>>(emptyList())
  private var hasPersonalizedInitialFeed = false

  val hasApiKey: Boolean get() = youTubeRepo.hasConfiguredApiKey()

  val userProfile: StateFlow<UserProfile?> =
      if (useCloud) {
        firestoreRepo!!.observeUserProfile(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
      } else {
        _localUserProfile.asStateFlow()
      }

  val viewingProfiles: StateFlow<List<ViewingProfile>> =
      if (useCloud) {
        firestoreRepo!!.observeViewingProfiles(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
      } else {
        _localViewingProfiles.asStateFlow()
      }

  val settings: StateFlow<UserSettings> =
      if (useCloud) {
        combine(
                prefsStore.cachedSettings,
                firestoreRepo!!.observeUserSettings(currentUserId).catch { e ->
                  if (e is CancellationException) throw e
                  emit(null)
                },
            ) { local, remote ->
              remote ?: local
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())
      } else {
        prefsStore.cachedSettings
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())
      }

  val libraryEntries: StateFlow<List<LibraryEntry>> =
      if (useCloud) {
        firestoreRepo!!.observeLibrary(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
      } else {
        _localLibraryEntries.asStateFlow()
      }

  val playlists: StateFlow<List<UserPlaylist>> =
      if (useCloud) {
        firestoreRepo!!.observePlaylists(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
      } else {
        _localPlaylists.asStateFlow()
      }

  val subscriptions: StateFlow<List<ChannelSubscription>> =
      if (useCloud) {
        firestoreRepo!!.observeSubscriptions(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
      } else {
        _localSubscriptions.asStateFlow()
      }

  val searchHistory: StateFlow<List<SearchHistoryEntry>> =
      if (useCloud) {
        firestoreRepo!!.observeSearchHistory(currentUserId)
            .catch { e ->
              if (e is CancellationException) throw e
              emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
      } else {
        _localSearchHistory.asStateFlow()
      }

  val offlineSavedVideos: StateFlow<List<YouTubeVideo>> =
      youTubeRepo.observeOfflineSaved()
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val cacheCount: StateFlow<Int> =
      youTubeRepo.observeCacheCount()
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

  val localSearches: StateFlow<List<LocalSearchEntity>> =
      localSearchDao.observeRecentSearches()
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val smartNotifications: StateFlow<List<SmartNotificationItem>> =
      combine(feedState, subscriptions, _subscriptionUploads, settings) { feed, subs, subUploads, cfg ->
            val items = mutableListOf<SmartNotificationItem>()
            val videos = (feed as? UiState.Success)?.data.orEmpty()
            if (cfg.notifySubscriptions) {
              subUploads.forEach { upload ->
                val avatar =
                    subs.firstOrNull { it.channelId == upload.channelId || it.channelTitle == upload.channelTitle }
                        ?.avatarUrl
                        .orEmpty()
                items.add(
                    SmartNotificationItem(
                        id = "rss_${upload.id}",
                        title = upload.channelTitle,
                        subtitle = "${upload.channelTitle} subió: ${upload.title}",
                        video = upload,
                        category = "Suscripción",
                        avatarUrl = avatar.ifBlank { upload.channelAvatarUrl },
                        timeText = upload.publishedAtText,
                    )
                )
              }
              if (subUploads.isEmpty() && subs.isNotEmpty()) {
                subs.take(4).forEach { sub ->
                  val match = videos.firstOrNull { it.channelId == sub.channelId || it.channelTitle == sub.channelTitle }
                  items.add(
                      SmartNotificationItem(
                          id = "sub_${sub.channelId}",
                          title = sub.channelTitle,
                          subtitle = match?.title ?: "Actividad reciente en ${sub.channelTitle}",
                          video = match,
                          category = "Suscripción",
                          avatarUrl = sub.avatarUrl.ifBlank { match?.channelAvatarUrl.orEmpty() },
                          timeText = match?.publishedAtText.orEmpty(),
                      )
                  )
                }
              }
            }
            if (cfg.notifyRecommendations) {
              videos.take(5).forEach { v ->
                items.add(
                    SmartNotificationItem(
                        id = "rec_${v.id}",
                        title = v.channelTitle,
                        subtitle = v.title,
                        video = v,
                        category = if (v.isLive) "En directo" else "Recomendado",
                        avatarUrl = v.channelAvatarUrl,
                        timeText = v.publishedAtText.ifBlank { v.viewCountText },
                    )
                )
              }
            }
            items.distinctBy { it.id }
          }
          .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  private var mediaRouter: MediaRouter? = null
  private val routeSelector =
      MediaRouteSelector.Builder()
          .addControlCategory(MediaControlIntent.CATEGORY_LIVE_VIDEO)
          .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
          .build()

  private val mediaRouterCallback =
      object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) {
          _castRoutes.value = router.routes.filter { !it.isDefault }
        }

        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) {
          _castRoutes.value = router.routes.filter { !it.isDefault }
        }

        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
          _activeCastRouteName.value = if (route.isDefault) null else route.name
        }
      }

  init {
    playbackCoordinator.registerYouTubeStopper {
      if (_playerState.value.currentVideo != null) {
        _playerState.value = _playerState.value.copy(isPlaying = false, isMinimized = true, isFullscreen = false)
      }
    }
    playbackCoordinator.registerMedia3Stopper {
      if (_activeDirectMedia.value != null) {
        _activeDirectMedia.value = null
      }
    }
    viewModelScope.launch {
      _activeProfileId.value = prefsStore.activeProfileId.first()
      loadFeedCategory(FeedCategory.ALL)
      loadShortsFeed()
    }
    viewModelScope.launch {
      subscriptions.collectLatest { subs ->
        if (subs.isNotEmpty()) {
          _subscriptionUploads.value = youTubeRepo.loadSubscriptionUploadNotifications(subs)
          if (!hasPersonalizedInitialFeed && _selectedCategory.value == FeedCategory.ALL) {
            hasPersonalizedInitialFeed = true
            loadFeedCategory(FeedCategory.ALL)
          }
        }
      }
    }
    viewModelScope.launch {
      libraryEntries.collectLatest { entries ->
        if (entries.isNotEmpty() && !hasPersonalizedInitialFeed && _selectedCategory.value == FeedCategory.ALL) {
          hasPersonalizedInitialFeed = true
          loadFeedCategory(FeedCategory.ALL)
        }
      }
    }
    // Defer Chromium CookieManager and MediaRouter discovery past the first frame
    // so SurfaceSyncGroup completes promptly on startup.
    viewModelScope.launch {
      delay(450L)
      val linked = withContext(Dispatchers.IO) { checkGoogleYouTubeCookies() }
      if (!_isGoogleYouTubeLinked.value && linked) {
        _isGoogleYouTubeLinked.value = true
      }
    }
    viewModelScope.launch {
      delay(1000L)
      try {
        mediaRouter = MediaRouter.getInstance(appContext).apply {
          addCallback(
              routeSelector,
              mediaRouterCallback,
              MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY,
          )
          _castRoutes.value = routes.filter { !it.isDefault }
        }
      } catch (_: Exception) {
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    playbackCoordinator.stopAll()
    try {
      mediaRouter?.removeCallback(mediaRouterCallback)
    } catch (_: Exception) {
    }
  }

  private fun checkGoogleYouTubeCookies(): Boolean {
    return try {
      val cm = CookieManager.getInstance()
      val c = listOf("https://www.youtube.com", "https://m.youtube.com")
          .joinToString("; ") { cm.getCookie(it).orEmpty() }
      c.contains("LOGIN_INFO=") ||
          c.contains("SAPISID=") ||
          c.contains("__Secure-3PAPISID=") ||
          c.contains("SID=")
    } catch (_: Exception) {
      false
    }
  }

  fun onGoogleYouTubeSessionLinked() {
    _isGoogleYouTubeLinked.value = true
    _sessionRefreshNonce.value = _sessionRefreshNonce.value + 1
    _statusBanner.value = "Cuenta de Google vinculada al reproductor de YouTube"
  }

  private fun upsertLocalLibrary(
      video: YouTubeVideo,
      watchLater: Boolean? = null,
      savedOffline: Boolean? = null,
      liked: Boolean? = null,
      watched: Boolean? = null,
      lastPositionSec: Int? = null,
  ) {
    val cur = _localLibraryEntries.value.toMutableList()
    val idx = cur.indexOfFirst { it.videoId == video.id }
    val base =
        if (idx >= 0) cur[idx]
        else
          LibraryEntry(
              id = video.id,
              userId = "guest",
              profileId = _activeProfileId.value,
              videoId = video.id,
              title = video.title,
              channelId = video.channelId,
              channelTitle = video.channelTitle,
              thumbnailUrl = video.thumbnailUrl,
              durationText = video.durationText,
              durationSeconds = video.durationSeconds,
              viewCountText = video.viewCountText,
              publishedAtText = video.publishedAtText,
              aspectRatio = video.aspectRatio.toDouble(),
              shortVideo = video.isShort,
              liveStream = video.isLive,
          )
    val updated =
        base.copy(
            watchLater = watchLater ?: base.watchLater,
            savedOffline = savedOffline ?: base.savedOffline,
            liked = liked ?: base.liked,
            watched = watched ?: base.watched,
            lastPositionSec = lastPositionSec ?: base.lastPositionSec,
        )
    if (idx >= 0) cur.removeAt(idx)
    cur.add(0, updated)
    _localLibraryEntries.value = cur
  }

  fun syncUserSession(displayName: String, email: String?, photoUrl: String?) {
    viewModelScope.launch {
      val linked = withContext(Dispatchers.IO) { checkGoogleYouTubeCookies() }
      _isGoogleYouTubeLinked.value = linked
      if (useCloud) {
        firestoreRepo!!.ensureUserInitialized(displayName, email, photoUrl)
      }
    }
  }

  fun updateSettings(transform: (UserSettings) -> UserSettings) {
    val updated = transform(settings.value)
    viewModelScope.launch {
      prefsStore.saveSettingsSnapshot(updated)
      if (useCloud) {
        val result = firestoreRepo!!.saveSettings(updated)
        if (result.isFailure) {
          _statusBanner.value = "Ajustes guardados localmente (sin conexión a la nube)"
        }
      }
    }
  }

  fun selectCategory(category: FeedCategory) {
    _selectedCategory.value = category
    loadFeedCategory(category)
  }

  fun refreshFeed() {
    loadFeedCategory(_selectedCategory.value)
    loadShortsFeed()
  }

  private fun loadFeedCategory(category: FeedCategory) {
    viewModelScope.launch {
      if (_feedState.value !is UiState.Success) {
        _feedState.value = UiState.Loading
      }
      val cfg = settings.value
      val activeProf = viewingProfiles.value.firstOrNull { it.id == _activeProfileId.value }
      val res =
          if (category == FeedCategory.ALL) {
            youTubeRepo.loadPersonalizedHomeFeed(
                subscriptions = subscriptions.value,
                libraryEntries = libraryEntries.value,
                searchHistory = searchHistory.value,
                regionCode = cfg.preferredRegion,
                language = cfg.preferredLanguage,
                thumbnailQuality = cfg.resolvedThumbnailQuality,
                kidsSafeMode = activeProf?.kidsSafeMode ?: false,
            )
          } else {
            youTubeRepo.loadFeed(
                category = category,
                regionCode = cfg.preferredRegion,
                language = cfg.preferredLanguage,
                thumbnailQuality = cfg.resolvedThumbnailQuality,
                kidsSafeMode = activeProf?.kidsSafeMode ?: false,
            )
          }
      res.onSuccess { list ->
        _feedState.value = UiState.Success(list)
      }.onFailure { err ->
        val cached = youTubeRepo.observeCachedCategory(category).first()
        if (cached.isNotEmpty()) {
          _feedState.value = UiState.Success(cached)
        } else {
          _feedState.value = UiState.Error(err.localizedMessage ?: "Error cargando catálogo de YouTube")
        }
      }
    }
  }

  private fun loadShortsFeed() {
    viewModelScope.launch {
      val cfg = settings.value
      val activeProf = viewingProfiles.value.firstOrNull { it.id == _activeProfileId.value }
      val res =
          youTubeRepo.loadFeed(
              category = FeedCategory.SHORTS,
              regionCode = cfg.preferredRegion,
              language = cfg.preferredLanguage,
              thumbnailQuality = cfg.resolvedThumbnailQuality,
              kidsSafeMode = activeProf?.kidsSafeMode ?: false,
          )
      res.onSuccess { list ->
        _shortsState.value = UiState.Success(list)
      }.onFailure { err ->
        _shortsState.value = UiState.Error(err.localizedMessage ?: "No se pudieron cargar Shorts")
      }
    }
  }

  fun updateSearchQuery(q: String) {
    _searchQuery.value = q
    suggestionJob?.cancel()
    if (q.isBlank()) {
      _searchSuggestions.value = emptyList()
      _showSearchSuggestions.value = false
      _searchState.value = UiState.Success(SearchBundle())
      return
    }
    _showSearchSuggestions.value = true
    suggestionJob =
        viewModelScope.launch {
          delay(180L)
          _searchSuggestions.value =
              youTubeRepo.fetchSearchSuggestions(q, settings.value.preferredLanguage)
        }
  }

  fun setSearchSuggestionsVisible(visible: Boolean) {
    _showSearchSuggestions.value = visible
  }

  fun updateSearchFilter(filter: SearchFilterType) {
    _searchFilter.value = filter
    if (_searchQuery.value.isNotBlank()) {
      executeSearch(_searchQuery.value)
    }
  }

  fun executeSearch(query: String = _searchQuery.value) {
    val clean = query.trim()
    _searchQuery.value = clean
    suggestionJob?.cancel()
    _showSearchSuggestions.value = false
    if (clean.isBlank()) {
      _searchState.value = UiState.Success(SearchBundle())
      return
    }
    viewModelScope.launch {
      _searchState.value = UiState.Loading
      val cfg = settings.value
      val activeProf = viewingProfiles.value.firstOrNull { it.id == _activeProfileId.value }
      if (cfg.saveSearchHistory) {
        localSearchDao.upsertSearch(LocalSearchEntity(clean, _searchFilter.value.name))
        if (useCloud) {
          firestoreRepo!!.saveSearchQuery(clean, _searchFilter.value.name)
        } else {
          val cur = _localSearchHistory.value.filterNot { it.query.equals(clean, ignoreCase = true) }
          _localSearchHistory.value =
              listOf(
                  SearchHistoryEntry(
                      id = "q_${System.currentTimeMillis()}",
                      userId = "guest",
                      query = clean,
                      filterType = _searchFilter.value.name,
                  )
              ) + cur.take(29)
        }
      }
      val result =
          youTubeRepo.searchGlobal(
              query = clean,
              filter = _searchFilter.value,
              regionCode = cfg.preferredRegion,
              language = cfg.preferredLanguage,
              thumbnailQuality = cfg.resolvedThumbnailQuality,
              kidsSafeMode = activeProf?.kidsSafeMode ?: false,
          )
      result
          .onSuccess { bundle -> _searchState.value = UiState.Success(bundle) }
          .onFailure { err ->
            _searchState.value =
                UiState.Error(
                    err.localizedMessage ?: "No se pudo buscar en YouTube. Revisa tu conexión."
                )
          }
    }
  }

  fun openChannel(channelId: String, channelTitle: String) {
    if (channelId.isBlank() && channelTitle.isBlank()) return
    // Minimize full-screen player if open so channel screen displays immediately
    if (_playerState.value.currentVideo != null && !_playerState.value.isMinimized) {
      _playerState.value = _playerState.value.copy(isMinimized = true, isFullscreen = false)
    }
    val target = ChannelRouteTarget(channelId.trim(), channelTitle.trim())
    _activeChannel.value = target
    loadChannelTarget(target)
  }

  fun retryChannel() {
    _activeChannel.value?.let { loadChannelTarget(it) }
  }

  fun closeChannel() {
    _activeChannel.value = null
  }

  private fun loadChannelTarget(target: ChannelRouteTarget) {
    viewModelScope.launch {
      _channelState.value = UiState.Loading
      val cfg = settings.value
      val res =
          youTubeRepo.loadChannelPage(
              channelIdOrHandle = target.channelId,
              channelNameHint = target.channelTitle,
              regionCode = cfg.preferredRegion,
              language = cfg.preferredLanguage,
              thumbnailQuality = cfg.resolvedThumbnailQuality,
          )
      res.onSuccess { bundle ->
        _channelState.value = UiState.Success(bundle)
      }.onFailure { err ->
        _channelState.value = UiState.Error(err.localizedMessage ?: "No se pudo abrir el canal")
      }
    }
  }

  fun openYouTubeLinkOrId(rawInput: String) {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) return
    val isShortLink = trimmed.contains("/shorts/", ignoreCase = true)
    val extractedId = extractYouTubeVideoId(trimmed)
    if (extractedId == null) {
      _statusBanner.value = "No se reconoció un enlace o ID válido de YouTube"
      return
    }
    viewModelScope.launch {
      val hydrated =
          youTubeRepo.hydrateVideoById(extractedId)
              ?: YouTubeVideo(
                  id = extractedId,
                  title = "Vídeo de YouTube ($extractedId)",
                  description = "",
                  channelId = "",
                  channelTitle = "YouTube",
                  channelAvatarUrl = "",
                  thumbnailUrl = "https://i.ytimg.com/vi/$extractedId/hqdefault.jpg",
                  publishedAtText = "",
                  viewCountText = "",
                  likeCountText = "",
                  durationText = "",
                  durationSeconds = 0,
                  aspectRatio = if (isShortLink) 9f / 16f else 16f / 9f,
                  isShort = isShortLink,
              )
      val finalVid =
          if (isShortLink && !hydrated.isShort) hydrated.copy(isShort = true, aspectRatio = 9f / 16f)
          else hydrated
      if (finalVid.isShort) openShort(finalVid) else openVideo(finalVid)
    }
  }

  private fun extractYouTubeVideoId(input: String): String? {
    val idPattern = Regex("""^[A-Za-z0-9_-]{11}$""")
    if (idPattern.matches(input)) return input
    val urlPatterns =
        listOf(
            Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
            Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
            Regex("""youtube\.com/shorts/([A-Za-z0-9_-]{11})"""),
            Regex("""youtube\.com/embed/([A-Za-z0-9_-]{11})"""),
            Regex("""youtube\.com/live/([A-Za-z0-9_-]{11})"""),
        )
    for (p in urlPatterns) {
      p.find(input)?.groupValues?.getOrNull(1)?.let { return it }
    }
    return null
  }

  fun openDirectMedia(source: PlaybackSource.DirectMedia) {
    playbackCoordinator.activateSource(source, autoPlay = true)
    _activeDirectMedia.value = source
  }

  fun closeDirectMedia() {
    _activeDirectMedia.value = null
    playbackCoordinator.releaseEngine(PlaybackEngine.MEDIA3_EXOPLAYER)
  }

  fun openShort(video: YouTubeVideo) {
    val shortVideo =
        if (video.isShort) video
        else video.copy(isShort = true, aspectRatio = 9f / 16f)
    playbackCoordinator.activateSource(
        PlaybackSource.YouTube(videoId = shortVideo.id, isShort = true, title = shortVideo.title),
        autoPlay = settings.value.shortsAutoplay,
    )
    val currentShorts = (_shortsState.value as? UiState.Success)?.data.orEmpty()
    val updated = listOf(shortVideo) + currentShorts.filter { it.id != shortVideo.id }
    _shortsState.value = UiState.Success(updated)
    if (_playerState.value.currentVideo != null) {
      _playerState.value = _playerState.value.copy(isMinimized = true, isFullscreen = false, isPlaying = false)
    }
    _openShortsEvent.value = _openShortsEvent.value + 1
    loadCommentsForVideo(shortVideo)
  }

  fun openVideo(video: YouTubeVideo) {
    if (video.isShort) {
      openShort(video)
      return
    }
    val cfg = settings.value
    playbackCoordinator.activateSource(
        PlaybackSource.YouTube(videoId = video.id, isShort = false, title = video.title),
        autoPlay = cfg.autoplayEnabled,
    )
    val isWifi = isOnWifi()
    val preferredQuality = if (isWifi) cfg.preferredQualityWifi else cfg.preferredQualityCellular
    val existing = libraryEntries.value.firstOrNull { it.videoId == video.id }

    _playerState.value =
        PlayerSessionState(
            currentVideo = video,
            isMinimized = false,
            isFullscreen = false,
            isCinemaMode = cfg.cinemaModeDefault && !video.isShort,
            isPlaying = cfg.autoplayEnabled,
            currentPositionSec = existing?.lastPositionSec ?: 0,
            durationSec = video.durationSeconds,
            playbackSpeed = cfg.defaultSpeed.toFloat(),
            selectedQuality = preferredQuality,
            captionsEnabled = cfg.captionsEnabled,
        )
    _comments.value = localCommentsByVideo[video.id].orEmpty()
    _commentsLoading.value = true
    _relatedVideos.value = emptyList()

    viewModelScope.launch {
      if (cfg.saveWatchHistory) {
        if (useCloud) {
          firestoreRepo!!.upsertLibraryEntry(
              profileId = _activeProfileId.value,
              video = video,
              watched = true,
              lastPositionSec = existing?.lastPositionSec ?: 0,
          )
        } else {
          upsertLocalLibrary(
              video = video,
              watched = true,
              lastPositionSec = existing?.lastPositionSec ?: 0,
          )
        }
      }

      val details =
          youTubeRepo.loadVideoDetailsAndComments(
              videoId = video.id,
              regionCode = cfg.preferredRegion,
              language = cfg.preferredLanguage,
              thumbnailQuality = cfg.resolvedThumbnailQuality,
          )
      if (_playerState.value.currentVideo?.id == video.id) {
        if (details != null) {
          val cur = _playerState.value.currentVideo ?: video
          val merged =
              cur.copy(
                  title = details.title.ifBlank { cur.title },
                  description = details.description.ifBlank { cur.description },
                  channelId = details.channelId.ifBlank { cur.channelId },
                  channelTitle = details.channelTitle.ifBlank { cur.channelTitle },
                  channelAvatarUrl = details.channelAvatarUrl.ifBlank { cur.channelAvatarUrl },
                  viewCountText = details.viewCountText.ifBlank { cur.viewCountText },
                  likeCountText = details.likeCountText.ifBlank { cur.likeCountText },
                  publishedAtText = details.publishedAtText.ifBlank { cur.publishedAtText },
              )
          _playerState.value = _playerState.value.copy(currentVideo = merged)
          val local = localCommentsByVideo[video.id].orEmpty()
          _comments.value = (local + details.comments).distinctBy { it.id }
          if (details.relatedVideos.isNotEmpty()) {
            _relatedVideos.value = details.relatedVideos
          }
        }
      }
      _commentsLoading.value = false

      if (video.durationSeconds == 0) {
        youTubeRepo.hydrateVideoById(video.id)?.let { hydrated ->
          if (_playerState.value.currentVideo?.id == hydrated.id) {
            val cur = _playerState.value.currentVideo ?: hydrated
            _playerState.value =
                _playerState.value.copy(
                    currentVideo =
                        cur.copy(
                            durationSeconds = hydrated.durationSeconds,
                            durationText = hydrated.durationText.ifBlank { cur.durationText },
                            likeCountText = cur.likeCountText.ifBlank { hydrated.likeCountText },
                            channelId = cur.channelId.ifBlank { hydrated.channelId },
                        ),
                    durationSec = hydrated.durationSeconds,
                )
          }
        }
      }
    }
  }

  fun loadCommentsForVideo(video: YouTubeVideo) {
    viewModelScope.launch {
      _commentsLoading.value = true
      _comments.value = localCommentsByVideo[video.id].orEmpty()
      val cfg = settings.value
      val details =
          youTubeRepo.loadVideoDetailsAndComments(
              videoId = video.id,
              regionCode = cfg.preferredRegion,
              language = cfg.preferredLanguage,
              thumbnailQuality = cfg.resolvedThumbnailQuality,
          )
      if (details != null) {
        val local = localCommentsByVideo[video.id].orEmpty()
        _comments.value = (local + details.comments).distinctBy { it.id }
        // Also hydrate matching Short card metadata (likeCountText, channelId, channelAvatarUrl)
        val curShorts = (_shortsState.value as? UiState.Success)?.data
        if (curShorts != null && curShorts.any { it.id == video.id }) {
          _shortsState.value =
              UiState.Success(
                  curShorts.map { s ->
                    if (s.id == video.id) {
                      s.copy(
                          title = details.title.ifBlank { s.title },
                          likeCountText = details.likeCountText.ifBlank { s.likeCountText },
                          channelId = details.channelId.ifBlank { s.channelId },
                          channelTitle =
                              if (details.channelTitle.isNotBlank()) details.channelTitle
                              else s.channelTitle,
                          channelAvatarUrl = details.channelAvatarUrl.ifBlank { s.channelAvatarUrl },
                          description = details.description.ifBlank { s.description },
                      )
                    } else s
                  }
              )
        }
      } else {
        val fallback = youTubeRepo.loadComments(video.id)
        val local = localCommentsByVideo[video.id].orEmpty()
        _comments.value = (local + fallback).distinctBy { it.id }
      }
      _commentsLoading.value = false
    }
  }

  fun addComment(videoId: String, text: String) {
    val clean = text.trim()
    if (clean.isBlank()) return
    val prof = userProfile.value
    val newComment =
        YouTubeComment(
            id = "local_${System.currentTimeMillis()}",
            authorName = prof?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google",
            authorAvatarUrl = prof?.photoUrl.orEmpty(),
            text = clean,
            likeCountText = "0",
            publishedAtText = "Ahora mismo",
        )
    val list = localCommentsByVideo.getOrPut(videoId) { mutableListOf() }
    list.add(0, newComment)
    _comments.value = (list + _comments.value).distinctBy { it.id }
    _statusBanner.value = "Comentario añadido"
  }

  fun postBanner(message: String) {
    _statusBanner.value = message
  }

  fun updatePlaybackProgress(positionSec: Int, durationSec: Int, isPlaying: Boolean) {
    val cur = _playerState.value
    _playerState.value =
        cur.copy(
            currentPositionSec = positionSec,
            durationSec = if (durationSec > 0) durationSec else cur.durationSec,
            isPlaying = isPlaying,
        )
  }

  fun saveCurrentWatchProgress() {
    val cur = _playerState.value
    val v = cur.currentVideo ?: return
    if (!settings.value.saveWatchHistory) return
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.upsertLibraryEntry(
            profileId = _activeProfileId.value,
            video = v,
            watched = true,
            lastPositionSec = cur.currentPositionSec,
        )
      } else {
        upsertLocalLibrary(
            video = v,
            watched = true,
            lastPositionSec = cur.currentPositionSec,
        )
      }
    }
  }

  fun minimizePlayer() {
    saveCurrentWatchProgress()
    _playerState.value = _playerState.value.copy(isMinimized = true, isFullscreen = false)
  }

  fun expandPlayer() {
    _playerState.value = _playerState.value.copy(isMinimized = false)
  }

  fun closePlayer() {
    saveCurrentWatchProgress()
    _playerState.value = PlayerSessionState()
    playbackCoordinator.releaseEngine(PlaybackEngine.YOUTUBE_IFRAME)
  }

  fun setPlayerStateUpdate(transform: (PlayerSessionState) -> PlayerSessionState) {
    _playerState.value = transform(_playerState.value)
  }

  fun toggleWatchLater(video: YouTubeVideo) {
    val current = libraryEntries.value.firstOrNull { it.videoId == video.id }?.watchLater ?: false
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.upsertLibraryEntry(
            profileId = _activeProfileId.value,
            video = video,
            watchLater = !current,
        )
      } else {
        upsertLocalLibrary(video = video, watchLater = !current)
      }
      _statusBanner.value = if (!current) "Añadido a Ver más tarde" else "Quitado de Ver más tarde"
    }
  }

  fun toggleSaveOfflineMetadata(video: YouTubeVideo) {
    val current = libraryEntries.value.firstOrNull { it.videoId == video.id }?.savedOffline ?: false
    viewModelScope.launch {
      youTubeRepo.markSavedOffline(video, !current)
      if (useCloud) {
        firestoreRepo!!.upsertLibraryEntry(
            profileId = _activeProfileId.value,
            video = video,
            savedOffline = !current,
        )
      } else {
        upsertLocalLibrary(video = video, savedOffline = !current)
      }
      _statusBanner.value =
          if (!current) "Metadatos guardados sin conexión en caché local"
          else "Eliminado de guardados sin conexión"
    }
  }

  fun toggleLike(video: YouTubeVideo) {
    val current = libraryEntries.value.firstOrNull { it.videoId == video.id }?.liked ?: false
    val nextLiked = !current
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.upsertLibraryEntry(
            profileId = _activeProfileId.value,
            video = video,
            liked = nextLiked,
        )
      } else {
        upsertLocalLibrary(video = video, liked = nextLiked)
      }
      if (youTubeRepo.hasOAuthToken()) {
        val synced = youTubeRepo.rateVideoWithOAuth(video.id, nextLiked)
        if (synced) {
          _youtubeLikedVideos.value =
              if (nextLiked) (listOf(video) + _youtubeLikedVideos.value).distinctBy { it.id }
              else _youtubeLikedVideos.value.filterNot { it.id == video.id }
          _statusBanner.value =
              if (nextLiked) "Me gusta sincronizado con tu cuenta de YouTube"
              else "Me gusta quitado de tu cuenta de YouTube"
        } else {
          _statusBanner.value =
              if (nextLiked) "Guardado solo en TubeYou (YouTube rechazó la operación OAuth)"
              else "Quitado en TubeYou (sin cambios en YouTube)"
        }
      } else {
        _statusBanner.value =
            if (nextLiked) "Guardado en TubeYou (autoriza YouTube OAuth para sincronizarlo)"
            else "Me gusta quitado de TubeYou"
      }
    }
  }

  fun toggleSubscription(channelId: String, channelTitle: String, avatarUrl: String = "") {
    val existing = subscriptions.value.any { it.channelId == channelId || it.channelTitle == channelTitle }
    val subscribe = !existing
    viewModelScope.launch {
      val resolvedId = channelId.ifBlank { channelTitle }
      if (useCloud) {
        firestoreRepo!!.toggleSubscription(
            channel = YouTubeChannel(
                id = resolvedId,
                title = channelTitle,
                description = "",
                avatarUrl = avatarUrl,
                subscriberCountText = "",
                videoCountText = "",
            ),
            subscribe = subscribe,
        )
      } else {
        val cur = _localSubscriptions.value.toMutableList()
        if (!subscribe) {
          cur.removeAll { it.channelId == channelId || it.channelTitle == channelTitle }
        } else {
          cur.add(
              0,
              ChannelSubscription(
                  id = resolvedId,
                  userId = "guest",
                  channelId = resolvedId,
                  channelTitle = channelTitle,
                  avatarUrl = avatarUrl,
              ),
          )
        }
        _localSubscriptions.value = cur
      }
      if (youTubeRepo.hasOAuthToken() && resolvedId.startsWith("UC")) {
        val synced =
            if (subscribe) youTubeRepo.subscribeWithOAuth(resolvedId)
            else youTubeRepo.unsubscribeWithOAuth(resolvedId)
        if (synced) {
          _youtubeOAuthChannels.value = youTubeRepo.loadMyYouTubeSubscriptions()
          _statusBanner.value =
              if (subscribe) "Suscrito a $channelTitle en tu cuenta de YouTube"
              else "Suscripción cancelada en YouTube"
        } else {
          _statusBanner.value =
              if (subscribe) "Guardado en TubeYou (no se pudo sincronizar con YouTube)"
              else "Cancelado en TubeYou (no se pudo sincronizar con YouTube)"
        }
      } else {
        _statusBanner.value =
            if (subscribe) "Guardado en TubeYou (autoriza YouTube OAuth para suscribirte en YouTube)"
            else "Suscripción quitada en TubeYou"
      }
    }
  }

  fun createPlaylist(title: String, description: String, initialVideo: YouTubeVideo? = null) {
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.createPlaylist(title, description, initialVideo)
      } else {
        val newList =
            UserPlaylist(
                id = "pl_${System.currentTimeMillis()}",
                userId = "guest",
                title = title,
                description = description,
                videoIds = if (initialVideo != null) listOf(initialVideo.id) else emptyList(),
                thumbnailUrl = initialVideo?.thumbnailUrl.orEmpty(),
            )
        _localPlaylists.value = listOf(newList) + _localPlaylists.value
      }
      _statusBanner.value =
          if (initialVideo != null) "Lista '$title' creada y vídeo añadido"
          else "Lista '$title' creada"
    }
  }

  fun addVideoToPlaylist(playlist: UserPlaylist, video: YouTubeVideo) {
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.addVideoToPlaylist(playlist, video)
      } else {
        _localPlaylists.value =
            _localPlaylists.value.map { p ->
              if (p.id == playlist.id) {
                val ids = (p.videoIds + video.id).distinct()
                p.copy(videoIds = ids, thumbnailUrl = p.thumbnailUrl.ifBlank { video.thumbnailUrl })
              } else {
                p
              }
            }
      }
      _statusBanner.value = "Añadido a '${playlist.title}'"
    }
  }

  fun addVideoToYouTubePlaylist(playlist: YouTubePlaylistSummary, video: YouTubeVideo) {
    viewModelScope.launch {
      val ok = youTubeRepo.addVideoToYouTubePlaylist(playlist.id, video.id)
      if (ok) {
        _youtubeOAuthPlaylists.value =
            _youtubeOAuthPlaylists.value.map { p ->
              if (p.id == playlist.id) p.copy(itemCount = p.itemCount + 1) else p
            }
        _statusBanner.value = "Guardado en tu lista de YouTube '${playlist.title}'"
      } else {
        _statusBanner.value = "No se pudo guardar en YouTube. Revisa tu conexión OAuth."
      }
    }
  }

  fun refreshYouTubeOAuthPlaylists() {
    if (!youTubeRepo.hasOAuthToken()) return
    viewModelScope.launch {
      _youtubeOAuthPlaylists.value = youTubeRepo.loadMyYouTubePlaylists()
    }
  }

  fun switchViewingProfile(profile: ViewingProfile) {
    _activeProfileId.value = profile.id
    viewModelScope.launch {
      prefsStore.setActiveProfileId(profile.id)
      loadFeedCategory(_selectedCategory.value)
      _statusBanner.value = "Perfil activo: ${profile.name}"
    }
  }

  fun createViewingProfile(name: String, colorHex: String, kidsSafeMode: Boolean) {
    viewModelScope.launch {
      if (useCloud) {
        val res = firestoreRepo!!.createViewingProfile(name, colorHex, kidsSafeMode)
        res.onSuccess { newId ->
          _activeProfileId.value = newId
          prefsStore.setActiveProfileId(newId)
          _statusBanner.value = "Perfil '$name' creado"
        }
      } else {
        val newId = "prof_${System.currentTimeMillis()}"
        _localViewingProfiles.value =
            _localViewingProfiles.value +
                ViewingProfile(
                    id = newId,
                    userId = "guest",
                    name = name,
                    avatarColorHex = colorHex,
                    kidsSafeMode = kidsSafeMode,
                )
        _activeProfileId.value = newId
        prefsStore.setActiveProfileId(newId)
        _statusBanner.value = "Perfil '$name' creado"
      }
    }
  }

  fun onYouTubeOAuthConnected(accessToken: String, silent: Boolean = false) {
    youTubeRepo.setYouTubeOAuthToken(accessToken)
    _youtubeOAuthConnected.value = true
    viewModelScope.launch {
      prefsStore.setYouTubeOAuthLinked(true)
      if (useCloud) {
        firestoreRepo!!.updateYouTubeOAuthStatus(true)
      } else {
        _localUserProfile.value = _localUserProfile.value?.copy(youtubeOAuthConnected = true)
      }
      refreshMyYouTubeAccount(showBanner = !silent)
    }
  }

  fun refreshMyYouTubeAccount(showBanner: Boolean = false) {
    if (!youTubeRepo.hasOAuthToken()) {
      if (showBanner) _statusBanner.value = "Autoriza primero tu cuenta de YouTube (OAuth 2.0)"
      return
    }
    viewModelScope.launch {
      _youtubeOAuthLoading.value = true
      val q = settings.value.resolvedThumbnailQuality
      val channelDef = async { youTubeRepo.loadMyYouTubeChannel() }
      val playlistsDef = async { youTubeRepo.loadMyYouTubePlaylists() }
      val subsDef = async { youTubeRepo.loadMyYouTubeSubscriptions() }
      val likedDef = async { youTubeRepo.loadMyLikedVideos(q) }

      val channel = channelDef.await()
      val playlists = playlistsDef.await()
      val subs = subsDef.await()
      val liked = likedDef.await()

      _myYouTubeChannel.value = channel
      _youtubeOAuthPlaylists.value = playlists
      _youtubeOAuthChannels.value = subs
      _youtubeLikedVideos.value = liked

      if (!channel?.uploadsPlaylistId.isNullOrBlank()) {
        _youtubeMyUploads.value =
            youTubeRepo.loadPlaylistVideos(channel!!.uploadsPlaylistId, q).getOrDefault(emptyList())
      } else {
        _youtubeMyUploads.value = emptyList()
      }

      _youtubeOAuthLoading.value = false
      if (showBanner) {
        val chName = channel?.title?.ifBlank { "tu canal" } ?: "tu cuenta de YouTube"
        _statusBanner.value =
            "Sincronizado con $chName (${playlists.size} listas, ${subs.size} suscripciones, ${liked.size} me gusta)"
      }
    }
  }

  fun disconnectYouTubeOAuth() {
    youTubeRepo.setYouTubeOAuthToken(null)
    _youtubeOAuthConnected.value = false
    _myYouTubeChannel.value = null
    _youtubeOAuthPlaylists.value = emptyList()
    _youtubeOAuthChannels.value = emptyList()
    _youtubeLikedVideos.value = emptyList()
    _youtubeMyUploads.value = emptyList()
    viewModelScope.launch {
      prefsStore.setYouTubeOAuthLinked(false)
      if (useCloud) {
        firestoreRepo!!.updateYouTubeOAuthStatus(false)
      } else {
        _localUserProfile.value = _localUserProfile.value?.copy(youtubeOAuthConnected = false)
      }
      _statusBanner.value = "Autorización de YouTube desconectada"
    }
  }

  fun openYouTubePlaylist(playlist: YouTubePlaylistSummary) {
    _selectedYouTubePlaylist.value = playlist
    _selectedPlaylistVideosState.value = UiState.Loading
    viewModelScope.launch {
      val res = youTubeRepo.loadPlaylistVideos(playlist.id, settings.value.resolvedThumbnailQuality)
      res.onSuccess { vids ->
        _selectedPlaylistVideosState.value = UiState.Success(vids)
      }.onFailure { err ->
        _selectedPlaylistVideosState.value =
            UiState.Error(err.localizedMessage ?: "No se pudieron cargar los vídeos de la lista.")
      }
    }
  }

  fun closeYouTubePlaylist() {
    _selectedYouTubePlaylist.value = null
  }

  fun selectCastRoute(route: MediaRouter.RouteInfo) {
    try {
      mediaRouter?.selectRoute(route)
      _activeCastRouteName.value = if (route.isDefault) null else route.name
      _statusBanner.value = "Conectado a ${route.name}"
    } catch (_: Exception) {
    }
  }

  fun disconnectCast() {
    try {
      mediaRouter?.let { it.selectRoute(it.defaultRoute) }
      _activeCastRouteName.value = null
    } catch (_: Exception) {
    }
  }

  fun clearWatchHistory() {
    viewModelScope.launch {
      if (useCloud) {
        firestoreRepo!!.clearWatchHistory()
      } else {
        _localLibraryEntries.value = _localLibraryEntries.value.map { it.copy(watched = false, lastPositionSec = 0) }
      }
      _statusBanner.value = "Historial de reproducción borrado"
    }
  }

  fun clearSearchHistory() {
    viewModelScope.launch {
      localSearchDao.clearSearches()
      if (useCloud) {
        firestoreRepo!!.clearSearchHistory()
      } else {
        _localSearchHistory.value = emptyList()
      }
      _statusBanner.value = "Historial de búsqueda borrado"
    }
  }

  fun clearRoomCache(includeOffline: Boolean) {
    viewModelScope.launch {
      if (includeOffline) youTubeRepo.clearAllCache()
      else youTubeRepo.clearTransientCache()
      _statusBanner.value = "Caché local optimizada"
    }
  }

  fun dismissBanner() {
    _statusBanner.value = null
  }

  private fun isOnWifi(): Boolean {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val net = cm.activeNetwork ?: return true
    val caps = cm.getNetworkCapabilities(net) ?: return true
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
  }
}

