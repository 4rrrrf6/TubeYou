package com.example.player

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlaybackEngine {
  NONE,
  YOUTUBE_IFRAME,
  MEDIA3_EXOPLAYER,
}

sealed interface PlaybackSource {
  data class YouTube(
      val videoId: String,
      val isShort: Boolean = false,
      val title: String = "",
  ) : PlaybackSource

  data class DirectMedia(
      val uri: String,
      val title: String,
      val mimeType: String = "",
      val isAudioOnly: Boolean = false,
      val artist: String = "",
  ) : PlaybackSource
}

data class PlaybackCoordinatorState(
    val activeEngine: PlaybackEngine = PlaybackEngine.NONE,
    val activeSource: PlaybackSource? = null,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val volumePercent: Int = 100,
)

/**
 * Coordinates the two strictly separate playback engines in TubeYou:
 * 1) Official YouTube IFrame Player (for YouTube video/Short IDs only — never scraped streams)
 * 2) Android Media3 / ExoPlayer (for authorized local files or direct media URIs only)
 *
 * Guarantees mutual exclusion, prevents audio overlap, and releases inactive engines cleanly.
 */
class PlaybackCoordinator {
  private val _state = MutableStateFlow(PlaybackCoordinatorState())
  val state: StateFlow<PlaybackCoordinatorState> = _state.asStateFlow()

  private var youTubeStopper: (() -> Unit)? = null
  private var shortsStopper: (() -> Unit)? = null
  private var media3Stopper: (() -> Unit)? = null

  fun registerYouTubeStopper(stopper: (() -> Unit)?) {
    youTubeStopper = stopper
  }

  fun registerShortsStopper(stopper: (() -> Unit)?) {
    shortsStopper = stopper
  }

  fun registerMedia3Stopper(stopper: (() -> Unit)?) {
    media3Stopper = stopper
  }

  fun resolveEngine(source: PlaybackSource): PlaybackEngine =
      when (source) {
        is PlaybackSource.YouTube -> PlaybackEngine.YOUTUBE_IFRAME
        is PlaybackSource.DirectMedia -> PlaybackEngine.MEDIA3_EXOPLAYER
      }

  fun activateSource(source: PlaybackSource, autoPlay: Boolean = true): PlaybackEngine {
    val targetEngine = resolveEngine(source)
    when (targetEngine) {
      PlaybackEngine.YOUTUBE_IFRAME -> {
        media3Stopper?.invoke()
        val ytSource = source as PlaybackSource.YouTube
        if (ytSource.isShort) {
          youTubeStopper?.invoke()
        } else {
          shortsStopper?.invoke()
        }
      }
      PlaybackEngine.MEDIA3_EXOPLAYER -> {
        youTubeStopper?.invoke()
        shortsStopper?.invoke()
      }
      PlaybackEngine.NONE -> stopAll()
    }
    _state.value =
        _state.value.copy(
            activeEngine = targetEngine,
            activeSource = source,
            isPlaying = autoPlay,
        )
    return targetEngine
  }

  fun updatePlaybackStatus(isPlaying: Boolean) {
    _state.value = _state.value.copy(isPlaying = isPlaying)
  }

  fun updateMuteAndVolume(isMuted: Boolean, volumePercent: Int) {
    _state.value =
        _state.value.copy(
            isMuted = isMuted,
            volumePercent = volumePercent.coerceIn(0, 100),
        )
  }

  fun releaseEngine(engine: PlaybackEngine) {
    if (_state.value.activeEngine == engine) {
      _state.value =
          _state.value.copy(
              activeEngine = PlaybackEngine.NONE,
              activeSource = null,
              isPlaying = false,
          )
    }
  }

  fun stopAll() {
    youTubeStopper?.invoke()
    shortsStopper?.invoke()
    media3Stopper?.invoke()
    _state.value = PlaybackCoordinatorState()
  }
}
