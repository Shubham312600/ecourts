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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

private const val AUTH_TAG = "Auth"
private const val AUTO_SIGN_IN_TIMEOUT_MS = 4000L
private const val CACHE_RESET_SETTLE_MS = 250L

data class AuthErrorDetails(
    val message: String,
    val rawDetail: String? = null,
    val isReauthFailure: Boolean = false,
    val diagnosticSha1: String? = null,
    val diagnosticSha256: String? = null,
    val packageName: String? = null,
    val webClientIdSummary: String? = null,
    val recoveryTips: List<String> = emptyList()
) {
    val hasDiagnostics: Boolean
        get() = !diagnosticSha1.isNullOrBlank() ||
            !diagnosticSha256.isNullOrBlank() ||
            !packageName.isNullOrBlank() ||
            !webClientIdSummary.isNullOrBlank()

    fun formattedDiagnostics(): String = buildString {
        appendLine("eCourts AI Sign-In Diagnostics")
        if (!packageName.isNullOrBlank()) appendLine("Package: $packageName")
        if (!webClientIdSummary.isNullOrBlank()) appendLine("Web Client ID: $webClientIdSummary")
        if (!diagnosticSha1.isNullOrBlank()) appendLine("APK SHA-1: $diagnosticSha1")
        if (!diagnosticSha256.isNullOrBlank()) appendLine("APK SHA-256: $diagnosticSha256")
        if (!rawDetail.isNullOrBlank()) appendLine("Provider Error: $rawDetail")
    }.trim()
}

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
private fun getAppSigningDigest(context: Context, algorithm: String): String? {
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
        val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrNull()
}

fun getAppSigningSha1(context: Context): String? = getAppSigningDigest(context, "SHA-1")

fun getAppSigningSha256(context: Context): String? = getAppSigningDigest(context, "SHA-256")

private fun summarizeWebClientId(clientId: String?): String? {
    if (clientId.isNullOrBlank()) return null
    val prefixToken = clientId.substringBefore(".")
    return if (prefixToken.length > 22) {
        "${prefixToken.take(16)}…${prefixToken.takeLast(6)}"
    } else {
        prefixToken
    }
}

private fun isReauthOrConfigFailure(detail: String?): Boolean {
    if (detail.isNullOrBlank()) return false
    val lower = detail.lowercase()
    return lower.contains("[16]") ||
        lower.contains("reauth") ||
        lower.contains("28436") ||
        lower.contains("cannot find a matching credential") ||
        lower.contains("developer_error") ||
        lower.contains("10:") ||
        lower.contains("calling uid")
}

private fun buildDiagnosticsError(
    context: Context,
    clientId: String?,
    message: String,
    rawDetail: String? = null,
    isReauthFailure: Boolean = false,
    recoveryTips: List<String> = emptyList()
): AuthErrorDetails {
    return AuthErrorDetails(
        message = message,
        rawDetail = rawDetail,
        isReauthFailure = isReauthFailure,
        diagnosticSha1 = getAppSigningSha1(context),
        diagnosticSha256 = getAppSigningSha256(context),
        packageName = context.packageName,
        webClientIdSummary = summarizeWebClientId(clientId),
        recoveryTips = recoveryTips
    )
}

private fun reauthRecoveryTips(): List<String> = listOf(
    "Tap \"Reset Sign-In Cache & Retry\" below to clear stale Credential Manager tokens.",
    "Open Android Settings → Google / Accounts and confirm your Google account does not require re-verification.",
    "If this started right after updating a sideloaded APK, clear cache for Google Play Services (Settings → Apps → Google Play Services → Storage → Clear cache) and retry.",
    "Confirm the APK SHA-1 and Web Client ID below match your GitHub Actions release build."
)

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
        onAuthError(
            buildDiagnosticsError(
                context = context,
                clientId = null,
                message = "Google Sign-In configuration missing: default_web_client_id was not bundled into this build.",
                isReauthFailure = true
            )
        )
        return
    }
    if (clientId.isBlank()) {
        onAuthError(
            buildDiagnosticsError(
                context = context,
                clientId = null,
                message = "Google Sign-In configuration error: Web Client ID is empty.",
                isReauthFailure = true
            )
        )
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError(AuthErrorDetails("Unable to resolve host activity for Google Sign-In."))
        return
    }

    // Keep strictly one credential option per GetCredentialRequest for Android API 36 responsiveness.
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            Log.d(AUTH_TAG, "Launching interactive Google Sign-In via CredentialManager")
            val response = credentialManager.getCredential(activity, primaryRequest)
            exchangeCredentialWithFirebase(response.credential)
                .onSuccess { onAuthSuccess() }
                .onFailure { err ->
                    onAuthError(
                        buildDiagnosticsError(
                            context = context,
                            clientId = clientId,
                            message = err.localizedMessage ?: "Sign-in failed while authenticating with Firebase.",
                            rawDetail = err.message
                        )
                    )
                }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.message?.takeIf { it.isNotBlank() }
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: $detail", e)

            if (isReauthOrConfigFailure(detail)) {
                onAuthCancelled(
                    buildDiagnosticsError(
                        context = context,
                        clientId = clientId,
                        message = "Google Play Services could not complete account re-authentication ($detail). This happens when cached sign-in tokens become stale after an update, the device Google account needs re-verification, or the APK's OAuth client configuration drifted.",
                        rawDetail = detail,
                        isReauthFailure = true,
                        recoveryTips = reauthRecoveryTips()
                    )
                )
            } else {
                val userMessage = if (!detail.isNullOrBlank() && !detail.equals("activity is cancelled by the user.", ignoreCase = true)) {
                    "Google Sign-In was cancelled ($detail). Please try again."
                } else {
                    "Google Sign-In was cancelled before completing. Please select a Google account to continue."
                }
                onAuthCancelled(AuthErrorDetails(message = userMessage, rawDetail = detail))
            }
        } catch (e: NoCredentialException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.message
            Log.w(AUTH_TAG, "No Google credentials available: $detail", e)
            onAuthError(
                buildDiagnosticsError(
                    context = context,
                    clientId = clientId,
                    message = "No eligible Google account credential was returned by Google Play Services. Add or re-verify a Google account on this device, or reset the sign-in cache below.",
                    rawDetail = detail ?: "NoCredentialException",
                    isReauthFailure = true,
                    recoveryTips = reauthRecoveryTips()
                )
            )
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e(AUTH_TAG, "Credential provider configuration error", e)
            onAuthError(
                AuthErrorDetails(
                    message = "Google Play Services credential provider is unavailable or outdated on this device. Update Google Play Services from the Play Store and try again.",
                    rawDetail = e.message
                )
            )
        } catch (e: GetCredentialInterruptedException) {
            Log.w(AUTH_TAG, "Google Sign-In interrupted", e)
            onAuthError(
                AuthErrorDetails(
                    message = "Google Sign-In was interrupted. Please tap Sign in with Google again.",
                    rawDetail = e.message
                )
            )
        } catch (e: GetCredentialException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage
                ?: e.type
            Log.e(AUTH_TAG, "CredentialManager error (${e.type}): $detail", e)
            val reauth = isReauthOrConfigFailure(detail)
            onAuthError(
                if (reauth) {
                    buildDiagnosticsError(
                        context = context,
                        clientId = clientId,
                        message = "Google Sign-In failed ($detail).",
                        rawDetail = "${e.type}: $detail",
                        isReauthFailure = true,
                        recoveryTips = reauthRecoveryTips()
                    )
                } else {
                    AuthErrorDetails(
                        message = "Google Sign-In failed: $detail",
                        rawDetail = "${e.type}: $detail"
                    )
                }
            )
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(AUTH_TAG, "Failed to parse Google ID token", e)
            onAuthError(
                AuthErrorDetails(
                    message = "Could not verify the Google ID token returned by the device. Please try again.",
                    rawDetail = e.message
                )
            )
        } catch (e: FirebaseAuthException) {
            Log.e(AUTH_TAG, "Firebase Auth error (${e.errorCode}): ${e.message}", e)
            onAuthError(
                buildDiagnosticsError(
                    context = context,
                    clientId = clientId,
                    message = "Firebase sign-in failed (${e.errorCode}): ${e.localizedMessage ?: "Please try again."}",
                    rawDetail = "${e.errorCode}: ${e.message}",
                    isReauthFailure = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(
                AuthErrorDetails(
                    message = e.localizedMessage ?: "Sign-in failed. Please try again.",
                    rawDetail = e.message
                )
            )
        }
    }
}

fun resetSignInCacheAndRetry(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onCacheCleared: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorDetails) -> Unit,
    onAuthCancelled: (AuthErrorDetails) -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
                Log.d(AUTH_TAG, "Cleared Credential Manager cached state prior to retry")
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Unable to clear Credential Manager state: ${e.message}")
            }
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Unable to clear Firebase Auth local state: ${e.message}")
            }
        }
        delay(CACHE_RESET_SETTLE_MS)
        onCacheCleared()
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            scope = scope,
            onAuthCancelled = onAuthCancelled
        )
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
