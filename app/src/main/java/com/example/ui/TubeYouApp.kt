package com.example.ui

import android.app.Activity
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.adaptive.rememberDeviceAdaptiveProfile
import com.example.data.firebase.AuthManager
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.TubeYouDatabase
import com.example.data.remote.YouTubeRepository
import com.example.model.DesignStyle
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.model.YouTubeVideo
import com.example.player.CompactVideoRow
import com.example.player.Media3DirectPlayerScreen
import com.example.player.PlaybackEngine
import com.example.player.PlaybackSource
import com.example.player.YouTubeSmartPlayerScreen
import com.example.ui.theme.LocalTubeYouTokens
import com.example.ui.theme.TubeYouTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class TubeYouTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
  HOME("home", "Inicio", Icons.Filled.Home, Icons.Outlined.Home),
  SHORTS("shorts", "Shorts", Icons.Filled.SmartDisplay, Icons.Outlined.SmartDisplay),
  CREATE("create", "Crear", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
  LIBRARY("library", "Biblioteca", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
  PROFILE("profile", "Perfil", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun TubeYouApp(isInPictureInPicture: Boolean) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefsStore = remember(context) { LocalPreferencesStore(context) }
  val firebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
  val persistedGuest by prefsStore.guestMode.collectAsStateWithLifecycle(initialValue = false)
  var localGuestOverride by remember { mutableStateOf<Boolean?>(null) }
  val isGuestMode = localGuestOverride ?: persistedGuest

  var currentUser by remember {
    mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
  }

  DisposableEffect(firebaseReady) {
    if (!firebaseReady) {
      onDispose {}
    } else {
      val listener = FirebaseAuth.AuthStateListener { auth ->
        currentUser = auth.currentUser
        if (auth.currentUser != null) {
          localGuestOverride = false
          scope.launch { prefsStore.setGuestMode(false) }
        }
      }
      Firebase.auth.addAuthStateListener(listener)
      onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }
  }

  val user = currentUser
  if (user != null) {
    key(user.uid) {
      AuthenticatedTubeYouShell(
          user = user,
          isGuestMode = false,
          isInPictureInPicture = isInPictureInPicture,
          onExitGuestMode = {},
      )
    }
  } else if (isGuestMode) {
    key("local_guest") {
      AuthenticatedTubeYouShell(
          user = null,
          isGuestMode = true,
          isInPictureInPicture = isInPictureInPicture,
          onExitGuestMode = {
            localGuestOverride = false
            scope.launch { prefsStore.setGuestMode(false) }
          },
      )
    }
  } else {
    TubeYouTheme(settings = UserSettings()) {
      AuthScreen(
          firebaseAvailable = firebaseReady,
          onAuthSuccess = {
            if (firebaseReady) {
              localGuestOverride = false
              scope.launch { prefsStore.setGuestMode(false) }
              currentUser = Firebase.auth.currentUser
            }
          },
          onContinueAsGuest = {
            localGuestOverride = true
            scope.launch { prefsStore.setGuestMode(true) }
          },
      )
    }
  }
}

@Composable
private fun AuthenticatedTubeYouShell(
    user: FirebaseUser?,
    isGuestMode: Boolean,
    isInPictureInPicture: Boolean,
    onExitGuestMode: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val vmKey = if (isGuestMode || user == null) "local_guest" else user.uid
  val vm: TubeYouViewModel =
      viewModel(
          key = vmKey,
          factory = viewModelFactory {
            initializer {
              val app = checkNotNull(this[APPLICATION_KEY])
              val room = TubeYouDatabase.getInstance(app)
              val cloudRepo =
                  if (isGuestMode || user == null || FirebaseApp.getApps(app).isEmpty()) {
                    null
                  } else {
                    val dbId = app.getString(R.string.firestore_database_id)
                    FirestoreRepository(FirebaseFirestore.getInstance(dbId))
                  }
              TubeYouViewModel(
                  currentUserId = user?.uid ?: "guest",
                  firestoreRepo = cloudRepo,
                  youTubeRepo = YouTubeRepository(room.cachedVideoDao()),
                  prefsStore = LocalPreferencesStore(app),
                  localSearchDao = room.localSearchDao(),
                  appContext = app,
                  isGuestMode = isGuestMode || cloudRepo == null,
              )
            }
          },
      )

  LaunchedEffect(vmKey) {
    vm.syncUserSession(
        displayName = user?.displayName ?: "Invitado",
        email = user?.email,
        photoUrl = user?.photoUrl?.toString(),
    )
  }

  val settings by vm.settings.collectAsStateWithLifecycle()
  val adaptive = rememberDeviceAdaptiveProfile(settings)
  val userProfile by vm.userProfile.collectAsStateWithLifecycle()
  val viewingProfiles by vm.viewingProfiles.collectAsStateWithLifecycle()
  val activeProfileId by vm.activeProfileId.collectAsStateWithLifecycle()
  val feedState by vm.feedState.collectAsStateWithLifecycle()
  val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
  val shortsState by vm.shortsState.collectAsStateWithLifecycle()
  val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
  val searchFilter by vm.searchFilter.collectAsStateWithLifecycle()
  val searchState by vm.searchState.collectAsStateWithLifecycle()
  val searchSuggestions by vm.searchSuggestions.collectAsStateWithLifecycle()
  val showSearchSuggestions by vm.showSearchSuggestions.collectAsStateWithLifecycle()
  val openShortsEvent by vm.openShortsEvent.collectAsStateWithLifecycle()
  val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
  val libraryEntries by vm.libraryEntries.collectAsStateWithLifecycle()
  val offlineSaved by vm.offlineSavedVideos.collectAsStateWithLifecycle()
  val playlists by vm.playlists.collectAsStateWithLifecycle()
  val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
  val oauthPlaylists by vm.youtubeOAuthPlaylists.collectAsStateWithLifecycle()
  val oauthChannels by vm.youtubeOAuthChannels.collectAsStateWithLifecycle()
  val youtubeOAuthConnected by vm.youtubeOAuthConnected.collectAsStateWithLifecycle()
  val myYouTubeChannel by vm.myYouTubeChannel.collectAsStateWithLifecycle()
  val youtubeLikedVideos by vm.youtubeLikedVideos.collectAsStateWithLifecycle()
  val youtubeMyUploads by vm.youtubeMyUploads.collectAsStateWithLifecycle()
  val selectedYouTubePlaylist by vm.selectedYouTubePlaylist.collectAsStateWithLifecycle()
  val selectedPlaylistVideosState by vm.selectedPlaylistVideosState.collectAsStateWithLifecycle()
  val activeDirectMedia by vm.activeDirectMedia.collectAsStateWithLifecycle()
  val persistedYouTubeOAuthLinked by vm.persistedYouTubeOAuthLinked.collectAsStateWithLifecycle()
  val comments by vm.comments.collectAsStateWithLifecycle()
  val commentsLoading by vm.commentsLoading.collectAsStateWithLifecycle()
  val relatedVideos by vm.relatedVideos.collectAsStateWithLifecycle()
  val activeChannel by vm.activeChannel.collectAsStateWithLifecycle()
  val channelState by vm.channelState.collectAsStateWithLifecycle()
  val playerState by vm.playerState.collectAsStateWithLifecycle()
  val notifications by vm.smartNotifications.collectAsStateWithLifecycle()
  val cacheCount by vm.cacheCount.collectAsStateWithLifecycle()
  val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
  val castRoutes by vm.castRoutes.collectAsStateWithLifecycle()
  val activeCastName by vm.activeCastRouteName.collectAsStateWithLifecycle()
  val isGoogleYouTubeLinked by vm.isGoogleYouTubeLinked.collectAsStateWithLifecycle()
  val sessionRefreshNonce by vm.sessionRefreshNonce.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(TubeYouTab.HOME) }
  var returnTabAfterShorts by remember { mutableStateOf<TubeYouTab?>(null) }
  var showSearchOverlay by remember { mutableStateOf(false) }
  var showSettingsScreen by remember { mutableStateOf(false) }
  var showModScreen by remember { mutableStateOf(false) }
  var showCreateSheet by remember { mutableStateOf(false) }
  var showGoogleYouTubeLinkDialog by remember { mutableStateOf(false) }

  LaunchedEffect(openShortsEvent) {
    if (openShortsEvent > 0) {
      if (currentTab != TubeYouTab.SHORTS) {
        returnTabAfterShorts = currentTab
      }
      showSearchOverlay = false
      showSettingsScreen = false
      showModScreen = false
      vm.closeChannel()
      currentTab = TubeYouTab.SHORTS
    }
  }
  var showCastDialog by remember { mutableStateOf(false) }
  var showProfileSwitcher by remember { mutableStateOf(false) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var playlistTargetVideo by remember { mutableStateOf<YouTubeVideo?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(statusBanner) {
    statusBanner?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      vm.dismissBanner()
    }
  }

  LaunchedEffect(isInPictureInPicture) {
    vm.setPlayerStateUpdate { it.copy(isInPipMode = isInPictureInPicture, isMinimized = if (isInPictureInPicture) false else it.isMinimized) }
  }

  val oauthConsentLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        if (res.resultCode != Activity.RESULT_OK && res.data == null) {
          vm.postBanner("Autorización de YouTube cancelada")
          return@rememberLauncherForActivityResult
        }
        AuthManager.extractOAuthResult(context, res.data)
            .onSuccess { token -> vm.onYouTubeOAuthConnected(token, silent = false) }
            .onFailure { err ->
              vm.postBanner(err.message ?: "No se pudo completar la autorización de YouTube")
            }
      }

  val startYouTubeOAuth = {
    AuthManager.authorizeYouTubeOAuth(
        context = context,
        onAuthorized = { token -> vm.onYouTubeOAuthConnected(token, silent = false) },
        onNeedsResolution = { pi ->
          runCatching {
            oauthConsentLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
          }.onFailure { err ->
            vm.postBanner(err.localizedMessage ?: "No se pudo abrir el diálogo de autorización OAuth")
          }
        },
        onError = { err -> vm.postBanner(err) },
    )
  }

  val localMediaPickerLauncher =
      rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
          val mimeType = context.contentResolver.getType(uri).orEmpty()
          var displayName = uri.lastPathSegment.orEmpty().ifBlank { "Archivo local" }
          runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
              if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                  val name = cursor.getString(idx)
                  if (!name.isNullOrBlank()) displayName = name
                }
              }
            }
          }
          vm.openDirectMedia(
              PlaybackSource.DirectMedia(
                  uri = uri.toString(),
                  title = displayName,
                  mimeType = mimeType,
                  isAudioOnly = mimeType.startsWith("audio/", ignoreCase = true),
                  artist = "Archivo del dispositivo",
              )
          )
        }
      }

  LaunchedEffect(persistedYouTubeOAuthLinked, isGuestMode) {
    if (persistedYouTubeOAuthLinked && !isGuestMode && !youtubeOAuthConnected) {
      AuthManager.authorizeYouTubeOAuth(
          context = context,
          onAuthorized = { token -> vm.onYouTubeOAuthConnected(token, silent = true) },
          onNeedsResolution = {},
          onError = {},
      )
    }
  }

  TubeYouTheme(settings = settings) {
    val tokens = LocalTubeYouTokens.current
    TubeYouBackdrop(modifier = Modifier.fillMaxSize()) {
      val directMedia = activeDirectMedia
      val activeVideo = playerState.currentVideo
      val showFullPlayer = activeVideo != null && (!playerState.isMinimized || isInPictureInPicture)

      if (directMedia != null) {
        BackHandler { vm.closeDirectMedia() }
        Media3DirectPlayerScreen(
            source = directMedia,
            initialVolumePercent = settings.audioVolumePercent,
            onVolumePercentChanged = { vol -> vm.updateSettings { it.copy(audioVolumePercent = vol) } },
            onPlaybackStateChanged = { playing -> vm.playbackCoordinator.updatePlaybackStatus(playing) },
            onClose = { vm.closeDirectMedia() },
        )
      } else if (showFullPlayer) {
        BackHandler { vm.minimizePlayer() }
        val homeFeedVideos = (feedState as? UiState.Success)?.data.orEmpty()
        val recs = relatedVideos.ifEmpty { homeFeedVideos }
        val libEntry = libraryEntries.firstOrNull { it.videoId == activeVideo.id }
        val isSub = subscriptions.any { it.channelId == activeVideo.channelId || it.channelTitle == activeVideo.channelTitle }
        YouTubeSmartPlayerScreen(
            playerState = playerState,
            video = activeVideo,
            recommendations = recs,
            comments = comments,
            commentsLoading = commentsLoading,
            userDisplayName = userProfile?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google",
            libraryEntry = libEntry,
            isSubscribed = isSub,
            settings = settings,
            adaptive = adaptive,
            sessionRefreshNonce = sessionRefreshNonce,
            isGoogleYouTubeLinked = isGoogleYouTubeLinked,
            suspendWebView = showGoogleYouTubeLinkDialog,
            onMinimize = { vm.minimizePlayer() },
            onUpdateProgress = { pos, dur, playing -> vm.updatePlaybackProgress(pos, dur, playing) },
            onUpdatePlayerState = { fn -> vm.setPlayerStateUpdate(fn) },
            onChangeAudioQuality = { mode -> vm.updateSettings { it.copy(audioQualityMode = mode.name) } },
            onSelectVideo = { v -> vm.openVideo(v) },
            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
            onAddComment = { vid, txt -> vm.addComment(vid, txt) },
            onOpenGoogleYouTubeLink = { showGoogleYouTubeLinkDialog = true },
            onToggleLike = { v -> vm.toggleLike(v) },
            onToggleWatchLater = { v -> vm.toggleWatchLater(v) },
            onToggleSaveOffline = { v -> vm.toggleSaveOfflineMetadata(v) },
            onToggleSubscribe = { v -> vm.toggleSubscription(v.channelId, v.channelTitle, v.channelAvatarUrl) },
            onOpenPlaylistPicker = { v -> playlistTargetVideo = v },
            onOpenCastDialog = { showCastDialog = true },
        )
      } else {
        if (currentTab != TubeYouTab.HOME && !showModScreen && !showSettingsScreen && !showSearchOverlay && activeChannel == null) {
          BackHandler {
            val backTarget = returnTabAfterShorts
            if (currentTab == TubeYouTab.SHORTS && backTarget != null) {
              returnTabAfterShorts = null
              currentTab = backTarget
            } else {
              currentTab = TubeYouTab.HOME
            }
          }
        }

        val hideNavChrome = showModScreen || showSettingsScreen
        val isLiquidGlass = tokens.designStyle == DesignStyle.LIQUID_GLASS

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
              val showBottomMini = !adaptive.useNavigationRail && activeVideo != null && playerState.isMinimized
              val snackBottom =
                  when {
                    adaptive.useNavigationRail || hideNavChrome -> 12.dp
                    showBottomMini -> 152.dp
                    else -> 86.dp
                  }
              SnackbarHost(
                  snackbarHostState,
                  modifier =
                      Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                          .padding(bottom = snackBottom),
              )
            },
        ) { innerPadding ->
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          Row(
              modifier =
                  Modifier.fillMaxSize()
                      .statusBarsPadding()
          ) {
            if (adaptive.useNavigationRail && !hideNavChrome) {
              val railContent: @Composable () -> Unit = {
                NavigationRail(
                    containerColor =
                        if (isLiquidGlass) Color.Transparent
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                  Spacer(Modifier.weight(0.2f))
                  TubeYouTab.entries.forEach { tab ->
                    val selected = currentTab == tab && !showSearchOverlay && activeChannel == null
                    NavigationRailItem(
                        selected = selected,
                        onClick = {
                          if (tab == TubeYouTab.CREATE) {
                            showCreateSheet = true
                          } else {
                            returnTabAfterShorts = null
                            showSearchOverlay = false
                            showSettingsScreen = false
                            vm.closeChannel()
                            currentTab = tab
                          }
                        },
                        icon = {
                          Icon(
                              if (selected) tab.selectedIcon else tab.unselectedIcon,
                              contentDescription = tab.label,
                          )
                        },
                        label = if (settings.navShowLabels) {
                          { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        } else null,
                        modifier = Modifier.testTag("rail_${tab.route}"),
                    )
                  }
                  Spacer(Modifier.weight(1f))
                }
              }

              if (isLiquidGlass) {
                LiquidGlassBarSurface(
                    shape = RoundedCornerShape(32.dp),
                    modifier = Modifier.padding(start = 10.dp, top = 10.dp, bottom = 10.dp).navigationBarsPadding(),
                ) {
                  railContent()
                }
              } else {
                Box(modifier = Modifier.navigationBarsPadding()) {
                  railContent()
                }
              }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                  showModScreen -> {
                    TubeYouModScreen(
                        settings = settings,
                        adaptive = adaptive,
                        cacheCount = cacheCount,
                        onUpdateSettings = { fn -> vm.updateSettings(fn) },
                        onClearCache = { includeOff -> vm.clearRoomCache(includeOff) },
                        onClearWatchHistory = { vm.clearWatchHistory() },
                        onClearSearchHistory = { vm.clearSearchHistory() },
                        onBack = { showModScreen = false },
                    )
                  }
                  showSettingsScreen -> {
                    SettingsScreen(
                        settings = settings,
                        userProfile = userProfile,
                        adaptive = adaptive,
                        cacheCount = cacheCount,
                        onUpdateSettings = { fn -> vm.updateSettings(fn) },
                        onOpenTubeYouMod = { showModScreen = true },
                        onOpenProfileSwitcher = { showProfileSwitcher = true },
                        onConnectYouTubeOAuth = startYouTubeOAuth,
                        onClearWatchHistory = { vm.clearWatchHistory() },
                        onClearSearchHistory = { vm.clearSearchHistory() },
                        onClearCache = { includeOff -> vm.clearRoomCache(includeOff) },
                        onShowMessage = { msg -> vm.postBanner(msg) },
                        onBack = { showSettingsScreen = false },
                        onSignOutOverride = {
                          vm.disconnectYouTubeOAuth()
                          if (isGuestMode) {
                            onExitGuestMode()
                          } else {
                            AuthManager.signOut(credentialManager, scope)
                          }
                        },
                    )
                  }
                  activeChannel != null -> {
                    val target = activeChannel!!
                    val isSub = subscriptions.any {
                      it.channelId == target.channelId || it.channelTitle.equals(target.channelTitle, ignoreCase = true)
                    }
                    ChannelScreen(
                        channelState = channelState,
                        channelTitleFallback = target.channelTitle,
                        isSubscribed = isSub,
                        settings = settings,
                        adaptive = adaptive,
                        onBack = { vm.closeChannel() },
                        onRetry = { vm.retryChannel() },
                        onToggleSubscribe = { chId, chTitle, chAvatar ->
                          vm.toggleSubscription(chId, chTitle, chAvatar)
                        },
                        onSelectVideo = { vm.openVideo(it) },
                        onSelectShort = { vm.openShort(it) },
                        onWatchLater = { vm.toggleWatchLater(it) },
                        onSaveOffline = { vm.toggleSaveOfflineMetadata(it) },
                        onAddToPlaylist = { playlistTargetVideo = it },
                    )
                  }
                  showSearchOverlay -> {
                    SearchScreen(
                        query = searchQuery,
                        selectedFilter = searchFilter,
                        searchState = searchState,
                        searchSuggestions = searchSuggestions,
                        showSuggestions = showSearchSuggestions,
                        searchHistory = searchHistory,
                        settings = settings,
                        adaptive = adaptive,
                        onQueryChange = { vm.updateSearchQuery(it) },
                        onFilterChange = { vm.updateSearchFilter(it) },
                        onSearchSubmit = { vm.executeSearch(it) },
                        onSelectVideo = { vm.openVideo(it) },
                        onSelectShort = { vm.openShort(it) },
                        onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                        onWatchLater = { vm.toggleWatchLater(it) },
                        onSaveOffline = { vm.toggleSaveOfflineMetadata(it) },
                        onAddToPlaylist = { playlistTargetVideo = it },
                        onSubscribeChannel = { id, title, avatar -> vm.toggleSubscription(id, title, avatar) },
                        onBack = { showSearchOverlay = false },
                    )
                  }
                  else -> {
                    when (currentTab) {
                      TubeYouTab.HOME -> {
                        val activeProf = viewingProfiles.firstOrNull { it.id == activeProfileId }
                        HomeScreen(
                            feedState = feedState,
                            selectedCategory = selectedCategory,
                            settings = settings,
                            adaptive = adaptive,
                            userProfile = userProfile,
                            activeViewingProfile = activeProf,
                            notificationCount = notifications.size,
                            hasApiKey = vm.hasApiKey,
                            activeCastName = activeCastName,
                            onSelectCategory = { vm.selectCategory(it) },
                            onRefresh = { vm.refreshFeed() },
                            onOpenSearch = { showSearchOverlay = true },
                            onOpenNotifications = { showNotificationsDialog = true },
                            onOpenProfileSwitcher = { currentTab = TubeYouTab.PROFILE },
                            onOpenCast = { showCastDialog = true },
                            onSelectVideo = { vm.openVideo(it) },
                            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                            onWatchLater = { vm.toggleWatchLater(it) },
                            onSaveOffline = { vm.toggleSaveOfflineMetadata(it) },
                            onAddToPlaylist = { playlistTargetVideo = it },
                        )
                      }
                      TubeYouTab.SHORTS -> {
                        ShortsScreen(
                            shortsState = shortsState,
                            settings = settings,
                            adaptive = adaptive,
                            libraryEntries = libraryEntries,
                            subscriptions = subscriptions,
                            comments = comments,
                            commentsLoading = commentsLoading,
                            userDisplayName = userProfile?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google",
                            sessionRefreshNonce = sessionRefreshNonce,
                            isGoogleYouTubeLinked = isGoogleYouTubeLinked,
                            suspendWebView = showGoogleYouTubeLinkDialog,
                            onLoadComments = { v -> vm.loadCommentsForVideo(v) },
                            onAddComment = { vid, txt -> vm.addComment(vid, txt) },
                            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                            onOpenPlaylistPicker = { v -> playlistTargetVideo = v },
                            onOpenGoogleYouTubeLink = { showGoogleYouTubeLinkDialog = true },
                            onToggleLike = { vm.toggleLike(it) },
                            onToggleSubscribe = { v -> vm.toggleSubscription(v.channelId, v.channelTitle, v.channelAvatarUrl) },
                        )
                      }
                      TubeYouTab.CREATE -> {
                        // CREATE opens a bottom sheet and preserves underlying view; Home fallback if ever selected
                        val activeProf = viewingProfiles.firstOrNull { it.id == activeProfileId }
                        HomeScreen(
                            feedState = feedState,
                            selectedCategory = selectedCategory,
                            settings = settings,
                            adaptive = adaptive,
                            userProfile = userProfile,
                            activeViewingProfile = activeProf,
                            notificationCount = notifications.size,
                            hasApiKey = vm.hasApiKey,
                            activeCastName = activeCastName,
                            onSelectCategory = { vm.selectCategory(it) },
                            onRefresh = { vm.refreshFeed() },
                            onOpenSearch = { showSearchOverlay = true },
                            onOpenNotifications = { showNotificationsDialog = true },
                            onOpenProfileSwitcher = { currentTab = TubeYouTab.PROFILE },
                            onOpenCast = { showCastDialog = true },
                            onSelectVideo = { vm.openVideo(it) },
                            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                            onWatchLater = { vm.toggleWatchLater(it) },
                            onSaveOffline = { vm.toggleSaveOfflineMetadata(it) },
                            onAddToPlaylist = { playlistTargetVideo = it },
                        )
                      }
                      TubeYouTab.LIBRARY -> {
                        LibraryScreen(
                            userProfile = userProfile,
                            viewingProfiles = viewingProfiles,
                            activeProfileId = activeProfileId,
                            libraryEntries = libraryEntries,
                            offlineSaved = offlineSaved,
                            playlists = playlists,
                            subscriptions = subscriptions,
                            oauthPlaylists = oauthPlaylists,
                            oauthChannels = oauthChannels,
                            youtubeOAuthConnected = youtubeOAuthConnected,
                            youtubeLikedVideos = youtubeLikedVideos,
                            adaptive = adaptive,
                            onOpenSettings = { showSettingsScreen = true },
                            onOpenProfileSwitcher = { showProfileSwitcher = true },
                            onSelectVideo = { vm.openVideo(it) },
                            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                            onOpenYouTubePlaylist = { pl -> vm.openYouTubePlaylist(pl) },
                            onCreatePlaylist = { t, d -> vm.createPlaylist(t, d) },
                            onConnectYouTubeOAuth = startYouTubeOAuth,
                        )
                      }
                      TubeYouTab.PROFILE -> {
                        ProfileScreen(
                            userProfile = userProfile,
                            viewingProfiles = viewingProfiles,
                            activeProfileId = activeProfileId,
                            libraryEntries = libraryEntries,
                            playlists = playlists,
                            subscriptions = subscriptions,
                            isGoogleYouTubeLinked = isGoogleYouTubeLinked,
                            youtubeOAuthConnected = youtubeOAuthConnected,
                            myYouTubeChannel = myYouTubeChannel,
                            youtubeLikedVideos = youtubeLikedVideos,
                            youtubeMyUploads = youtubeMyUploads,
                            oauthPlaylistsCount = oauthPlaylists.size,
                            oauthChannelsCount = oauthChannels.size,
                            isGuestMode = isGuestMode,
                            adaptive = adaptive,
                            onOpenGoogleYouTubeLink = { showGoogleYouTubeLinkDialog = true },
                            onConnectYouTubeOAuth = startYouTubeOAuth,
                            onRefreshYouTubeOAuth = { vm.refreshMyYouTubeAccount(showBanner = true) },
                            onDisconnectYouTubeOAuth = { vm.disconnectYouTubeOAuth() },
                            onOpenProfileSwitcher = { showProfileSwitcher = true },
                            onOpenSettings = { showSettingsScreen = true },
                            onOpenTubeYouMod = { showModScreen = true },
                            onOpenLibrary = { currentTab = TubeYouTab.LIBRARY },
                            onSelectVideo = { vm.openVideo(it) },
                            onOpenChannel = { chId, chTitle -> vm.openChannel(chId, chTitle) },
                            onShowMessage = { msg -> vm.postBanner(msg) },
                            onSignOutOverride = {
                              vm.disconnectYouTubeOAuth()
                              if (isGuestMode) {
                                onExitGuestMode()
                              } else {
                                AuthManager.signOut(credentialManager, scope)
                              }
                            },
                        )
                      }
                    }
                  }
                }
              }

              if (adaptive.useNavigationRail && activeVideo != null && playerState.isMinimized) {
                Box(modifier = Modifier.navigationBarsPadding()) {
                  MiniPlayerBar(
                      playerState = playerState,
                      onExpand = { vm.expandPlayer() },
                      onTogglePlay = {
                        vm.setPlayerStateUpdate { it.copy(isPlaying = !it.isPlaying) }
                      },
                      onClose = { vm.closePlayer() },
                  )
                }
              }
            }
          }

          if (!adaptive.useNavigationRail && !hideNavChrome) {
            Column(
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              if (activeVideo != null && playerState.isMinimized) {
                MiniPlayerBar(
                    playerState = playerState,
                    onExpand = { vm.expandPlayer() },
                    onTogglePlay = {
                      vm.setPlayerStateUpdate { it.copy(isPlaying = !it.isPlaying) }
                    },
                    onClose = { vm.closePlayer() },
                )
              }
              val activeNavTab =
                  if (showSearchOverlay || activeChannel != null) null
                  else currentTab
              FloatingTubeYouNavBar(
                  tabs = TubeYouTab.entries,
                  selectedTab = activeNavTab,
                  onSelectTab = { tab ->
                    if (tab == TubeYouTab.CREATE) {
                      showCreateSheet = true
                    } else {
                      returnTabAfterShorts = null
                      showSearchOverlay = false
                      showSettingsScreen = false
                      vm.closeChannel()
                      currentTab = tab
                    }
                  },
                  modifier = Modifier.padding(horizontal = 12.dp),
              )
            }
          }
          }
        }
      }

      if (showCreateSheet) {
        CreateActionSheet(
            onDismiss = { showCreateSheet = false },
            onCreatePlaylist = { title, desc -> vm.createPlaylist(title, desc) },
            onOpenProfileSwitcher = { showProfileSwitcher = true },
            onOpenUrlOrVideoId = { link -> vm.openYouTubeLinkOrId(link) },
            onPickLocalMedia = { localMediaPickerLauncher.launch(arrayOf("video/*", "audio/*")) },
            onOpenTubeYouMod = { showModScreen = true },
        )
      }

      if (showGoogleYouTubeLinkDialog) {
        GoogleYouTubeSessionDialog(
            onLinked = { vm.onGoogleYouTubeSessionLinked() },
            onDismiss = { showGoogleYouTubeLinkDialog = false },
        )
      }

      if (showCastDialog) {
        CastPickerDialog(
            routes = castRoutes,
            activeRouteName = activeCastName,
            onSelectRoute = { vm.selectCastRoute(it) },
            onDisconnect = { vm.disconnectCast() },
            onDismiss = { showCastDialog = false },
        )
      }

      if (showProfileSwitcher) {
        ProfileSwitcherDialog(
            profiles = viewingProfiles,
            activeProfileId = activeProfileId,
            onSelectProfile = { vm.switchViewingProfile(it) },
            onCreateProfile = { name, color, kids -> vm.createViewingProfile(name, color, kids) },
            onDismiss = { showProfileSwitcher = false },
        )
      }

      if (showNotificationsDialog) {
        NotificationsDialog(
            notifications = notifications,
            onSelectVideo = { vm.openVideo(it) },
            onDismiss = { showNotificationsDialog = false },
        )
      }

      playlistTargetVideo?.let { targetVideo ->
        LaunchedEffect(targetVideo.id) {
          vm.refreshYouTubeOAuthPlaylists()
        }
        val isWatchLater = libraryEntries.firstOrNull { it.videoId == targetVideo.id }?.watchLater == true
        PlaylistPickerDialog(
            video = targetVideo,
            playlists = playlists,
            oauthPlaylists = oauthPlaylists,
            isYouTubeOAuthConnected = youtubeOAuthConnected || userProfile?.youtubeOAuthConnected == true,
            isWatchLater = isWatchLater,
            onToggleWatchLater = { vm.toggleWatchLater(targetVideo) },
            onSelectPlaylist = { pl -> vm.addVideoToPlaylist(pl, targetVideo) },
            onSelectOAuthPlaylist = { pl -> vm.addVideoToYouTubePlaylist(pl, targetVideo) },
            onConnectYouTubeOAuth = startYouTubeOAuth,
            onCreatePlaylist = { title, desc -> vm.createPlaylist(title, desc, targetVideo) },
            onDismiss = { playlistTargetVideo = null },
        )
      }

      selectedYouTubePlaylist?.let { ytPlaylist ->
        AlertDialog(
            onDismissRequest = { vm.closeYouTubePlaylist() },
            title = { Text(ytPlaylist.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
              when (val st = selectedPlaylistVideosState) {
                is UiState.Loading -> {
                  Box(
                      modifier = Modifier.fillMaxWidth().height(120.dp),
                      contentAlignment = Alignment.Center,
                  ) {
                    CircularProgressIndicator()
                  }
                }
                is UiState.Error -> {
                  Text(st.message, style = MaterialTheme.typography.bodySmall)
                }
                is UiState.Success -> {
                  if (st.data.isEmpty()) {
                    Text(
                        "Esta lista no tiene vídeos accesibles o está vacía.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                  } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      items(st.data, key = { "ytpl_item_${it.id}" }) { vid ->
                        CompactVideoRow(
                            video = vid,
                            onClick = {
                              vm.closeYouTubePlaylist()
                              vm.openVideo(vid)
                            },
                        )
                      }
                    }
                  }
                }
              }
            },
            confirmButton = {
              TextButton(onClick = { vm.closeYouTubePlaylist() }) {
                Text("Cerrar")
              }
            },
        )
      }
    }
  }
}

