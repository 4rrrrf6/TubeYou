package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.example.adaptive.findActivity
import com.example.model.AudioQualityMode

fun mapToYouTubeQualityToken(
    rawQuality: String,
    audioQualityMode: AudioQualityMode,
): String {
  val normalized = rawQuality.trim().lowercase()
  return when (normalized) {
    "2160p", "4k", "hd2160", "highres" -> "hd2160"
    "1440p", "hd1440" -> "hd1440"
    "1080p", "hd1080" -> "hd1080"
    "720p", "hd720" -> "hd720"
    "480p", "large" -> "large"
    "360p", "medium" -> "medium"
    "240p", "small" -> "small"
    "144p", "tiny" -> "tiny"
    "auto", "default", "" -> "default"
    else -> if (audioQualityMode == AudioQualityMode.SAVER) "large" else "default"
  }
}

@Composable
fun TubeYouAudioFocusEffect(
    isPlaying: Boolean,
    onVolumeScaleChanged: (Float) -> Unit,
    onAudioFocusLost: () -> Unit,
) {
  val context = LocalContext.current
  val latestVolumeScale by rememberUpdatedState(onVolumeScaleChanged)
  val latestFocusLost by rememberUpdatedState(onAudioFocusLost)

  DisposableEffect(context) {
    val activity = context.findActivity()
    val previousStream = activity?.volumeControlStream
    activity?.volumeControlStream = AudioManager.STREAM_MUSIC
    onDispose {
      if (previousStream != null) {
        activity.volumeControlStream = previousStream
      }
    }
  }

  DisposableEffect(context, isPlaying) {
    if (!isPlaying) {
      latestVolumeScale(1.0f)
      return@DisposableEffect onDispose {}
    }
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    if (audioManager == null) {
      latestVolumeScale(1.0f)
      return@DisposableEffect onDispose {}
    }

    val listener =
        AudioManager.OnAudioFocusChangeListener { focusChange ->
          when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> latestVolumeScale(1.0f)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> latestVolumeScale(0.35f)
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> latestFocusLost()
          }
        }

    var focusRequest: AudioFocusRequest? = null
    val focusResult =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          val attrs =
              AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_MEDIA)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                  .build()
          val req =
              AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                  .setAudioAttributes(attrs)
                  .setAcceptsDelayedFocusGain(true)
                  .setWillPauseWhenDucked(false)
                  .setOnAudioFocusChangeListener(listener)
                  .build()
          focusRequest = req
          audioManager.requestAudioFocus(req)
        } else {
          @Suppress("DEPRECATION")
          audioManager.requestAudioFocus(
              listener,
              AudioManager.STREAM_MUSIC,
              AudioManager.AUDIOFOCUS_GAIN,
          )
        }
    if (focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
      latestVolumeScale(1.0f)
    }

    onDispose {
      latestVolumeScale(1.0f)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
      } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(listener)
      }
    }
  }
}
