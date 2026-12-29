package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class YtVideoListResponse(
    val nextPageToken: String? = null,
    val items: List<YtVideoItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtVideoItem(
    val id: String = "",
    val snippet: YtSnippet? = null,
    val contentDetails: YtContentDetails? = null,
    val statistics: YtStatistics? = null,
    val player: YtPlayer? = null,
    val liveStreamingDetails: YtLiveStreamingDetails? = null,
)

@JsonClass(generateAdapter = true)
data class YtSearchListResponse(
    val nextPageToken: String? = null,
    val items: List<YtSearchItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtSearchItem(
    val id: YtResourceId? = null,
    val snippet: YtSnippet? = null,
)

@JsonClass(generateAdapter = true)
data class YtResourceId(
    val kind: String? = null,
    val videoId: String? = null,
    val channelId: String? = null,
    val playlistId: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtSnippet(
    val publishedAt: String? = null,
    val channelId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val channelTitle: String? = null,
    val liveBroadcastContent: String? = null,
    val thumbnails: YtThumbnails? = null,
)

@JsonClass(generateAdapter = true)
data class YtThumbnails(
    val default: YtThumbnail? = null,
    val medium: YtThumbnail? = null,
    val high: YtThumbnail? = null,
    val standard: YtThumbnail? = null,
    val maxres: YtThumbnail? = null,
)

@JsonClass(generateAdapter = true)
data class YtThumbnail(
    val url: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)

@JsonClass(generateAdapter = true)
data class YtContentDetails(
    val duration: String? = null,
    val dimension: String? = null,
    val definition: String? = null,
    val caption: String? = null,
    val itemCount: Int? = null,
)

@JsonClass(generateAdapter = true)
data class YtStatistics(
    val viewCount: String? = null,
    val likeCount: String? = null,
    val commentCount: String? = null,
    val subscriberCount: String? = null,
    val videoCount: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtPlayer(
    val embedHeight: Int? = null,
    val embedWidth: Int? = null,
)

@JsonClass(generateAdapter = true)
data class YtLiveStreamingDetails(
    val actualStartTime: String? = null,
    val concurrentViewers: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtChannelListResponse(
    val items: List<YtChannelItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtChannelItem(
    val id: String = "",
    val snippet: YtSnippet? = null,
    val statistics: YtStatistics? = null,
    val contentDetails: YtChannelContentDetails? = null,
)

@JsonClass(generateAdapter = true)
data class YtChannelContentDetails(
    val relatedPlaylists: YtRelatedPlaylists? = null,
)

@JsonClass(generateAdapter = true)
data class YtRelatedPlaylists(
    val likes: String? = null,
    val uploads: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtCommentThreadListResponse(
    val items: List<YtCommentThreadItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtCommentThreadItem(
    val id: String = "",
    val snippet: YtCommentThreadSnippet? = null,
)

@JsonClass(generateAdapter = true)
data class YtCommentThreadSnippet(
    val topLevelComment: YtCommentItem? = null,
)

@JsonClass(generateAdapter = true)
data class YtCommentItem(
    val id: String = "",
    val snippet: YtCommentSnippet? = null,
)

@JsonClass(generateAdapter = true)
data class YtCommentSnippet(
    val authorDisplayName: String? = null,
    val authorProfileImageUrl: String? = null,
    val textDisplay: String? = null,
    val textOriginal: String? = null,
    val likeCount: Long? = null,
    val publishedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistListResponse(
    val items: List<YtPlaylistItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItem(
    val id: String = "",
    val snippet: YtSnippet? = null,
    val contentDetails: YtContentDetails? = null,
)

@JsonClass(generateAdapter = true)
data class YtSubscriptionListResponse(
    val items: List<YtSubscriptionItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtSubscriptionItem(
    val id: String = "",
    val snippet: YtSubscriptionSnippet? = null,
)

@JsonClass(generateAdapter = true)
data class YtSubscriptionSnippet(
    val title: String? = null,
    val description: String? = null,
    val resourceId: YtResourceId? = null,
    val thumbnails: YtThumbnails? = null,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemInsertRequest(
    val snippet: YtPlaylistItemInsertSnippet,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemInsertSnippet(
    val playlistId: String,
    val resourceId: YtResourceId,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemsResponse(
    val nextPageToken: String? = null,
    val items: List<YtPlaylistContentItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YtPlaylistContentItem(
    val id: String = "",
    val snippet: YtPlaylistContentSnippet? = null,
    val contentDetails: YtPlaylistItemContentDetails? = null,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistContentSnippet(
    val publishedAt: String? = null,
    val channelId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val channelTitle: String? = null,
    val videoOwnerChannelId: String? = null,
    val videoOwnerChannelTitle: String? = null,
    val thumbnails: YtThumbnails? = null,
    val resourceId: YtResourceId? = null,
)

@JsonClass(generateAdapter = true)
data class YtPlaylistItemContentDetails(
    val videoId: String? = null,
    val videoPublishedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class YtSubscriptionInsertRequest(
    val snippet: YtSubscriptionInsertSnippet,
)

@JsonClass(generateAdapter = true)
data class YtSubscriptionInsertSnippet(
    val resourceId: YtResourceId,
)

interface YouTubeApiService {
  @GET("videos")
  suspend fun getVideos(
      @Query("part") part: String = "snippet,contentDetails,statistics,player,liveStreamingDetails",
      @Query("chart") chart: String? = null,
      @Query("id") id: String? = null,
      @Query("myRating") myRating: String? = null,
      @Query("regionCode") regionCode: String? = null,
      @Query("videoCategoryId") videoCategoryId: String? = null,
      @Query("maxResults") maxResults: Int = 24,
      @Query("key") apiKey: String? = null,
      @Header("Authorization") bearerAuth: String? = null,
  ): YtVideoListResponse

  @GET("search")
  suspend fun search(
      @Query("part") part: String = "snippet",
      @Query("q") query: String,
      @Query("type") type: String = "video",
      @Query("videoDuration") videoDuration: String? = null,
      @Query("eventType") eventType: String? = null,
      @Query("order") order: String = "relevance",
      @Query("regionCode") regionCode: String? = null,
      @Query("relevanceLanguage") language: String? = null,
      @Query("safeSearch") safeSearch: String? = null,
      @Query("maxResults") maxResults: Int = 24,
      @Query("key") apiKey: String? = null,
      @Header("Authorization") bearerAuth: String? = null,
  ): YtSearchListResponse

  @GET("channels")
  suspend fun getChannels(
      @Query("part") part: String = "snippet,statistics",
      @Query("id") id: String,
      @Query("key") apiKey: String? = null,
      @Header("Authorization") bearerAuth: String? = null,
  ): YtChannelListResponse

  @GET("commentThreads")
  suspend fun getCommentThreads(
      @Query("part") part: String = "snippet",
      @Query("videoId") videoId: String,
      @Query("order") order: String = "relevance",
      @Query("maxResults") maxResults: Int = 30,
      @Query("key") apiKey: String? = null,
      @Header("Authorization") bearerAuth: String? = null,
  ): YtCommentThreadListResponse

  @GET("playlists")
  suspend fun getMyPlaylists(
      @Query("part") part: String = "snippet,contentDetails",
      @Query("mine") mine: Boolean = true,
      @Query("maxResults") maxResults: Int = 25,
      @Header("Authorization") bearerAuth: String,
  ): YtPlaylistListResponse

  @GET("subscriptions")
  suspend fun getMySubscriptions(
      @Query("part") part: String = "snippet",
      @Query("mine") mine: Boolean = true,
      @Query("maxResults") maxResults: Int = 50,
      @Header("Authorization") bearerAuth: String,
  ): YtSubscriptionListResponse

  @POST("playlistItems")
  suspend fun insertPlaylistItem(
      @Query("part") part: String = "snippet",
      @Body body: YtPlaylistItemInsertRequest,
      @Header("Authorization") bearerAuth: String,
  )

  @POST("videos/rate")
  suspend fun rateVideo(
      @Query("id") videoId: String,
      @Query("rating") rating: String,
      @Header("Authorization") bearerAuth: String,
  )

  @GET("channels")
  suspend fun getMyChannels(
      @Query("part") part: String = "snippet,statistics,contentDetails",
      @Query("mine") mine: Boolean = true,
      @Header("Authorization") bearerAuth: String,
  ): YtChannelListResponse

  @GET("playlistItems")
  suspend fun getPlaylistItems(
      @Query("part") part: String = "snippet,contentDetails",
      @Query("playlistId") playlistId: String,
      @Query("maxResults") maxResults: Int = 30,
      @Query("key") apiKey: String? = null,
      @Header("Authorization") bearerAuth: String? = null,
  ): YtPlaylistItemsResponse

  @POST("subscriptions")
  suspend fun insertSubscription(
      @Query("part") part: String = "snippet",
      @Body body: YtSubscriptionInsertRequest,
      @Header("Authorization") bearerAuth: String,
  ): YtSubscriptionItem

  @DELETE("subscriptions")
  suspend fun deleteSubscription(
      @Query("id") subscriptionId: String,
      @Header("Authorization") bearerAuth: String,
  )
}
