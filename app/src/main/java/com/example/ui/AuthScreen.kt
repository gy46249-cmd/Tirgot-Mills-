package com.example.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val EXPECTED_CERT_HASH = "51b9ec3475fce079ae98a846abcff20e95d556cc"

private tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@SuppressLint("DiscouragedApi")
private fun resolveWebClientId(context: Context): String? {
  return try {
    val resId =
      context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) context.getString(resId).trim().takeIf { it.isNotEmpty() } else null
  } catch (_: Exception) {
    null
  }
}

@Suppress("DEPRECATION")
private fun getAppSigningSha1Hex(context: Context): String? {
  return try {
    val pm = context.packageManager
    val sigBytes =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val info = pkgInfo.signingInfo ?: return null
        val certs = if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
        certs?.firstOrNull()?.toByteArray()
      } else {
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
      } ?: return null
    val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
    digest.joinToString("") { "%02x".format(it) }
  } catch (_: Exception) {
    null
  }
}

fun isGoogleSignInConfigured(context: Context): Boolean {
  return resolveWebClientId(context) != null
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
): Job {
  return scope.launch {
    if (Firebase.auth.currentUser != null) {
      onAuthSuccess()
      return@launch
    }
    try {
      val pending = Firebase.auth.pendingAuthResult
      if (pending != null) {
        pending.await()
        onAuthSuccess()
        return@launch
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Ignore stale pending auth errors on cold start
    }
    val activity = context.findActivity() ?: run {
      onUnauthenticated()
      return@launch
    }
    val clientId =
      resolveWebClientId(context) ?: run {
        onUnauthenticated()
        return@launch
      }
    val googleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    try {
      val result =
        withTimeoutOrNull(5_000L) {
          credentialManager.getCredential(activity, request)
        }
      val cred = result?.credential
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
  onAuthCancelled: (String) -> Unit = {},
) {
  val activity = context.findActivity() ?: run {
    onAuthError("Unable to launch Google Sign-In without an Activity context")
    return
  }
  val clientId =
    resolveWebClientId(context) ?: run {
      onAuthError(
        "Google Sign-In configuration missing in this build. Please use the AI Studio build or include google-services.json."
      )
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
        onAuthError("Unexpected credential type returned")
      }
    } catch (e: GetCredentialCancellationException) {
      val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
      Log.w("Auth", "GetSignInWithGoogleOption cancelled: $detail", e)
      val userActuallyCancelled =
        detail.contains("cancelled by the user", ignoreCase = true) ||
          detail.contains("canceled by the user", ignoreCase = true)
      if (!userActuallyCancelled) {
        tryGoogleIdAndBrowserFallback(
          activity = activity,
          credentialManager = credentialManager,
          clientId = clientId,
          primaryDetail = detail,
          onAuthSuccess = onAuthSuccess,
          onAuthError = onAuthCancelled,
        )
      } else {
        onAuthCancelled("Sign-in was cancelled. Please select a Google account to play online.")
      }
    } catch (e: NoCredentialException) {
      Log.w("Auth", "NoCredentialException on GetSignInWithGoogleOption, trying fallback", e)
      tryGoogleIdAndBrowserFallback(
        activity = activity,
        credentialManager = credentialManager,
        clientId = clientId,
        primaryDetail = e.errorMessage?.toString() ?: "NoCredential",
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      val detail = (e as? GetCredentialException)?.errorMessage?.toString()
      val msg = detail?.takeIf { it.isNotBlank() } ?: e.localizedMessage.orEmpty()
      tryGoogleIdAndBrowserFallback(
        activity = activity,
        credentialManager = credentialManager,
        clientId = clientId,
        primaryDetail = msg,
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
      )
    }
  }
}

private suspend fun tryGoogleIdAndBrowserFallback(
  activity: Activity,
  credentialManager: CredentialManager,
  clientId: String,
  primaryDetail: String,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  var fallbackDetail = ""
  var userCancelledPicker = false
  try {
    val fallbackOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
    val cred = credentialManager.getCredential(activity, fallbackRequest).credential
    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
      Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
      onAuthSuccess()
      return
    }
  } catch (e: GetCredentialCancellationException) {
    val msg = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
    userCancelledPicker =
      msg.contains("cancelled by the user", ignoreCase = true) ||
        msg.contains("canceled by the user", ignoreCase = true)
    fallbackDetail = msg
  } catch (e: NoCredentialException) {
    fallbackDetail = e.errorMessage?.toString() ?: "No Google account available"
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    fallbackDetail = (e as? GetCredentialException)?.errorMessage?.toString() ?: e.localizedMessage.orEmpty()
  }

  if (userCancelledPicker) {
    onAuthError("Sign-in was cancelled. Please select a Google account to play online.")
    return
  }

  // Fallback to Firebase OAuth Chrome Custom Tab Google Sign-In when Play Services Credential Manager fails (e.g. [16] Account reauth failed)
  signInWithGoogleBrowser(
    activity = activity,
    priorHint = primaryDetail.ifBlank { fallbackDetail },
    onAuthSuccess = onAuthSuccess,
    onAuthError = onAuthError,
  )
}

fun launchGoogleBrowserSignIn(
  context: Context,
  scope: CoroutineScope,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  val activity = context.findActivity() ?: run {
    onAuthError("Unable to open browser sign-in without an Activity context")
    return
  }
  scope.launch {
    signInWithGoogleBrowser(
      activity = activity,
      priorHint = "",
      onAuthSuccess = onAuthSuccess,
      onAuthError = onAuthError,
    )
  }
}

private suspend fun signInWithGoogleBrowser(
  activity: Activity,
  priorHint: String,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  try {
    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
      pending.await()
      onAuthSuccess()
      return
    }
    val provider =
      OAuthProvider.newBuilder("google.com")
        .addCustomParameter("prompt", "select_account")
        .build()
    Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
    onAuthSuccess()
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Log.e("Auth", "Browser Google Sign-In failed", e)
    val sha1 = getAppSigningSha1Hex(activity)
    val shaNote =
      if (sha1 != null && !sha1.equals(EXPECTED_CERT_HASH, ignoreCase = true)) {
        "\nAPK signing key mismatch. Add DEBUG_KEYSTORE_BASE64 to GitHub Secrets or use the APK built from AI Studio."
      } else {
        ""
      }
    val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: priorHint.ifBlank { "Sign-in failed." }
    onAuthError("$msg$shaNote")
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
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleSignInSheet(
  pendingInviteCode: String?,
  onDismiss: () -> Unit,
  onAuthSuccess: () -> Unit,
  onPlayOfflineFallback: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val signInConfigured = remember(context) { isGoogleSignInConfigured(context) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("google_sign_in_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Play Online with Friends",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
        }
      }

      if (signInConfigured) {
        Text(
          text =
            if (!pendingInviteCode.isNullOrBlank()) {
              "Sign in with Google to join Room $pendingInviteCode and play live with your friend."
            } else {
              "Sign in with Google to create invite links, challenge friends live, and save your rating & win streak."
            },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GoogleSignInButton(onAuthSuccess = onAuthSuccess)

        if (onPlayOfflineFallback != null) {
          TextButton(
            onClick = onPlayOfflineFallback,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Play Offline Instead",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              "Online sign-in is not configured in this standalone build. Add GOOGLE_SERVICES_JSON to GitHub Secrets (or download the APK from AI Studio) to enable Google Sign-In & Live Multiplayer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }

        if (onPlayOfflineFallback != null) {
          Button(
            onClick = onPlayOfflineFallback,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
          ) {
            Text(
              text = "Play Offline",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        } else {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("Close")
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
fun GoogleSignInButton(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val signInConfigured = remember(context) { isGoogleSignInConfigured(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(signInConfigured) {
    if (!signInConfigured) return@LaunchedEffect
    try {
      val pending = Firebase.auth.pendingAuthResult
      if (pending != null) {
        isLoading = true
        pending.await()
        isLoading = false
        onAuthSuccess()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      isLoading = false
      errorText = e.localizedMessage ?: "Sign in failed."
    }
  }

  if (!signInConfigured) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = modifier.fillMaxWidth(),
    ) {
      Text(
        text =
          "Online sign-in requires google-services.json in the build (set GOOGLE_SERVICES_JSON in GitHub Secrets or install from AI Studio).",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(12.dp),
      )
    }
    return
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (errorText != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = errorText!!,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    Button(
      onClick = {
        errorText = null
        isLoading = true
        onGoogleSignInClicked(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = {
            isLoading = false
            onAuthSuccess()
          },
          onAuthError = { msg ->
            isLoading = false
            errorText = msg
          },
          scope = scope,
          onAuthCancelled = { msg ->
            isLoading = false
            errorText = msg
          },
        )
      },
      enabled = !isLoading,
      shape = RoundedCornerShape(28.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in_button"),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = MaterialTheme.colorScheme.onPrimary,
          strokeWidth = 2.dp,
        )
        Spacer(modifier = Modifier.size(10.dp))
        Text("Signing in...")
      } else {
        Icon(
          imageVector = Icons.Filled.AccountCircle,
          contentDescription = null,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.size(10.dp))
        Text(
          text = "Sign in with Google",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    if (errorText != null && !isLoading) {
      OutlinedButton(
        onClick = {
          errorText = null
          isLoading = true
          launchGoogleBrowserSignIn(
            context = context,
            scope = scope,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorText = msg
            },
          )
        },
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_browser_sign_in_button"),
      ) {
        Text(
          text = "Continue with Google in Browser",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
