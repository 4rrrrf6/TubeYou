package com.example.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackCoordinatorTest {

  @Test
  fun `resolveEngine separates YouTube IFrame and Media3 ExoPlayer`() {
    val coordinator = PlaybackCoordinator()
    assertEquals(
        PlaybackEngine.YOUTUBE_IFRAME,
        coordinator.resolveEngine(PlaybackSource.YouTube(videoId = "dQw4w9WgXcQ")),
    )
    assertEquals(
        PlaybackEngine.MEDIA3_EXOPLAYER,
        coordinator.resolveEngine(
            PlaybackSource.DirectMedia(uri = "content://media/video/1", title = "Mi vídeo", mimeType = "video/mp4")
        ),
    )
  }

  @Test
  fun `activating YouTube video stops Media3 and Shorts`() {
    val coordinator = PlaybackCoordinator()
    var ytStops = 0
    var shortsStops = 0
    var media3Stops = 0
    coordinator.registerYouTubeStopper { ytStops++ }
    coordinator.registerShortsStopper { shortsStops++ }
    coordinator.registerMedia3Stopper { media3Stops++ }

    val engine = coordinator.activateSource(PlaybackSource.YouTube("abc12345678", isShort = false))
    assertEquals(PlaybackEngine.YOUTUBE_IFRAME, engine)
    assertEquals(0, ytStops)
    assertEquals(1, shortsStops)
    assertEquals(1, media3Stops)
    assertTrue(coordinator.state.value.isPlaying)
  }

  @Test
  fun `activating Short stops main YouTube and Media3`() {
    val coordinator = PlaybackCoordinator()
    var ytStops = 0
    var shortsStops = 0
    var media3Stops = 0
    coordinator.registerYouTubeStopper { ytStops++ }
    coordinator.registerShortsStopper { shortsStops++ }
    coordinator.registerMedia3Stopper { media3Stops++ }

    coordinator.activateSource(PlaybackSource.YouTube("short123456", isShort = true))
    assertEquals(1, ytStops)
    assertEquals(0, shortsStops)
    assertEquals(1, media3Stops)
  }

  @Test
  fun `activating DirectMedia stops both YouTube engines`() {
    val coordinator = PlaybackCoordinator()
    var ytStops = 0
    var shortsStops = 0
    var media3Stops = 0
    coordinator.registerYouTubeStopper { ytStops++ }
    coordinator.registerShortsStopper { shortsStops++ }
    coordinator.registerMedia3Stopper { media3Stops++ }

    val engine =
        coordinator.activateSource(
            PlaybackSource.DirectMedia(uri = "content://media/audio/7", title = "Audio", isAudioOnly = true)
        )
    assertEquals(PlaybackEngine.MEDIA3_EXOPLAYER, engine)
    assertEquals(1, ytStops)
    assertEquals(1, shortsStops)
    assertEquals(0, media3Stops)
  }

  @Test
  fun `mute and volume clamping plus release and stopAll reset state`() {
    val coordinator = PlaybackCoordinator()
    var stopped = 0
    coordinator.registerYouTubeStopper { stopped++ }

    coordinator.activateSource(PlaybackSource.YouTube("vid12345678"))
    coordinator.updateMuteAndVolume(isMuted = true, volumePercent = 140)
    assertTrue(coordinator.state.value.isMuted)
    assertEquals(100, coordinator.state.value.volumePercent)

    coordinator.updateMuteAndVolume(isMuted = false, volumePercent = -20)
    assertFalse(coordinator.state.value.isMuted)
    assertEquals(0, coordinator.state.value.volumePercent)

    // Releasing inactive engine must not clear active YouTube source
    coordinator.releaseEngine(PlaybackEngine.MEDIA3_EXOPLAYER)
    assertEquals(PlaybackEngine.YOUTUBE_IFRAME, coordinator.state.value.activeEngine)

    coordinator.releaseEngine(PlaybackEngine.YOUTUBE_IFRAME)
    assertEquals(PlaybackEngine.NONE, coordinator.state.value.activeEngine)
    assertNull(coordinator.state.value.activeSource)
    assertFalse(coordinator.state.value.isPlaying)

    coordinator.activateSource(PlaybackSource.YouTube("vid87654321"))
    coordinator.stopAll()
    assertEquals(1, stopped)
    assertEquals(PlaybackEngine.NONE, coordinator.state.value.activeEngine)
  }
}
