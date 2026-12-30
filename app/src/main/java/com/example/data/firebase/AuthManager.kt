package com.example.data.firebase

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.adaptive.findActivity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthManager {
  private const val TAG = "TubeYouAuth"
  private const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"
  private const val YOUTUBE_FORCE_SSL_SCOPE = "https://www.googleapis.com/auth/youtube.force-ssl"

  private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
      context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
      null
    }
  }

  fun attemptAutoSignIn(
      context: Context,
      credentialManager: CredentialManager,
      onAuthSuccess: () -> Unit,
      onUnauthenticated: () -> Unit,
      scope: CoroutineScope,
  ) {
    if (Firebase.auth.currentUser != null) {
      onAuthSuccess()
      return
    }
    val activity = context.findActivity() ?: run {
      onUnauthenticated()
      return
    }
    val clientId =
        resolveDefaultWebClientId(context)
            ?: run {
              onUnauthenticated()
              return
            }
    val googleIdOption =
        GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
      try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
          Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
          onAuthSuccess()
        } else {
          onUnauthenticated()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        onUnauthenticated()
      }
    }
  }

  fun onGoogleSignInClicked(
      context: Context,
      credentialManager: CredentialManager,
      onAuthSuccess: () -> Unit,
      onAuthError: (String) -> Unit,
      scope: CoroutineScope,
      onAuthCancelled: () -> Unit = {},
  ) {
    val activity =
        context.findActivity()
            ?: run {
              onAuthError("No se encontró una Activity activa para iniciar sesión")
              return
            }
    val clientId =
        resolveDefaultWebClientId(context)
            ?: run {
              onAuthError("Falta la configuración de Google Sign-In (default_web_client_id)")
              return
            }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
      try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
          Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
          onAuthSuccess()
        } else {
          onAuthError("Tipo de credencial inesperado")
        }
      } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
        val msg = e.message.orEmpty()
        if (msg.contains("28444") ||
            msg.contains("reauth", ignoreCase = true) ||
            msg.contains("developer console", ignoreCase = true) ||
            msg.contains("sha", ignoreCase = true) ||
            msg.contains("failed", ignoreCase = true) ||
            msg.contains("credential", ignoreCase = true)
        ) {
          onAuthError("Error de Google Sign-In: $msg")
        } else {
          onAuthCancelled()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Google Sign-In failed", e)
        onAuthError(e.localizedMessage ?: "No se pudo iniciar sesión con Google")
      }
    }
  }

  fun signOut(
      credentialManager: CredentialManager,
      scope: CoroutineScope,
      onSignOutComplete: () -> Unit = {},
  ) {
    scope.launch {
      withContext(NonCancellable) {
        try {
          credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
          Log.w(TAG, "Failed to clear credential state: ${e.message}")
        } finally {
          Firebase.auth.signOut()
          onSignOutComplete()
        }
      }
    }
  }

  /**
   * Separate OAuth 2.0 Authorization step for YouTube Data API scopes via Google Identity Services.
   * Distinct from Google Sign-In authentication.
   */
  fun authorizeYouTubeOAuth(
      context: Context,
      onAuthorized: (accessToken: String) -> Unit,
      onNeedsResolution: (PendingIntent) -> Unit,
      onError: (String) -> Unit,
  ) {
    val activity =
        context.findActivity()
            ?: run {
              onError("No se encontró una Activity para autorizar YouTube OAuth 2.0")
              return
            }
    val authRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(Scope(YOUTUBE_READONLY_SCOPE), Scope(YOUTUBE_FORCE_SSL_SCOPE))
            )
            .build()

    runCatching {
      Identity.getAuthorizationClient(activity)
          .authorize(authRequest)
          .addOnSuccessListener { result ->
            if (result.hasResolution()) {
              val pi = result.pendingIntent
              if (pi != null) onNeedsResolution(pi)
              else onError("Falta PendingIntent para consentimiento OAuth")
            } else {
              val token = result.accessToken
              if (!token.isNullOrBlank()) {
                onAuthorized(token)
              } else {
                onError("No se obtuvo token OAuth de YouTube")
              }
            }
          }
          .addOnFailureListener { e ->
            Log.w(TAG, "YouTube OAuth failed: ${e.message}", e)
            onError(formatOAuthError(e))
          }
    }.onFailure { e ->
      Log.e(TAG, "YouTube OAuth client error: ${e.message}", e)
      onError(formatOAuthError(e))
    }
  }

  private fun formatOAuthError(e: Throwable): String {
    val apiEx = e as? ApiException
    if (apiEx != null) {
      return when (apiEx.statusCode) {
        CommonStatusCodes.DEVELOPER_ERROR ->
            "Error OAuth 10 (DEVELOPER_ERROR): revisa SHA-1, paquete y YouTube Data API v3 en Google Cloud."
        CommonStatusCodes.CANCELED ->
            "Autorización de YouTube cancelada."
        CommonStatusCodes.NETWORK_ERROR ->
            "Sin conexión para autorizar YouTube."
        else ->
            "Error al autorizar YouTube (${apiEx.statusCode}): ${apiEx.localizedMessage ?: "desconocido"}"
      }
    }
    return e.localizedMessage ?: "Error al autorizar YouTube OAuth 2.0"
  }

  fun extractOAuthResult(context: Context, data: Intent?): Result<String> {
    val activity =
        context.findActivity()
            ?: return Result.failure(IllegalStateException("No se encontró una Activity activa"))
    if (data == null) {
      return Result.failure(IllegalStateException("Autorización de YouTube cancelada"))
    }
    return try {
      val token =
          Identity.getAuthorizationClient(activity)
              .getAuthorizationResultFromIntent(data)
              .accessToken
      if (!token.isNullOrBlank()) {
        Result.success(token)
      } else {
        Result.failure(IllegalStateException("Google no devolvió un token OAuth de YouTube"))
      }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to parse OAuth result intent: ${e.message}", e)
      Result.failure(IllegalStateException(formatOAuthError(e), e))
    }
  }

  fun extractOAuthTokenFromResult(context: Context, data: Intent?): String? =
      extractOAuthResult(context, data).getOrNull()
}
