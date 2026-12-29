package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class DesignStyle(val label: String, val subtitle: String) {
  MATERIAL_3("Material 3 Expressive", "Formas orgánicas, color dinámico y física elástica"),
  LIQUID_GLASS("Liquid Glass (iOS 26)", "Vidrio translúcido, refracción especular y brillo cristalino"),
  FLUENT("Fluent Design", "Capas acrílicas, geometría precisa y elevación sutil");

  companion object {
    fun safeValueOf(raw: String?): DesignStyle =
        entries.firstOrNull { it.name == raw } ?: MATERIAL_3
  }
}

enum class ThemeMode(val label: String) {
  SYSTEM("Automático (Sistema)"),
  LIGHT("Modo claro"),
  DARK("Modo oscuro");

  companion object {
    fun safeValueOf(raw: String?): ThemeMode =
        entries.firstOrNull { it.name == raw } ?: SYSTEM
  }
}

enum class VisualDensity(val label: String) {
  COMPACT("Compacto"),
  STANDARD("Equilibrado"),
  EXPANDED("Ampliado");

  companion object {
    fun safeValueOf(raw: String?): VisualDensity =
        entries.firstOrNull { it.name == raw } ?: STANDARD
  }
}

enum class NavMode(val label: String) {
  AUTO("Automático (Según pantalla)"),
  BOTTOM("Barra inferior"),
  RAIL("Barra lateral");

  companion object {
    fun safeValueOf(raw: String?): NavMode =
        entries.firstOrNull { it.name == raw } ?: AUTO
  }
}

enum class DeviceLayoutOverride(val label: String) {
  AUTO("Automático"),
  PHONE("Optimizado para teléfono"),
  TABLET("Optimizado para tablet");

  companion object {
    fun safeValueOf(raw: String?): DeviceLayoutOverride =
        entries.firstOrNull { it.name == raw } ?: AUTO
  }
}

enum class ThumbnailSize(val label: String) {
  COMPACT("Compacto"),
  STANDARD("Estándar"),
  LARGE("Grande");

  companion object {
    fun safeValueOf(raw: String?): ThumbnailSize =
        entries.firstOrNull { it.name == raw } ?: STANDARD
  }
}

enum class CaptionSize(val label: String) {
  SMALL("Pequeño"),
  MEDIUM("Mediano"),
  LARGE("Grande");

  companion object {
    fun safeValueOf(raw: String?): CaptionSize =
        entries.firstOrNull { it.name == raw } ?: MEDIUM
  }
}

enum class ThumbnailQuality(val label: String) {
  LOW("Ahorro (MQ)"),
  MEDIUM("Equilibrada (HQ)"),
  HIGH("Máxima (MaxRes)");

  companion object {
    fun safeValueOf(raw: String?): ThumbnailQuality =
        entries.firstOrNull { it.name == raw } ?: HIGH
  }
}

enum class AudioQualityMode(
    val label: String,
    val subtitle: String,
    val preferredYtTier: String,
) {
  STUDIO("Alta Fidelidad (Estudio)", "Prioriza flujo de audio Opus/AAC 160 kbps (1080p+)", "hd1080"),
  BALANCED("Equilibrado (HD)", "Audio nítido en 720p con carga rápida", "hd720"),
  SAVER("Ahorro de datos", "Menor ancho de banda para redes lentas", "large");

  companion object {
    fun safeValueOf(raw: String?): AudioQualityMode =
        entries.firstOrNull { it.name == raw } ?: STUDIO
  }
}

enum class FeedCategory(val label: String, val queryHint: String, val categoryId: String?) {
  ALL("Todo", "trending", null),
  MUSIC("Música", "official music video", "10"),
  PODCASTS("Podcasts", "podcast full episode", null),
  TUTORIALS("Tutoriales", "programming tutorial android kotlin", "28"),
  DOCUMENTARIES("Documentales", "science documentary full", "27"),
  LIVE("Directos", "live stream", null),
  GAMING("Videojuegos", "gaming gameplay", "20"),
  SCIENCE("Ciencia", "space nasa physics", "28"),
  SHORTS("Shorts", "#shorts", null)
}

enum class SearchFilterType(val label: String) {
  ALL("Todo"),
  VIDEOS("Vídeos"),
  SHORTS("Shorts"),
  CHANNELS("Canales"),
  PLAYLISTS("Listas"),
  LIVE("Directos")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val activeProfileName: String = "Principal",
    val youtubeOAuthConnected: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ViewingProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Principal",
    val avatarColorHex: String = "#FF3B5C",
    val iconName: String = "person",
    val kidsSafeMode: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val designStyle: String = DesignStyle.MATERIAL_3.name,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dynamicColors: Boolean = true,
    val customAccentHex: String = "#FF3B5C",
    val glassTransparency: Double = 0.28,
    val glassBlurDp: Double = 18.0,
    val cardCornerRadiusDp: Int = 20,
    val animationsEnabled: Boolean = true,
    val visualDensity: String = VisualDensity.STANDARD.name,
    val navMode: String = NavMode.AUTO.name,
    val autoAdaptDevice: Boolean = true,
    val forceDeviceLayout: String = DeviceLayoutOverride.AUTO.name,
    val foldableSupport: Boolean = true,
    val tabletColumns: Int = 3,
    val homeColumns: Int = 0,
    val homeThumbnailSize: String = ThumbnailSize.STANDARD.name,
    val homeShowChannel: Boolean = true,
    val homeShowViews: Boolean = true,
    val homeShowDate: Boolean = true,
    val homeShowDuration: Boolean = true,
    val homeMiniPreview: Boolean = true,
    val preferredQualityWifi: String = "1080P",
    val preferredQualityCellular: String = "720P",
    val audioQualityMode: String = AudioQualityMode.STUDIO.name,
    val audioVolumePercent: Int = 100,
    val autoplayEnabled: Boolean = true,
    val defaultSpeed: Double = 1.0,
    val captionsEnabled: Boolean = false,
    val captionSize: String = CaptionSize.MEDIUM.name,
    val preferredLanguage: String = "es",
    val preferredRegion: String = "ES",
    val backgroundPlayPip: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val controlsHideDelayMs: Int = 3500,
    val gesturesEnabled: Boolean = true,
    val cinemaModeDefault: Boolean = false,
    val autoRotatePlayer: Boolean = true,
    val shortsAutoplay: Boolean = true,
    val shortsCompactUi: Boolean = false,
    val shortsShowCreator: Boolean = true,
    val navShowLabels: Boolean = true,
    val thumbnailQuality: String = ThumbnailQuality.HIGH.name,
    val preloadEnabled: Boolean = true,
    val batterySaverMode: Boolean = false,
    val saveWatchHistory: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val notifySubscriptions: Boolean = true,
    val notifyRecommendations: Boolean = true,
    val notifyReplies: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
  val resolvedDesignStyle: DesignStyle get() = DesignStyle.safeValueOf(designStyle)
  val resolvedThemeMode: ThemeMode get() = ThemeMode.safeValueOf(themeMode)
  val resolvedDensity: VisualDensity get() = VisualDensity.safeValueOf(visualDensity)
  val resolvedNavMode: NavMode get() = NavMode.safeValueOf(navMode)
  val resolvedDeviceOverride: DeviceLayoutOverride get() = DeviceLayoutOverride.safeValueOf(forceDeviceLayout)
  val resolvedThumbnailSize: ThumbnailSize get() = ThumbnailSize.safeValueOf(homeThumbnailSize)
  val resolvedCaptionSize: CaptionSize get() = CaptionSize.safeValueOf(captionSize)
  val resolvedThumbnailQuality: ThumbnailQuality get() = ThumbnailQuality.safeValueOf(thumbnailQuality)
  val resolvedAudioQualityMode: AudioQualityMode get() = AudioQualityMode.safeValueOf(audioQualityMode)

  fun toCreateMap(uid: String): Map<String, Any> =
      mapOf(
          "userId" to uid,
          "designStyle" to designStyle,
          "themeMode" to themeMode,
          "dynamicColors" to dynamicColors,
          "customAccentHex" to customAccentHex,
          "glassTransparency" to glassTransparency.coerceIn(0.0, 1.0),
          "glassBlurDp" to glassBlurDp.coerceIn(0.0, 40.0),
          "cardCornerRadiusDp" to cardCornerRadiusDp.coerceIn(0, 36),
          "animationsEnabled" to animationsEnabled,
          "visualDensity" to visualDensity,
          "navMode" to navMode,
          "autoAdaptDevice" to autoAdaptDevice,
          "forceDeviceLayout" to forceDeviceLayout,
          "foldableSupport" to foldableSupport,
          "tabletColumns" to tabletColumns.coerceIn(1, 6),
          "homeColumns" to homeColumns.coerceIn(0, 6),
          "homeThumbnailSize" to homeThumbnailSize,
          "homeShowChannel" to homeShowChannel,
          "homeShowViews" to homeShowViews,
          "homeShowDate" to homeShowDate,
          "homeShowDuration" to homeShowDuration,
          "homeMiniPreview" to homeMiniPreview,
          "preferredQualityWifi" to preferredQualityWifi,
          "preferredQualityCellular" to preferredQualityCellular,
          "audioQualityMode" to audioQualityMode,
          "audioVolumePercent" to audioVolumePercent.coerceIn(10, 100),
          "autoplayEnabled" to autoplayEnabled,
          "defaultSpeed" to defaultSpeed.coerceIn(0.25, 2.0),
          "captionsEnabled" to captionsEnabled,
          "captionSize" to captionSize,
          "preferredLanguage" to preferredLanguage,
          "preferredRegion" to preferredRegion,
          "backgroundPlayPip" to backgroundPlayPip,
          "doubleTapSeekSec" to doubleTapSeekSec.coerceIn(5, 30),
          "controlsHideDelayMs" to controlsHideDelayMs.coerceIn(1000, 10000),
          "gesturesEnabled" to gesturesEnabled,
          "cinemaModeDefault" to cinemaModeDefault,
          "autoRotatePlayer" to autoRotatePlayer,
          "shortsAutoplay" to shortsAutoplay,
          "shortsCompactUi" to shortsCompactUi,
          "shortsShowCreator" to shortsShowCreator,
          "navShowLabels" to navShowLabels,
          "thumbnailQuality" to thumbnailQuality,
          "preloadEnabled" to preloadEnabled,
          "batterySaverMode" to batterySaverMode,
          "saveWatchHistory" to saveWatchHistory,
          "saveSearchHistory" to saveSearchHistory,
          "notifySubscriptions" to notifySubscriptions,
          "notifyRecommendations" to notifyRecommendations,
          "notifyReplies" to notifyReplies,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
      )
}

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileId: String = "default",
    val videoId: String = "",
    val title: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val thumbnailUrl: String = "",
    val durationText: String = "",
    val durationSeconds: Int = 0,
    val viewCountText: String = "",
    val publishedAtText: String = "",
    val aspectRatio: Double = 1.777,
    val shortVideo: Boolean = false,
    val liveStream: Boolean = false,
    val watchLater: Boolean = false,
    val savedOffline: Boolean = false,
    val liked: Boolean = false,
    val watched: Boolean = false,
    val lastPositionSec: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
  fun toYouTubeVideo(): YouTubeVideo =
      YouTubeVideo(
          id = videoId,
          title = title,
          description = "",
          channelId = channelId,
          channelTitle = channelTitle,
          channelAvatarUrl = "",
          thumbnailUrl = thumbnailUrl,
          publishedAtText = publishedAtText,
          viewCountText = viewCountText,
          likeCountText = "",
          durationText = durationText,
          durationSeconds = durationSeconds,
          aspectRatio = aspectRatio.toFloat(),
          isShort = shortVideo,
          isLive = liveStream,
      )
}

@Keep
@IgnoreExtraProperties
data class UserPlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val videoIds: List<String> = emptyList(),
    val thumbnailUrl: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChannelSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val avatarUrl: String = "",
    val subscriberCountText: String = "",
    val notificationsEnabled: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val filterType: String = SearchFilterType.ALL.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class YouTubeVideo(
    val id: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelTitle: String,
    val channelAvatarUrl: String,
    val thumbnailUrl: String,
    val publishedAtText: String,
    val viewCountText: String,
    val likeCountText: String,
    val durationText: String,
    val durationSeconds: Int,
    val aspectRatio: Float = 16f / 9f,
    val isShort: Boolean = false,
    val isLive: Boolean = false,
    val categoryLabel: String = "",
)

data class YouTubeChannel(
    val id: String,
    val title: String,
    val description: String,
    val avatarUrl: String,
    val subscriberCountText: String,
    val videoCountText: String,
)

data class MyYouTubeChannelInfo(
    val id: String,
    val title: String,
    val description: String,
    val avatarUrl: String,
    val subscriberCountText: String,
    val videoCountText: String,
    val uploadsPlaylistId: String,
    val likesPlaylistId: String,
)

data class YouTubePlaylistSummary(
    val id: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val itemCount: Int,
    val description: String,
)

data class YouTubeComment(
    val id: String,
    val authorName: String,
    val authorAvatarUrl: String,
    val text: String,
    val likeCountText: String,
    val publishedAtText: String,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
