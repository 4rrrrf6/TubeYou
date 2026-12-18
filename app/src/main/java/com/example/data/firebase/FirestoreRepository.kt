package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.ChannelSubscription
import com.example.model.LibraryEntry
import com.example.model.SearchHistoryEntry
import com.example.model.UserProfile
import com.example.model.UserPlaylist
import com.example.model.UserSettings
import com.example.model.ViewingProfile
import com.example.model.YouTubeChannel
import com.example.model.YouTubeVideo
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
      FirebaseFirestore.getInstance(
          context.applicationContext.getString(R.string.firestore_database_id)
      )
  )

  private fun requireUserId(): String =
      auth.currentUser?.uid
          ?: throw IllegalStateException("El usuario debe iniciar sesión con Google primero.")

  private fun sanitizeId(raw: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
  }

  private fun <T> safeSubcollectionFlow(
      path: String,
      uid: String,
      upstream: Flow<T>,
  ): Flow<T> =
      upstream.catch { error ->
        val firestoreError =
            generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
          handleFirestoreError(toLog, OperationType.LIST, path)
        }
        throw error
      }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val path = "users/$userId"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .snapshots()
                    .map { snap ->
                      snap.toObject(
                          UserProfile::class.java,
                          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                      )
                    },
        )
    )
  }

  fun observeViewingProfiles(userId: String): Flow<List<ViewingProfile>> = flow {
    val path = "users/$userId/profiles"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("profiles")
                    .snapshots()
                    .map { snap ->
                      snap.toObjects(
                          ViewingProfile::class.java,
                          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                      )
                    },
        )
    )
  }

  fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
    val path = "users/$userId/settings/mod_config"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("settings")
                    .document("mod_config")
                    .snapshots()
                    .map { snap ->
                      if (snap.exists()) {
                        snap.toObject(
                            UserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                      } else null
                    },
        )
    )
  }

  fun observeLibrary(userId: String): Flow<List<LibraryEntry>> = flow {
    val path = "users/$userId/library"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("library")
                    .snapshots()
                    .map { snap ->
                      snap.toObjects(
                              LibraryEntry::class.java,
                              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                          )
                          .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    },
        )
    )
  }

  fun observePlaylists(userId: String): Flow<List<UserPlaylist>> = flow {
    val path = "users/$userId/playlists"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("playlists")
                    .snapshots()
                    .map { snap ->
                      snap.toObjects(
                          UserPlaylist::class.java,
                          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                      )
                    },
        )
    )
  }

  fun observeSubscriptions(userId: String): Flow<List<ChannelSubscription>> = flow {
    val path = "users/$userId/subscriptions"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("subscriptions")
                    .snapshots()
                    .map { snap ->
                      snap.toObjects(
                          ChannelSubscription::class.java,
                          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                      )
                    },
        )
    )
  }

  fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntry>> = flow {
    val path = "users/$userId/search_history"
    emitAll(
        safeSubcollectionFlow(
            path = path,
            uid = userId,
            upstream =
                db.collection("users")
                    .document(userId)
                    .collection("search_history")
                    .snapshots()
                    .map { snap ->
                      snap.toObjects(
                              SearchHistoryEntry::class.java,
                              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                          )
                          .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    },
        )
    )
  }

  suspend fun ensureUserInitialized(
      displayName: String,
      email: String?,
      photoUrl: String?,
  ): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      path = userRef.path
      val snap = userRef.get().await()
      val safeName = displayName.ifBlank { "Usuario TubeYou" }.take(80)
      if (!snap.exists()) {
        val payload =
            mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "email" to email?.take(160),
                "photoUrl" to photoUrl?.take(500),
                "activeProfileName" to "Principal",
                "youtubeOAuthConnected" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
        userRef.set(payload).await()
      } else {
        val updates =
            mapOf(
                "displayName" to safeName,
                "email" to email?.take(160),
                "photoUrl" to photoUrl?.take(500),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
        userRef.update(updates).await()
      }

      val defaultProfileRef = userRef.collection("profiles").document("default")
      if (!defaultProfileRef.get().await().exists()) {
        defaultProfileRef
            .set(
                mapOf(
                    "userId" to uid,
                    "name" to "Principal",
                    "avatarColorHex" to "#FF3B5C",
                    "iconName" to "person",
                    "kidsSafeMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateYouTubeOAuthStatus(connected: Boolean): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid)
      path = ref.path
      ref.update(
              mapOf(
                  "youtubeOAuthConnected" to connected,
                  "updatedAt" to FieldValue.serverTimestamp(),
              )
          )
          .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun createViewingProfile(
      name: String,
      colorHex: String,
      kidsSafeMode: Boolean,
  ): Result<String> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/profiles"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(40).ifBlank { "Nuevo perfil" }
      val profileId = sanitizeId("prof_${System.currentTimeMillis()}")
      val ref = db.collection("users").document(uid).collection("profiles").document(profileId)
      path = ref.path
      ref.set(
              mapOf(
                  "userId" to uid,
                  "name" to cleanName,
                  "avatarColorHex" to colorHex.take(16),
                  "iconName" to if (kidsSafeMode) "child_care" else "person",
                  "kidsSafeMode" to kidsSafeMode,
                  "createdAt" to FieldValue.serverTimestamp(),
                  "updatedAt" to FieldValue.serverTimestamp(),
              )
          )
          .await()
      Result.success(profileId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveSettings(settings: UserSettings): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/settings/mod_config"
    return try {
      val uid = requireUserId()
      val ref =
          db.collection("users").document(uid).collection("settings").document("mod_config")
      path = ref.path
      val exists = ref.get().await().exists()
      if (!exists) {
        ref.set(settings.toCreateMap(uid)).await()
      } else {
        val updateMap =
            settings.toCreateMap(uid).toMutableMap().apply {
              remove("userId")
              remove("createdAt")
            }
        ref.update(updateMap).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun upsertLibraryEntry(
      profileId: String,
      video: YouTubeVideo,
      watchLater: Boolean? = null,
      savedOffline: Boolean? = null,
      liked: Boolean? = null,
      watched: Boolean? = null,
      lastPositionSec: Int? = null,
  ): Result<Unit> {
    val cleanProfile = sanitizeId(profileId)
    val docId = sanitizeId("${cleanProfile}_${video.id}")
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/library/$docId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("library").document(docId)
      path = ref.path
      val snap = ref.get().await()
      if (!snap.exists()) {
        val payload =
            mapOf(
                "userId" to uid,
                "profileId" to cleanProfile.take(64),
                "videoId" to sanitizeId(video.id).take(64),
                "title" to video.title.take(300).ifBlank { "Vídeo de YouTube" },
                "channelId" to video.channelId.take(100),
                "channelTitle" to video.channelTitle.take(150).ifBlank { "YouTube" },
                "thumbnailUrl" to video.thumbnailUrl.take(500),
                "durationText" to video.durationText.take(32),
                "durationSeconds" to video.durationSeconds.coerceIn(0, 864000),
                "viewCountText" to video.viewCountText.take(40),
                "publishedAtText" to video.publishedAtText.take(40),
                "aspectRatio" to video.aspectRatio.toDouble().coerceIn(0.1, 5.0),
                "shortVideo" to video.isShort,
                "liveStream" to video.isLive,
                "watchLater" to (watchLater ?: false),
                "savedOffline" to (savedOffline ?: false),
                "liked" to (liked ?: false),
                "watched" to (watched ?: false),
                "lastPositionSec" to (lastPositionSec ?: 0).coerceIn(0, 864000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ref.set(payload).await()
      } else {
        val updates = mutableMapOf<String, Any>(
            "title" to video.title.take(300).ifBlank { "Vídeo de YouTube" },
            "channelTitle" to video.channelTitle.take(150).ifBlank { "YouTube" },
            "thumbnailUrl" to video.thumbnailUrl.take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        watchLater?.let { updates["watchLater"] = it }
        savedOffline?.let { updates["savedOffline"] = it }
        liked?.let { updates["liked"] = it }
        watched?.let { updates["watched"] = it }
        lastPositionSec?.let { updates["lastPositionSec"] = it.coerceIn(0, 864000) }
        ref.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun createPlaylist(title: String, description: String, initialVideo: YouTubeVideo?): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/playlists"
    return try {
      val uid = requireUserId()
      val id = sanitizeId("pl_${System.currentTimeMillis()}")
      val ref = db.collection("users").document(uid).collection("playlists").document(id)
      path = ref.path
      val videoIds = if (initialVideo != null) listOf(initialVideo.id) else emptyList()
      ref.set(
              mapOf(
                  "userId" to uid,
                  "title" to title.trim().take(100).ifBlank { "Nueva lista" },
                  "description" to description.trim().take(500),
                  "videoIds" to videoIds,
                  "thumbnailUrl" to (initialVideo?.thumbnailUrl?.take(500) ?: ""),
                  "createdAt" to FieldValue.serverTimestamp(),
                  "updatedAt" to FieldValue.serverTimestamp(),
              )
          )
          .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun addVideoToPlaylist(playlist: UserPlaylist, video: YouTubeVideo): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/playlists/${playlist.id}"
    return try {
      val uid = requireUserId()
      val ref =
          db.collection("users").document(uid).collection("playlists").document(sanitizeId(playlist.id))
      path = ref.path
      val updatedIds = (playlist.videoIds + video.id).distinct().take(200)
      ref.update(
              mapOf(
                  "videoIds" to updatedIds,
                  "thumbnailUrl" to playlist.thumbnailUrl.ifBlank { video.thumbnailUrl }.take(500),
                  "updatedAt" to FieldValue.serverTimestamp(),
              )
          )
          .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleSubscription(channel: YouTubeChannel, subscribe: Boolean): Result<Unit> {
    val chId = sanitizeId(channel.id.ifBlank { channel.title })
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/subscriptions/$chId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("subscriptions").document(chId)
      path = ref.path
      if (subscribe) {
        val payload =
            mapOf(
                "userId" to uid,
                "channelId" to chId.take(100),
                "channelTitle" to channel.title.take(150).ifBlank { "Canal" },
                "avatarUrl" to channel.avatarUrl.take(500),
                "subscriberCountText" to channel.subscriberCountText.take(40),
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        if (!ref.get().await().exists()) ref.set(payload).await()
      } else {
        ref.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveSearchQuery(query: String, filterType: String): Result<Unit> {
    val clean = query.trim().take(200)
    if (clean.isBlank()) return Result.success(Unit)
    val docId = sanitizeId("q_${clean.lowercase().hashCode()}")
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/search_history/$docId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("search_history").document(docId)
      path = ref.path
      val exists = ref.get().await().exists()
      if (!exists) {
        ref.set(
                mapOf(
                    "userId" to uid,
                    "query" to clean,
                    "filterType" to filterType.take(32),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
      } else {
        ref.update(
                mapOf(
                    "filterType" to filterType.take(32),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun clearWatchHistory(): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/library"
    return try {
      val uid = requireUserId()
      val col = db.collection("users").document(uid).collection("library")
      val docs = col.get().await().documents
      for (doc in docs) {
        doc.reference
            .update(
                mapOf(
                    "watched" to false,
                    "lastPositionSec" to 0,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("FirestoreRepo", "clearWatchHistory error", e)
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun clearSearchHistory(): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauth"}/search_history"
    return try {
      val uid = requireUserId()
      val col = db.collection("users").document(uid).collection("search_history")
      val docs = col.get().await().documents
      for (doc in docs) {
        doc.reference.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
