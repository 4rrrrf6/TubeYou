package com.example.data.remote

import android.util.Xml
import com.example.model.FeedCategory
import com.example.model.YouTubeVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * Fetches live, real public YouTube catalog entries via official YouTube Atom/RSS feeds
 * (https://www.youtube.com/feeds/videos.xml?channel_id=...) and official oEmbed API.
 * Used cleanly as fallback when YOUTUBE_API_KEY is not configured or quota is exhausted.
 */
class YouTubeRssFallback(private val client: OkHttpClient) {

  private val publicChannelsByCategory: Map<FeedCategory, List<String>> = mapOf(
      FeedCategory.ALL to listOf(
          "UC_x5XG1OV2P6uZZ5FSM9Ttw", // Google for Developers
          "UCsXVk37bltHxD1rDPwtNM8Q", // Kurzgesagt
          "UCsooa4yRKGN_zEE8iknghZA", // TED-Ed
          "UCBJycsmduvYEL83R_U4JriQ", // Marques Brownlee
          "UCLA_DiR1FfKNvjuUpBHmylQ", // NASA
          "UC4eYXhJI4-7wSWc8UNRwD4A", // NPR Music
      ),
      FeedCategory.MUSIC to listOf(
          "UC4eYXhJI4-7wSWc8UNRwD4A", // NPR Music
          "UCSJ4gkVC6NrvII8umztf0Ow", // Lofi Girl
          "UCq-Fj5jknLsUf-MWSy4_brA", // T-Series
      ),
      FeedCategory.PODCASTS to listOf(
          "UCSHZKyawb77ixDdsGog4iWA", // Lex Fridman
          "UCnUYZLuoy1rq1aVMwx4aTzw", // Chrome for Developers
          "UC_x5XG1OV2P6uZZ5FSM9Ttw", // Google for Developers
      ),
      FeedCategory.TUTORIALS to listOf(
          "UC8butISFwT-Wl7EV0hUK0BQ", // freeCodeCamp
          "UCVHFbqXqoYvEWM1Ddxl0QDg", // Android Developers
          "UC_x5XG1OV2P6uZZ5FSM9Ttw", // Google for Developers
      ),
      FeedCategory.DOCUMENTARIES to listOf(
          "UCpVm7bg6pXKo1Pr6k5kxG9A", // National Geographic
          "UCsXVk37bltHxD1rDPwtNM8Q", // Kurzgesagt
          "UCHnyfMqiRRG1u-2MsSQLbXA", // Veritasium
      ),
      FeedCategory.LIVE to listOf(
          "UCSJ4gkVC6NrvII8umztf0Ow", // Lofi Girl
          "UCLA_DiR1FfKNvjuUpBHmylQ", // NASA
          "UCupvZG-5ko_eiXAupbDfxWw", // CNN
      ),
      FeedCategory.GAMING to listOf(
          "UC-lHJZR3Gqxm24_Vd_AJ5Yw", // PewDiePie
          "UCX6OQ3DkcsbYNE6H8uQQuVA", // MrBeast
          "UCKy1dAqELo0zrOtPkf0eTMw", // IGN
      ),
      FeedCategory.SCIENCE to listOf(
          "UCHnyfMqiRRG1u-2MsSQLbXA", // Veritasium
          "UCsXVk37bltHxD1rDPwtNM8Q", // Kurzgesagt
          "UCLA_DiR1FfKNvjuUpBHmylQ", // NASA
          "UCsooa4yRKGN_zEE8iknghZA", // TED-Ed
      ),
      FeedCategory.SHORTS to listOf(
          "UCX6OQ3DkcsbYNE6H8uQQuVA",
          "UCBJycsmduvYEL83R_U4JriQ",
          "UCVHFbqXqoYvEWM1Ddxl0QDg",
          "UCsooa4yRKGN_zEE8iknghZA",
      ),
  )

  suspend fun fetchFeedVideos(category: FeedCategory): List<YouTubeVideo> = coroutineScope {
    val channels = publicChannelsByCategory[category] ?: publicChannelsByCategory[FeedCategory.ALL]!!
    val results =
        channels.map { chId ->
          async(Dispatchers.IO) { fetchChannelFeed(chId, category) }
        }.awaitAll().flatten()

    val distinct = results.distinctBy { it.id }
    if (category == FeedCategory.SHORTS) {
      distinct.map { v ->
        v.copy(
            isShort = true,
            aspectRatio = 9f / 16f,
            durationText = if (v.durationText.isBlank()) "0:58" else v.durationText,
            durationSeconds = if (v.durationSeconds <= 0) 58 else minOf(v.durationSeconds, 60),
        )
      }
    } else {
      distinct.sortedByDescending { it.publishedAtText }
    }
  }

  suspend fun fetchChannelFeed(
      channelId: String,
      category: FeedCategory = FeedCategory.ALL,
  ): List<YouTubeVideo> = withContext(Dispatchers.IO) {
    try {
      val req = Request.Builder()
          .url("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
          .header("User-Agent", "TubeYouAndroid/2.4")
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@withContext emptyList()
        val xml = resp.body?.string().orEmpty()
        if (xml.isBlank()) return@withContext emptyList()
        parseAtomFeed(xml, channelId, category)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun fetchOEmbedMetadata(videoId: String): YouTubeVideo? = withContext(Dispatchers.IO) {
    try {
      val req = Request.Builder()
          .url("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json")
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@withContext null
        val json = JSONObject(resp.body?.string().orEmpty())
        val width = json.optInt("width", 16).coerceAtLeast(1)
        val height = json.optInt("height", 9).coerceAtLeast(1)
        val ratio = width.toFloat() / height.toFloat()
        YouTubeVideo(
            id = videoId,
            title = json.optString("title", "Vídeo de YouTube"),
            description = "",
            channelId = "",
            channelTitle = json.optString("author_name", "Canal de YouTube"),
            channelAvatarUrl = "",
            thumbnailUrl = json.optString(
                "thumbnail_url",
                "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            ),
            publishedAtText = "YouTube",
            viewCountText = "",
            likeCountText = "",
            durationText = "",
            durationSeconds = 0,
            aspectRatio = ratio,
            isShort = ratio < 1f,
            isLive = false,
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun parseAtomFeed(
      xml: String,
      fallbackChannelId: String,
      category: FeedCategory,
  ): List<YouTubeVideo> {
    val list = mutableListOf<YouTubeVideo>()
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(StringReader(xml))

    var inEntry = false
    var currentTag = ""
    var videoId = ""
    var channelId = fallbackChannelId
    var title = ""
    var channelTitle = ""
    var published = ""
    var description = ""
    var thumbnail = ""
    var views = ""

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.START_TAG -> {
          currentTag = parser.name
          if (currentTag == "entry") {
            inEntry = true
            videoId = ""
            channelId = fallbackChannelId
            title = ""
            channelTitle = ""
            published = ""
            description = ""
            thumbnail = ""
            views = ""
          } else if (inEntry && currentTag == "media:thumbnail") {
            thumbnail = parser.getAttributeValue(null, "url").orEmpty()
          } else if (inEntry && currentTag == "media:statistics") {
            views = parser.getAttributeValue(null, "views").orEmpty()
          }
        }
        XmlPullParser.TEXT -> {
          val txt = parser.text?.trim().orEmpty()
          if (inEntry && txt.isNotEmpty()) {
            when (currentTag) {
              "yt:videoId" -> videoId = txt
              "yt:channelId" -> channelId = txt
              "title" -> if (title.isEmpty()) title = txt
              "name" -> channelTitle = txt
              "published" -> published = txt.take(10)
              "media:description" -> description = txt
            }
          }
        }
        XmlPullParser.END_TAG -> {
          if (parser.name == "entry" && inEntry) {
            if (videoId.isNotBlank() && title.isNotBlank()) {
              val isShortGuess =
                  title.contains("#short", ignoreCase = true) ||
                      description.contains("#short", ignoreCase = true)
              list.add(
                  YouTubeVideo(
                      id = videoId,
                      title = title,
                      description = description,
                      channelId = channelId,
                      channelTitle = channelTitle.ifBlank { "Canal público" },
                      channelAvatarUrl = "",
                      thumbnailUrl = thumbnail.ifBlank {
                        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                      },
                      publishedAtText = published,
                      viewCountText = formatViewCount(views),
                      likeCountText = "",
                      durationText = if (isShortGuess) "0:58" else "",
                      durationSeconds = if (isShortGuess) 58 else 0,
                      aspectRatio = if (isShortGuess) 9f / 16f else 16f / 9f,
                      isShort = isShortGuess,
                      isLive = category == FeedCategory.LIVE,
                      categoryLabel = category.name,
                  )
              )
            }
            inEntry = false
          }
          currentTag = ""
        }
      }
      event = parser.next()
    }
    return list.take(8)
  }
}

fun formatViewCount(raw: String?): String {
  val num = raw?.toLongOrNull() ?: return ""
  return when {
    num >= 1_000_000_000L -> String.format("%.1fB vistas", num / 1_000_000_000.0)
    num >= 1_000_000L -> String.format("%.1fM vistas", num / 1_000_000.0)
    num >= 1_000L -> String.format("%.1fK vistas", num / 1_000.0)
    else -> "$num vistas"
  }
}
