package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.AuthManager
import com.example.ui.theme.AccentCrimson

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    firebaseAvailable: Boolean = true,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(firebaseAvailable) {
    if (firebaseAvailable) {
      AuthManager.attemptAutoSignIn(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = onAuthSuccess,
          onUnauthenticated = {},
          scope = scope,
      )
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0D16))) {
    Image(
        painter = painterResource(id = R.drawable.img_tubeyou_hero_1797563313645),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        alpha = 0.45f,
    )
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xAA0A0D16),
                            Color(0x880A0D16),
                            Color(0xEE0A0D16),
                        )
                    )
                )
    )

    Column(
        modifier =
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
      Column(
          modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        Surface(
            color = AccentCrimson,
            shape = CircleShape,
            modifier = Modifier.size(72.dp),
            shadowElevation = 12.dp,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "TubeYou Logo",
                tint = Color.White,
                modifier = Modifier.size(40.dp),
            )
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
              text = "TubeYou",
              style = MaterialTheme.typography.displaySmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(6.dp))
          Text(
              text = "Reproductor adaptable para teléfonos, tablets y plegables con personalización avanzada.",
              style = MaterialTheme.typography.bodyLarge,
              color = Color(0xFFD2D8E6),
          )
        }

        Surface(
            color = Color(0xFF141B2D).copy(alpha = 0.85f),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            FeatureHighlightRow(
                icon = Icons.Default.Devices,
                title = "Diseño Adaptativo Universal",
                subtitle = "Optimizado automáticamente para teléfono, tablet y plegables.",
            )
            FeatureHighlightRow(
                icon = Icons.Default.Style,
                title = "Material 3, Liquid Glass y Fluent",
                subtitle = "Tres estilos visuales completos y apartado TubeYou Mod.",
            )
            FeatureHighlightRow(
                icon = Icons.Default.Sync,
                title = "Sincronización en la nube y perfiles",
                subtitle = "Historial, listas, preferencias y multiperfil con tu cuenta Google.",
            )
          }
        }

        if (errorMsg != null) {
          Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
                text = errorMsg!!,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
            )
          }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (firebaseAvailable) {
            Button(
                onClick = {
                  isLoading = true
                  errorMsg = null
                  AuthManager.onGoogleSignInClicked(
                      context = context,
                      credentialManager = credentialManager,
                      onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                      },
                      onAuthError = { msg ->
                        isLoading = false
                        errorMsg = msg
                      },
                      scope = scope,
                      onAuthCancelled = { isLoading = false },
                  )
                },
                enabled = !isLoading,
                shape = CircleShape,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button"),
            ) {
              if (isLoading) {
                LoadingIndicator(
                    modifier = Modifier.size(26.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text("Continuar con Google", style = MaterialTheme.typography.titleMedium)
              }
            }

            OutlinedButton(
                onClick = onContinueAsGuest,
                enabled = !isLoading,
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                modifier =
                    Modifier.fillMaxWidth()
                        .height(52.dp)
                        .testTag("continue_guest_button"),
            ) {
              Text(
                  "Usar sin cuenta",
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
              )
            }
          } else {
            Button(
                onClick = onContinueAsGuest,
                shape = CircleShape,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(56.dp)
                        .testTag("continue_guest_button"),
            ) {
              Text("Usar sin cuenta", style = MaterialTheme.typography.titleMedium)
            }
          }

          Text(
              text =
                  if (firebaseAvailable)
                    "Sin cuenta puedes ver vídeos, Shorts y guardar ajustes localmente en tu dispositivo."
                  else
                    "Esta compilación no incluye Firebase. Puedes usar TubeYou en modo local.",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFB4BED4),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
  Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
        color = AccentCrimson.copy(alpha = 0.2f),
        shape = CircleShape,
        modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = AccentCrimson, modifier = Modifier.size(20.dp))
      }
    }
    Column {
      Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB4BED4))
    }
  }
}
