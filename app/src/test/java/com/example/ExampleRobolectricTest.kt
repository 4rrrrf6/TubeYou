package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedVideoEntity
import com.example.data.local.TubeYouDatabase
import com.example.data.remote.extractYtInitialDataJson
import com.example.data.remote.formatDuration
import com.example.data.remote.parseDurationTextToSeconds
import com.example.data.remote.parseIso8601Duration
import com.example.model.AudioQualityMode
import com.example.model.DesignStyle
import com.example.model.UserSettings
import com.example.model.YouTubeVideo
import com.example.player.mapToYouTubeQualityToken
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name and database id are configured`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    val dbId = context.getString(R.string.firestore_database_id)
    assertEquals("TubeYou", appName)
    assertTrue("Expected firestore_database_id", dbId.isNotBlank())
  }

  @Test
  fun `iso8601 and text duration parsers work accurately`() {
    assertEquals(45, parseIso8601Duration("PT45S"))
    assertEquals(195, parseIso8601Duration("PT3M15S"))
    assertEquals(3723, parseIso8601Duration("PT1H2M3S"))
    assertEquals(0, parseIso8601Duration(null))
    assertEquals("3:15", formatDuration(195))
    assertEquals("1:02:03", formatDuration(3723))
    assertEquals("", formatDuration(0))
    assertEquals(249, parseDurationTextToSeconds("4:09"))
    assertEquals(3723, parseDurationTextToSeconds("1:02:03"))
  }

  @Test
  fun `ytInitialData extractor handles nested braces and escaped strings`() {
    val sampleHtml =
        """<html><script>var ytInitialData = {"contents":{"title":"hello } world \"ok\""},"items":[1,2]};</script></html>"""
    val extracted = extractYtInitialDataJson(sampleHtml)
    assertEquals("""{"contents":{"title":"hello } world \"ok\""},"items":[1,2]}""", extracted)
  }

  @Test
  fun `user settings create map matches exact firestore rules fields`() {
    val settings = UserSettings(designStyle = DesignStyle.LIQUID_GLASS.name, glassTransparency = 0.42)
    val map = settings.toCreateMap("user_123")
    assertEquals(52, map.size)
    assertEquals("user_123", map["userId"])
    assertEquals("LIQUID_GLASS", map["designStyle"])
    assertEquals("STUDIO", map["audioQualityMode"])
    assertEquals(100, map["audioVolumePercent"])
    assertTrue(map.containsKey("createdAt"))
    assertTrue(map.containsKey("updatedAt"))
  }

  @Test
  fun `audio quality mode maps adaptive default and explicit resolutions accurately`() {
    assertEquals("hd1080", mapToYouTubeQualityToken("1080P", AudioQualityMode.STUDIO))
    assertEquals("large", mapToYouTubeQualityToken("480P", AudioQualityMode.STUDIO))
    assertEquals("default", mapToYouTubeQualityToken("auto", AudioQualityMode.BALANCED))
    assertEquals("medium", mapToYouTubeQualityToken("360p", AudioQualityMode.SAVER))
  }

  @Test
  fun `room database caches and queries offline video metadata`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, TubeYouDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    try {
      val video =
          YouTubeVideo(
              id = "dQw4w9WgXcQ",
              title = "Video Test",
              description = "Desc",
              channelId = "UC123",
              channelTitle = "Canal Test",
              channelAvatarUrl = "",
              thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
              publishedAtText = "2026-01-01",
              viewCountText = "1M vistas",
              likeCountText = "",
              durationText = "3:32",
              durationSeconds = 212,
              categoryLabel = "ALL",
          )
      db.cachedVideoDao().upsert(CachedVideoEntity.fromDomain(video, savedOffline = true))
      val offline = db.cachedVideoDao().observeOfflineSaved().first()
      assertEquals(1, offline.size)
      assertEquals("dQw4w9WgXcQ", offline.first().id)
    } finally {
      db.close()
    }
  }
}
