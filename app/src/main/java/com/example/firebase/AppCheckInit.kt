package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckDiagnostics {
    @Volatile
    var providerLabel: String = "Uninitialized"
        internal set

    @Volatile
    var siteKeyPrefix: String = "Not loaded"
        internal set

    @Volatile
    var packageName: String = BuildConfig.APPLICATION_ID
        internal set

    @Volatile
    var buildTypeLabel: String = if (BuildConfig.DEBUG) "debug" else "release"
        internal set

    @Volatile
    var lastInitError: String? = null
        internal set

    @Volatile
    internal var isInstalled: Boolean = false
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        AppCheckDiagnostics.packageName = context.packageName
        AppCheckDiagnostics.buildTypeLabel = if (BuildConfig.DEBUG) "debug" else "release"

        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null

        if (AppCheckDiagnostics.isInstalled && debugToken.isNullOrEmpty()) {
            return
        }

        if (BuildConfig.DEBUG) {
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // CRITICAL: Synchronous commit() ensures the debug secret is persisted
                // before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckDiagnostics.providerLabel = "DebugAppCheckProvider"
            AppCheckDiagnostics.siteKeyPrefix = "Debug Token"
            AppCheckDiagnostics.lastInitError = null
            AppCheckDiagnostics.isInstalled = true
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = resolveRecaptchaSiteKey(context)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                AppCheckDiagnostics.providerLabel = "RecaptchaEnterprise"
                AppCheckDiagnostics.siteKeyPrefix = if (siteKey.length > 10) {
                    "${siteKey.take(10)}…"
                } else {
                    siteKey
                }
                AppCheckDiagnostics.lastInitError = null
                AppCheckDiagnostics.isInstalled = true
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                AppCheckDiagnostics.providerLabel = "MissingRecaptchaKey"
                AppCheckDiagnostics.siteKeyPrefix = "Missing"
                AppCheckDiagnostics.lastInitError = "recaptcha_site_key string resource is missing or blank."
                Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastInitError = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "init error"}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val dynamicResId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (dynamicResId != 0) {
        val value = runCatching { context.getString(dynamicResId).trim() }.getOrNull()
        if (!value.isNullOrBlank()) return value
    }
    return runCatching { context.getString(R.string.recaptcha_site_key).trim() }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
}
