package com.example.data.remote

import com.example.model.FeedCategory
import com.example.model.SearchFilterType
import com.example.model.ThumbnailQuality
import com.example.model.YouTubeChannel
import com.example.model.YouTubeComment
import com.example.model.YouTubePlaylistSummary
import com.example.model.YouTubeVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class VideoDetailsBundle(
    val videoId: String,
    val title: String = "",
    val description: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val channelAvatarUrl: String = "",
    val subscriberCountText: String = "",
    val viewCountText: String = "",
    val likeCountText: String = "",
    val publishedAtText: String = "",
    val relatedVideos: List<YouTubeVideo> = emptyList(),
    val comments: List<YouTubeComment> = emptyList(),
)

data class ChannelPageBundle(
    val channel: YouTubeChannel,
    val bannerUrl: String = "",
    val videos: List<YouTubeVideo> = emptyList(),
    val shorts: List<YouTubeVideo> = emptyList(),
)

class YouTubePublicCatalog(private val client: OkHttpClient) {

  private val userAgent =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

  suspend fun fetchCategoryVideos(
      category: FeedCategory,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
      kidsSafeMode: Boolean,
  ): Result<List<YouTubeVideo>> = withContext(Dispatchers.IO) {
    try {
      val gl = regionCode.ifBlank { "ES" }.uppercase()
      val hl = language.ifBlank { "es" }.lowercase()
      val (query, filter) = categoryQueryAndFilter(category, hl, kidsSafeMode)
      val bundle = searchCatalogInternal(query, filter, gl, hl, thumbnailQuality)
      val videos =
          if (category == FeedCategory.SHORTS) {
            val realShorts = bundle.videos.filter { it.isShort || it.durationSeconds in 1..65 }
            val chosen = if (realShorts.isNotEmpty()) realShorts else bundle.videos
            chosen.map {
              if (it.isShort) it
              else it.copy(isShort = true, aspectRatio = 9f / 16f, categoryLabel = FeedCategory.SHORTS.name)
            }
          } else {
            bundle.videos.map {
              if (it.categoryLabel.isBlank()) it.copy(categoryLabel = category.name) else it
            }
          }
      if (videos.isNotEmpty()) Result.success(videos)
      else Result.failure(IllegalStateException("Sin resultados del catálogo público de YouTube"))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun searchCatalog(
      query: String,
      filter: SearchFilterType,
      regionCode: String,
      language: String,
      thumbnailQuality: ThumbnailQuality,
      kidsSafeMode: Boolean,
  ): Result<SearchBundle> = withContext(Dispatchers.IO) {
    try {
      val gl = regionCode.ifBlank { "ES" }.uppercase()
      val hl = language.ifBlank { "es" }.lowercase()
      val effectiveQuery =
          buildString {
            append(query.trim())
            if (filter == SearchFilterType.SHORTS && !query.contains("shorts", ignoreCase = true)) {
              append(" #shorts")
            }
            if (kidsSafeMode && !query.contains("kids", ignoreCase = true)) {
              append(" family friendly")
            }
          }.trim()
      val bundle = searchCatalogInternal(effectiveQuery, filter, gl, hl, thumbnailQuality)
      Result.success(bundle)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun fetchAutocompleteSuggestions(
      query: String,
      language: String,
  ): List<String> = withContext(Dispatchers.IO) {
    val clean = query.trim()
    if (clean.isEmpty()) return@withContext emptyList()
    try {
      val encoded = URLEncoder.encode(clean, "UTF-8")
      val hl = language.ifBlank { "es" }.lowercase()
      val url =
          "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&hl=$hl&q=$encoded"
      val req =
          Request.Builder()
              .url(url)
              .header("User-Agent", userAgent)
              .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@withContext emptyList()
        val body = resp.body?.string().orEmpty()
        val arr = JSONArray(body)
        val suggestionsArr = arr.optJSONArray(1) ?: return@withContext emptyList()
        buildList {
          for (i in 0 until suggestionsArr.length()) {
            val s = suggestionsArr.optString(i)
            if (s.isNotBlank()) add(s)
          }
        }.take(10)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  suspend fun fetchVideoDetailsAndComments(
      videoId: String,
      regionCode: String = "ES",
      language: String = "es",
      thumbnailQuality: ThumbnailQuality = ThumbnailQuality.HIGH,
  ): VideoDetailsBundle? = withContext(Dispatchers.IO) {
    try {
      val gl = regionCode.ifBlank { "ES" }.uppercase()
      val hl = language.ifBlank { "es" }.lowercase()
      val watchHtml = fetchWatchHtml("https://www.youtube.com/watch?v=$videoId&hl=$hl&gl=$gl", hl, gl)
      if (watchHtml.isBlank()) return@withContext null

      val initialStr = extractYtInitialDataJson(watchHtml) ?: return@withContext null
      val root = JSONObject(initialStr)

      var title = ""
      var description = ""
      var channelId = ""
      var channelTitle = ""
      var channelAvatar = ""
      var subCount = ""
      var viewCount = ""
      var likeCount = ""
      var publishedAt = ""
      val relatedVideos = mutableListOf<YouTubeVideo>()

      // Extract primary & secondary info
      val primaryInfo = findFirstObjectNamed(root, "videoPrimaryInfoRenderer")
      if (primaryInfo != null) {
        title = extractText(primaryInfo.optJSONObject("title"))
        publishedAt = extractText(primaryInfo.optJSONObject("dateText"))
            .ifBlank { extractText(primaryInfo.optJSONObject("relativeDateText")) }
        val vcObj = primaryInfo.optJSONObject("viewCount")?.optJSONObject("videoViewCountRenderer")
        viewCount = extractText(vcObj?.optJSONObject("shortViewCountText"))
            .ifBlank { extractText(vcObj?.optJSONObject("viewCount")) }
        likeCount = extractLikeCountFromNode(primaryInfo)
      }

      val secondaryInfo = findFirstObjectNamed(root, "videoSecondaryInfoRenderer")
      if (secondaryInfo != null) {
        description = extractText(secondaryInfo.optJSONObject("attributedDescription"))
            .ifBlank {
              secondaryInfo.optJSONObject("attributedDescription")?.optString("content").orEmpty()
            }
            .ifBlank { extractText(secondaryInfo.optJSONObject("description")) }
        val owner = secondaryInfo.optJSONObject("owner")?.optJSONObject("videoOwnerRenderer")
        if (owner != null) {
          channelTitle = extractText(owner.optJSONObject("title"))
          channelId = owner.optJSONObject("navigationEndpoint")
              ?.optJSONObject("browseEndpoint")
              ?.optString("browseId")
              .orEmpty()
          subCount = extractText(owner.optJSONObject("subscriberCountText"))
          val thumbs = owner.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
          if (thumbs != null && thumbs.length() > 0) {
            val rawAv = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty()
            channelAvatar = if (rawAv.startsWith("//")) "https:$rawAv" else rawAv
          }
        }
      }

      if (likeCount.isBlank()) {
        likeCount = extractLikeCountRecursive(root)
      }

      // Collect related videos from secondaryResults
      val secondaryResults = findFirstObjectNamed(root, "secondaryResults")
      if (secondaryResults != null) {
        val dummyChannels = mutableListOf<YouTubeChannel>()
        val dummyPlaylists = mutableListOf<YouTubePlaylistSummary>()
        walkInitialData(secondaryResults, relatedVideos, dummyChannels, dummyPlaylists, thumbnailQuality, SearchFilterType.ALL)
      }

      val comments = loadCommentsUsingWatchHtml(watchHtml, root, gl, hl, videoId)

      VideoDetailsBundle(
          videoId = videoId,
          title = title,
          description = description,
          channelId = channelId,
          channelTitle = channelTitle,
          channelAvatarUrl = channelAvatar,
          subscriberCountText = subCount,
          viewCountText = viewCount,
          likeCountText = likeCount,
          publishedAtText = publishedAt,
          relatedVideos = relatedVideos.filter { it.id != videoId }.distinctBy { it.id }.take(15),
          comments = comments,
      )
    } catch (_: Exception) {
      null
    }
  }

  suspend fun fetchPublicComments(videoId: String): List<YouTubeComment> =
      withContext(Dispatchers.IO) {
        try {
          val watchHtml = fetchWatchHtml("https://www.youtube.com/watch?v=$videoId&hl=es&gl=ES", "es", "ES")
          if (watchHtml.isBlank()) return@withContext emptyList()
          val initialJson = extractYtInitialDataJson(watchHtml) ?: return@withContext emptyList()
          val root = JSONObject(initialJson)
          loadCommentsUsingWatchHtml(watchHtml, root, "ES", "es", videoId)
        } catch (_: Exception) {
          emptyList()
        }
      }

  suspend fun fetchChannelPage(
      channelIdOrHandle: String,
      channelNameHint: String,
      regionCode: String = "ES",
      language: String = "es",
      thumbnailQuality: ThumbnailQuality = ThumbnailQuality.HIGH,
  ): Result<ChannelPageBundle> = withContext(Dispatchers.IO) {
    try {
      val gl = regionCode.ifBlank { "ES" }.uppercase()
      val hl = language.ifBlank { "es" }.lowercase()

      var resolvedChannelId = channelIdOrHandle.trim()
      if (resolvedChannelId.isBlank() || (!resolvedChannelId.startsWith("UC") && !resolvedChannelId.startsWith("@"))) {
        if (channelNameHint.isNotBlank()) {
          val found = searchCatalogInternal(channelNameHint, SearchFilterType.CHANNELS, gl, hl, thumbnailQuality)
              .channels.firstOrNull()
          if (found != null && found.id.isNotBlank()) {
            resolvedChannelId = found.id
          }
        }
      }

      if (resolvedChannelId.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Canal no encontrado"))
      }

      val baseUrl =
          if (resolvedChannelId.startsWith("@")) "https://www.youtube.com/$resolvedChannelId"
          else "https://www.youtube.com/channel/$resolvedChannelId"

      val videosHtml = fetchWatchHtml("$baseUrl/videos?hl=$hl&gl=$gl", hl, gl)
      val videosJsonStr = extractYtInitialDataJson(videosHtml)
      val videosRoot = videosJsonStr?.let { JSONObject(it) }

      val channelVideos = mutableListOf<YouTubeVideo>()
      var channelTitle = channelNameHint.ifBlank { "Canal de YouTube" }
      var channelDesc = ""
      var channelAvatar = ""
      var bannerUrl = ""
      var subText = ""
      var videoCountText = ""
      var canonicalId = resolvedChannelId

      if (videosRoot != null) {
        val header = findFirstObjectNamed(videosRoot, "c4TabbedHeaderRenderer")
        val pageHeader = findFirstObjectNamed(videosRoot, "pageHeaderViewModel")
        val metadata = findFirstObjectNamed(videosRoot, "channelMetadataRenderer")

        if (metadata != null) {
          canonicalId = metadata.optString("externalId").ifBlank { canonicalId }
          channelTitle = metadata.optString("title").ifBlank { channelTitle }
          channelDesc = metadata.optString("description")
          val avThumbs = metadata.optJSONObject("avatar")?.optJSONArray("thumbnails")
          if (avThumbs != null && avThumbs.length() > 0) {
            channelAvatar = avThumbs.optJSONObject(avThumbs.length() - 1)?.optString("url").orEmpty()
          }
        }
        if (header != null) {
          channelTitle = header.optString("title").ifBlank { channelTitle }
          subText = extractText(header.optJSONObject("subscriberCountText")).ifBlank { subText }
          val bThumbs = header.optJSONObject("banner")?.optJSONArray("thumbnails")
          if (bThumbs != null && bThumbs.length() > 0) {
            bannerUrl = bThumbs.optJSONObject(bThumbs.length() - 1)?.optString("url").orEmpty()
          }
          if (channelAvatar.isBlank()) {
            val avThumbs = header.optJSONObject("avatar")?.optJSONArray("thumbnails")
            if (avThumbs != null && avThumbs.length() > 0) {
              channelAvatar = avThumbs.optJSONObject(avThumbs.length() - 1)?.optString("url").orEmpty()
            }
          }
        }
        if (pageHeader != null) {
          val pTitle = pageHeader.optJSONObject("title")?.optJSONObject("dynamicTextViewModel")
              ?.optJSONObject("text")?.optString("content").orEmpty()
          if (pTitle.isNotBlank()) channelTitle = pTitle
          val metaRows = pageHeader.optJSONObject("metadata")?.optJSONObject("contentMetadataViewModel")
              ?.optJSONArray("metadataRows")
          if (metaRows != null) {
            for (r in 0 until metaRows.length()) {
              val parts = metaRows.optJSONObject(r)?.optJSONArray("metadataParts") ?: continue
              for (p in 0 until parts.length()) {
                val txt = parts.optJSONObject(p)?.optJSONObject("text")?.optString("content").orEmpty()
                if (txt.contains("suscriptor", true) || txt.contains("subscriber", true)) subText = txt
                else if (txt.contains("vídeo", true) || txt.contains("video", true)) videoCountText = txt
              }
            }
          }
          if (channelAvatar.isBlank()) {
            val src = pageHeader.optJSONObject("image")?.optJSONObject("decoratedAvatarViewModel")
                ?.optJSONObject("avatar")?.optJSONObject("avatarViewModel")
                ?.optJSONObject("image")?.optJSONArray("sources")
            if (src != null && src.length() > 0) {
              channelAvatar = src.optJSONObject(src.length() - 1)?.optString("url").orEmpty()
            }
          }
          if (bannerUrl.isBlank()) {
            val bSrc = pageHeader.optJSONObject("banner")?.optJSONObject("imageBannerViewModel")
                ?.optJSONObject("image")?.optJSONArray("sources")
            if (bSrc != null && bSrc.length() > 0) {
              bannerUrl = bSrc.optJSONObject(bSrc.length() - 1)?.optString("url").orEmpty()
            }
          }
        }

        val chList = mutableListOf<YouTubeChannel>()
        val plList = mutableListOf<YouTubePlaylistSummary>()
        walkInitialData(videosRoot, channelVideos, chList, plList, thumbnailQuality, SearchFilterType.VIDEOS)
      }

      // Fetch Shorts tab of channel
      val channelShorts = mutableListOf<YouTubeVideo>()
      val shortsHtml = fetchWatchHtml("$baseUrl/shorts?hl=$hl&gl=$gl", hl, gl)
      val shortsJsonStr = extractYtInitialDataJson(shortsHtml)
      if (shortsJsonStr != null) {
        val chList = mutableListOf<YouTubeChannel>()
        val plList = mutableListOf<YouTubePlaylistSummary>()
        walkInitialData(JSONObject(shortsJsonStr), channelShorts, chList, plList, thumbnailQuality, SearchFilterType.SHORTS)
      }

      // Populate missing channelTitle/channelId on parsed channel videos
      val hydratedVideos =
          channelVideos
              .filter { !it.isShort }
              .distinctBy { it.id }
              .map {
                it.copy(
                    channelId = it.channelId.ifBlank { canonicalId },
                    channelTitle = if (it.channelTitle == "YouTube" || it.channelTitle.isBlank()) channelTitle else it.channelTitle,
                    channelAvatarUrl = it.channelAvatarUrl.ifBlank { channelAvatar },
                )
              }
      val hydratedShorts =
          channelShorts
              .distinctBy { it.id }
              .map {
                it.copy(
                    channelId = it.channelId.ifBlank { canonicalId },
                    channelTitle = channelTitle,
                    channelAvatarUrl = channelAvatar,
                    isShort = true,
                    aspectRatio = 9f / 16f,
                )
              }

      Result.success(
          ChannelPageBundle(
              channel = YouTubeChannel(
                  id = canonicalId,
                  title = channelTitle,
                  description = channelDesc,
                  avatarUrl = channelAvatar,
                  subscriberCountText = subText,
                  videoCountText = videoCountText.ifBlank { "${hydratedVideos.size} vídeos" },
              ),
              bannerUrl = bannerUrl,
              videos = hydratedVideos,
              shorts = hydratedShorts,
          )
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun fetchWatchHtml(url: String, hl: String, gl: String): String {
    val req =
        Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept-Language", "$hl-$gl,$hl;q=0.9,en;q=0.8")
            .header("Cookie", "SOCS=CAESHAgBEhJnd3NfMjAyMzA4MTAtMF9SQzIaAmVzIAEaBgiA_LyaBg; PREF=hl=$hl&gl=$gl")
            .build()
    return client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) ""
      else resp.body?.string().orEmpty()
    }
  }

  private fun loadCommentsUsingWatchHtml(
      watchHtml: String,
      root: JSONObject,
      gl: String,
      hl: String,
      videoId: String,
  ): List<YouTubeComment> {
    val directComments = parseCommentsFromNextResponse(root)
    if (directComments.isNotEmpty()) return directComments

    val apiKey =
        Regex(""""INNERTUBE_API_KEY"\s*:\s*"([^"]+)"""")
            .find(watchHtml)
            ?.groupValues
            ?.getOrNull(1)
            ?.takeIf { it.isNotBlank() }
            ?: return emptyList()
    val clientVersion =
        Regex(""""INNERTUBE_CLIENT_VERSION"\s*:\s*"([^"]+)"""")
            .find(watchHtml)
            ?.groupValues
            ?.getOrNull(1)
            ?.ifBlank { "2.20250101.00.00" }
            ?: "2.20250101.00.00"
    val visitorData =
        Regex(""""VISITOR_DATA"\s*:\s*"([^"]+)"""")
            .find(watchHtml)
            ?.groupValues
            ?.getOrNull(1)
            ?: Regex(""""visitorData"\s*:\s*"([^"]+)"""")
                .find(watchHtml)
                ?.groupValues
                ?.getOrNull(1)
                .orEmpty()

    var continuationToken = findCommentsContinuationToken(root)

    // Fallback: Shorts page sometimes exposes engagement-panel-comments-section token
    if (continuationToken == null) {
      val shortsHtml = fetchWatchHtml("https://www.youtube.com/shorts/$videoId?hl=$hl&gl=$gl", hl, gl)
      val shortsJson = extractYtInitialDataJson(shortsHtml)
      if (shortsJson != null) {
        val sRoot = JSONObject(shortsJson)
        val sDirect = parseCommentsFromNextResponse(sRoot)
        if (sDirect.isNotEmpty()) return sDirect
        continuationToken = findCommentsContinuationToken(sRoot)
      }
    }

    if (continuationToken == null) return emptyList()

    val clientObj =
        JSONObject()
            .put("clientName", "WEB")
            .put("clientVersion", clientVersion)
            .put("hl", hl)
            .put("gl", gl)
    if (visitorData.isNotBlank()) {
      clientObj.put("visitorData", visitorData)
    }

    val payload =
        JSONObject()
            .put("context", JSONObject().put("client", clientObj))
            .put("continuation", continuationToken)
            .toString()

    val mediaType = "application/json; charset=utf-8".toMediaType()
    val reqBuilder =
        Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/next?key=$apiKey")
            .post(payload.toRequestBody(mediaType))
            .header("User-Agent", userAgent)
            .header("Origin", "https://www.youtube.com")
            .header("Referer", "https://www.youtube.com/watch?v=$videoId")
    if (visitorData.isNotBlank()) {
      reqBuilder.header("X-Goog-Visitor-Id", visitorData)
    }

    val nextBody =
        client.newCall(reqBuilder.build()).execute().use { resp ->
          if (!resp.isSuccessful) return emptyList()
          resp.body?.string().orEmpty()
        }
    return parseCommentsFromNextResponse(JSONObject(nextBody))
  }

  private fun findCommentsContinuationToken(node: Any?): String? {
    when (node) {
      is JSONObject -> {
        val sectionId = node.optString("sectionIdentifier")
        val panelId = node.optString("panelIdentifier")
        if (sectionId == "comment-item-section" || panelId == "engagement-panel-comments-section") {
          val tokenInSubtree = findFirstContinuationTokenInNode(node)
          if (tokenInSubtree != null) return tokenInSubtree
        }
        val keys = node.keys()
        while (keys.hasNext()) {
          val found = findCommentsContinuationToken(node.opt(keys.next()))
          if (found != null) return found
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          val found = findCommentsContinuationToken(node.opt(i))
          if (found != null) return found
        }
      }
    }
    return null
  }

  private fun findFirstContinuationTokenInNode(node: Any?): String? {
    when (node) {
      is JSONObject -> {
        node.optJSONObject("continuationCommand")?.optString("token")?.takeIf { it.isNotBlank() }?.let {
          return it
        }
        val keys = node.keys()
        while (keys.hasNext()) {
          val found = findFirstContinuationTokenInNode(node.opt(keys.next()))
          if (found != null) return found
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          val found = findFirstContinuationTokenInNode(node.opt(i))
          if (found != null) return found
        }
      }
    }
    return null
  }

  private fun parseCommentsFromNextResponse(root: JSONObject): List<YouTubeComment> {
    val list = mutableListOf<YouTubeComment>()
    collectCommentsRecursive(root, list)
    return list.distinctBy { it.id }.take(30)
  }

  private fun collectCommentsRecursive(
      node: Any?,
      out: MutableList<YouTubeComment>,
  ) {
    when (node) {
      is JSONObject -> {
        node.optJSONObject("commentEntityPayload")?.let { cep ->
          val props = cep.optJSONObject("properties")
          val author = cep.optJSONObject("author")
          val toolbar = cep.optJSONObject("toolbar")
          val text = props?.optJSONObject("content")?.optString("content").orEmpty()
          val name = author?.optString("displayName").orEmpty().ifBlank { "Usuario" }
          val id = props?.optString("commentId").orEmpty().ifBlank { "${name}_${text.hashCode()}" }
          if (text.isNotBlank()) {
            out.add(
                YouTubeComment(
                    id = id,
                    authorName = name,
                    authorAvatarUrl = author?.optString("avatarThumbnailUrl").orEmpty(),
                    text = text,
                    likeCountText = toolbar?.optString("likeCountNotliked").orEmpty()
                        .ifBlank { toolbar?.optString("likeCountLiked").orEmpty() },
                    publishedAtText = props?.optString("publishedTime").orEmpty(),
                )
            )
          }
        }
        node.optJSONObject("commentRenderer")?.let { cr ->
          val id = cr.optString("commentId").ifBlank { cr.hashCode().toString() }
          val author = extractText(cr.optJSONObject("authorText")).ifBlank { "Usuario" }
          val text = extractText(cr.optJSONObject("contentText"))
          val published = extractText(cr.optJSONObject("publishedTimeText"))
          val likes = extractText(cr.optJSONObject("voteCount"))
          val av = cr.optJSONObject("authorThumbnail")?.optJSONArray("thumbnails")
              ?.optJSONObject(0)?.optString("url").orEmpty()
          if (text.isNotBlank()) {
            out.add(
                YouTubeComment(
                    id = id,
                    authorName = author,
                    authorAvatarUrl = av,
                    text = text,
                    likeCountText = likes,
                    publishedAtText = published,
                )
            )
          }
        }
        val keys = node.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          if (k == "commentEntityPayload" || k == "commentRenderer") continue
          collectCommentsRecursive(node.opt(k), out)
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          collectCommentsRecursive(node.opt(i), out)
        }
      }
    }
  }

  private fun extractLikeCountFromNode(node: JSONObject): String {
    val found = extractLikeCountRecursive(node)
    return found
  }

  private fun extractLikeCountRecursive(node: Any?): String {
    when (node) {
      is JSONObject -> {
        node.optJSONObject("segmentedLikeDislikeButtonViewModel")
            ?.optJSONObject("likeButtonViewModel")
            ?.optJSONObject("likeButtonViewModel")
            ?.optJSONObject("toggleButtonViewModel")
            ?.optJSONObject("toggleButtonViewModel")
            ?.optJSONObject("defaultButtonViewModel")
            ?.optJSONObject("buttonViewModel")
            ?.optString("title")
            ?.takeIf { it.isNotBlank() && it.any { c -> c.isDigit() } }
            ?.let { return it }

        val factoid = node.optJSONObject("factoidRenderer")
        if (factoid != null) {
          val label = extractText(factoid.optJSONObject("label"))
          val value = extractText(factoid.optJSONObject("value"))
          if ((label.contains("Me gusta", true) || label.contains("Like", true)) && value.isNotBlank()) {
            return value
          }
        }

        val keys = node.keys()
        while (keys.hasNext()) {
          val res = extractLikeCountRecursive(node.opt(keys.next()))
          if (res.isNotBlank()) return res
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          val res = extractLikeCountRecursive(node.opt(i))
          if (res.isNotBlank()) return res
        }
      }
    }
    return ""
  }

  private fun findFirstObjectNamed(node: Any?, targetKey: String): JSONObject? {
    when (node) {
      is JSONObject -> {
        node.optJSONObject(targetKey)?.let { return it }
        val keys = node.keys()
        while (keys.hasNext()) {
          val found = findFirstObjectNamed(node.opt(keys.next()), targetKey)
          if (found != null) return found
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          val found = findFirstObjectNamed(node.opt(i), targetKey)
          if (found != null) return found
        }
      }
    }
    return null
  }

  private fun searchCatalogInternal(
      query: String,
      filter: SearchFilterType,
      gl: String,
      hl: String,
      thumbnailQuality: ThumbnailQuality,
  ): SearchBundle {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val spParam =
        when (filter) {
          SearchFilterType.ALL -> ""
          SearchFilterType.VIDEOS -> "&sp=EgIQAQ%253D%253D"
          SearchFilterType.SHORTS -> "&sp=EgIYAQ%253D%253D"
          SearchFilterType.CHANNELS -> "&sp=EgIQAg%253D%253D"
          SearchFilterType.PLAYLISTS -> "&sp=EgIQAw%253D%253D"
          SearchFilterType.LIVE -> "&sp=EgJAAQ%253D%253D"
        }
    val url = "https://www.youtube.com/results?search_query=$encoded&gl=$gl&hl=$hl$spParam"
    val req =
        Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept-Language", "$hl-$gl,$hl;q=0.9,en;q=0.8")
            .header("Cookie", "SOCS=CAESHAgBEhJnd3NfMjAyMzA4MTAtMF9SQzIaAmVzIAEaBgiA_LyaBg")
            .build()

    val html =
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IllegalStateException("Error HTTP ${resp.code} al consultar YouTube")
          }
          resp.body?.string().orEmpty()
        }

    val initialJson =
        extractYtInitialDataJson(html)
            ?: throw IllegalStateException("No se pudo leer el catálogo de YouTube")
    val root = JSONObject(initialJson)

    val videos = mutableListOf<YouTubeVideo>()
    val channels = mutableListOf<YouTubeChannel>()
    val playlists = mutableListOf<YouTubePlaylistSummary>()

    walkInitialData(root, videos, channels, playlists, thumbnailQuality, filter)

    val distinctVideos =
        if (filter == SearchFilterType.SHORTS) {
          val shortsOnly = videos.filter { it.isShort || it.durationSeconds in 1..65 }
          val base = if (shortsOnly.isNotEmpty()) shortsOnly else videos
          base.map { it.copy(isShort = true, aspectRatio = 9f / 16f) }.distinctBy { it.id }
        } else {
          videos.distinctBy { it.id }
        }

    return SearchBundle(
        videos = distinctVideos,
        channels = channels.distinctBy { it.id },
        playlists = playlists.distinctBy { it.id },
        usedOfficialApiKey = false,
    )
  }

  private fun walkInitialData(
      node: Any?,
      videos: MutableList<YouTubeVideo>,
      channels: MutableList<YouTubeChannel>,
      playlists: MutableList<YouTubePlaylistSummary>,
      thumbnailQuality: ThumbnailQuality,
      filter: SearchFilterType,
  ) {
    when (node) {
      is JSONObject -> {
        node.optJSONObject("videoRenderer")?.let { vr ->
          parseVideoRenderer(vr, thumbnailQuality)?.let { videos.add(it) }
        }
        node.optJSONObject("compactVideoRenderer")?.let { cvr ->
          parseVideoRenderer(cvr, thumbnailQuality)?.let { videos.add(it) }
        }
        node.optJSONObject("gridVideoRenderer")?.let { gvr ->
          parseVideoRenderer(gvr, thumbnailQuality)?.let { videos.add(it) }
        }
        node.optJSONObject("shortsLockupViewModel")?.let { sl ->
          parseShortsLockup(sl, thumbnailQuality)?.let { videos.add(it) }
        }
        node.optJSONObject("channelRenderer")?.let { cr ->
          parseChannelRenderer(cr)?.let { channels.add(it) }
        }
        node.optJSONObject("playlistRenderer")?.let { pr ->
          parsePlaylistRenderer(pr)?.let { playlists.add(it) }
        }
        node.optJSONObject("lockupViewModel")?.let { lv ->
          parseLockupItem(lv, thumbnailQuality, playlists, videos)
        }
        val keys = node.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          if (k == "videoRenderer" ||
              k == "compactVideoRenderer" ||
              k == "gridVideoRenderer" ||
              k == "shortsLockupViewModel" ||
              k == "channelRenderer" ||
              k == "playlistRenderer" ||
              k == "lockupViewModel"
          ) {
            continue
          }
          walkInitialData(node.opt(k), videos, channels, playlists, thumbnailQuality, filter)
        }
      }
      is JSONArray -> {
        for (i in 0 until node.length()) {
          walkInitialData(node.opt(i), videos, channels, playlists, thumbnailQuality, filter)
        }
      }
    }
  }

  private fun parseVideoRenderer(
      vr: JSONObject,
      thumbnailQuality: ThumbnailQuality,
  ): YouTubeVideo? {
    val videoId = vr.optString("videoId").takeIf { it.isNotBlank() } ?: return null
    val title = extractText(vr.optJSONObject("title")).ifBlank { return null }

    val ownerObj =
        vr.optJSONObject("ownerText")
            ?: vr.optJSONObject("longBylineText")
            ?: vr.optJSONObject("shortBylineText")
    val channelTitle = extractText(ownerObj).ifBlank { "YouTube" }
    val channelId =
        ownerObj?.optJSONArray("runs")
            ?.optJSONObject(0)
            ?.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("browseId")
            .orEmpty()

    val durationTextRaw = extractText(vr.optJSONObject("lengthText"))
    val durationSec = parseDurationTextToSeconds(durationTextRaw)
    val badges = vr.optJSONArray("badges")
    var isLive = durationTextRaw.isBlank() && badges != null && badges.toString().contains("LIVE", ignoreCase = true)
    if (badges != null) {
      for (i in 0 until badges.length()) {
        val label =
            badges.optJSONObject(i)
                ?.optJSONObject("metadataBadgeRenderer")
                ?.optString("style")
                .orEmpty()
        if (label.contains("LIVE", ignoreCase = true)) {
          isLive = true
        }
      }
    }

    val navEndpoint = vr.optJSONObject("navigationEndpoint")
    val navUrl =
        navEndpoint?.optJSONObject("commandMetadata")?.optJSONObject("webCommandMetadata")?.optString("url").orEmpty()
    val hasShortOverlay = vr.optJSONArray("thumbnailOverlays")?.toString()?.contains("SHORTS") == true
    val isShort =
        navEndpoint?.optJSONObject("reelWatchEndpoint") != null ||
            navUrl.contains("/shorts/") ||
            hasShortOverlay ||
            (durationSec in 1..60 && title.contains("#short", ignoreCase = true))

    val viewText =
        extractText(vr.optJSONObject("shortViewCountText"))
            .ifBlank { extractText(vr.optJSONObject("viewCountText")) }
    val publishedText = extractText(vr.optJSONObject("publishedTimeText"))

    val desc =
        extractText(vr.optJSONObject("descriptionSnippet"))
            .ifBlank {
              vr.optJSONArray("detailedMetadataSnippets")
                  ?.optJSONObject(0)
                  ?.optJSONObject("snippetText")
                  ?.let { extractText(it) }
                  .orEmpty()
            }

    val thumbs = vr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
    val parsedThumb =
        if (thumbs != null && thumbs.length() > 0) {
          thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty()
        } else ""

    val thumb =
        when (thumbnailQuality) {
          ThumbnailQuality.LOW -> "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
          ThumbnailQuality.MEDIUM -> "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
          ThumbnailQuality.HIGH ->
              parsedThumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
        }

    val rawAvatar =
        vr.optJSONObject("channelThumbnailSupportedRenderers")
            ?.optJSONObject("channelThumbnailWithLinkRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
            ?.optJSONObject(0)
            ?.optString("url")
            .orEmpty()
    val channelAvatar = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar

    return YouTubeVideo(
        id = videoId,
        title = title,
        description = desc,
        channelId = channelId,
        channelTitle = channelTitle,
        channelAvatarUrl = channelAvatar,
        thumbnailUrl = thumb,
        publishedAtText = publishedText,
        viewCountText = viewText,
        likeCountText = "",
        durationText = if (isLive) "EN DIRECTO" else durationTextRaw,
        durationSeconds = durationSec,
        aspectRatio = if (isShort) 9f / 16f else 16f / 9f,
        isShort = isShort,
        isLive = isLive,
        categoryLabel = if (isLive) FeedCategory.LIVE.name else "",
    )
  }

  private fun parseShortsLockup(
      sl: JSONObject,
      thumbnailQuality: ThumbnailQuality,
  ): YouTubeVideo? {
    val url =
        sl.optJSONObject("onTap")
            ?.optJSONObject("innertubeCommand")
            ?.optJSONObject("commandMetadata")
            ?.optJSONObject("webCommandMetadata")
            ?.optString("url")
            .orEmpty()
    val videoId =
        url.substringAfter("/shorts/", "").substringBefore("?").takeIf { it.length == 11 }
            ?: sl.optString("entityId").removePrefix("shorts-shelf-item-").takeIf { it.length == 11 }
            ?: return null

    val overlay = sl.optJSONObject("overlayMetadata")
    val title =
        overlay?.optJSONObject("primaryText")?.optString("content").orEmpty()
            .ifBlank { sl.optString("accessibilityText").substringBefore(",").trim() }
            .ifBlank { return null }

    val views =
        overlay?.optJSONObject("secondaryText")?.optString("content").orEmpty()
            .ifBlank {
              overlay?.optJSONObject("secondRow")
                  ?.optJSONArray("metadataParts")
                  ?.optJSONObject(0)
                  ?.optJSONObject("text")
                  ?.optString("content")
                  .orEmpty()
            }

    val thumb =
        when (thumbnailQuality) {
          ThumbnailQuality.LOW -> "https://i.ytimg.com/vi/$videoId/mqdefault.jpg"
          ThumbnailQuality.MEDIUM -> "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
          ThumbnailQuality.HIGH -> "https://i.ytimg.com/vi/$videoId/oar2.jpg"
        }

    val accessibilityText = sl.optString("accessibilityText")
    val parsedCreator =
        overlay?.optJSONObject("thirdRow")?.optString("content").orEmpty()
            .ifBlank {
              val byHint = Regex("""\b(?:by|de)\s+([^,-]+?)(?:\s+-|\s*,|$)""", RegexOption.IGNORE_CASE)
              byHint.find(accessibilityText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            }

    return YouTubeVideo(
        id = videoId,
        title = title,
        description = "",
        channelId = "",
        channelTitle = parsedCreator,
        channelAvatarUrl = "",
        thumbnailUrl = thumb,
        publishedAtText = "Shorts",
        viewCountText = views,
        likeCountText = "",
        durationText = "Short",
        durationSeconds = 45,
        aspectRatio = 9f / 16f,
        isShort = true,
        isLive = false,
        categoryLabel = FeedCategory.SHORTS.name,
    )
  }

  private fun parseChannelRenderer(cr: JSONObject): YouTubeChannel? {
    val chId = cr.optString("channelId").takeIf { it.isNotBlank() } ?: return null
    val title = extractText(cr.optJSONObject("title")).ifBlank { return null }
    val desc = extractText(cr.optJSONObject("descriptionSnippet"))
    val subs =
        extractText(cr.optJSONObject("videoCountText"))
            .ifBlank { extractText(cr.optJSONObject("subscriberCountText")) }
    val thumbs = cr.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
    val rawAvatar =
        if (thumbs != null && thumbs.length() > 0) {
          thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty()
        } else ""
    val avatar = if (rawAvatar.startsWith("//")) "https:$rawAvatar" else rawAvatar

    return YouTubeChannel(
        id = chId,
        title = title,
        description = desc,
        avatarUrl = avatar,
        subscriberCountText = subs,
        videoCountText = "",
    )
  }

  private fun parsePlaylistRenderer(pr: JSONObject): YouTubePlaylistSummary? {
    val plId = pr.optString("playlistId").takeIf { it.isNotBlank() } ?: return null
    val title = extractText(pr.optJSONObject("title")).ifBlank { return null }
    val channelTitle =
        extractText(pr.optJSONObject("shortBylineText"))
            .ifBlank { extractText(pr.optJSONObject("longBylineText")) }
    val count = pr.optString("videoCount").toIntOrNull() ?: 0
    val thumb =
        pr.optJSONArray("thumbnails")
            ?.optJSONObject(0)
            ?.optJSONArray("thumbnails")
            ?.optJSONObject(0)
            ?.optString("url")
            .orEmpty()
    return YouTubePlaylistSummary(
        id = plId,
        title = title,
        channelTitle = channelTitle.ifBlank { "Lista de YouTube" },
        thumbnailUrl = thumb,
        itemCount = count,
        description = "",
    )
  }

  private fun parseLockupItem(
      lv: JSONObject,
      thumbnailQuality: ThumbnailQuality,
      playlists: MutableList<YouTubePlaylistSummary>,
      videos: MutableList<YouTubeVideo>,
  ) {
    val contentType = lv.optString("contentType")
    val id = lv.optString("contentId").takeIf { it.isNotBlank() } ?: return
    val metaVm = lv.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel") ?: return
    val title = metaVm.optJSONObject("title")?.optString("content").orEmpty().ifBlank { return }
    val rows = metaVm.optJSONObject("metadata")?.optJSONObject("contentMetadataViewModel")
        ?.optJSONArray("metadataRows")
    val row0 = rows?.optJSONObject(0)?.optJSONArray("metadataParts")
        ?.optJSONObject(0)?.optJSONObject("text")?.optString("content").orEmpty()
    val row1 = rows?.optJSONObject(1)?.optJSONArray("metadataParts")
        ?.optJSONObject(0)?.optJSONObject("text")?.optString("content").orEmpty()
    val row1B = rows?.optJSONObject(1)?.optJSONArray("metadataParts")
        ?.optJSONObject(1)?.optJSONObject("text")?.optString("content").orEmpty()

    if (contentType.contains("VIDEO", ignoreCase = true) && id.length == 11) {
      val thumb =
          when (thumbnailQuality) {
            ThumbnailQuality.LOW -> "https://i.ytimg.com/vi/$id/mqdefault.jpg"
            ThumbnailQuality.MEDIUM -> "https://i.ytimg.com/vi/$id/hqdefault.jpg"
            ThumbnailQuality.HIGH -> "https://i.ytimg.com/vi/$id/hqdefault.jpg"
          }
      videos.add(
          YouTubeVideo(
              id = id,
              title = title,
              description = "",
              channelId = "",
              channelTitle = row0.ifBlank { "YouTube" },
              channelAvatarUrl = "",
              thumbnailUrl = thumb,
              publishedAtText = row1B,
              viewCountText = row1,
              likeCountText = "",
              durationText = "",
              durationSeconds = 0,
          )
      )
      return
    }

    if (contentType.contains("PLAYLIST", ignoreCase = true) ||
        contentType.contains("COURSE", ignoreCase = true)
    ) {
      val thumb =
          lv.optJSONObject("contentImage")
              ?.optJSONObject("collectionThumbnailViewModel")
              ?.optJSONObject("primaryThumbnail")
              ?.optJSONObject("thumbnailViewModel")
              ?.optJSONObject("image")
              ?.optJSONArray("sources")
              ?.optJSONObject(0)
              ?.optString("url")
              .orEmpty()
      playlists.add(
          YouTubePlaylistSummary(
              id = id,
              title = title,
              channelTitle = row0.ifBlank { "Lista de YouTube" },
              thumbnailUrl = thumb,
              itemCount = 0,
              description = "",
          )
      )
    }
  }

  private fun extractText(obj: JSONObject?): String {
    if (obj == null) return ""
    val simple = obj.optString("simpleText")
    if (simple.isNotBlank()) return simple
    val content = obj.optString("content")
    if (content.isNotBlank()) return content
    val runs = obj.optJSONArray("runs") ?: return ""
    val sb = StringBuilder()
    for (i in 0 until runs.length()) {
      sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
    }
    return sb.toString().trim()
  }

  private fun categoryQueryAndFilter(
      category: FeedCategory,
      hl: String,
      kidsSafeMode: Boolean,
  ): Pair<String, SearchFilterType> {
    val isEs = hl.startsWith("es")
    val safeSuffix = if (kidsSafeMode) " family" else ""
    return when (category) {
      FeedCategory.ALL ->
          (if (isEs) "videos populares hoy musica tecnologia entretenimiento" else "popular videos today") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.MUSIC ->
          (if (isEs) "musica oficial exitos" else "official music video hits") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.PODCASTS ->
          (if (isEs) "podcast episodio completo" else "podcast full episode") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.TUTORIALS ->
          (if (isEs) "tutorial completo curso" else "full course tutorial") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.DOCUMENTARIES ->
          (if (isEs) "documental completo 4k" else "full documentary 4k") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.LIVE ->
          (if (isEs) "en directo 24/7 noticias musica" else "live stream 24/7") + safeSuffix to SearchFilterType.LIVE
      FeedCategory.GAMING ->
          (if (isEs) "videojuegos gameplay español" else "gaming gameplay") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.SCIENCE ->
          (if (isEs) "ciencia espacio universo nasa" else "science space nasa physics") + safeSuffix to SearchFilterType.VIDEOS
      FeedCategory.SHORTS ->
          (if (isEs) "#shorts" else "#shorts trending") + safeSuffix to SearchFilterType.SHORTS
    }
  }
}

internal fun extractYtInitialDataJson(html: String): String? {
  val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ")
  for (marker in markers) {
    val idx = html.indexOf(marker)
    if (idx < 0) continue
    val start = html.indexOf('{', idx + marker.length)
    if (start < 0) continue
    var depth = 0
    var inString = false
    var escaped = false
    for (i in start until html.length) {
      val c = html[i]
      if (escaped) {
        escaped = false
        continue
      }
      if (c == '\\' && inString) {
        escaped = true
        continue
      }
      if (c == '"') {
        inString = !inString
        continue
      }
      if (!inString) {
        if (c == '{') depth++
        else if (c == '}') {
          depth--
          if (depth == 0) {
            return html.substring(start, i + 1)
          }
        }
      }
    }
  }
  return null
}

fun parseDurationTextToSeconds(raw: String): Int {
  val clean = raw.trim()
  if (clean.isBlank() || !clean.contains(":")) return 0
  val parts = clean.split(":").mapNotNull { it.trim().toIntOrNull() }
  return when (parts.size) {
    2 -> parts[0] * 60 + parts[1]
    3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
    else -> 0
  }
}
