package com.example.drive

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "DriveAuthManager"
const val GOOGLE_DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
const val GOOGLE_CLOUD_PROJECT_ID = "gen-lang-client-0207414156"
const val CLOUD_OAUTH_AUDIENCE_URL =
    "https://console.cloud.google.com/auth/audience?project=$GOOGLE_CLOUD_PROJECT_ID"
const val CLOUD_DRIVE_API_ENABLE_URL =
    "https://console.cloud.google.com/apis/library/drive.googleapis.com?project=$GOOGLE_CLOUD_PROJECT_ID"

sealed interface DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome
    data class Error(val message: String, val isOAuthTestUserBlock: Boolean = false) : DriveAuthOutcome
}

object DriveAuthManager {

    suspend fun requestDriveAccess(context: Context): DriveAuthOutcome {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GOOGLE_DRIVE_FILE_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()

            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthOutcome.NeedsConsent(pendingIntent)
                } else {
                    DriveAuthOutcome.Error("Google Drive consent screen could not be opened on this device.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Error("Google did not return a Drive access token. Please try connecting again.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Drive authorization failed", e)
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Could not authorize Google Drive on this device."
            DriveAuthOutcome.Error(
                if (msg.contains("10:") || msg.contains("DEVELOPER_ERROR", ignoreCase = true)) {
                    "Google Drive OAuth client is not configured for this APK signature ($msg). Ensure Google Drive API is enabled in your Google Cloud project."
                } else {
                    "Google Drive authorization failed: $msg"
                }
            )
        }
    }

    fun parseConsentResult(context: Context, data: Intent?): Result<String> {
        if (data == null) {
            return Result.failure(IllegalStateException("Google Drive consent was cancelled."))
        }
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                throw IllegalStateException("No Drive access token was granted.")
            }
            token
        }
    }

    suspend fun clearToken(context: Context, accessToken: String) {
        if (accessToken.isBlank()) return
        try {
            withContext(Dispatchers.IO) {
                GoogleAuthUtil.clearToken(context, accessToken)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear expired Drive token: ${e.message}")
        }
    }
}
