package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

private const val AUTH_TAG = "Auth"
private const val AUTO_SIGN_IN_TIMEOUT_MS = 4000L

data class AuthErrorDetails(
    val message: String,
    val diagnosticSha1: String? = null
)

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return@runCatching null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrNull()
}

private fun isReauthOrConfigFailure(detail: String?): Boolean {
    if (detail.isNullOrBlank()) return false
    val lower = detail.lowercase()
    return lower.contains("[16]") ||
        lower.contains("reauth") ||
        lower.contains("28436") ||
        lower.contains("cannot find a matching credential") ||
        lower.contains("developer_error")
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val response = withTimeoutOrNull(AUTO_SIGN_IN_TIMEOUT_MS) {
                credentialManager.getCredential(activity, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                if (authResult.user != null) {
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(AUTH_TAG, "Silent auto sign-in skipped: ${e.message}")
            onUnauthenticated()
        }
    }
}

private suspend fun exchangeCredentialWithFirebase(
    cred: androidx.credentials.Credential
): Result<FirebaseUser> {
    if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return Result.failure(IllegalStateException("Unexpected credential type received (${cred.type})."))
    }
    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
    val token = googleIdTokenCredential.idToken
    if (token.isBlank()) {
        return Result.failure(IllegalStateException("Google returned an empty ID token. Please try again."))
    }
    Log.d(AUTH_TAG, "Exchanging Google ID token with Firebase Auth")
    val authResult = Firebase.auth
        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
        .await()
    val user = authResult.user
        ?: return Result.failure(IllegalStateException("Sign-in completed without an active user session. Please try again."))
    Log.d(AUTH_TAG, "Firebase Google Sign-In succeeded for uid=${user.uid}")
    return Result.success(user)
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorDetails) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (AuthErrorDetails) -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onAuthError(AuthErrorDetails("Google Sign-In configuration missing: default_web_client_id not found."))
        return
    }
    if (clientId.isBlank()) {
        onAuthError(AuthErrorDetails("Google Sign-In configuration error: Web Client ID is empty."))
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError(AuthErrorDetails("Unable to resolve host activity for Google Sign-In."))
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            Log.d(AUTH_TAG, "Launching primary Google Sign-In via CredentialManager")
            val response = credentialManager.getCredential(activity, primaryRequest)
            exchangeCredentialWithFirebase(response.credential)
                .onSuccess { onAuthSuccess() }
                .onFailure { err -> onAuthError(AuthErrorDetails(err.localizedMessage ?: "Sign-in failed.")) }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.message?.takeIf { it.isNotBlank() }
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: $detail", e)

            if (isReauthOrConfigFailure(detail)) {
                // Clear stale Credential Manager state and retry once using a separate single-option GetGoogleIdOption request.
                Log.w(AUTH_TAG, "Reauth failure detected ($detail); clearing credential state and attempting fallback picker")
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                try {
                    val fallbackResp = credentialManager.getCredential(activity, fallbackRequest)
                    exchangeCredentialWithFirebase(fallbackResp.credential)
                        .onSuccess { onAuthSuccess() }
                        .onFailure { err ->
                            onAuthError(AuthErrorDetails(err.localizedMessage ?: "Sign-in failed."))
                        }
                    return@launch
                } catch (fallbackCancel: GetCredentialCancellationException) {
                    val fallbackDetail = fallbackCancel.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                        ?: fallbackCancel.message?.takeIf { it.isNotBlank() }
                        ?: detail
                    Log.w(AUTH_TAG, "Fallback Google Sign-In also cancelled: $fallbackDetail", fallbackCancel)
                    val sha1 = getAppSigningSha1(context)
                    onAuthCancelled(
                        AuthErrorDetails(
                            message = "Google Sign-In failed ($fallbackDetail). This usually means the installed APK's signing SHA-1 is not registered on Firebase (or your GitHub release built with a fallback keystore).",
                            diagnosticSha1 = sha1
                        )
                    )
                    return@launch
                } catch (fallbackErr: CancellationException) {
                    throw fallbackErr
                } catch (fallbackErr: Exception) {
                    Log.e(AUTH_TAG, "Fallback Google Sign-In failed", fallbackErr)
                    val sha1 = getAppSigningSha1(context)
                    onAuthError(
                        AuthErrorDetails(
                            message = "Google Sign-In failed ($detail). Verify that this APK's signing SHA-1 matches Firebase.",
                            diagnosticSha1 = sha1
                        )
                    )
                    return@launch
                }
            }

            val userMessage = if (!detail.isNullOrBlank() && !detail.equals("activity is cancelled by the user.", ignoreCase = true)) {
                "Google Sign-In was cancelled ($detail). Please try again."
            } else {
                "Google Sign-In was cancelled before completing. Please select a Google account to continue."
            }
            onAuthCancelled(AuthErrorDetails(userMessage))
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google credentials available: ${e.errorMessage ?: e.message}", e)
            val sha1 = getAppSigningSha1(context)
            onAuthError(
                AuthErrorDetails(
                    message = "No Google account available for sign-in, or this APK's SHA-1 is not registered on Firebase.",
                    diagnosticSha1 = sha1
                )
            )
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e(AUTH_TAG, "Credential provider configuration error", e)
            onAuthError(AuthErrorDetails("Google Play Services credential provider is unavailable or outdated on this device."))
        } catch (e: GetCredentialInterruptedException) {
            Log.w(AUTH_TAG, "Google Sign-In interrupted", e)
            onAuthError(AuthErrorDetails("Google Sign-In was interrupted. Please tap Sign in with Google again."))
        } catch (e: GetCredentialException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage
                ?: e.type
            Log.e(AUTH_TAG, "CredentialManager error (${e.type}): $detail", e)
            val sha1 = if (isReauthOrConfigFailure(detail)) getAppSigningSha1(context) else null
            onAuthError(AuthErrorDetails("Google Sign-In failed: $detail", diagnosticSha1 = sha1))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(AUTH_TAG, "Failed to parse Google ID token", e)
            onAuthError(AuthErrorDetails("Could not verify Google account token. Please try again."))
        } catch (e: FirebaseAuthException) {
            Log.e(AUTH_TAG, "Firebase Auth error (${e.errorCode}): ${e.message}", e)
            onAuthError(AuthErrorDetails("Firebase sign-in failed (${e.errorCode}): ${e.localizedMessage ?: "Please try again."}"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(AuthErrorDetails(e.localizedMessage ?: "Sign-in failed. Please try again."))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
