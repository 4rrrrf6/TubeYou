package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.CachedVideoDao
import com.example.data.local.CachedVideoEntity
import com.example.model.ChannelSubscription
import com.example.model.FeedCategory
import com.example.model.LibraryEntry
import com.example.model.MyYouTubeChannelInfo
import com.example.model.SearchFilterType
import com.example.model.SearchHistoryEntry
import com.example.model.ThumbnailQuality
import com.example.model.YouTubeChannel
import com.example.model.YouTubeComment
import com.example.model.YouTubePlaylistSummary
import com.example.model.YouTubeVideo
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class SearchBundle(
    val videos: List<YouTubeVideo> = emptyList(),
    val channels: List<YouTubeChannel> = emptyList(),
    val playlists: List<YouTubePlaylistSummary> = emptyList(),
    val usedOfficialApiKey: Boolean = false,
)

class YouTubeRepository(
    private val cachedVideoDao: CachedVideoDao,
) {
  private val okHttpClient: OkHttpClient =
      OkHttpClient.Builder()
          .connectTimeout(12, TimeUnit.SECONDS)
          .readTimeout(15, TimeUnit.SECONDS)
          .addInterceptor(
              HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
          )
          .build()

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val api: YouTubeApiService =
      Retrofit.Builder()
          .baseUrl("https://www.googleapis.com/youtube/v3/")
          .client(okHttpClient)
          .addConverterFactory(MoshiConverterFactory.create(moshi))
          .build()
          .create(YouTubeApiService::class.java)

  private val rssFallback = YouTubeRssFallback(okHttpClient)
  private val publicCatalog = YouTubePublicCatalog(okHttpClient)

  @Volatile
  private var oAuthAccessToken: String? = null
  private val subscriptionIdByChannelId = ConcurrentHashMap<String, String>()

  fun setYouTubeOAuthToken(token: String?) {
    oAuthAccessToken = token?.takeIf { it.isNotBlank() }
    if (oAuthAccessToken == null) {
      subscriptionIdByChannelId.clear()
    }
  }

  fun hasConfiguredApiKey(): Boolean {
    val key = BuildConfig.YOUTUBE_API_KEY
    return key.isNotBlank() && key != "MY_YOUTUBE_API_KEY"
  }

  fun hasOAuthToken(): Boolean = !oAuthAccessToken.isNullOrBlank()

  private fun authHeader(): String? = oAuthAccessToken?.let { "Bearer $it" }
  private fun usableApiKey(): String? = if (hasConfiguredApiKey()) BuildConfig.YOUTUBE_API_KEY else null

  fun observeCachedCategory(category: FeedCategory): Flow<List<YouTubeVideo>> =
      cachedVideoDao.observeByCategory(category.name).map { list -> list.map { it.toDomain() } }

  fun observeOfflineSaved(): Flow<List<YouTubeVideo>> =
      cachedVideoDao.observeOfflineSaved().map { list -> list.map { it.toDomain() } }

  fun observeCacheCount(): Flow<Int> = cachedVideoDao.observeCacheCount()

  suspend fun markSavedOffline(video: YouTubeVideo, saved: Boolean) {
    cachedVideoDao.upsert(CachedVideoEntity.fromDomain(video, savedOffline = saved))
  }

  suspend fun clearTransientCache() = cachedVideoDao.clearTransientCache()
  suspend fun clearAllCache() = cachedVideoDao.clearAllCache()

  suspend fun loadFeed(
      category: FeedCategory,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
      kidsSafeMode: Boolean,
  ): Result<List<YouTubeVideo>> {
    val apiKey = usableApiKey()
    val bearer = authHeader()

    if (apiKey != null || bearer != null) {
      try {
        val rawVideos =
            if (category == FeedCategory.ALL ||
                (category.categoryId != null && category != FeedCategory.TUTORIALS)
            ) {
              val resp =
                  api.getVideos(
                      chart = "mostPopular",
                      regionCode = regionCode.ifBlank { "ES" },
                      videoCategoryId = category.categoryId,
                      maxResults = 24,
                      apiKey = apiKey,
                      bearerAuth = bearer,
                  )
              resp.items.map { it.toDomain(thumbnailQuality, category.name) }
            } else {
              val durationParam = if (category == FeedCategory.SHORTS) "short" else null
              val eventParam = if (category == FeedCategory.LIVE) "live" else null
              val searchResp =
                  api.search(
                      query = category.queryHint,
                      type = "video",
                      videoDuration = durationParam,
                      eventType = eventParam,
                      regionCode = regionCode.ifBlank { "ES" },
                      language = language.ifBlank { "es" },
                      safeSearch = if (kidsSafeMode) "strict" else "moderate",
                      maxResults = 24,
                      apiKey = apiKey,
                      bearerAuth = bearer,
                  )
              val ids = searchResp.items.mapNotNull { it.id?.videoId }.distinct()
              if (ids.isNotEmpty()) {
                val hydrated =
                    api.getVideos(
                        id = ids.joinToString(","),
                        apiKey = apiKey,
                        bearerAuth = bearer,
                    )
                hydrated.items.map { it.toDomain(thumbnailQuality, category.name) }
              } else {
                emptyList()
              }
            }

        if (rawVideos.isNotEmpty()) {
          cachedVideoDao.upsertAll(rawVideos.map { CachedVideoEntity.fromDomain(it) })
          return Result.success(rawVideos)
        }
      } catch (_: Exception) {
        // Fall through to official public RSS/oEmbed feeds if API key is restricted or quota hit
      }
    }

    val catalogRes =
        publicCatalog.fetchCategoryVideos(
            category = category,
            regionCode = regionCode,
            language = language,
            thumbnailQuality = thumbnailQuality,
            kidsSafeMode = kidsSafeMode,
        )
    catalogRes.onSuccess { catalogVideos ->
      if (catalogVideos.isNotEmpty()) {
        cachedVideoDao.upsertAll(catalogVideos.map { CachedVideoEntity.fromDomain(it) })
        return Result.success(catalogVideos)
      }
    }

    val rssVideos =
        rssFallback.fetchFeedVideos(category).map { v ->
          v.copy(thumbnailUrl = pickThumbnailUrl(v.id, v.thumbnailUrl, thumbnailQuality))
        }
    if (rssVideos.isNotEmpty()) {
      cachedVideoDao.upsertAll(rssVideos.map { CachedVideoEntity.fromDomain(it) })
      return Result.success(rssVideos)
    }
    return Result.failure(
        catalogRes.exceptionOrNull()
            ?: IllegalStateException("No se pudo conectar con YouTube")
    )
  }

  suspend fun fetchSearchSuggestions(query: String, language: String): List<String> =
      publicCatalog.fetchAutocompleteSuggestions(query, language)

  suspend fun searchGlobal(
      query: String,
      filter: SearchFilterType,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
      kidsSafeMode: Boolean,
  ): Result<SearchBundle> {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) {
      return Result.success(SearchBundle())
    }
    val apiKey = usableApiKey()
    val bearer = authHeader()

    if (apiKey != null || bearer != null) {
      try {
        val typeParam =
            when (filter) {
              SearchFilterType.CHANNELS -> "channel"
              SearchFilterType.PLAYLISTS -> "playlist"
              SearchFilterType.ALL -> "video,channel,playlist"
              else -> "video"
            }
        val durationParam = if (filter == SearchFilterType.SHORTS) "short" else null
        val eventParam = if (filter == SearchFilterType.LIVE) "live" else null
        val searchQuery =
            if (filter == SearchFilterType.SHORTS && !cleanQuery.contains("#shorts", true)) {
              "$cleanQuery #shorts"
            } else cleanQuery

        val resp =
            api.search(
                query = searchQuery,
                type = typeParam,
                videoDuration = durationParam,
                eventType = eventParam,
                regionCode = regionCode.ifBlank { "ES" },
                language = language.ifBlank { "es" },
                safeSearch = if (kidsSafeMode) "strict" else "moderate",
                maxResults = 24,
                apiKey = apiKey,
                bearerAuth = bearer,
            )

        val videoIds = resp.items.mapNotNull { it.id?.videoId }.distinct()
        val channelIds = resp.items.mapNotNull { it.id?.channelId }.distinct()

        val hydratedVideos =
            if (videoIds.isNotEmpty()) {
              api.getVideos(
                      id = videoIds.joinToString(","),
                      apiKey = apiKey,
                      bearerAuth = bearer,
                  )
                  .items
                  .map { it.toDomain(thumbnailQuality, "SEARCH") }
            } else emptyList()

        val hydratedChannels =
            if (channelIds.isNotEmpty()) {
              api.getChannels(
                      id = channelIds.joinToString(","),
                      apiKey = apiKey,
                      bearerAuth = bearer,
                  )
                  .items
                  .map { ch ->
                    YouTubeChannel(
                        id = ch.id,
                        title = ch.snippet?.title.orEmpty(),
                        description = ch.snippet?.description.orEmpty(),
                        avatarUrl = ch.snippet?.thumbnails?.medium?.url
                            ?: ch.snippet?.thumbnails?.default?.url.orEmpty(),
                        subscriberCountText = formatViewCount(ch.statistics?.subscriberCount)
                            .replace("vistas", "suscriptores"),
                        videoCountText = "${ch.statistics?.videoCount ?: "0"} vídeos",
                    )
                  }
            } else emptyList()

        val playlists =
            resp.items
                .filter { it.id?.playlistId != null }
                .map { item ->
                  YouTubePlaylistSummary(
                      id = item.id!!.playlistId!!,
                      title = item.snippet?.title.orEmpty(),
                      channelTitle = item.snippet?.channelTitle.orEmpty(),
                      thumbnailUrl = item.snippet?.thumbnails?.high?.url
                          ?: item.snippet?.thumbnails?.medium?.url.orEmpty(),
                      itemCount = 0,
                      description = item.snippet?.description.orEmpty(),
                  )
                }

        return Result.success(
            SearchBundle(
                videos = hydratedVideos,
                channels = hydratedChannels,
                playlists = playlists,
                usedOfficialApiKey = true,
            )
        )
      } catch (_: Exception) {
        // Fall through to full public YouTube catalog search
      }
    }

    return publicCatalog.searchCatalog(
        query = cleanQuery,
        filter = filter,
        regionCode = regionCode,
        language = language,
        thumbnailQuality = thumbnailQuality,
        kidsSafeMode = kidsSafeMode,
    )
  }

  suspend fun loadComments(videoId: String): List<YouTubeComment> {
    val apiKey = usableApiKey()
    val bearer = authHeader()
    if (apiKey != null || bearer != null) {
      try {
        val official =
            api.getCommentThreads(
                    videoId = videoId,
                    maxResults = 25,
                    apiKey = apiKey,
                    bearerAuth = bearer,
                )
                .items
                .mapNotNull { thread ->
                  val snippet = thread.snippet?.topLevelComment?.snippet ?: return@mapNotNull null
                  YouTubeComment(
                      id = thread.id,
                      authorName = snippet.authorDisplayName ?: "Usuario",
                      authorAvatarUrl = snippet.authorProfileImageUrl.orEmpty(),
                      text = snippet.textOriginal ?: snippet.textDisplay.orEmpty(),
                      likeCountText = (snippet.likeCount ?: 0L).toString(),
                      publishedAtText = snippet.publishedAt?.take(10).orEmpty(),
                  )
                }
        if (official.isNotEmpty()) return official
      } catch (_: Exception) {
      }
    }
    return publicCatalog.fetchPublicComments(videoId)
  }

  suspend fun loadMyYouTubePlaylists(): List<YouTubePlaylistSummary> {
    val bearer = authHeader() ?: return emptyList()
    return try {
      api.getMyPlaylists(bearerAuth = bearer).items.map { item ->
        YouTubePlaylistSummary(
            id = item.id,
            title = item.snippet?.title.orEmpty(),
            channelTitle = item.snippet?.channelTitle ?: "Tu cuenta",
            thumbnailUrl = item.snippet?.thumbnails?.high?.url
                ?: item.snippet?.thumbnails?.medium?.url.orEmpty(),
            itemCount = item.contentDetails?.itemCount ?: 0,
            description = item.snippet?.description.orEmpty(),
        )
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun loadMyYouTubeChannel(): MyYouTubeChannelInfo? {
    val bearer = authHeader() ?: return null
    return try {
      val item = api.getMyChannels(bearerAuth = bearer).items.firstOrNull() ?: return null
      val sn = item.snippet
      val stats = item.statistics
      val related = item.contentDetails?.relatedPlaylists
      MyYouTubeChannelInfo(
          id = item.id,
          title = sn?.title.orEmpty(),
          description = sn?.description.orEmpty(),
          avatarUrl = sn?.thumbnails?.high?.url
              ?: sn?.thumbnails?.medium?.url
              ?: sn?.thumbnails?.default?.url.orEmpty(),
          subscriberCountText = stats?.subscriberCount?.let { "$it suscriptores" }.orEmpty(),
          videoCountText = stats?.videoCount?.let { "$it vídeos" }.orEmpty(),
          uploadsPlaylistId = related?.uploads.orEmpty(),
          likesPlaylistId = related?.likes.orEmpty(),
      )
    } catch (_: Exception) {
      null
    }
  }

  suspend fun loadMyYouTubeSubscriptions(): List<YouTubeChannel> {
    val bearer = authHeader() ?: return emptyList()
    return try {
      val items = api.getMySubscriptions(bearerAuth = bearer).items
      subscriptionIdByChannelId.clear()
      items.mapNotNull { sub ->
        val chId = sub.snippet?.resourceId?.channelId ?: return@mapNotNull null
        if (sub.id.isNotBlank()) {
          subscriptionIdByChannelId[chId] = sub.id
        }
        YouTubeChannel(
            id = chId,
            title = sub.snippet.title.orEmpty(),
            description = sub.snippet.description.orEmpty(),
            avatarUrl = sub.snippet.thumbnails?.medium?.url
                ?: sub.snippet.thumbnails?.default?.url.orEmpty(),
            subscriberCountText = "Suscrito en YouTube",
            videoCountText = "",
        )
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun loadPlaylistVideos(
      playlistId: String,
      thumbnailQuality: ThumbnailQuality = ThumbnailQuality.HIGH,
  ): Result<List<YouTubeVideo>> {
    if (playlistId.isBlank()) return Result.success(emptyList())
    val bearer = authHeader()
    val apiKey = usableApiKey()
    if (bearer == null && apiKey == null) {
      return Result.failure(IllegalStateException("Se requiere autorización OAuth 2.0 o clave de API para leer la lista."))
    }
    return try {
      val items =
          api.getPlaylistItems(
                  playlistId = playlistId,
                  apiKey = apiKey,
                  bearerAuth = bearer,
              )
              .items
      val ids =
          items.mapNotNull { item ->
            item.contentDetails?.videoId ?: item.snippet?.resourceId?.videoId
          }.distinct()
      if (ids.isEmpty()) return Result.success(emptyList())

      val detailedById =
          runCatching {
            api.getVideos(
                    id = ids.take(50).joinToString(","),
                    apiKey = apiKey,
                    bearerAuth = bearer,
                )
                .items
                .associateBy { it.id }
          }.getOrDefault(emptyMap())

      val videos =
          items.mapNotNull { item ->
            val vid = item.contentDetails?.videoId ?: item.snippet?.resourceId?.videoId ?: return@mapNotNull null
            val detailed = detailedById[vid]
            if (detailed != null) {
              detailed.toDomain(thumbnailQuality, "PLAYLIST")
            } else {
              val sn = item.snippet ?: return@mapNotNull null
              val title = sn.title.orEmpty()
              if (title == "Deleted video" || title == "Private video") return@mapNotNull null
              val fallbackThumb =
                  sn.thumbnails?.maxres?.url
                      ?: sn.thumbnails?.high?.url
                      ?: sn.thumbnails?.medium?.url
                      ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
              YouTubeVideo(
                  id = vid,
                  title = title,
                  description = sn.description.orEmpty(),
                  channelId = sn.videoOwnerChannelId ?: sn.channelId.orEmpty(),
                  channelTitle = sn.videoOwnerChannelTitle ?: sn.channelTitle.orEmpty(),
                  channelAvatarUrl = "",
                  thumbnailUrl = pickThumbnailUrl(vid, fallbackThumb, thumbnailQuality),
                  publishedAtText = (item.contentDetails?.videoPublishedAt ?: sn.publishedAt)?.take(10).orEmpty(),
                  viewCountText = "",
                  likeCountText = "",
                  durationText = "",
                  durationSeconds = 0,
                  categoryLabel = "PLAYLIST",
              )
            }
          }
      Result.success(videos)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadMyLikedVideos(
      thumbnailQuality: ThumbnailQuality = ThumbnailQuality.HIGH,
  ): List<YouTubeVideo> {
    val bearer = authHeader() ?: return emptyList()
    return try {
      api.getVideos(
              myRating = "like",
              maxResults = 30,
              bearerAuth = bearer,
          )
          .items
          .map { it.toDomain(thumbnailQuality, "LIKED") }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun subscribeWithOAuth(channelId: String): Boolean {
    val bearer = authHeader() ?: return false
    if (!channelId.startsWith("UC")) return false
    return try {
      val created =
          api.insertSubscription(
              body =
                  YtSubscriptionInsertRequest(
                      snippet =
                          YtSubscriptionInsertSnippet(
                              resourceId = YtResourceId(kind = "youtube#channel", channelId = channelId)
                          )
                  ),
              bearerAuth = bearer,
          )
      if (created.id.isNotBlank()) {
        subscriptionIdByChannelId[channelId] = created.id
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  suspend fun unsubscribeWithOAuth(channelId: String): Boolean {
    val bearer = authHeader() ?: return false
    var subId = subscriptionIdByChannelId[channelId]
    if (subId.isNullOrBlank()) {
      loadMyYouTubeSubscriptions()
      subId = subscriptionIdByChannelId[channelId]
    }
    if (subId.isNullOrBlank()) return false
    return try {
      api.deleteSubscription(subscriptionId = subId, bearerAuth = bearer)
      subscriptionIdByChannelId.remove(channelId)
      true
    } catch (_: Exception) {
      false
    }
  }

  suspend fun rateVideoWithOAuth(videoId: String, like: Boolean): Boolean {
    val bearer = authHeader() ?: return false
    return try {
      api.rateVideo(videoId = videoId, rating = if (like) "like" else "none", bearerAuth = bearer)
      true
    } catch (_: Exception) {
      false
    }
  }

  suspend fun addVideoToYouTubePlaylist(playlistId: String, videoId: String): Boolean {
    val bearer = authHeader() ?: return false
    return try {
      api.insertPlaylistItem(
          body =
              YtPlaylistItemInsertRequest(
                  snippet =
                      YtPlaylistItemInsertSnippet(
                          playlistId = playlistId,
                          resourceId = YtResourceId(kind = "youtube#video", videoId = videoId),
                      )
              ),
          bearerAuth = bearer,
      )
      true
    } catch (_: Exception) {
      false
    }
  }

  suspend fun loadVideoDetailsAndComments(
      videoId: String,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
  ): VideoDetailsBundle? {
    val publicDetails =
        publicCatalog.fetchVideoDetailsAndComments(
            videoId = videoId,
            regionCode = regionCode,
            language = language,
            thumbnailQuality = thumbnailQuality,
        )
    val enrichedDetails =
        if (publicDetails != null &&
            (publicDetails.channelTitle.isBlank() ||
                publicDetails.channelTitle.equals("YouTube Shorts", ignoreCase = true) ||
                publicDetails.channelTitle.equals("YouTube", ignoreCase = true))
        ) {
          val oembed = rssFallback.fetchOEmbedMetadata(videoId)
          if (oembed != null && oembed.channelTitle.isNotBlank()) {
            publicDetails.copy(
                channelTitle = oembed.channelTitle,
                title = publicDetails.title.ifBlank { oembed.title },
            )
          } else publicDetails
        } else if (publicDetails == null) {
          val oembed = rssFallback.fetchOEmbedMetadata(videoId)
          if (oembed != null) {
            VideoDetailsBundle(
                videoId = videoId,
                title = oembed.title,
                channelTitle = oembed.channelTitle,
            )
          } else null
        } else publicDetails

    if (enrichedDetails != null && enrichedDetails.comments.isNotEmpty()) {
      return enrichedDetails
    }
    val apiComments = loadComments(videoId)
    return enrichedDetails?.copy(comments = apiComments)
        ?: if (apiComments.isNotEmpty()) {
          VideoDetailsBundle(videoId = videoId, comments = apiComments)
        } else null
  }

  suspend fun loadChannelPage(
      channelIdOrHandle: String,
      channelNameHint: String,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
  ): Result<ChannelPageBundle> =
      publicCatalog.fetchChannelPage(
          channelIdOrHandle = channelIdOrHandle,
          channelNameHint = channelNameHint,
          regionCode = regionCode,
          language = language,
          thumbnailQuality = thumbnailQuality,
      )

  suspend fun loadPersonalizedHomeFeed(
      subscriptions: List<ChannelSubscription>,
      libraryEntries: List<LibraryEntry>,
      searchHistory: List<SearchHistoryEntry>,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
      kidsSafeMode: Boolean,
  ): Result<List<YouTubeVideo>> = coroutineScope {
    val subUploadsDeferred =
        subscriptions.filter { it.channelId.startsWith("UC") }.take(4).map { sub ->
          async { rssFallback.fetchChannelFeed(sub.channelId, FeedCategory.ALL) }
        }

    val interestQueries = buildList {
      searchHistory.firstOrNull()?.query?.takeIf { it.isNotBlank() }?.let { add(it) }
      val likedOrWatched =
          libraryEntries
              .sortedByDescending { if (it.liked) 2 else 1 }
              .mapNotNull { entry ->
                entry.channelTitle.takeIf { it.isNotBlank() && it != "YouTube" }
                    ?: entry.title.split(" ").take(3).joinToString(" ").takeIf { it.isNotBlank() }
              }
              .distinct()
      addAll(likedOrWatched.take(2))
    }.distinct().take(2)

    val interestDeferred =
        interestQueries.map { q ->
          async {
            publicCatalog.searchCatalog(
                query = q,
                filter = SearchFilterType.VIDEOS,
                regionCode = regionCode,
                language = language,
                thumbnailQuality = thumbnailQuality,
                kidsSafeMode = kidsSafeMode,
            ).getOrNull()?.videos.orEmpty().take(8)
          }
        }

    val baseFeedDeferred = async {
      loadFeed(
          category = FeedCategory.ALL,
          regionCode = regionCode,
          language = language,
          thumbnailQuality = thumbnailQuality,
          kidsSafeMode = kidsSafeMode,
      )
    }

    val subUploads = subUploadsDeferred.awaitAll().flatten()
    val interestVideos = interestDeferred.awaitAll().flatten()
    val baseResult = baseFeedDeferred.await()

    val watchedIds = libraryEntries.filter { it.watched }.map { it.videoId }.toSet()
    val combined =
        (subUploads + interestVideos + baseResult.getOrNull().orEmpty())
            .distinctBy { it.id }
            .sortedBy { if (it.id in watchedIds) 1 else 0 }

    if (combined.isNotEmpty()) {
      Result.success(combined)
    } else {
      baseResult
    }
  }

  suspend fun loadSubscriptionUploadNotifications(
      subscriptions: List<ChannelSubscription>,
  ): List<YouTubeVideo> = coroutineScope {
    val ucSubs = subscriptions.filter { it.channelId.startsWith("UC") && it.notificationsEnabled }.take(6)
    if (ucSubs.isEmpty()) return@coroutineScope emptyList()
    ucSubs.map { sub ->
      async { rssFallback.fetchChannelFeed(sub.channelId, FeedCategory.ALL).take(2) }
    }.awaitAll().flatten().sortedByDescending { it.publishedAtText }
  }

  suspend fun hydrateVideoById(videoId: String): YouTubeVideo? {
    val apiKey = usableApiKey()
    val bearer = authHeader()
    if (apiKey != null || bearer != null) {
      try {
        val item = api.getVideos(id = videoId, apiKey = apiKey, bearerAuth = bearer).items.firstOrNull()
        if (item != null) return item.toDomain(ThumbnailQuality.HIGH, "DIRECT")
      } catch (_: Exception) {
      }
    }
    return rssFallback.fetchOEmbedMetadata(videoId)
  }

  private fun YtVideoItem.toDomain(
      quality: ThumbnailQuality,
      categoryLabel: String,
  ): YouTubeVideo {
    val sn = snippet
    val durationSec = parseIso8601Duration(contentDetails?.duration)
    val durationStr = formatDuration(durationSec)
    val embedW = player?.embedWidth ?: 16
    val embedH = player?.embedHeight ?: 9
    val ratio = if (embedH > 0) embedW.toFloat() / embedH.toFloat() else 16f / 9f
    val isLive = sn?.liveBroadcastContent == "live" || liveStreamingDetails?.concurrentViewers != null
    val isShort =
        ratio < 1f ||
            (durationSec in 1..60 &&
                ((sn?.title?.contains("#short", true) == true) ||
                    (sn?.description?.contains("#short", true) == true)))

    val defaultThumb =
        sn?.thumbnails?.maxres?.url
            ?: sn?.thumbnails?.high?.url
            ?: sn?.thumbnails?.medium?.url
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"

    return YouTubeVideo(
        id = id,
        title = sn?.title.orEmpty(),
        description = sn?.description.orEmpty(),
        channelId = sn?.channelId.orEmpty(),
        channelTitle = sn?.channelTitle.orEmpty(),
        channelAvatarUrl = "",
        thumbnailUrl = pickThumbnailUrl(id, defaultThumb, quality),
        publishedAtText = sn?.publishedAt?.take(10).orEmpty(),
        viewCountText =
            if (isLive && liveStreamingDetails?.concurrentViewers != null) {
              "${liveStreamingDetails.concurrentViewers} viendo ahora"
            } else {
              formatViewCount(statistics?.viewCount)
            },
        likeCountText = statistics?.likeCount.orEmpty(),
        durationText = if (isLive) "EN DIRECTO" else durationStr,
        durationSeconds = durationSec,
        aspectRatio = if (isShort) 9f / 16f else ratio,
        isShort = isShort,
        isLive = isLive,
        categoryLabel = categoryLabel,
    )
  }

  private fun pickThumbnailUrl(
      videoId: String,
      fallback: String,
      quality: ThumbnailQuality,
  ): String =
      when (quality) {
        ThumbnailQuality.LOW -> "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
        ThumbnailQuality.MEDIUM -> "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        ThumbnailQuality.HIGH -> fallback.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
      }
}

fun parseIso8601Duration(iso: String?): Int {
  if (iso.isNullOrBlank()) return 0
  val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
  val match = regex.matchEntire(iso) ?: return 0
  val h = match.groupValues[1].toIntOrNull() ?: 0
  val m = match.groupValues[2].toIntOrNull() ?: 0
  val s = match.groupValues[3].toIntOrNull() ?: 0
  return h * 3600 + m * 60 + s
}

fun formatDuration(totalSeconds: Int): String {
  if (totalSeconds <= 0) return ""
  val h = totalSeconds / 3600
  val m = (totalSeconds % 3600) / 60
  val s = totalSeconds % 60
  return if (h > 0) String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(java.util.Locale.US, "%d:%02d", m, s)
}
