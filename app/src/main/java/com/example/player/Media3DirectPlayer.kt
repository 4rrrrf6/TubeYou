package com.example.player

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.remote.formatDuration
import kotlinx.coroutines.delay

/**
 * Dedicated Android Media3 / ExoPlayer engine for authorized local files and direct media URIs.
 * Never used to load scraped or extracted YouTube streaming URLs.
 */
@OptIn(UnstableApi::class)
@Composable
fun Media3DirectPlayerScreen(
    source: PlaybackSource.DirectMedia,
    initialVolumePercent: Int,
    onVolumePercentChanged: (Int) -> Unit,
    onPlaybackStateChanged: (isPlaying: Boolean) -> Unit,
    onClose: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var isPlaying by remember(source.uri) { mutableStateOf(true) }
  var isMuted by remember(source.uri) { mutableStateOf(false) }
  var volume by remember(source.uri) { mutableFloatStateOf(initialVolumePercent.coerceIn(0, 100) / 100f) }
  var speed by remember(source.uri) { mutableFloatStateOf(1.0f) }
  var speedMenuOpen by remember { mutableStateOf(false) }
  var positionMs by remember(source.uri) { mutableLongStateOf(0L) }
  var durationMs by remember(source.uri) { mutableLongStateOf(0L) }
  var errorText by remember(source.uri) { mutableStateOf<String?>(null) }

  val isAudio = source.isAudioOnly || source.mimeType.startsWith("audio/", ignoreCase = true)

  val exoPlayer =
      remember(source.uri) {
        val attrs =
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(if (isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
        ExoPlayer.Builder(context)
            .build()
            .apply {
              setAudioAttributes(attrs, /* handleAudioFocus= */ true)
              setHandleAudioBecomingNoisy(true)
              val item =
                  MediaItem.Builder()
                      .setUri(Uri.parse(source.uri))
                      .setMimeType(source.mimeType.takeIf { it.isNotBlank() })
                      .setMediaMetadata(
                          MediaMetadata.Builder()
                              .setTitle(source.title)
                              .setArtist(source.artist.ifBlank { null })
                              .build()
                      )
                      .build()
              setMediaItem(item)
              this.volume = if (isMuted) 0f else volume
              prepare()
              playWhenReady = true
            }
      }

  DisposableEffect(exoPlayer) {
    val listener =
        object : Player.Listener {
          override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
            onPlaybackStateChanged(playing)
          }

          override fun onPlayerError(error: PlaybackException) {
            errorText = error.localizedMessage ?: "No se pudo reproducir el archivo multimedia."
          }
        }
    exoPlayer.addListener(listener)
    onDispose {
      exoPlayer.removeListener(listener)
      exoPlayer.release()
    }
  }

  DisposableEffect(lifecycleOwner, exoPlayer) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
        Lifecycle.Event.ON_RESUME -> {
          if (isPlaying) exoPlayer.play()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(exoPlayer, isMuted, volume) {
    exoPlayer.volume = if (isMuted) 0f else volume.coerceIn(0f, 1f)
  }

  LaunchedEffect(exoPlayer, speed) {
    exoPlayer.setPlaybackSpeed(speed)
  }

  LaunchedEffect(exoPlayer) {
    while (true) {
      positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
      val dur = exoPlayer.duration
      if (dur > 0L) durationMs = dur
      delay(400L)
    }
  }

  Box(
      modifier =
          Modifier.fillMaxSize()
              .background(
                  Brush.verticalGradient(
                      listOf(
                          MaterialTheme.colorScheme.surfaceContainerLowest,
                          MaterialTheme.colorScheme.surfaceContainerLow,
                      )
                  )
              )
              .statusBarsPadding()
              .navigationBarsPadding()
              .testTag("media3_player_screen")
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top header
      Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onClose, modifier = Modifier.testTag("media3_close_button")) {
          Icon(Icons.Default.Close, contentDescription = "Cerrar reproductor local")
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
          Text(
              source.title.ifBlank { "Archivo multimedia" },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
          )
          Text(
              if (isAudio) "Motor Media3 / ExoPlayer • Audio local"
              else "Motor Media3 / ExoPlayer • Vídeo local",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
          )
        }
        Box {
          IconButton(onClick = { speedMenuOpen = true }) {
            Icon(Icons.Default.Speed, contentDescription = "Velocidad de reproducción")
          }
          DropdownMenu(expanded = speedMenuOpen, onDismissRequest = { speedMenuOpen = false }) {
            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
              DropdownMenuItem(
                  text = { Text("${spd}x") },
                  onClick = {
                    speed = spd
                    speedMenuOpen = false
                  },
              )
            }
          }
        }
      }

      // Main media viewport
      Box(
          modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
          contentAlignment = Alignment.Center,
      ) {
        if (isAudio) {
          Surface(
              shape = RoundedCornerShape(32.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(220.dp),
          ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                  if (isPlaying) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(72.dp),
              )
              Spacer(Modifier.height(12.dp))
              Text(
                  source.artist.ifBlank { "Audio local" },
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
              )
            }
          }
        } else {
          Surface(
              shape = RoundedCornerShape(20.dp),
              color = Color.Black,
              modifier = Modifier.fillMaxSize(),
          ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                  PlayerView(ctx).apply {
                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    useController = false
                    player = exoPlayer
                  }
                },
                update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
            )
          }
        }
      }

      if (errorText != null) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Text(
              errorText.orEmpty(),
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(12.dp),
          )
        }
      }

      // Controls card
      Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
          modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          val maxMs = durationMs.coerceAtLeast(1L).toFloat()
          Slider(
              value = positionMs.toFloat().coerceIn(0f, maxMs),
              onValueChange = { pos -> exoPlayer.seekTo(pos.toLong()) },
              valueRange = 0f..maxMs,
              modifier = Modifier.fillMaxWidth(),
          )
          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
                formatDuration((positionMs / 1000L).toInt()).ifBlank { "0:00" },
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                formatDuration((durationMs / 1000L).toInt()).ifBlank { "0:00" },
                style = MaterialTheme.typography.labelMedium,
            )
          }

          Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              IconButton(
                  onClick = { isMuted = !isMuted },
                  modifier = Modifier.testTag("media3_mute_button"),
              ) {
                Icon(
                    if (isMuted || volume <= 0f) Icons.AutoMirrored.Filled.VolumeOff
                    else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Activar sonido" else "Silenciar",
                )
              }
              Slider(
                  value = if (isMuted) 0f else volume,
                  onValueChange = { v ->
                    volume = v
                    isMuted = v <= 0.01f
                    onVolumePercentChanged((v * 100f).toInt().coerceIn(10, 100))
                  },
                  valueRange = 0f..1f,
                  modifier = Modifier.width(120.dp),
              )
            }

            FilledIconButton(
                onClick = {
                  if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                },
                shape = CircleShape,
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                modifier = Modifier.size(60.dp).testTag("media3_play_pause_button"),
            ) {
              Icon(
                  if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                  modifier = Modifier.size(32.dp),
              )
            }
          }
        }
      }
    }
  }
}
