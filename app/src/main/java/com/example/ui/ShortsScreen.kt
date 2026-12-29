package com.example.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.model.ChannelSubscription
import com.example.model.LibraryEntry
import com.example.model.UiState
import com.example.model.UserSettings
import com.example.model.YouTubeComment
import com.example.model.YouTubeVideo
import com.example.player.PlayerCommentsBottomSheet
import com.example.player.TubeYouAudioFocusEffect
import com.example.player.YouTubeIFrameWebView
import com.example.player.safeEvaluateJs
import com.example.ui.theme.LocalTubeYouTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShortsScreen(
    shortsState: UiState<List<YouTubeVideo>>,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    libraryEntries: List<LibraryEntry>,
    subscriptions: List<ChannelSubscription>,
    comments: List<YouTubeComment>,
    commentsLoading: Boolean = false,
    userDisplayName: String = "Usuario Google",
    sessionRefreshNonce: Int = 0,
    isGoogleYouTubeLinked: Boolean = false,
    suspendWebView: Boolean = false,
    onLoadComments: (YouTubeVideo) -> Unit,
    onAddComment: (videoId: String, text: String) -> Unit = { _, _ -> },
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit = { _, _ -> },
    onOpenPlaylistPicker: (YouTubeVideo) -> Unit = {},
    onOpenGoogleYouTubeLink: () -> Unit = {},
    onToggleLike: (YouTubeVideo) -> Unit,
    onToggleSubscribe: (YouTubeVideo) -> Unit,
) {
  val context = LocalContext.current
  val tokens = LocalTubeYouTokens.current
  var showCommentsSheet by remember { mutableStateOf(false) }
  var showDescriptionSheet by remember { mutableStateOf(false) }
  var activeShort by remember { mutableStateOf<YouTubeVideo?>(null) }
  var commentDraft by remember { mutableStateOf("") }

  when (shortsState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ContainedLoadingIndicator()
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(shortsState.message, style = MaterialTheme.typography.bodyLarge)
      }
    }
    is UiState.Success -> {
      val shorts = shortsState.data
      if (shorts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text("No hay Shorts disponibles", style = MaterialTheme.typography.bodyLarge)
        }
        return
      }
      val pagerState = rememberPagerState(pageCount = { shorts.size })
      LaunchedEffect(shorts.firstOrNull()?.id) {
        if (pagerState.currentPage != 0) {
          pagerState.scrollToPage(0)
        }
      }
      LaunchedEffect(pagerState.currentPage, shorts.size) {
        shorts.getOrNull(pagerState.currentPage)?.let { current ->
          onLoadComments(current)
        }
      }

      VerticalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize().background(Color.Black).testTag("shorts_vertical_pager"),
      ) { page ->
        val video = shorts[page]
        val isCurrentPage = pagerState.currentPage == page
        var webView by remember { mutableStateOf<android.webkit.WebView?>(null) }
        var isPaused by remember { mutableStateOf(!settings.shortsAutoplay) }
        var isBuffering by remember(video.id) { mutableStateOf(true) }
        var hasStartedPlaying by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
        var botCheckDetected by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
        var embedErrorDetected by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
        var reloadNonce by remember(video.id) { mutableStateOf(0) }
        var requestWebPlaybackNonce by remember(video.id) { mutableStateOf(0) }
        var nativeFallbackMode by remember(video.id) { mutableStateOf(false) }
        var focusVolumeScale by remember { mutableFloatStateOf(1.0f) }
        var isMuted by remember(video.id) { mutableStateOf(false) }
        var autoMutedByWebView by remember(video.id) { mutableStateOf(false) }
        val effectiveVol = (settings.audioVolumePercent.coerceIn(10, 100) * focusVolumeScale).roundToInt().coerceIn(0, 100)

        LaunchedEffect(isCurrentPage, video.id, sessionRefreshNonce, reloadNonce) {
          if (isCurrentPage) {
            isBuffering = true
            hasStartedPlaying = false
            botCheckDetected = false
            embedErrorDetected = false
          }
        }
        LaunchedEffect(isCurrentPage, isBuffering, video.id) {
          if (isCurrentPage && isBuffering) {
            delay(3800L)
            if (isBuffering) isBuffering = false
          }
        }

        if (isCurrentPage) {
          TubeYouAudioFocusEffect(
              isPlaying = !isPaused,
              onVolumeScaleChanged = { scale ->
                focusVolumeScale = scale
                val v = (settings.audioVolumePercent * scale).roundToInt().coerceIn(0, 100)
                safeEvaluateJs(webView, "setTubeYouVolume($v);")
              },
              onAudioFocusLost = {
                safeEvaluateJs(webView, "pauseTubeYou();")
                isPaused = true
              },
          )
        }

        val liked = libraryEntries.firstOrNull { it.videoId == video.id }?.liked == true
        val subscribed =
            subscriptions.any { it.channelId == video.channelId || it.channelTitle == video.channelTitle }

        LaunchedEffect(isCurrentPage) {
          if (!isCurrentPage) safeEvaluateJs(webView, "pauseTubeYou();")
          else if (settings.shortsAutoplay) safeEvaluateJs(webView, "playTubeYou();")
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          val shortRatio = 9f / 16f
          val availRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else shortRatio
          val playerMod =
              if (nativeFallbackMode) {
                Modifier.fillMaxSize()
              } else if (availRatio > shortRatio) {
                Modifier.fillMaxHeight().aspectRatio(shortRatio)
              } else {
                Modifier.fillMaxWidth().aspectRatio(shortRatio)
              }

          if (isCurrentPage && !suspendWebView) {
            YouTubeIFrameWebView(
                videoId = video.id,
                startSec = 0,
                autoplay = settings.shortsAutoplay,
                captions = settings.captionsEnabled,
                preferredYtQuality = "default",
                volumePercent = effectiveVol,
                reloadNonce = sessionRefreshNonce + reloadNonce,
                isShort = true,
                requestWebPlaybackNonce = requestWebPlaybackNonce,
                isGoogleYouTubeLinked = isGoogleYouTubeLinked,
                modifier = playerMod,
                onWebViewReady = { webView = it },
                onProgress = { _, _, playing ->
                  if (playing) {
                    isBuffering = false
                    hasStartedPlaying = true
                    botCheckDetected = false
                    embedErrorDetected = false
                  }
                  isPaused = !playing
                },
                onQualities = {},
                onBufferingChanged = { buf -> isBuffering = buf },
                onMutedChanged = { muted ->
                  if (muted && !isMuted) {
                    autoMutedByWebView = true
                  } else if (!muted) {
                    autoMutedByWebView = false
                  }
                },
                onNativeFallbackChanged = { fallback ->
                  nativeFallbackMode = fallback
                  if (fallback) isBuffering = false
                },
                onBotCheckDetected = {
                  isBuffering = false
                  if (isGoogleYouTubeLinked) {
                    embedErrorDetected = true
                  } else {
                    botCheckDetected = true
                  }
                },
                onHardBotCheckDetected = {
                  isBuffering = false
                  botCheckDetected = true
                },
                onVideoEnded = {
                  hasStartedPlaying = false
                  isPaused = true
                },
            )
          }

          // Clean poster hides YouTube's unstarted preview chrome (white triangle, title, share, logo)
          if ((!hasStartedPlaying && !nativeFallbackMode) || suspendWebView) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = playerMod.background(Color.Black),
            )
          }

          if (isCurrentPage && isBuffering && !nativeFallbackMode) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
              ContainedLoadingIndicator()
            }
          }

          if (!nativeFallbackMode) {
            Box(
                modifier =
                    Modifier.fillMaxSize().clickable {
                      if (!hasStartedPlaying || isPaused) {
                        isBuffering = true
                        botCheckDetected = false
                        embedErrorDetected = false
                        if (!isMuted) {
                          autoMutedByWebView = false
                          safeEvaluateJs(webView, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVol); playTubeYou();")
                        } else {
                          safeEvaluateJs(webView, "playTubeYou();")
                        }
                        isPaused = false
                      } else if (autoMutedByWebView && !isMuted) {
                        autoMutedByWebView = false
                        safeEvaluateJs(webView, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVol);")
                      } else {
                        safeEvaluateJs(webView, "pauseTubeYou();")
                        isPaused = true
                      }
                    }
            )
          }

          if (isCurrentPage && autoMutedByWebView && !isMuted && hasStartedPlaying) {
            Surface(
                onClick = {
                  autoMutedByWebView = false
                  safeEvaluateJs(webView, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVol);")
                },
                color = tokens.accent.copy(alpha = 0.94f),
                shape = CircleShape,
                modifier =
                    Modifier.align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 14.dp, end = 14.dp)
                        .testTag("shorts_unmute_chip"),
            ) {
              Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text("Activar sonido", color = Color.White, style = MaterialTheme.typography.labelLarge)
              }
            }
          }

          if (isPaused && !isBuffering && !nativeFallbackMode) {
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                modifier = Modifier.size(64.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Reproducir", tint = Color.White, modifier = Modifier.size(36.dp))
              }
            }
          }

          if (isCurrentPage && (botCheckDetected || embedErrorDetected)) {
            Surface(
                color = Color.Black.copy(alpha = 0.86f),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp),
            ) {
              Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                    if (botCheckDetected) "Verificación requerida" else "Inserción restringida",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                )
                FilledTonalButton(
                    onClick = {
                      embedErrorDetected = false
                      botCheckDetected = false
                      hasStartedPlaying = false
                      isBuffering = true
                      requestWebPlaybackNonce++
                    },
                    shape = CircleShape,
                ) {
                  Text("Reproducir")
                }
              }
            }
          }

          // Bottom gradient info & right action rail
          Box(
              modifier =
                  Modifier.fillMaxSize()
                      .background(
                          Brush.verticalGradient(
                              listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.78f))
                          )
                      )
                      .statusBarsPadding()
                      .navigationBarsPadding()
                      .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 78.dp)
          ) {
            // Creator info & title bottom-left
            Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(0.78f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (settings.shortsShowCreator) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                      modifier = Modifier.clickable { onOpenChannel(video.channelId, video.channelTitle) },
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (video.channelAvatarUrl.isNotBlank()) {
                      AsyncImage(
                          model = video.channelAvatarUrl,
                          contentDescription = video.channelTitle,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.size(32.dp).clip(CircleShape),
                      )
                    }
                    val displayCreator =
                        video.channelTitle
                            .takeIf { it.isNotBlank() && !it.equals("YouTube Shorts", ignoreCase = true) }
                            ?: "Cargando creador..."
                    Text(
                        if (displayCreator.startsWith("@") || displayCreator == "Cargando creador...") displayCreator
                        else "@$displayCreator",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Button(
                      onClick = { onToggleSubscribe(video) },
                      shape = RoundedCornerShape(20.dp),
                  ) {
                    Text(if (subscribed) "Suscrito" else "Suscribirse")
                  }
                }
              }
              Text(
                  text = video.title,
                  style = MaterialTheme.typography.bodyLarge,
                  color = Color.White,
                  maxLines = if (settings.shortsCompactUi) 1 else 3,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.clickable {
                    activeShort = video
                    showDescriptionSheet = true
                  },
              )
            }

            // Right Action Column (Material 3 Expressive tonal pills)
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              val actionColors =
                  IconButtonDefaults.filledTonalIconButtonColors(
                      containerColor = Color.Black.copy(alpha = 0.48f),
                      contentColor = Color.White,
                  )
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton(onClick = { onToggleLike(video) }, colors = actionColors) {
                  Icon(
                      imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                      contentDescription = "Me gusta",
                      tint = if (liked) tokens.accent else Color.White,
                      modifier = Modifier.size(24.dp),
                  )
                }
                Text(
                    text = video.likeCountText.ifBlank { if (liked) "1" else "Me gusta" },
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton(
                    onClick = {
                      activeShort = video
                      onLoadComments(video)
                      showCommentsSheet = true
                    },
                    colors = actionColors,
                ) {
                  Icon(
                      Icons.AutoMirrored.Filled.Comment,
                      contentDescription = "Comentarios",
                      modifier = Modifier.size(24.dp),
                  )
                }
                Text(
                    text = if (isCurrentPage && comments.isNotEmpty()) "${comments.size}" else "Comentar",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                )
              }

              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton(
                    onClick = { onOpenPlaylistPicker(video) },
                    colors = actionColors,
                ) {
                  Icon(
                      Icons.AutoMirrored.Filled.PlaylistAdd,
                      contentDescription = "Guardar en lista",
                      modifier = Modifier.size(24.dp),
                  )
                }
                Text("Guardar", color = Color.White, style = MaterialTheme.typography.labelSmall)
              }

              FilledTonalIconButton(
                  onClick = {
                    val shareIntent =
                        Intent(Intent.ACTION_SEND).apply {
                          type = "text/plain"
                          putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/shorts/${video.id}")
                        }
                    context.startActivity(Intent.createChooser(shareIntent, "Compartir Short"))
                  },
                  colors = actionColors,
              ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = "Compartir",
                    modifier = Modifier.size(24.dp),
                )
              }

              FilledTonalIconButton(
                  onClick = {
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    autoMutedByWebView = false
                    if (nextMuted) safeEvaluateJs(webView, "if(window.muteTubeYou) muteTubeYou();")
                    else safeEvaluateJs(webView, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVol);")
                  },
                  colors = actionColors,
                  modifier = Modifier.testTag("shorts_mute_button"),
              ) {
                Icon(
                    if (isMuted || autoMutedByWebView) Icons.AutoMirrored.Filled.VolumeOff
                    else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted || autoMutedByWebView) "Activar sonido" else "Silenciar",
                    tint = if (autoMutedByWebView && !isMuted) tokens.accent else Color.White,
                    modifier = Modifier.size(24.dp),
                )
              }

              FilledTonalIconButton(
                  onClick = {
                    if (isPaused) {
                      if (!isMuted) {
                        autoMutedByWebView = false
                        safeEvaluateJs(webView, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVol); playTubeYou();")
                      } else {
                        safeEvaluateJs(webView, "playTubeYou();")
                      }
                    } else {
                      safeEvaluateJs(webView, "pauseTubeYou();")
                    }
                    isPaused = !isPaused
                  },
                  colors = actionColors,
              ) {
                Icon(
                    if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = "Pausar o reanudar",
                    modifier = Modifier.size(24.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCommentsSheet && activeShort != null) {
    val targetShort = activeShort!!
    PlayerCommentsBottomSheet(
        videoId = targetShort.id,
        comments = comments,
        commentsLoading = commentsLoading,
        userDisplayName = userDisplayName,
        onAddComment = onAddComment,
        onDismiss = { showCommentsSheet = false },
    )
  }

  if (showDescriptionSheet && activeShort != null) {
    ModalBottomSheet(onDismissRequest = { showDescriptionSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(activeShort!!.title, style = MaterialTheme.typography.titleLarge)
        Text(
            activeShort!!.channelTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable {
              showDescriptionSheet = false
              onOpenChannel(activeShort!!.channelId, activeShort!!.channelTitle)
            },
        )
        Text(
            activeShort!!.description.ifBlank { "Sin descripción adicional." },
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(24.dp))
      }
    }
  }
}

