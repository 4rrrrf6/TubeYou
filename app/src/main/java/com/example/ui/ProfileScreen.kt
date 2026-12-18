package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
    adaptive: DeviceAdaptiveProfile,
    onOpenGoogleYouTubeLink: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTubeYouMod: () -> Unit,
    onOpenLibrary: () -> Unit,
    onSelectVideo: (YouTubeVideo) -> Unit,
    onOpenChannel: (channelId: String, channelTitle: String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
  val tokens = LocalTubeYouTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val activeProf = viewingProfiles.firstOrNull { it.id == activeProfileId }
  val historyItems = libraryEntries.filter { it.watched }
  val likedItems = libraryEntries.filter { it.liked }
  val watchLaterItems = libraryEntries.filter { it.watchLater }

  LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("profile_screen"),
      contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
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
              Text("Cambiar cuenta")
            }
          }
        }
      }
    }

    // Google -> YouTube WebView Session Linker (solves bot check inside embedded videos)
    item {
      TubeYouCard(highlighted = !isGoogleYouTubeLinked) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
              color = if (isGoogleYouTubeLinked) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
              shape = CircleShape,
              modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                  if (isGoogleYouTubeLinked) Icons.Default.CheckCircle else Icons.Default.Link,
                  contentDescription = null,
                  tint = if (isGoogleYouTubeLinked) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = if (isGoogleYouTubeLinked) "Sesión de Google vinculada en YouTube" else "Vincular Google al reproductor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
            Spacer(Modifier.height(4.dp))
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
            count = likedItems.size,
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
            count = subscriptions.size,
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

    // Recent likes / watch history strip
    if (likedItems.isNotEmpty()) {
      item {
        Text("Vídeos que te gustaron (${likedItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(likedItems.take(8), key = { "prof_like_${it.id}" }) { entry ->
            val vid = entry.toYouTubeVideo()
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
                "Región, idioma, notificaciones, privacidad y caché (${playlists.size} listas)",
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
          onClick = { AuthManager.signOut(credentialManager, scope) },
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
