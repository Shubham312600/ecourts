package com.example.firebase

import android.content.Context
import android.content.Intent
import android.os.Build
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
private const val HARNESS_PREFS_NAME = "ecourts_appcheck_state"
private const val KEY_INJECTED_DEBUG_TOKEN = "has_injected_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object AppCheckDiagnostics {
    @Volatile
    var providerLabel: String = "Uninitialized"
        internal set

    @Volatile
    var lastWarmupError: String? = null
        internal set

    @Volatile
    internal var isInstalled: Boolean = false
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        // 1. Ensure FirebaseApp is initialized
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null
        val harnessPrefs = context.getSharedPreferences(HARNESS_PREFS_NAME, Context.MODE_PRIVATE)

        // Avoid tearing down an already-initialized provider on Activity recreation unless a new debug token arrives.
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
                harnessPrefs.edit()
                    .putBoolean(KEY_INJECTED_DEBUG_TOKEN, true)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            val hasInjectedToken = !debugToken.isNullOrEmpty() ||
                harnessPrefs.getBoolean(KEY_INJECTED_DEBUG_TOKEN, false)

            // Use DebugAppCheckProviderFactory on emulators or whenever the harness injected a debug token.
            // If a debug APK is sideloaded directly onto a physical phone without an injected debug token,
            // fall back to reCAPTCHA Enterprise so Firebase AI Logic does not reject an unregistered random UUID.
            if (hasInjectedToken || isEmulator()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                AppCheckDiagnostics.providerLabel = "DebugAppCheckProvider"
                AppCheckDiagnostics.isInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else {
                installRecaptchaProvider(context)
            }
        } else {
            installRecaptchaProvider(context)
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastWarmupError = e.localizedMessage ?: e.javaClass.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProvider(context: Context) {
    val siteKey = resolveRecaptchaSiteKey(context)
    if (!siteKey.isNullOrBlank()) {
        val appCheck = FirebaseAppCheck.getInstance()
        appCheck.installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        AppCheckDiagnostics.providerLabel = "RecaptchaEnterprise"
        AppCheckDiagnostics.isInstalled = true
        AppCheckDiagnostics.lastWarmupError = null
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")

        // Pre-warm token generation so reCAPTCHA Enterprise client initializes before the user sends a prompt.
        appCheck.getAppCheckToken(false)
            .addOnSuccessListener {
                AppCheckDiagnostics.lastWarmupError = null
                Log.d(TAG, "App Check token pre-warmed successfully.")
            }
            .addOnFailureListener { err ->
                AppCheckDiagnostics.lastWarmupError = err.localizedMessage ?: err.javaClass.simpleName
                Log.w(TAG, "App Check pre-warm token fetch failed", err)
            }
    } else {
        AppCheckDiagnostics.providerLabel = "MissingRecaptchaKey"
        AppCheckDiagnostics.lastWarmupError = "recaptcha_site_key string resource is missing or blank."
        Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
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

private fun isEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()
    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        model.contains("cuttlefish") ||
        manufacturer.contains("genymotion") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("simulator") ||
        product.contains("cf_") ||
        product.contains("aosp_") ||
        (brand.startsWith("generic") && device.startsWith("generic"))
}
