package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.adaptive.DeviceAdaptiveProfile
import com.example.data.firebase.AuthManager
import com.example.model.ChannelSubscription
import com.example.model.LibraryEntry
import com.example.model.MyYouTubeChannelInfo
import com.example.model.UserPlaylist
import com.example.model.UserProfile
import com.example.model.ViewingProfile
import com.example.model.YouTubeVideo
import com.example.ui.theme.LocalTubeYouTokens

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    viewingProfiles: List<ViewingProfile>,
    activeProfileId: String,
    libraryEntries: List<LibraryEntry>,
    playlists: List<UserPlaylist>,
    subscriptions: List<ChannelSubscription>,
    isGoogleYouTubeLinked: Boolean,
    youtubeOAuthConnected: Boolean = false,
    myYouTubeChannel: MyYouTubeChannelInfo? = null,
    youtubeLikedVideos: List<YouTubeVideo> = emptyList(),
    youtubeMyUploads: List<YouTubeVideo> = emptyList(),
    oauthPlaylistsCount: Int = 0,
    oauthChannelsCount: Int = 0,
    isGuestMode: Boolean = false,
    adaptive: DeviceAdaptiveProfile,
    onOpenGoogleYouTubeLink: () -> Unit,
    onConnectYouTubeOAuth: () -> Unit = {},
    onRefreshYouTubeOAuth: () -> Unit = {},
    onDisconnectYouTubeOAuth: () -> Unit = {},
    onOpenProfileSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTubeYouMod: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOutOverride: (() -> Unit)? = null,
) {
  val tokens = LocalTubeYouTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val activeProf = viewingProfiles.firstOrNull { it.id == activeProfileId }
  val historyItems = libraryEntries.filter { it.watched }
  val mergedLikes =
      remember(libraryEntries, youtubeLikedVideos) {
        (youtubeLikedVideos + libraryEntries.filter { it.liked }.map { it.toYouTubeVideo() })
            .distinctBy { it.id }
      }
  val watchLaterItems = libraryEntries.filter { it.watchLater }

  val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("profile_screen"),
      contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 112.dp + navBottom),
      verticalArrangement = Arrangement.spacedBy(tokens.spacingUnit),
  ) {
    // Google Account Card
    item {
      TubeYouCard(highlighted = true) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (!userProfile?.photoUrl.isNullOrBlank()) {
              AsyncImage(
                  model = userProfile.photoUrl,
                  contentDescription = "Avatar de perfil",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(62.dp).clip(CircleShape),
              )
            } else {
              Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(62.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(32.dp))
                }
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                  text = userProfile?.displayName?.ifBlank { "Usuario Google" } ?: "Usuario Google",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
              )
              if (!userProfile?.email.isNullOrBlank()) {
                Text(
                    text = userProfile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                  text = "Perfil activo: ${activeProf?.name ?: "Principal"}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOpenProfileSwitcher, shape = CircleShape) {
              Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Perfiles")
            }
            OutlinedButton(
                onClick = {
                  AuthManager.onGoogleSignInClicked(
                      context = context,
                      credentialManager = credentialManager,
                      onAuthSuccess = { onShowMessage("Cuenta de Google actualizada") },
                      onAuthError = { err -> onShowMessage(err) },
                      scope = scope,
                  )
                },
                shape = CircleShape,
            ) {
              Text(if (isGuestMode) "Iniciar sesión" else "Cambiar cuenta")
            }
          }
        }
      }
    }

    // Official YouTube Data API v3 OAuth 2.0 Card (distinct from Google Sign-In)
    item {
      TubeYouCard(highlighted = !youtubeOAuthConnected) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (!myYouTubeChannel?.avatarUrl.isNullOrBlank()) {
              AsyncImage(
                  model = myYouTubeChannel.avatarUrl,
                  contentDescription = myYouTubeChannel.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(48.dp).clip(CircleShape),
              )
            } else {
              Surface(
                  color =
                      if (youtubeOAuthConnected) MaterialTheme.colorScheme.tertiaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                      if (youtubeOAuthConnected) Icons.Default.CheckCircle else Icons.Default.Link,
                      contentDescription = null,
                      tint =
                          if (youtubeOAuthConnected) MaterialTheme.colorScheme.onTertiaryContainer
                          else MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                  text =
                      if (youtubeOAuthConnected)
                        myYouTubeChannel?.title?.ifBlank { "Cuenta de YouTube conectada" }
                            ?: "Cuenta de YouTube conectada"
                      else "Autorizar YouTube (OAuth 2.0)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
              )
              if (youtubeOAuthConnected && myYouTubeChannel != null) {
                Text(
                    text = "ID: ${myYouTubeChannel.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                val statsLine =
                    listOf(myYouTubeChannel.subscriberCountText, myYouTubeChannel.videoCountText)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                if (statsLine.isNotBlank()) {
                  Text(statsLine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (myYouTubeChannel.description.isNotBlank()) {
                  Text(
                      myYouTubeChannel.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                  )
                }
              } else {
                Text(
                    "Iniciar sesión con Google solo identifica tu perfil. Autoriza OAuth 2.0 para leer tu canal real, listas, suscripciones, subidas y Me gusta vía YouTube Data API v3.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!youtubeOAuthConnected) {
              Button(
                  onClick = onConnectYouTubeOAuth,
                  shape = CircleShape,
                  modifier = Modifier.testTag("profile_connect_youtube_oauth_button"),
              ) {
                Text("Conectar YouTube")
              }
            } else {
              FilledTonalButton(
                  onClick = onRefreshYouTubeOAuth,
                  shape = CircleShape,
                  modifier = Modifier.testTag("profile_refresh_youtube_oauth_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sincronizar")
              }
              OutlinedButton(
                  onClick = onDisconnectYouTubeOAuth,
                  shape = CircleShape,
              ) {
                Text("Desconectar")
              }
            }
          }
        }
      }
    }

    // Google -> YouTube WebView Session Linker (solves bot check inside embedded videos)
    item {
      TubeYouCard(highlighted = !isGoogleYouTubeLinked) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
                color = if (isGoogleYouTubeLinked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isGoogleYouTubeLinked) Icons.Default.CheckCircle else Icons.Default.Link,
                    contentDescription = null,
                    tint = if (isGoogleYouTubeLinked) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                  text = if (isGoogleYouTubeLinked) "Sesión de Google vinculada en YouTube" else "Vincular Google al reproductor",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
              )
              Text(
                  text =
                      if (isGoogleYouTubeLinked)
                        "Tu reproductor ya usa las cookies de tu cuenta para evitar verificaciones."
                      else
                        "Evita el mensaje 'Sign in to confirm you're not a bot' al reproducir vídeos y Shorts.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Button(
              onClick = onOpenGoogleYouTubeLink,
              shape = CircleShape,
              modifier = Modifier.testTag("profile_link_google_youtube_button"),
          ) {
            Text(if (isGoogleYouTubeLinked) "Actualizar sesión" else "Vincular ahora")
          }
        }
      }
    }

    // Quick stats row
    item {
      Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ProfileStatPill(
            icon = Icons.Default.History,
            label = "Historial",
            count = historyItems.size,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        ProfileStatPill(
            icon = Icons.Default.ThumbUp,
            label = "Me gusta",
            count = mergedLikes.size,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        ProfileStatPill(
            icon = Icons.Default.WatchLater,
            label = "Más tarde",
            count = watchLaterItems.size,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        ProfileStatPill(
            icon = Icons.Default.Subscriptions,
            label = "Canales",
            count = subscriptions.size + oauthChannelsCount,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
      }
    }

    // Subscribed Channels quick strip (tappable to open real ChannelScreen)
    if (subscriptions.isNotEmpty()) {
      item {
        Text("Tus suscripciones (${subscriptions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(subscriptions, key = { "prof_sub_${it.id}" }) { sub ->
            TubeYouCard(
                modifier =
                    Modifier.width(120.dp)
                        .clickable { onOpenChannel(sub.channelId, sub.channelTitle) }
            ) {
              Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (sub.avatarUrl.isNotBlank()) {
                  AsyncImage(
                      model = sub.avatarUrl,
                      contentDescription = sub.channelTitle,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(44.dp).clip(CircleShape),
                  )
                } else {
                  Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = CircleShape,
                      modifier = Modifier.size(44.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(sub.channelTitle.take(1).uppercase(), fontWeight = FontWeight.Bold)
                    }
                  }
                }
                Text(
                    sub.channelTitle,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Real YouTube channel uploads when available via OAuth 2.0
    if (youtubeMyUploads.isNotEmpty()) {
      item {
        Text("Tus vídeos en YouTube (${youtubeMyUploads.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(youtubeMyUploads.take(10), key = { "prof_upload_${it.id}" }) { vid ->
            TubeYouCard(
                modifier = Modifier.width(180.dp).clickable { onSelectVideo(vid) }
            ) {
              Column {
                AsyncImage(
                    model = vid.thumbnailUrl,
                    contentDescription = vid.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius)),
                )
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(vid.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                  Text(vid.publishedAtText.ifBlank { "Tu canal" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
              }
            }
          }
        }
      }
    }

    // Recent likes strip (real YouTube OAuth likes + local likes)
    if (mergedLikes.isNotEmpty()) {
      item {
        Text("Vídeos que te gustaron (${mergedLikes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(mergedLikes.take(10), key = { "prof_like_${it.id}" }) { vid ->
            TubeYouCard(
                modifier = Modifier.width(180.dp).clickable { onSelectVideo(vid) }
            ) {
              Column {
                AsyncImage(
                    model = vid.thumbnailUrl,
                    contentDescription = vid.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(topStart = tokens.cardCornerRadius, topEnd = tokens.cardCornerRadius)),
                )
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(vid.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                  Text(vid.channelTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
              }
            }
          }
        }
      }
    }

    // Featured TubeYou Mod & Settings entries
    item {
      TubeYouCard(
          highlighted = true,
          modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenTubeYouMod).testTag("profile_mod_entry"),
      ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(color = tokens.accent, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("TubeYou Mod", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Liquid Glass iOS 26, Material 3 Expressive, audio, tablet y más",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Abrir TubeYou Mod")
        }
      }
    }

    item {
      TubeYouCard(
          modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings).testTag("profile_settings_entry"),
      ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("Ajustes de la aplicación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Región, idioma, notificaciones, privacidad y caché (${playlists.size + oauthPlaylistsCount} listas)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Abrir Ajustes")
        }
      }
    }

    item {
      OutlinedButton(
          onClick = {
            if (onSignOutOverride != null) onSignOutOverride()
            else AuthManager.signOut(credentialManager, scope)
          },
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Cerrar sesión")
      }
    }
  }
}

@Composable
private fun ProfileStatPill(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
  TubeYouCard(modifier = modifier.clickable(onClick = onClick)) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
      Text(count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}
