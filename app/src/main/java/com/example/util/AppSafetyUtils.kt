package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Safe wrapper around SharedPreferences so storage restrictions or corrupted preferences
 * never throw uncaught exceptions during startup or runtime.
 */
object SafePrefs {
    private const val PREFS_NAME = "cardiff_school_safe_prefs"
    private const val TAG = "SafePrefs"
    const val KEY_GITHUB_REPO = "github_releases_repo"
    const val KEY_LAST_CRASH = "last_uncaught_crash"
    const val KEY_APPS_SCRIPT_URL = "apps_script_web_app_url"
    const val KEY_CLOUD_SESSION_UID = "cloud_session_uid"
    const val KEY_CLOUD_SESSION_EMAIL = "cloud_session_email"
    const val KEY_CLOUD_SESSION_NAME = "cloud_session_name"
    const val KEY_CLOUD_SESSION_PRINCIPAL = "cloud_session_principal"

    fun getString(context: Context, key: String, defaultValue: String = ""): String {
        return try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(key, defaultValue) ?: defaultValue
        } catch (e: Exception) {
            Log.w(TAG, "SafePrefs read failed for $key", e)
            defaultValue
        }
    }

    fun putString(context: Context, key: String, value: String) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(key, value)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "SafePrefs write failed for $key", e)
        }
    }

    fun remove(context: Context, key: String) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(key)
                .apply()
        } catch (e: Exception) {
            Log.w(TAG, "SafePrefs remove failed for $key", e)
        }
    }
}

/**
 * Crash-safe Firebase accessors so builds without google-services.json (e.g. GitHub CI APK builds)
 * degrade gracefully instead of crashing with IllegalStateException on startup.
 */
object SafeFirebase {
    private const val TAG = "SafeFirebase"

    fun ensureInitialized(context: Context): Boolean {
        return try {
            if (FirebaseApp.getApps(context.applicationContext).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(context.applicationContext) != null
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Firebase initialization unavailable in this build", e)
            false
        }
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        if (!ensureInitialized(context)) return null
        return try {
            FirebaseAuth.getInstance()
        } catch (e: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable", e)
            null
        }
    }

    fun firestoreOrNull(context: Context, databaseId: String): FirebaseFirestore? {
        if (!ensureInitialized(context)) return null
        return try {
            FirebaseFirestore.getInstance(databaseId)
        } catch (e: Throwable) {
            Log.w(TAG, "FirebaseFirestore unavailable for databaseId=$databaseId", e)
            null
        }
    }
}

/**
 * Installs a process-wide uncaught exception guard so unexpected runtime errors are recorded
 * and surfaced in an in-app recovery screen instead of leaving users on a blank crash loop.
 */
object CrashGuard {
    private const val TAG = "CrashGuard"
    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val summary = "${throwable::class.java.simpleName}: ${throwable.message ?: "Unexpected runtime error"}"
                SafePrefs.putString(appContext, SafePrefs.KEY_LAST_CRASH, summary.take(300))
                Log.e(TAG, "Captured uncaught exception on ${thread.name}", throwable)
            } catch (_: Throwable) {
                // Never throw from the crash handler itself
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun consumeLastCrash(context: Context): String? {
        val msg = SafePrefs.getString(context, SafePrefs.KEY_LAST_CRASH, "")
        return msg.takeIf { it.isNotBlank() }
    }

    fun clearLastCrash(context: Context) {
        SafePrefs.remove(context, SafePrefs.KEY_LAST_CRASH)
    }

    fun openSafeHttpsUrl(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open URL: $trimmed", e)
            false
        }
    }
}
