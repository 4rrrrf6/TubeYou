package com.example.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

import android.os.Build
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.atomic.AtomicBoolean

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleYouTubeSessionDialog(
    onLinked: () -> Unit,
    onDismiss: () -> Unit,
) {
  var currentUrl by remember {
    mutableStateOf(
        "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fm.youtube.com%2F"
    )
  }
  var hasSessionCookie by remember { mutableStateOf(false) }
  var hasFinished by remember { mutableStateOf(false) }
  var isPageLoading by remember { mutableStateOf(true) }
  var loadError by remember { mutableStateOf<String?>(null) }
  var rendererCrashed by remember { mutableStateOf(false) }
  var reloadKey by remember { mutableIntStateOf(0) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  val destroyedOnce = remember(reloadKey) { AtomicBoolean(false) }
  val lifecycleOwner = LocalLifecycleOwner.current

  fun safeDestroyLoginWebView(target: WebView?) {
    if (target == null) return
    try {
      target.stopLoading()
      target.onPause()
      target.webViewClient = WebViewClient()
      target.webChromeClient = null
      (target.parent as? ViewGroup)?.removeView(target)
      target.destroy()
    } catch (_: Throwable) {
    }
  }

  DisposableEffect(lifecycleOwner, webViewRef, destroyedOnce) {
    val wv = webViewRef
    val observer = LifecycleEventObserver { _, event ->
      if (!destroyedOnce.get()) {
        when (event) {
          Lifecycle.Event.ON_PAUSE -> runCatching { wv?.onPause() }
          Lifecycle.Event.ON_RESUME -> runCatching { wv?.onResume() }
          else -> Unit
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  DisposableEffect(reloadKey) {
    val guard = destroyedOnce
    onDispose {
      val wv = webViewRef
      webViewRef = null
      if (wv != null && guard.compareAndSet(false, true)) {
        safeDestroyLoginWebView(wv)
      }
    }
  }

  Dialog(
      onDismissRequest = onDismiss,
      properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
      Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
              onClick = {
                if (!hasFinished) {
                  hasFinished = true
                  onDismiss()
                }
              }
          ) {
            Icon(Icons.Default.Close, contentDescription = "Cerrar")
          }
          Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text("Vincular cuenta de Google", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                if (rendererCrashed) "El navegador integrado se cerró. Pulsa Reintentar."
                else if (loadError != null) loadError!!
                else if (hasSessionCookie) "Sesión detectada. Pulsa Listo para reproducir."
                else "Inicia sesión para que YouTube confirme tu cuenta en el reproductor.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
              onClick = {
                if (!hasFinished) {
                  val ytCookies =
                      runCatching {
                        val cmInst = CookieManager.getInstance()
                        listOf("https://www.youtube.com", "https://m.youtube.com")
                            .joinToString("; ") { cmInst.getCookie(it).orEmpty() }
                      }.getOrNull().orEmpty()
                  val logged =
                      ytCookies.contains("LOGIN_INFO=") ||
                          ytCookies.contains("SAPISID=") ||
                          ytCookies.contains("__Secure-3PAPISID=") ||
                          ytCookies.contains("SID=")
                  hasFinished = true
                  runCatching { CookieManager.getInstance().flush() }
                  if (logged) onLinked()
                  onDismiss()
                }
              },
              shape = CircleShape,
          ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Listo")
          }
        }

        if (isPageLoading && !rendererCrashed) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (rendererCrashed) {
          Box(
              modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
              contentAlignment = Alignment.Center,
          ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                  "Se interrumpió el proceso web de inicio de sesión.",
                  style = MaterialTheme.typography.bodyLarge,
                  textAlign = TextAlign.Center,
              )
              Button(
                  onClick = {
                    rendererCrashed = false
                    reloadKey++
                  },
                  shape = CircleShape,
              ) {
                Text("Reintentar")
              }
            }
          }
        } else {
          androidx.compose.runtime.key(reloadKey) {
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { ctx ->
                  WebView(ctx).apply {
                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    runCatching {
                      val cm = CookieManager.getInstance()
                      cm.setAcceptCookie(true)
                      cm.setAcceptThirdPartyCookies(this, true)
                    }
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                      settings.offscreenPreRaster = false
                    }
                    settings.userAgentString = settings.userAgentString.replace("; wv", "")
                    val currentGuard = destroyedOnce
                    webChromeClient = WebChromeClient()
                    webViewClient =
                        object : WebViewClient() {
                          override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            if (!currentGuard.get()) {
                              isPageLoading = true
                              loadError = null
                            }
                          }

                          override fun onReceivedError(
                              view: WebView?,
                              request: WebResourceRequest?,
                              error: WebResourceError?,
                          ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true && !currentGuard.get()) {
                              isPageLoading = false
                              loadError = "No se pudo cargar la página de Google. Revisa tu conexión."
                            }
                          }

                          override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (hasFinished || currentGuard.get()) return
                            isPageLoading = false
                            if (url != null) currentUrl = url
                            val ytCookies =
                                runCatching {
                                  val cmInst = CookieManager.getInstance()
                                  listOf("https://www.youtube.com", "https://m.youtube.com")
                                      .joinToString("; ") { cmInst.getCookie(it).orEmpty() }
                                }.getOrNull().orEmpty()
                            val logged =
                                ytCookies.contains("LOGIN_INFO=") ||
                                    ytCookies.contains("SAPISID=") ||
                                    ytCookies.contains("__Secure-3PAPISID=") ||
                                    ytCookies.contains("SID=")
                            hasSessionCookie = logged
                            if (logged && url != null && url.contains("youtube.com")) {
                              hasFinished = true
                              runCatching { CookieManager.getInstance().flush() }
                              view?.post {
                                onLinked()
                                onDismiss()
                              } ?: run {
                                onLinked()
                                onDismiss()
                              }
                            }
                          }

                          override fun onRenderProcessGone(
                              view: WebView?,
                              detail: RenderProcessGoneDetail?,
                          ): Boolean {
                            if (webViewRef === view) {
                              webViewRef = null
                            }
                            if (view != null && currentGuard.compareAndSet(false, true)) {
                              view.post { safeDestroyLoginWebView(view) }
                            }
                            rendererCrashed = true
                            return true
                          }
                        }
                    webViewRef = this
                    loadUrl(currentUrl)
                  }
                },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateActionSheet(
    onDismiss: () -> Unit,
    onCreatePlaylist: (title: String, description: String) -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onOpenUrlOrVideoId: (String) -> Unit,
    onPickLocalMedia: () -> Unit = {},
    onOpenTubeYouMod: () -> Unit,
) {
  var showNewPlaylist by remember { mutableStateOf(false) }
  var showOpenLink by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Crear y acceder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      CreateSheetRow(
          icon = Icons.Default.VideoFile,
          title = "Reproducir vídeo o audio local",
          subtitle = "Abre un archivo multimedia de tu dispositivo con Media3 / ExoPlayer",
          onClick = {
            onDismiss()
            onPickLocalMedia()
          },
      )
      CreateSheetRow(
          icon = Icons.AutoMirrored.Filled.PlaylistAdd,
          title = "Crear lista de reproducción",
          subtitle = "Organiza tus vídeos y Shorts guardados en tu cuenta",
          onClick = { showNewPlaylist = true },
      )
      CreateSheetRow(
          icon = Icons.Default.Link,
          title = "Abrir enlace o ID de YouTube",
          subtitle = "Pega una URL de youtube.com, youtu.be o Shorts para verlo aquí",
          onClick = { showOpenLink = true },
      )
      CreateSheetRow(
          icon = Icons.Default.PersonAdd,
          title = "Crear perfil de visualización",
          subtitle = "Separa recomendaciones, historial y modo seguro",
          onClick = {
            onDismiss()
            onOpenProfileSwitcher()
          },
      )
      CreateSheetRow(
          icon = Icons.Default.AutoAwesome,
          title = "Personalizar con TubeYou Mod",
          subtitle = "Cambia a Liquid Glass iOS 26, Material 3 Expressive o audio",
          onClick = {
            onDismiss()
            onOpenTubeYouMod()
          },
      )
      Spacer(Modifier.height(16.dp))
    }
  }

  if (showNewPlaylist) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { showNewPlaylist = false },
        title = { Text("Nueva lista de reproducción") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true)
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción") })
          }
        },
        confirmButton = {
          Button(
              onClick = {
                if (title.isNotBlank()) {
                  onCreatePlaylist(title.trim(), desc.trim())
                  showNewPlaylist = false
                  onDismiss()
                }
              },
              enabled = title.isNotBlank(),
          ) { Text("Crear") }
        },
        dismissButton = {
          TextButton(onClick = { showNewPlaylist = false }) { Text("Cancelar") }
        },
    )
  }

  if (showOpenLink) {
    var rawLink by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { showOpenLink = false },
        title = { Text("Reproducir enlace de YouTube") },
        text = {
          OutlinedTextField(
              value = rawLink,
              onValueChange = { rawLink = it },
              label = { Text("URL o ID del vídeo / Short") },
              placeholder = { Text("https://youtu.be/...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
          )
        },
        confirmButton = {
          Button(
              onClick = {
                if (rawLink.isNotBlank()) {
                  onOpenUrlOrVideoId(rawLink.trim())
                  showOpenLink = false
                  onDismiss()
                }
              },
              enabled = rawLink.isNotBlank(),
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Abrir")
          }
        },
        dismissButton = {
          TextButton(onClick = { showOpenLink = false }) { Text("Cancelar") }
        },
    )
  }
}

@Composable
private fun CreateSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
  TubeYouCard(
      modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
