package com.example.player

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.adaptive.findActivity
import com.example.data.remote.formatDuration
import com.example.model.AudioQualityMode
import com.example.model.CaptionSize
import com.example.model.LibraryEntry
import com.example.model.UserSettings
import com.example.model.YouTubeComment
import com.example.model.YouTubeVideo
import com.example.ui.PlayerSessionState
import com.example.ui.TubeYouCard
import androidx.compose.runtime.key
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalTubeYouTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

import java.util.concurrent.atomic.AtomicBoolean
import android.graphics.Bitmap

internal fun safeEvaluateJs(webView: WebView?, script: String) {
  if (webView == null) return
  runCatching { webView.evaluateJavascript(script, null) }
}

private fun destroyPlayerWebView(wv: WebView?) {
  if (wv == null) return
  runCatching {
    wv.stopLoading()
    wv.onPause()
    wv.removeJavascriptInterface("AndroidBridge")
    wv.webViewClient = WebViewClient()
    wv.webChromeClient = null
    (wv.parent as? ViewGroup)?.removeView(wv)
    wv.destroy()
  }
}

private val blankVideoPoster: Bitmap by lazy {
  Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply {
    eraseColor(android.graphics.Color.BLACK)
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun YouTubeSmartPlayerScreen(
    playerState: PlayerSessionState,
    video: YouTubeVideo,
    recommendations: List<YouTubeVideo>,
    comments: List<YouTubeComment>,
    commentsLoading: Boolean = false,
    userDisplayName: String = "Usuario Google",
    libraryEntry: LibraryEntry?,
    isSubscribed: Boolean,
    settings: UserSettings,
    adaptive: DeviceAdaptiveProfile,
    sessionRefreshNonce: Int = 0,
    isGoogleYouTubeLinked: Boolean = false,
    suspendWebView: Boolean = false,
    onMinimize: () -> Unit,
    onUpdateProgress: (posSec: Int, durSec: Int, playing: Boolean) -> Unit,
    onUpdatePlayerState: ((PlayerSessionState) -> PlayerSessionState) -> Unit,
    onChangeAudioQuality: (AudioQualityMode) -> Unit = {},
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit,
    onAddComment: (videoId: String, text: String) -> Unit,
    onOpenGoogleYouTubeLink: () -> Unit,
    onToggleLike: (YouTubeVideo) -> Unit,
    onToggleWatchLater: (YouTubeVideo) -> Unit,
    onToggleSaveOffline: (YouTubeVideo) -> Unit,
    onToggleSubscribe: (YouTubeVideo) -> Unit,
    onOpenPlaylistPicker: (YouTubeVideo) -> Unit,
    onOpenCastDialog: () -> Unit,
) {
  val context = LocalContext.current
  val tokens = LocalTubeYouTokens.current
  var showControls by remember { mutableStateOf(true) }
  var doubleTapHint by remember { mutableStateOf<String?>(null) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var speedMenuOpen by remember { mutableStateOf(false) }
  var qualityMenuOpen by remember { mutableStateOf(false) }
  var audioMenuOpen by remember { mutableStateOf(false) }
  var focusVolumeScale by remember { mutableFloatStateOf(1.0f) }
  var isMuted by remember(video.id) { mutableStateOf(false) }
  var autoMutedByWebView by remember(video.id) { mutableStateOf(false) }
  var nativeFallbackMode by remember(video.id) { mutableStateOf(false) }
  var isBuffering by remember(video.id) { mutableStateOf(true) }
  var hasStartedPlaying by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
  var botCheckDetected by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
  var embedErrorDetected by remember(video.id, sessionRefreshNonce) { mutableStateOf(false) }
  var reloadNonce by remember(video.id) { mutableIntStateOf(0) }
  var requestWebPlaybackNonce by remember(video.id) { mutableIntStateOf(0) }
  val combinedNonce = reloadNonce + sessionRefreshNonce
  val initialStartSec = remember(video.id) { playerState.currentPositionSec }
  val effectiveVolume = (settings.audioVolumePercent.coerceIn(10, 100) * focusVolumeScale).roundToInt().coerceIn(0, 100)
  val targetYtQuality =
      remember(playerState.selectedQuality, settings.audioQualityMode) {
        mapToYouTubeQualityToken(playerState.selectedQuality, settings.resolvedAudioQualityMode)
      }

  TubeYouAudioFocusEffect(
      isPlaying = playerState.isPlaying,
      onVolumeScaleChanged = { scale -> focusVolumeScale = scale },
      onAudioFocusLost = {
        safeEvaluateJs(webViewRef, "pauseTubeYou();")
        onUpdatePlayerState { it.copy(isPlaying = false) }
      },
  )

  androidx.activity.compose.BackHandler(enabled = playerState.isFullscreen) {
    onUpdatePlayerState { it.copy(isFullscreen = false) }
  }

  // Never allow the loading spinner to get stuck indefinitely
  LaunchedEffect(video.id, combinedNonce) {
    isBuffering = true
    hasStartedPlaying = false
    botCheckDetected = false
    embedErrorDetected = false
  }
  LaunchedEffect(isBuffering, video.id, combinedNonce) {
    if (isBuffering) {
      delay(3800L)
      if (isBuffering) {
        isBuffering = false
      }
    }
  }

  // Auto-hide controls after configurable delay; always reveal when paused
  LaunchedEffect(playerState.isPlaying) {
    if (!playerState.isPlaying) {
      showControls = true
    }
  }
  LaunchedEffect(showControls, playerState.isPlaying, settings.controlsHideDelayMs, nativeFallbackMode) {
    if (showControls && playerState.isPlaying && !nativeFallbackMode) {
      delay(settings.controlsHideDelayMs.toLong().coerceIn(1500L, 10000L))
      showControls = false
    }
  }

  LaunchedEffect(doubleTapHint) {
    if (doubleTapHint != null) {
      delay(900L)
      doubleTapHint = null
    }
  }

  // Sync speed, captions, audio volume & explicit quality tier into WebView player
  LaunchedEffect(playerState.playbackSpeed, webViewRef) {
    val rate = if (playerState.playbackSpeed != 1.0f) playerState.playbackSpeed else 1.0f
    safeEvaluateJs(webViewRef, "setTubeYouRate($rate);")
  }
  LaunchedEffect(playerState.captionsEnabled, webViewRef) {
    safeEvaluateJs(webViewRef, "setTubeYouCaptions(${playerState.captionsEnabled});")
  }
  LaunchedEffect(effectiveVolume, isMuted, webViewRef) {
    if (isMuted) {
      safeEvaluateJs(webViewRef, "if(window.muteTubeYou) muteTubeYou();")
    } else {
      safeEvaluateJs(webViewRef, "if(window.unmuteTubeYou) unmuteTubeYou($effectiveVolume); else setTubeYouVolume($effectiveVolume);")
    }
  }
  LaunchedEffect(targetYtQuality, webViewRef) {
    if (targetYtQuality != "default") {
      safeEvaluateJs(webViewRef, "setTubeYouQuality('$targetYtQuality');")
    }
  }

  val isVerticalVideo = video.isShort || video.aspectRatio < 1.0f
  val latestPlayerState = rememberUpdatedState(playerState)
  val latestSettings = rememberUpdatedState(settings)
  val latestVideo = rememberUpdatedState(video)
  val latestOnMinimize = rememberUpdatedState(onMinimize)
  val latestOnUpdateProgress = rememberUpdatedState(onUpdateProgress)
  val latestOnUpdatePlayerState = rememberUpdatedState(onUpdatePlayerState)
  val latestOnChangeAudioQuality = rememberUpdatedState(onChangeAudioQuality)
  val latestOnOpenCastDialog = rememberUpdatedState(onOpenCastDialog)
  val latestTargetYtQuality = rememberUpdatedState(targetYtQuality)
  val latestEffectiveVolume = rememberUpdatedState(effectiveVolume)
  val latestSuspendWebView = rememberUpdatedState(suspendWebView)
  val latestIsGoogleYouTubeLinked = rememberUpdatedState(isGoogleYouTubeLinked)

  val playerSurface =
      remember(video.id) {
        movableContentOf<Modifier> { boxMod ->
          val curPlayer = latestPlayerState.value
          val curSettings = latestSettings.value
          val curVideo = latestVideo.value
          val curVertical = curVideo.isShort || curVideo.aspectRatio < 1.0f

          BoxWithConstraints(
              modifier = boxMod.background(Color.Black),
              contentAlignment = Alignment.Center,
          ) {
            val targetRatio = if (curVertical) 9f / 16f else 16f / 9f
            val availableRatio =
                if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
            val videoBoxModifier =
                if (curPlayer.isInPipMode || nativeFallbackMode) {
                  Modifier.fillMaxSize()
                } else if (availableRatio > targetRatio) {
                  Modifier.fillMaxHeight().aspectRatio(targetRatio)
                } else {
                  Modifier.fillMaxWidth().aspectRatio(targetRatio)
                }

            if (!latestSuspendWebView.value) {
              YouTubeIFrameWebView(
                  videoId = curVideo.id,
                  startSec = initialStartSec,
                  autoplay = curSettings.autoplayEnabled,
                  captions = curPlayer.captionsEnabled,
                  preferredYtQuality = latestTargetYtQuality.value,
                  volumePercent = latestEffectiveVolume.value,
                  reloadNonce = combinedNonce,
                  isShort = curVertical,
                  requestWebPlaybackNonce = requestWebPlaybackNonce,
                  isGoogleYouTubeLinked = latestIsGoogleYouTubeLinked.value,
                  pauseOnLifecyclePause = !curPlayer.isInPipMode,
                  modifier = videoBoxModifier,
                  onWebViewReady = { webViewRef = it },
                  onProgress = { pos, dur, playing ->
                    if (playing) {
                      isBuffering = false
                      hasStartedPlaying = true
                      botCheckDetected = false
                      embedErrorDetected = false
                    }
                    latestOnUpdateProgress.value(pos, dur, playing)
                  },
                  onQualities = { list ->
                    latestOnUpdatePlayerState.value { it.copy(availableQualities = list) }
                  },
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
                    if (latestIsGoogleYouTubeLinked.value) {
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
                    showControls = true
                    latestOnUpdatePlayerState.value { it.copy(isPlaying = false) }
                  },
              )
            }

            // Clean video poster hides YouTube's unstarted preview (white play icon, title, share, watermark)
            androidx.compose.animation.AnimatedVisibility(
                visible = (!hasStartedPlaying && !nativeFallbackMode) || latestSuspendWebView.value,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = videoBoxModifier,
            ) {
              AsyncImage(
                  model = curVideo.thumbnailUrl,
                  contentDescription = curVideo.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().background(Color.Black),
              )
            }

            if (isBuffering && !nativeFallbackMode) {
              Box(
                  modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)),
                  contentAlignment = Alignment.Center,
              ) {
                ContainedLoadingIndicator()
              }
            }

            // Transparent gesture interceptor: tapping before playback starts the video cleanly
            if (!nativeFallbackMode && !curPlayer.isInPipMode) {
              Box(
                  modifier =
                      Modifier.fillMaxSize()
                          .pointerInput(curSettings.gesturesEnabled, curPlayer.controlsLocked, curSettings.doubleTapSeekSec, hasStartedPlaying) {
                            detectTapGestures(
                                onTap = {
                                  if (!hasStartedPlaying || !latestPlayerState.value.isPlaying) {
                                    isBuffering = true
                                    botCheckDetected = false
                                    embedErrorDetected = false
                                    if (!isMuted) {
                                      autoMutedByWebView = false
                                      safeEvaluateJs(webViewRef, "if(window.unmuteTubeYou) unmuteTubeYou(${latestEffectiveVolume.value}); playTubeYou();")
                                    } else {
                                      safeEvaluateJs(webViewRef, "playTubeYou();")
                                    }
                                    latestOnUpdatePlayerState.value { it.copy(isPlaying = true) }
                                    showControls = true
                                  } else if (autoMutedByWebView && !isMuted) {
                                    autoMutedByWebView = false
                                    safeEvaluateJs(webViewRef, "if(window.unmuteTubeYou) unmuteTubeYou(${latestEffectiveVolume.value});")
                                    showControls = true
                                  } else {
                                    showControls = !showControls
                                  }
                                },
                                onDoubleTap = { offset ->
                                  if (curSettings.gesturesEnabled && !curPlayer.controlsLocked) {
                                    val isForward = offset.x > size.width / 2f
                                    val delta = if (isForward) curSettings.doubleTapSeekSec else -curSettings.doubleTapSeekSec
                                    val target = (latestPlayerState.value.currentPositionSec + delta).coerceAtLeast(0)
                                    safeEvaluateJs(webViewRef, "seekTubeYouTo($target);")
                                    doubleTapHint = if (isForward) "+${curSettings.doubleTapSeekSec}s" else "-${curSettings.doubleTapSeekSec}s"
                                  }
                                },
                            )
                          }
              )
            }

            if (autoMutedByWebView && !isMuted && hasStartedPlaying && !curPlayer.isInPipMode) {
              Surface(
                  onClick = {
                    autoMutedByWebView = false
                    safeEvaluateJs(webViewRef, "if(window.unmuteTubeYou) unmuteTubeYou(${latestEffectiveVolume.value});")
                  },
                  color = tokens.accent.copy(alpha = 0.94f),
                  shape = CircleShape,
                  modifier =
                      Modifier.align(Alignment.TopEnd)
                          .padding(top = 56.dp, end = 12.dp)
                          .testTag("player_unmute_chip"),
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

            if ((botCheckDetected || embedErrorDetected) && !curPlayer.isInPipMode) {
              Surface(
                  color = Color.Black.copy(alpha = 0.88f),
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
              ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                      text =
                          if (botCheckDetected)
                            "YouTube pide verificar la sesión web del reproductor en esta red. Tu cuenta en la app sigue activa."
                          else
                            "YouTube restringió la vista embebida de este vídeo.",
                      color = Color.White,
                      style = MaterialTheme.typography.bodySmall,
                  )
                  Row(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    FilledTonalButton(
                        onClick = {
                          if (botCheckDetected) {
                            onOpenGoogleYouTubeLink()
                          } else {
                            embedErrorDetected = false
                            botCheckDetected = false
                            isBuffering = true
                            hasStartedPlaying = false
                            requestWebPlaybackNonce++
                          }
                        },
                        shape = CircleShape,
                    ) {
                      Text(if (botCheckDetected) "Vincular sesión web" else "Reintentar aquí")
                    }
                    TextButton(
                        onClick = {
                          embedErrorDetected = false
                          botCheckDetected = false
                          isBuffering = true
                          hasStartedPlaying = false
                          reloadNonce++
                        }
                    ) {
                      Text(
                          "Reintentar",
                          color = Color.White,
                      )
                    }
                  }
                }
              }
            }

            // Caption styling hint when enabled
            if (curPlayer.captionsEnabled && !curPlayer.isInPipMode && !nativeFallbackMode) {
              val captionFontSize =
                  when (curSettings.resolvedCaptionSize) {
                    CaptionSize.SMALL -> MaterialTheme.typography.bodySmall
                    CaptionSize.MEDIUM -> MaterialTheme.typography.bodyMedium
                    CaptionSize.LARGE -> MaterialTheme.typography.titleMedium
                  }
              Surface(
                  color = Color.Black.copy(alpha = 0.72f),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp),
              ) {
                Text(
                    text = "Subtítulos activos (${curSettings.preferredLanguage.uppercase()})",
                    style = captionFontSize,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            // Double-tap visual feedback
            AnimatedVisibility(
                visible = doubleTapHint != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
              Surface(
                  color = Color.Black.copy(alpha = 0.65f),
                  shape = CircleShape,
              ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                      imageVector = if (doubleTapHint?.startsWith("+") == true) Icons.Default.FastForward else Icons.Default.FastRewind,
                      contentDescription = null,
                      tint = Color.White,
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                      text = doubleTapHint.orEmpty(),
                      color = Color.White,
                      style = MaterialTheme.typography.titleMedium,
                  )
                }
              }
            }

            // Compact floating bar when native YouTube web page (m.youtube.com) is active
            if (nativeFallbackMode && !curPlayer.isInPipMode) {
              val barInsetsMod =
                  if (curPlayer.isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding()
                  else Modifier
              Row(
                  modifier = Modifier.align(Alignment.TopCenter).then(barInsetsMod).fillMaxWidth().padding(8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(color = Color.Black.copy(alpha = 0.65f), shape = CircleShape) {
                  IconButton(onClick = { latestOnMinimize.value() }, modifier = Modifier.testTag("player_minimize_button")) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimizar reproductor", tint = Color.White)
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Surface(color = Color.Black.copy(alpha = 0.65f), shape = CircleShape) {
                    IconButton(
                        onClick = {
                          nativeFallbackMode = false
                          isBuffering = true
                          reloadNonce++
                        }
                    ) {
                      Icon(Icons.Default.Refresh, contentDescription = "Recargar reproductor", tint = Color.White)
                    }
                  }
                  Surface(color = Color.Black.copy(alpha = 0.65f), shape = CircleShape) {
                    IconButton(onClick = { latestOnUpdatePlayerState.value { it.copy(isFullscreen = !it.isFullscreen) } }) {
                      Icon(
                          imageVector = if (curPlayer.isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                          contentDescription = "Pantalla completa",
                          tint = Color.White,
                      )
                    }
                  }
                }
              }
            }

            // Overlay Controls (JS-bridge mode)
            if (!curPlayer.isInPipMode && !nativeFallbackMode) {
              AnimatedVisibility(
                  visible = showControls,
                  enter = fadeIn(),
                  exit = fadeOut(),
                  modifier = Modifier.fillMaxSize(),
              ) {
                val overlayInsets =
                    if (curPlayer.isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding()
                    else Modifier
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.74f),
                                    )
                                )
                            )
                            .then(overlayInsets)
                            .padding(8.dp)
                ) {
                  // Top bar
                  Row(
                      modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                          onClick = { latestOnMinimize.value() },
                          modifier = Modifier.testTag("player_minimize_button"),
                      ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Minimizar reproductor",
                            tint = Color.White,
                        )
                      }
                      if (!curPlayer.controlsLocked) {
                        Text(
                            text = if (curVertical) "Formato Vertical" else "Panorámico 16:9",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium,
                        )
                      }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      if (!curPlayer.controlsLocked) {
                        IconButton(
                            onClick = {
                              nativeFallbackMode = false
                              hasStartedPlaying = false
                              botCheckDetected = false
                              embedErrorDetected = false
                              isBuffering = true
                              reloadNonce++
                            }
                        ) {
                          Icon(Icons.Default.Refresh, contentDescription = "Recargar reproductor", tint = Color.White)
                        }
                        IconButton(onClick = { latestOnOpenCastDialog.value() }) {
                          Icon(Icons.Default.Cast, contentDescription = "Transmitir", tint = Color.White)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && curSettings.backgroundPlayPip) {
                          IconButton(
                              onClick = {
                                context.findActivity()?.let { act ->
                                  val params =
                                      PictureInPictureParams.Builder()
                                          .setAspectRatio(
                                              if (curVertical) Rational(9, 16) else Rational(16, 9)
                                          )
                                          .build()
                                  act.enterPictureInPictureMode(params)
                                }
                              },
                              modifier = Modifier.testTag("player_pip_button"),
                          ) {
                            Icon(
                                Icons.Default.PictureInPictureAlt,
                                contentDescription = "Picture-in-Picture",
                                tint = Color.White,
                            )
                          }
                        }
                        IconButton(
                            onClick = {
                              latestOnUpdatePlayerState.value { it.copy(captionsEnabled = !it.captionsEnabled) }
                            }
                        ) {
                          Icon(
                              imageVector = if (curPlayer.captionsEnabled) Icons.Default.ClosedCaption else Icons.Default.ClosedCaptionOff,
                              contentDescription = "Subtítulos",
                              tint = Color.White,
                          )
                        }
                        Box {
                          IconButton(onClick = { speedMenuOpen = true }) {
                            Icon(Icons.Default.Speed, contentDescription = "Velocidad", tint = Color.White)
                          }
                          DropdownMenu(expanded = speedMenuOpen, onDismissRequest = { speedMenuOpen = false }) {
                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                              DropdownMenuItem(
                                  text = { Text("${spd}x") },
                                  onClick = {
                                    latestOnUpdatePlayerState.value { it.copy(playbackSpeed = spd) }
                                    speedMenuOpen = false
                                  },
                              )
                            }
                          }
                        }
                        Box {
                          IconButton(onClick = { audioMenuOpen = true }) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Calidad de audio", tint = Color.White)
                          }
                          DropdownMenu(expanded = audioMenuOpen, onDismissRequest = { audioMenuOpen = false }) {
                            AudioQualityMode.entries.forEach { mode ->
                              val isSel = curSettings.resolvedAudioQualityMode == mode
                              DropdownMenuItem(
                                  text = { Text(if (isSel) "✓ ${mode.label}" else mode.label) },
                                  onClick = {
                                    latestOnChangeAudioQuality.value(mode)
                                    val tok = mapToYouTubeQualityToken(curPlayer.selectedQuality, mode)
                                    safeEvaluateJs(webViewRef, "setTubeYouQuality('$tok');")
                                    audioMenuOpen = false
                                  },
                              )
                            }
                          }
                        }
                        Box {
                          IconButton(onClick = { qualityMenuOpen = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "Calidad", tint = Color.White)
                          }
                          DropdownMenu(expanded = qualityMenuOpen, onDismissRequest = { qualityMenuOpen = false }) {
                            curPlayer.availableQualities.forEach { q ->
                              DropdownMenuItem(
                                  text = { Text(if (q == curPlayer.selectedQuality) "✓ $q" else q) },
                                  onClick = {
                                    latestOnUpdatePlayerState.value { it.copy(selectedQuality = q) }
                                    val tok = mapToYouTubeQualityToken(q, curSettings.resolvedAudioQualityMode)
                                    safeEvaluateJs(webViewRef, "setTubeYouQuality('$tok');")
                                    qualityMenuOpen = false
                                  },
                              )
                            }
                          }
                        }
                      }
                      IconButton(
                          onClick = {
                            latestOnUpdatePlayerState.value { it.copy(controlsLocked = !it.controlsLocked) }
                          }
                      ) {
                        Icon(
                            imageVector = if (curPlayer.controlsLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Bloquear controles",
                            tint = Color.White,
                        )
                      }
                    }
                  }

                  // Center Play/Pause (Material 3 Expressive shape-morphing play button)
                  if (!curPlayer.controlsLocked) {
                    val playCorner by animateDpAsState(
                        targetValue = if (curPlayer.isPlaying) 18.dp else 32.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "expressivePlayCorner",
                    )
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                      IconButton(
                          onClick = {
                            val t = (curPlayer.currentPositionSec - curSettings.doubleTapSeekSec).coerceAtLeast(0)
                            safeEvaluateJs(webViewRef, "seekTubeYouTo($t);")
                          }
                      ) {
                        Icon(Icons.Default.FastRewind, contentDescription = "Retroceder", tint = Color.White, modifier = Modifier.size(32.dp))
                      }
                      Surface(
                          onClick = {
                            if (curPlayer.isPlaying && hasStartedPlaying) {
                              safeEvaluateJs(webViewRef, "pauseTubeYou();")
                              latestOnUpdatePlayerState.value { it.copy(isPlaying = false) }
                            } else {
                              isBuffering = true
                              botCheckDetected = false
                              embedErrorDetected = false
                              safeEvaluateJs(webViewRef, "playTubeYou();")
                              latestOnUpdatePlayerState.value { it.copy(isPlaying = true) }
                            }
                          },
                          shape = RoundedCornerShape(playCorner),
                          color = tokens.accent.copy(alpha = 0.92f),
                          modifier = Modifier.size(62.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                              imageVector = if (curPlayer.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                              contentDescription = if (curPlayer.isPlaying) "Pausar" else "Reproducir",
                              tint = Color.White,
                              modifier = Modifier.size(34.dp),
                          )
                        }
                      }
                      IconButton(
                          onClick = {
                            val t = curPlayer.currentPositionSec + curSettings.doubleTapSeekSec
                            safeEvaluateJs(webViewRef, "seekTubeYouTo($t);")
                          }
                      ) {
                        Icon(Icons.Default.FastForward, contentDescription = "Avanzar", tint = Color.White, modifier = Modifier.size(32.dp))
                      }
                    }

                    // Bottom Scrubber & Fullscreen
                    Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                      val maxDur = curPlayer.durationSec.coerceAtLeast(1).toFloat()
                      var sliderPos by remember(curPlayer.currentPositionSec) {
                        mutableFloatStateOf(curPlayer.currentPositionSec.toFloat())
                      }
                      Slider(
                          value = sliderPos.coerceIn(0f, maxDur),
                          onValueChange = { sliderPos = it },
                          onValueChangeFinished = {
                            safeEvaluateJs(webViewRef, "seekTubeYouTo(${sliderPos.toInt()});")
                          },
                          valueRange = 0f..maxDur,
                          modifier = Modifier.fillMaxWidth().height(28.dp),
                      )
                      Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Text(
                            text = "${formatDuration(curPlayer.currentPositionSec).ifBlank { "0:00" }} / ${formatDuration(curPlayer.durationSec).ifBlank { if (curVideo.isLive) "EN DIRECTO" else "0:00" }}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          IconButton(
                              onClick = {
                                val nextMuted = !isMuted
                                isMuted = nextMuted
                                if (nextMuted) {
                                  autoMutedByWebView = false
                                  safeEvaluateJs(webViewRef, "if(window.muteTubeYou) muteTubeYou();")
                                } else {
                                  autoMutedByWebView = false
                                  safeEvaluateJs(webViewRef, "if(window.unmuteTubeYou) unmuteTubeYou(${latestEffectiveVolume.value});")
                                }
                              },
                              modifier = Modifier.testTag("player_mute_button"),
                          ) {
                            Icon(
                                imageVector =
                                    if (isMuted || autoMutedByWebView) Icons.AutoMirrored.Filled.VolumeOff
                                    else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted || autoMutedByWebView) "Activar sonido" else "Silenciar",
                                tint = if (autoMutedByWebView && !isMuted) tokens.accent else Color.White,
                            )
                          }
                          AssistChip(
                              onClick = { latestOnUpdatePlayerState.value { it.copy(isCinemaMode = !it.isCinemaMode) } },
                              label = { Text(if (curPlayer.isCinemaMode) "Cine" else "Normal", color = Color.White) },
                          )
                          IconButton(
                              onClick = { latestOnUpdatePlayerState.value { it.copy(isFullscreen = !it.isFullscreen) } }
                          ) {
                            Icon(
                                imageVector = if (curPlayer.isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "Pantalla completa",
                                tint = Color.White,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

  // Layout orchestration: PiP, Fullscreen, Foldable Tabletop, Tablet Dual-Pane, or Phone Vertical
  if (playerState.isInPipMode || playerState.isFullscreen) {
    playerSurface(Modifier.fillMaxSize())
  } else if (adaptive.isTabletopPosture) {
    // Foldable Tabletop Mode: Video on top screen, details/comments/controls below hinge
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
      playerSurface(Modifier.fillMaxWidth().weight(adaptive.hingeTopRatio))
      PlayerDetailsAndUpNext(
          video = video,
          recommendations = recommendations,
          comments = comments,
          commentsLoading = commentsLoading,
          userDisplayName = userDisplayName,
          libraryEntry = libraryEntry,
          isSubscribed = isSubscribed,
          onSelectVideo = onSelectVideo,
          onOpenChannel = onOpenChannel,
          onAddComment = onAddComment,
          onToggleLike = onToggleLike,
          onToggleWatchLater = onToggleWatchLater,
          onToggleSaveOffline = onToggleSaveOffline,
          onToggleSubscribe = onToggleSubscribe,
          onOpenPlaylistPicker = onOpenPlaylistPicker,
          modifier = Modifier.fillMaxWidth().weight(1f - adaptive.hingeTopRatio),
      )
    }
  } else if (adaptive.useSideRecommendationsInPlayer && !playerState.isCinemaMode) {
    // Tablet Landscape Dual-Pane: Video + Details left, Up Next right
    Row(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
      Column(modifier = Modifier.weight(0.62f).fillMaxHeight()) {
        playerSurface(Modifier.fillMaxWidth().height(340.dp))
        PlayerDetailsAndUpNext(
            video = video,
            recommendations = emptyList(),
            comments = comments,
            commentsLoading = commentsLoading,
            userDisplayName = userDisplayName,
            libraryEntry = libraryEntry,
            isSubscribed = isSubscribed,
            onSelectVideo = onSelectVideo,
            onOpenChannel = onOpenChannel,
            onAddComment = onAddComment,
            onToggleLike = onToggleLike,
            onToggleWatchLater = onToggleWatchLater,
            onToggleSaveOffline = onToggleSaveOffline,
            onToggleSubscribe = onToggleSubscribe,
            onOpenPlaylistPicker = onOpenPlaylistPicker,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
      }
      LazyColumn(
          modifier = Modifier.weight(0.38f).fillMaxHeight().padding(horizontal = 12.dp),
          contentPadding = PaddingValues(vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Text("A continuación", style = MaterialTheme.typography.titleMedium)
        }
        items(recommendations.filter { it.id != video.id }, key = { it.id }) { rec ->
          CompactVideoRow(video = rec, onClick = { onSelectVideo(rec) })
        }
      }
    }
  } else {
    // Phone / Tablet Portrait / Cinema Mode
    Column(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
    ) {
      val maxH = if (isVerticalVideo) 420.dp else if (playerState.isCinemaMode) 300.dp else 235.dp
      playerSurface(Modifier.fillMaxWidth().height(maxH))
      PlayerDetailsAndUpNext(
          video = video,
          recommendations = recommendations.filter { it.id != video.id },
          comments = comments,
          commentsLoading = commentsLoading,
          userDisplayName = userDisplayName,
          libraryEntry = libraryEntry,
          isSubscribed = isSubscribed,
          onSelectVideo = onSelectVideo,
          onOpenChannel = onOpenChannel,
          onAddComment = onAddComment,
          onToggleLike = onToggleLike,
          onToggleWatchLater = onToggleWatchLater,
          onToggleSaveOffline = onToggleSaveOffline,
          onToggleSubscribe = onToggleSubscribe,
          onOpenPlaylistPicker = onOpenPlaylistPicker,
          modifier = Modifier.fillMaxWidth().weight(1f),
      )
    }
  }
}

@Composable
private fun PlayerDetailsAndUpNext(
    video: YouTubeVideo,
    recommendations: List<YouTubeVideo>,
    comments: List<YouTubeComment>,
    commentsLoading: Boolean,
    userDisplayName: String,
    libraryEntry: LibraryEntry?,
    isSubscribed: Boolean,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit,
    onAddComment: (videoId: String, text: String) -> Unit,
    onToggleLike: (YouTubeVideo) -> Unit,
    onToggleWatchLater: (YouTubeVideo) -> Unit,
    onToggleSaveOffline: (YouTubeVideo) -> Unit,
    onToggleSubscribe: (YouTubeVideo) -> Unit,
    onOpenPlaylistPicker: (YouTubeVideo) -> Unit,
    modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val liked = libraryEntry?.liked == true
  val watchLater = libraryEntry?.watchLater == true
  val savedOffline = libraryEntry?.savedOffline == true
  var disliked by remember(video.id, liked) { mutableStateOf(false) }
  var showCommentsSheet by remember(video.id) { mutableStateOf(false) }

  LazyColumn(
      modifier = modifier,
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(video.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(4.dp))
      Text(
          text = listOfNotNull(
              video.viewCountText.takeIf { it.isNotBlank() },
              video.publishedAtText.takeIf { it.isNotBlank() },
          ).joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item {
      TubeYouCard(
          modifier = Modifier.fillMaxWidth().clickable { onOpenChannel(video.channelId, video.channelTitle) }
      ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (video.channelAvatarUrl.isNotBlank()) {
              AsyncImage(
                  model = video.channelAvatarUrl,
                  contentDescription = video.channelTitle,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(40.dp).clip(CircleShape),
              )
            } else {
              Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                      Icons.Default.Person,
                      contentDescription = video.channelTitle,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
            Column {
              Text(video.channelTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
              Text(
                  "Tocar para abrir el canal",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          if (isSubscribed) {
            FilledTonalButton(onClick = { onToggleSubscribe(video) }, shape = CircleShape) {
              Text("Suscrito")
            }
          } else {
            Button(onClick = { onToggleSubscribe(video) }, shape = CircleShape) {
              Text("Suscribirse")
            }
          }
        }
      }
    }

    // Original YouTube-style single horizontal action pill row (Like | Dislike, Share, Save, Watch Later, Offline)
    item {
      val pillColor = MaterialTheme.colorScheme.surfaceContainerHigh
      val likeText = video.likeCountText.ifBlank { if (liked) "1" else "Me gusta" }
      LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        item {
          Surface(
              shape = CircleShape,
              color = pillColor,
              modifier = Modifier.height(48.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Row(
                  modifier =
                      Modifier.fillMaxHeight()
                          .clickable {
                            disliked = false
                            onToggleLike(video)
                          }
                          .padding(start = 14.dp, end = 12.dp)
                          .testTag("player_like_button"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                    imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "Me gusta",
                    tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = likeText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (liked) FontWeight.Bold else FontWeight.Medium,
                )
              }
              VerticalDivider(
                  modifier = Modifier.height(22.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
              )
              Box(
                  modifier =
                      Modifier.fillMaxHeight()
                          .clickable {
                            val next = !disliked
                            disliked = next
                            if (next && liked) onToggleLike(video)
                          }
                          .padding(horizontal = 14.dp)
                          .testTag("player_dislike_button"),
                  contentAlignment = Alignment.Center,
              ) {
                Icon(
                    imageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "No me gusta",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        item {
          Surface(
              onClick = {
                val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_SUBJECT, video.title)
                      putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=${video.id}")
                    }
                context.startActivity(Intent.createChooser(shareIntent, "Compartir vídeo"))
              },
              shape = CircleShape,
              color = pillColor,
              modifier = Modifier.height(48.dp),
          ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Text("Compartir", style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        item {
          Surface(
              onClick = { onOpenPlaylistPicker(video) },
              shape = CircleShape,
              color = pillColor,
              modifier = Modifier.height(48.dp).testTag("player_save_playlist_button"),
          ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Text("Guardar", style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        item {
          Surface(
              onClick = { onToggleWatchLater(video) },
              shape = CircleShape,
              color = if (watchLater) MaterialTheme.colorScheme.secondaryContainer else pillColor,
              modifier = Modifier.height(48.dp),
          ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                  if (watchLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
              )
              Text(if (watchLater) "Guardado" else "Más tarde", style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        item {
          Surface(
              onClick = { onToggleSaveOffline(video) },
              shape = CircleShape,
              color = if (savedOffline) MaterialTheme.colorScheme.secondaryContainer else pillColor,
              modifier = Modifier.height(48.dp),
          ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                  if (savedOffline) Icons.Filled.DownloadDone else Icons.Outlined.DownloadForOffline,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
              )
              Text(if (savedOffline) "En caché" else "Offline", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    if (video.description.isNotBlank()) {
      item {
        TubeYouCard {
          Text(
              text = video.description,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    // Original YouTube-style Comments Preview Card opening the full sorted Comments sheet
    item {
      CommentsPreviewCard(
          comments = comments,
          commentsLoading = commentsLoading,
          userDisplayName = userDisplayName,
          onClick = { showCommentsSheet = true },
      )
    }

    if (recommendations.isNotEmpty()) {
      item {
        Spacer(Modifier.height(2.dp))
        Text("A continuación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }
      items(recommendations, key = { it.id }) { rec ->
        CompactVideoRow(video = rec, onClick = { onSelectVideo(rec) })
      }
    }
  }

  if (showCommentsSheet) {
    PlayerCommentsBottomSheet(
        videoId = video.id,
        comments = comments,
        commentsLoading = commentsLoading,
        userDisplayName = userDisplayName,
        onAddComment = onAddComment,
        onDismiss = { showCommentsSheet = false },
    )
  }
}

@Composable
fun CompactVideoRow(video: YouTubeVideo, onClick: () -> Unit) {
  TubeYouCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Box(modifier = Modifier.width(136.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (video.durationText.isNotBlank()) {
          Surface(
              color = if (video.isLive) Color(0xFFD32F2F) else Color.Black.copy(alpha = 0.78f),
              shape = RoundedCornerShape(4.dp),
              modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
          ) {
            Text(
                video.durationText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            video.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            video.channelTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (video.viewCountText.isNotBlank()) {
          Text(
              video.viewCountText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFrameWebView(
    videoId: String,
    startSec: Int,
    autoplay: Boolean,
    captions: Boolean,
    preferredYtQuality: String = "default",
    volumePercent: Int = 100,
    reloadNonce: Int = 0,
    isShort: Boolean = false,
    requestWebPlaybackNonce: Int = 0,
    isGoogleYouTubeLinked: Boolean = false,
    pauseOnLifecyclePause: Boolean = true,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView?) -> Unit,
    onProgress: (posSec: Int, durSec: Int, playing: Boolean) -> Unit,
    onQualities: (List<String>) -> Unit,
    onBufferingChanged: (Boolean) -> Unit = {},
    onMutedChanged: (Boolean) -> Unit = {},
    onNativeFallbackChanged: (Boolean) -> Unit = {},
    onBotCheckDetected: () -> Unit = {},
    onHardBotCheckDetected: () -> Unit = {},
    onVideoEnded: () -> Unit = {},
) {
  val originUrl = "https://www.youtube.com/"
  val safeVol = volumePercent.coerceIn(0, 100)
  val loadSignature = "$videoId#$reloadNonce"
  val lifecycleOwner = LocalLifecycleOwner.current

  var rendererCrashCount by remember(videoId, reloadNonce) { mutableIntStateOf(0) }
  var rendererExhausted by remember(videoId, reloadNonce) { mutableStateOf(false) }

  if (rendererExhausted) {
    Box(
        modifier = modifier.background(Color.Black).padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
      Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
            "El reproductor web se detuvo inesperadamente.",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(
            onClick = {
              rendererExhausted = false
              rendererCrashCount++
              onBufferingChanged(true)
            },
            shape = CircleShape,
        ) {
          Text("Reintentar reproducción")
        }
      }
    }
    return
  }

  key(rendererCrashCount) {
    var loadedKey by remember { mutableStateOf("") }
    var lastWebNonce by remember(videoId, reloadNonce) { mutableIntStateOf(0) }
    var fallbackTier by remember(videoId, reloadNonce) { mutableIntStateOf(0) }
    var allowDirectWatchNav by remember(videoId, reloadNonce) { mutableStateOf(false) }
    var isDisposed by remember { mutableStateOf(false) }
    val destroyedOnce = remember { AtomicBoolean(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val latestOnWebViewReady by rememberUpdatedState(onWebViewReady)
    val latestOnProgress by rememberUpdatedState(onProgress)
    val latestOnQualities by rememberUpdatedState(onQualities)
    val latestOnBufferingChanged by rememberUpdatedState(onBufferingChanged)
    val latestOnMutedChanged by rememberUpdatedState(onMutedChanged)
    val latestOnNativeFallbackChanged by rememberUpdatedState(onNativeFallbackChanged)
    val latestOnBotCheckDetected by rememberUpdatedState(onBotCheckDetected)
    val latestOnHardBotCheckDetected by rememberUpdatedState(onHardBotCheckDetected)
    val latestOnVideoEnded by rememberUpdatedState(onVideoEnded)
    val latestPauseOnLifecyclePause by rememberUpdatedState(pauseOnLifecyclePause)

    val directEmbedUrl =
        remember(loadSignature, autoplay, captions, preferredYtQuality, startSec) {
          val autoVal = if (autoplay) 1 else 0
          val ccVal = if (captions) 1 else 0
          val qParam = if (preferredYtQuality != "default") "&vq=$preferredYtQuality" else ""
          "https://www.youtube.com/embed/$videoId?autoplay=$autoVal&controls=0&fs=0&iv_load_policy=3&disablekb=1&playsinline=1&rel=0&modestbranding=1&cc_load_policy=$ccVal&start=$startSec$qParam&enablejsapi=1"
        }

    val directWatchUrl =
        remember(videoId, isShort, startSec) {
          if (isShort) "https://m.youtube.com/shorts/$videoId"
          else "https://m.youtube.com/watch?v=$videoId&t=${startSec}s"
        }

    val embedHeaders =
        remember {
          mapOf("Referer" to originUrl)
        }

    fun buildEmbedObserverJs(wantAutoplay: Boolean, volPercent: Int): String =
        """
        (function() {
          if (window._tyHooked) return;
          window._tyHooked = true;
          window._tyDesiredVol = ${(volPercent / 100.0).coerceIn(0.0, 1.0)};
          window._tyUserMuted = false;
          var autoPlay = $wantAutoplay;
          var autoTried = false;
          var errorReported = false;
          var startedOnce = false;
          window._tyDesiredRate = 1.0;

          function ytApiCmd(func, args) {
            try {
              var msg = JSON.stringify({ event: 'command', func: func, args: args || [] });
              window.postMessage(msg, '*');
            } catch(e) {}
          }

          function reportMute(v) {
            try {
              var mutedNow = !!(v && (v.muted || v.volume === 0));
              AndroidBridge.onMuteState(mutedNow);
            } catch(e) {}
          }

          try {
            var style = document.getElementById('ty-clean-css') || document.createElement('style');
            style.id = 'ty-clean-css';
            style.textContent = '.ytp-chrome-top, .ytp-watermark, .ytp-large-play-button, .ytp-gradient-top, .ytp-show-cards-title, .ytp-endscreen-content, .ytp-pause-overlay, .ytp-ce-element, .ytp-youtube-button, .ytp-title, .ytp-share-button { opacity: 0 !important; pointer-events: none !important; display: none !important; } html, body { background: #000 !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; }';
            (document.head || document.documentElement).appendChild(style);
          } catch(e) {}

          function reportProgress(v) {
            if (!v) return;
            try {
              var cur = Math.floor(v.currentTime || 0);
              var dur = Math.floor(v.duration || 0);
              var playing = !v.paused && !v.ended && v.readyState >= 2;
              if (playing) startedOnce = true;
              AndroidBridge.onProgress(cur, dur, playing);
              reportMute(v);
            } catch(e) {}
          }

          function wireVideo(v) {
            if (!v || v._tyWired) return;
            v._tyWired = true;
            try {
              v.playsInline = true;
              v.setAttribute('playsinline', '');
              v.setAttribute('webkit-playsinline', '');
              v.playbackRate = window._tyDesiredRate || 1.0;
              v.volume = window._tyDesiredVol;
              if (!window._tyUserMuted) {
                v.muted = false;
              }
            } catch(e) {}

            v.addEventListener('playing', function() {
              try {
                v.playbackRate = window._tyDesiredRate || 1.0;
                if (!window._tyUserMuted) {
                  v.volume = window._tyDesiredVol;
                  if (v.muted) {
                    v.muted = false;
                    ytApiCmd('unMute');
                    ytApiCmd('setVolume', [Math.round(window._tyDesiredVol * 100)]);
                  }
                }
              } catch(e) {}
              reportProgress(v);
            });
            v.addEventListener('volumechange', function() {
              reportMute(v);
            });
            v.addEventListener('timeupdate', function() {
              if (!v.paused && v.currentTime > 0) {
                reportProgress(v);
              }
            });
            v.addEventListener('canplay', function() {
              try { AndroidBridge.onState(5); } catch(e) {}
              if (autoPlay && v.paused && !startedOnce) {
                autoTried = true;
                tryPlay(v);
              }
            });
            v.addEventListener('pause', function() { reportProgress(v); });
            v.addEventListener('waiting', function() {
              if (startedOnce) try { AndroidBridge.onState(3); } catch(e) {}
            });
            v.addEventListener('ended', function() {
              try { AndroidBridge.onState(0); } catch(e) {}
            });
            v.addEventListener('error', function() {
              if (!errorReported) {
                errorReported = true;
                try { AndroidBridge.onPlayerError(150); } catch(e) {}
              }
            });

            if (autoPlay && !autoTried) {
              autoTried = true;
              tryPlay(v);
            }
          }

          function clickEmbedStart() {
            var selectors = ['.ytp-large-play-button', '.ytp-cued-thumbnail-overlay', '.ytp-play-button'];
            for (var i = 0; i < selectors.length; i++) {
              var el = document.querySelector(selectors[i]);
              if (el) {
                try { el.click(); } catch(e) {}
              }
            }
          }

          function tryPlay(v) {
            if (!v) {
              clickEmbedStart();
              ytApiCmd('playVideo');
              return;
            }
            try {
              v.playbackRate = window._tyDesiredRate || 1.0;
              v.volume = window._tyDesiredVol;
              v.muted = !!window._tyUserMuted;
              if (!window._tyUserMuted) {
                ytApiCmd('unMute');
                ytApiCmd('setVolume', [Math.round(window._tyDesiredVol * 100)]);
              }
              var p = v.play();
              if (p && p.catch) {
                p.catch(function() {
                  try {
                    v.muted = true;
                    reportMute(v);
                    var p2 = v.play();
                    if (p2 && p2.catch) p2.catch(function(){ clickEmbedStart(); });
                  } catch(e2) {
                    clickEmbedStart();
                  }
                });
              }
            } catch(e) {
              clickEmbedStart();
            }
          }

          window.playTubeYou = function() {
            autoPlay = true;
            var v = document.querySelector('video');
            if (v) {
              wireVideo(v);
              tryPlay(v);
            } else {
              clickEmbedStart();
              ytApiCmd('playVideo');
            }
          };
          window.pauseTubeYou = function() {
            var v = document.querySelector('video');
            if (v) try { v.pause(); } catch(e) {}
            ytApiCmd('pauseVideo');
          };
          window.seekTubeYouTo = function(s) {
            var v = document.querySelector('video');
            if (v) try { v.currentTime = s; } catch(e) {}
            ytApiCmd('seekTo', [s, true]);
          };
          window.setTubeYouRate = function(r) {
            window._tyDesiredRate = r || 1.0;
            var v = document.querySelector('video');
            if (v) try { v.playbackRate = window._tyDesiredRate; } catch(e) {}
            ytApiCmd('setPlaybackRate', [window._tyDesiredRate]);
          };
          window.muteTubeYou = function() {
            window._tyUserMuted = true;
            var v = document.querySelector('video');
            if (v) {
              try { v.muted = true; } catch(e) {}
              reportMute(v);
            }
            ytApiCmd('mute');
          };
          window.unmuteTubeYou = function(vol) {
            window._tyUserMuted = false;
            if (typeof vol === 'number') {
              window._tyDesiredVol = Math.max(0, Math.min(1, vol / 100.0));
            }
            var v = document.querySelector('video');
            if (v) {
              try {
                v.muted = false;
                v.volume = window._tyDesiredVol;
              } catch(e) {}
              reportMute(v);
            }
            ytApiCmd('unMute');
            ytApiCmd('setVolume', [Math.round(window._tyDesiredVol * 100)]);
          };
          window.setTubeYouVolume = function(vol) {
            window._tyDesiredVol = Math.max(0, Math.min(1, vol / 100.0));
            var v = document.querySelector('video');
            if (v) {
              try {
                v.volume = window._tyDesiredVol;
                if (!window._tyUserMuted) v.muted = false;
              } catch(e) {}
              reportMute(v);
            }
            if (!window._tyUserMuted) {
              ytApiCmd('unMute');
            }
            ytApiCmd('setVolume', [Math.round(window._tyDesiredVol * 100)]);
          };
          window.setTubeYouQuality = function(q) {
            if (q && q !== 'default') ytApiCmd('setPlaybackQuality', [q]);
          };
          window.setTubeYouCaptions = function(on) {
            var v = document.querySelector('video');
            if (!v || !v.textTracks) return;
            for (var i = 0; i < v.textTracks.length; i++) {
              v.textTracks[i].mode = on ? 'showing' : 'hidden';
            }
          };
          window.stopTubeYouTimers = function() {
            if (window._tyPoll) { clearInterval(window._tyPoll); window._tyPoll = null; }
          };

          var ticks = 0;
          window._tyPoll = setInterval(function() {
            ticks++;
            var v = document.querySelector('video');
            if (v) {
              wireVideo(v);
              if (!v.paused && v.readyState >= 2) {
                reportProgress(v);
                return;
              }
              if (autoPlay && v.paused && !startedOnce) {
                if (ticks === 2 || ticks === 4) clickEmbedStart();
                if (ticks <= 8) tryPlay(v);
              }
            } else if (autoPlay && ticks <= 6) {
              clickEmbedStart();
            }
            if (!startedOnce && !errorReported && ticks >= 4) {
              var bodyTxt = (document.body && document.body.innerText) ? document.body.innerText.toLowerCase() : '';
              var errEl = document.querySelector('.ytp-error, .ytp-error-content-wrap');
              if (errEl ||
                  bodyTxt.indexOf('sign in to confirm') !== -1 ||
                  bodyTxt.indexOf('video unavailable') !== -1 ||
                  bodyTxt.indexOf('this video is unavailable') !== -1 ||
                  bodyTxt.indexOf('error 153') !== -1 ||
                  bodyTxt.indexOf('watch video on youtube') !== -1 ||
                  bodyTxt.indexOf('no está disponible') !== -1 ||
                  bodyTxt.indexOf('inicia sesión') !== -1) {
                errorReported = true;
                try { AndroidBridge.onPlayerError(150); } catch(e) {}
              } else if (ticks >= 10) {
                errorReported = true;
                try { AndroidBridge.onPlayerError(153); } catch(e) {}
              }
            }
          }, 450);

          window.addEventListener('pagehide', function() { window.stopTubeYouTimers(); });
        })();
        """.trimIndent()

    fun buildMobileWatchCleanerJs(volPercent: Int): String =
        """
        (function() {
          if (window._tyMobHooked) return;
          window._tyMobHooked = true;
          window._tyDesiredVol = ${(volPercent / 100.0).coerceIn(0.0, 1.0)};
          window._tyUserMuted = false;
          var startedOnce = false;
          var errorReported = false;
          var fitMode = '${if (isShort) "cover" else "contain"}';
          window._tyDesiredRate = 1.0;
          function reportMobMute(v) {
            try {
              var mutedNow = !!(v && (v.muted || v.volume === 0));
              AndroidBridge.onMuteState(mutedNow);
            } catch(e) {}
          }
          try {
            var style = document.getElementById('ty-mob-css') || document.createElement('style');
            style.id = 'ty-mob-css';
            style.textContent = 'html, body { background: #000 !important; overflow: hidden !important; margin: 0 !important; padding: 0 !important; width: 100vw !important; height: 100vh !important; } ' +
              'video { position: fixed !important; inset: 0 !important; width: 100vw !important; height: 100vh !important; object-fit: ' + fitMode + ' !important; background: #000 !important; z-index: 2147483647 !important; } ' +
              'ytm-mobile-topbar-renderer, .mobile-topbar-header, ytm-pivot-bar-renderer, ytm-single-column-watch-next-results-renderer, ' +
              'ytm-slim-video-metadata-section-renderer, ytm-video-metadata-renderer, ytm-item-section-renderer, ytm-comment-section-renderer, ' +
              'ytm-engagement-panel-section-list-renderer, .smart-app-banner, ytm-mealbar-promo-renderer, .player-controls-top, ' +
              '.ytm-autonav-bar, .watch-below-the-player, .related-chips-slot-wrapper, ytm-player-error-message-renderer, ' +
              '.yt-player-error-message-renderer, .player-error-view-renderer, .player-error-screen { display: none !important; opacity: 0 !important; pointer-events: none !important; }';
            (document.head || document.documentElement).appendChild(style);
          } catch(e) {}
          function reportMob(v) {
            if (!v) return;
            var playing = !v.paused && !v.ended && v.readyState >= 2;
            if (playing) startedOnce = true;
            try {
              AndroidBridge.onProgress(Math.floor(v.currentTime||0), Math.floor(v.duration||0), playing);
              reportMobMute(v);
            } catch(e) {}
          }
          function wireMob(v) {
            if (!v || v._tyMobWired) return;
            v._tyMobWired = true;
            v.addEventListener('playing', function() {
              try {
                if (!window._tyUserMuted && v.muted) {
                  v.muted = false;
                  v.volume = window._tyDesiredVol;
                }
              } catch(e) {}
              reportMob(v);
            });
            v.addEventListener('volumechange', function() { reportMobMute(v); });
            v.addEventListener('timeupdate', function() { if (!v.paused && v.currentTime > 0) reportMob(v); });
            v.addEventListener('pause', function() { reportMob(v); });
            v.addEventListener('ended', function() { try { AndroidBridge.onState(0); } catch(e) {} });
          }
          window.playTubeYou = function() {
            var v = document.querySelector('video');
            if (v) {
              wireMob(v);
              try {
                v.volume = window._tyDesiredVol;
                v.muted = !!window._tyUserMuted;
              } catch(e) {}
              var p = v.play();
              if (p && p.catch) p.catch(function(){ v.muted = true; reportMobMute(v); var p2 = v.play(); if (p2 && p2.catch) p2.catch(function(){}); });
            }
          };
          window.pauseTubeYou = function() { var v = document.querySelector('video'); if (v) try { v.pause(); } catch(e) {} };
          window.seekTubeYouTo = function(s) { var v = document.querySelector('video'); if (v) try { v.currentTime = s; } catch(e) {} };
          window.setTubeYouRate = function(r) { window._tyDesiredRate = r || 1.0; var v = document.querySelector('video'); if (v) try { v.playbackRate = window._tyDesiredRate; } catch(e) {} };
          window.muteTubeYou = function() {
            window._tyUserMuted = true;
            var v = document.querySelector('video');
            if (v) { try { v.muted = true; } catch(e) {} reportMobMute(v); }
          };
          window.unmuteTubeYou = function(vol) {
            window._tyUserMuted = false;
            if (typeof vol === 'number') window._tyDesiredVol = Math.max(0, Math.min(1, vol / 100.0));
            var v = document.querySelector('video');
            if (v) { try { v.muted = false; v.volume = window._tyDesiredVol; } catch(e) {} reportMobMute(v); }
          };
          window.setTubeYouVolume = function(vol) {
            window._tyDesiredVol = Math.max(0, Math.min(1, vol / 100.0));
            var v = document.querySelector('video');
            if (v) { try { v.volume = window._tyDesiredVol; if (!window._tyUserMuted) v.muted = false; } catch(e) {} reportMobMute(v); }
          };
          window.stopTubeYouTimers = function() { if (window._tyMobPoll) { clearInterval(window._tyMobPoll); window._tyMobPoll = null; } };
          var tries = 0;
          window._tyMobPoll = setInterval(function() {
            tries++;
            if (!startedOnce && !errorReported && tries >= 3) {
              var errEl = document.querySelector('ytm-player-error-message-renderer, .yt-player-error-message-renderer, .player-error-view-renderer, .player-error-screen');
              var txt = errEl ? (errEl.innerText || '').toLowerCase() : '';
              var bodyTxt = (document.body && document.body.innerText) ? document.body.innerText.toLowerCase() : '';
              if (txt.indexOf('sign in') !== -1 || txt.indexOf('not a bot') !== -1 ||
                  txt.indexOf('inicia sesión') !== -1 || txt.indexOf('bot') !== -1 ||
                  bodyTxt.indexOf('sign in to confirm') !== -1 ||
                  bodyTxt.indexOf('confirma que no eres un bot') !== -1 ||
                  bodyTxt.indexOf('no eres un bot') !== -1) {
                errorReported = true;
                window.stopTubeYouTimers();
                try { AndroidBridge.onPlayerError(150); } catch(e) {}
                return;
              }
            }
            var v = document.querySelector('video');
            if (v) {
              wireMob(v);
              try {
                v.playbackRate = window._tyDesiredRate || 1.0;
                v.volume = window._tyDesiredVol;
                if (v.paused && tries <= 8) {
                  v.muted = !!window._tyUserMuted;
                  var p = v.play();
                  if (p && p.catch) p.catch(function(){ v.muted = true; reportMobMute(v); var p2 = v.play(); if (p2 && p2.catch) p2.catch(function(){}); });
                }
                if (!v.paused && v.readyState >= 2) {
                  reportMob(v);
                }
              } catch(e) {}
            }
            if (!startedOnce && !errorReported && tries >= 12) {
              errorReported = true;
              window.stopTubeYouTimers();
              try { AndroidBridge.onPlayerError(153); } catch(e) {}
            }
          }, 450);
          window.addEventListener('pagehide', function() { window.stopTubeYouTimers(); });
        })();
        """.trimIndent()

    DisposableEffect(lifecycleOwner, webViewInstance) {
      val wv = webViewInstance
      val observer = LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_PAUSE -> {
            if (!isDisposed && !destroyedOnce.get()) {
              if (latestPauseOnLifecyclePause) {
                safeEvaluateJs(wv, "if(window.pauseTubeYou) pauseTubeYou();")
              }
              runCatching { wv?.onPause() }
            }
          }
          Lifecycle.Event.ON_RESUME -> {
            if (!isDisposed && !destroyedOnce.get()) {
              runCatching { wv?.onResume() }
            }
          }
          else -> Unit
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
      onDispose {
        isDisposed = true
        latestOnWebViewReady(null)
        val wv = webViewInstance
        webViewInstance = null
        if (wv != null && destroyedOnce.compareAndSet(false, true)) {
          destroyPlayerWebView(wv)
        }
      }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
          WebView(ctx).apply {
            layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            setBackgroundColor(android.graphics.Color.BLACK)
            val cookieMgr = CookieManager.getInstance()
            runCatching {
              cookieMgr.setAcceptCookie(true)
              cookieMgr.setAcceptThirdPartyCookies(this, true)
              val existing = cookieMgr.getCookie("https://www.youtube.com").orEmpty()
              if (!existing.contains("SOCS=")) {
                cookieMgr.setCookie(
                    "https://www.youtube.com",
                    "SOCS=CAESHAgBEhJnd3NfMjAyMzA4MTAtMF9SQzIaAmVzIAEaBgiA_LyaBg; path=/; domain=.youtube.com",
                )
              }
            }
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.userAgentString = settings.userAgentString.replace("; wv", "")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
              settings.offscreenPreRaster = false
            }
            webChromeClient =
                object : WebChromeClient() {
                  override fun getDefaultVideoPoster(): Bitmap = blankVideoPoster
                }
            webViewClient =
                object : WebViewClient() {
                  override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                  ): Boolean {
                    val uri = request?.url ?: return true
                    if (uri.scheme != "https" && uri.scheme != "http") return true
                    val host = uri.host.orEmpty().lowercase()
                    val path = uri.path.orEmpty().lowercase()
                    if (host == "accounts.google.com" ||
                        host.endsWith(".accounts.google.com") ||
                        host == "myaccount.google.com" ||
                        path.contains("servicelogin") ||
                        path.contains("accountchooser") ||
                        path.startsWith("/signin")
                    ) {
                      return true
                    }
                    if (request.isForMainFrame &&
                        (host.endsWith("youtube.com") || host.endsWith("youtu.be")) &&
                        !path.startsWith("/embed/") &&
                        !(allowDirectWatchNav &&
                            (path.startsWith("/watch") || path.startsWith("/shorts/")))
                    ) {
                      return true
                    }
                    return !(host.endsWith("youtube.com") ||
                        host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("youtu.be") ||
                        host.endsWith("ytimg.com") ||
                        host.endsWith("googlevideo.com") ||
                        host.endsWith("gstatic.com") ||
                        host.endsWith("ggpht.com") ||
                        host.endsWith("googleusercontent.com"))
                  }

                  override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (isDisposed || destroyedOnce.get()) return
                    val currentUrl = url.orEmpty()
                    if (currentUrl.contains("/embed/")) {
                      safeEvaluateJs(view, buildEmbedObserverJs(autoplay, safeVol))
                      latestOnBufferingChanged(false)
                    } else if (allowDirectWatchNav && (currentUrl.contains("/watch") || currentUrl.contains("/shorts/"))) {
                      safeEvaluateJs(view, buildMobileWatchCleanerJs(safeVol))
                      latestOnBufferingChanged(false)
                    }
                  }

                  override fun onRenderProcessGone(
                      view: WebView?,
                      detail: RenderProcessGoneDetail?,
                  ): Boolean {
                    isDisposed = true
                    latestOnWebViewReady(null)
                    if (webViewInstance === view) {
                      webViewInstance = null
                    }
                    if (view != null && destroyedOnce.compareAndSet(false, true)) {
                      view.post { destroyPlayerWebView(view) }
                    }
                    latestOnBufferingChanged(false)
                    if (rendererCrashCount < 1) {
                      rendererCrashCount++
                    } else {
                      rendererExhausted = true
                    }
                    return true
                  }
                }
            addJavascriptInterface(
                object {
                  @JavascriptInterface
                  fun onProgress(pos: Int, dur: Int, playing: Boolean) {
                    if (isDisposed) return
                    post { if (!isDisposed) latestOnProgress(pos, dur, playing) }
                  }

                  @JavascriptInterface
                  fun onMuteState(muted: Boolean) {
                    if (isDisposed) return
                    post { if (!isDisposed) latestOnMutedChanged(muted) }
                  }

                  @JavascriptInterface
                  fun onState(state: Int) {
                    if (isDisposed) return
                    post {
                      if (!isDisposed) {
                        when (state) {
                          0 -> {
                            latestOnVideoEnded()
                            latestOnBufferingChanged(false)
                          }
                          3 -> latestOnBufferingChanged(true)
                          else -> latestOnBufferingChanged(false)
                        }
                      }
                    }
                  }

                  @JavascriptInterface
                  fun onQualities(csv: String) {
                    if (isDisposed) return
                    val mapped =
                        csv.split(",")
                            .filter { it.isNotBlank() }
                            .map { it.uppercase() }
                            .ifEmpty { listOf("AUTO", "1080P", "720P", "480P", "360P") }
                    post { if (!isDisposed) latestOnQualities(mapped) }
                  }

                  @JavascriptInterface
                  fun onPlayerError(errorCode: Int) {
                    if (isDisposed) return
                    post {
                      if (isDisposed) return@post
                      val wv = webViewInstance ?: return@post
                      safeEvaluateJs(wv, "if(window.stopTubeYouTimers) window.stopTubeYouTimers();")
                      if (fallbackTier == 0) {
                        // Silently try cropped mobile watch/shorts stream inside TubeYou's own player box
                        fallbackTier = 1
                        allowDirectWatchNav = true
                        latestOnNativeFallbackChanged(false)
                        latestOnBufferingChanged(true)
                        runCatching {
                          wv.stopLoading()
                          wv.loadUrl(directWatchUrl, embedHeaders)
                        }
                      } else if (fallbackTier == 1) {
                        fallbackTier = 2
                        latestOnNativeFallbackChanged(false)
                        latestOnBufferingChanged(false)
                        if (errorCode == 150 || errorCode == 101 || errorCode == 152 || errorCode == 153) {
                          latestOnHardBotCheckDetected()
                        }
                      }
                    }
                  }
                },
                "AndroidBridge",
            )
            loadedKey = loadSignature
            latestOnNativeFallbackChanged(false)
            latestOnBufferingChanged(true)
            loadUrl(directEmbedUrl, embedHeaders)
            webViewInstance = this
            latestOnWebViewReady(this)
          }
        },
        update = { webView ->
          if (!isDisposed && requestWebPlaybackNonce > 0 && lastWebNonce != requestWebPlaybackNonce) {
            lastWebNonce = requestWebPlaybackNonce
            allowDirectWatchNav = true
            fallbackTier = 1
            latestOnNativeFallbackChanged(false)
            latestOnBufferingChanged(true)
            safeEvaluateJs(webView, "if(window.stopTubeYouTimers) window.stopTubeYouTimers();")
            runCatching {
              webView.stopLoading()
              webView.loadUrl(directWatchUrl, embedHeaders)
            }
          } else if (!isDisposed && loadedKey != loadSignature) {
            loadedKey = loadSignature
            fallbackTier = 0
            allowDirectWatchNav = false
            latestOnNativeFallbackChanged(false)
            latestOnBufferingChanged(true)
            safeEvaluateJs(webView, "if(window.stopTubeYouTimers) window.stopTubeYouTimers();")
            runCatching {
              webView.stopLoading()
              webView.loadUrl(directEmbedUrl, embedHeaders)
            }
          }
        },
    )
  }
}
