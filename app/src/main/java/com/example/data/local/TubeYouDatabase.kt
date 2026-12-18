package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.YouTubeVideo
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_videos")
data class CachedVideoEntity(
    @PrimaryKey val id: String,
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
    val aspectRatio: Float,
    val isShort: Boolean,
    val isLive: Boolean,
    val categoryLabel: String,
    val savedOffline: Boolean = false,
    val cachedAtMs: Long = System.currentTimeMillis(),
) {
  fun toDomain(): YouTubeVideo =
      YouTubeVideo(
          id = id,
          title = title,
          description = description,
          channelId = channelId,
          channelTitle = channelTitle,
          channelAvatarUrl = channelAvatarUrl,
          thumbnailUrl = thumbnailUrl,
          publishedAtText = publishedAtText,
          viewCountText = viewCountText,
          likeCountText = likeCountText,
          durationText = durationText,
          durationSeconds = durationSeconds,
          aspectRatio = aspectRatio,
          isShort = isShort,
          isLive = isLive,
          categoryLabel = categoryLabel,
      )

  companion object {
    fun fromDomain(v: YouTubeVideo, savedOffline: Boolean = false): CachedVideoEntity =
        CachedVideoEntity(
            id = v.id,
            title = v.title,
            description = v.description,
            channelId = v.channelId,
            channelTitle = v.channelTitle,
            channelAvatarUrl = v.channelAvatarUrl,
            thumbnailUrl = v.thumbnailUrl,
            publishedAtText = v.publishedAtText,
            viewCountText = v.viewCountText,
            likeCountText = v.likeCountText,
            durationText = v.durationText,
            durationSeconds = v.durationSeconds,
            aspectRatio = v.aspectRatio,
            isShort = v.isShort,
            isLive = v.isLive,
            categoryLabel = v.categoryLabel,
            savedOffline = savedOffline,
        )
  }
}

@Entity(tableName = "local_searches")
data class LocalSearchEntity(
    @PrimaryKey val queryText: String,
    val filterType: String,
    val searchedAtMs: Long = System.currentTimeMillis(),
)

@Dao
interface CachedVideoDao {
  @Query("SELECT * FROM cached_videos WHERE categoryLabel = :category ORDER BY cachedAtMs DESC LIMIT 50")
  fun observeByCategory(category: String): Flow<List<CachedVideoEntity>>

  @Query("SELECT * FROM cached_videos WHERE savedOffline = 1 ORDER BY cachedAtMs DESC")
  fun observeOfflineSaved(): Flow<List<CachedVideoEntity>>

  @Query("SELECT COUNT(*) FROM cached_videos")
  fun observeCacheCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<CachedVideoEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: CachedVideoEntity)

  @Query("UPDATE cached_videos SET savedOffline = :saved WHERE id = :videoId")
  suspend fun setSavedOffline(videoId: String, saved: Boolean)

  @Query("DELETE FROM cached_videos WHERE savedOffline = 0")
  suspend fun clearTransientCache()

  @Query("DELETE FROM cached_videos")
  suspend fun clearAllCache()
}

@Dao
interface LocalSearchDao {
  @Query("SELECT * FROM local_searches ORDER BY searchedAtMs DESC LIMIT 20")
  fun observeRecentSearches(): Flow<List<LocalSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSearch(entry: LocalSearchEntity)

  @Query("DELETE FROM local_searches")
  suspend fun clearSearches()
}

@Database(
    entities = [CachedVideoEntity::class, LocalSearchEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TubeYouDatabase : RoomDatabase() {
  abstract fun cachedVideoDao(): CachedVideoDao
  abstract fun localSearchDao(): LocalSearchDao

  companion object {
    @Volatile private var INSTANCE: TubeYouDatabase? = null

    fun getInstance(context: Context): TubeYouDatabase =
        INSTANCE
            ?: synchronized(this) {
              INSTANCE
                  ?: Room.databaseBuilder(
                          context.applicationContext,
                          TubeYouDatabase::class.java,
                          "tubeyou_cache.db",
                      )
                      .fallbackToDestructiveMigration(dropAllTables = true)
                      .build()
                      .also { INSTANCE = it }
            }
  }
}
