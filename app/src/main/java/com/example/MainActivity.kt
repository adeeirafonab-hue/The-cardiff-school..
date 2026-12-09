package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.AppsScriptCloudRepository
import com.example.data.firebase.CardiffRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.SchoolConstants
import com.example.ui.components.CrashRecoveryScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomePortalShell
import com.example.ui.state.MainViewModel
import com.example.ui.theme.CardiffSchoolTheme
import com.example.util.CrashGuard
import com.example.util.GitHubUpdateChecker
import com.example.util.SafeFirebase
import com.example.util.SafePrefs
import com.example.util.UpdateCheckOutcome
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.security.MessageDigest

private data class CloudPortalSession(
    val uid: String,
    val displayName: String,
    val email: String,
    val asPrincipal: Boolean
)

private fun stableCloudUidForEmail(email: String): String {
    return runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(email.trim().lowercase().toByteArray(Charsets.UTF_8))
        "cs_" + digest.take(12).joinToString("") { "%02x".format(it) }
    }.getOrElse {
        "cs_" + email.trim().lowercase().replace(Regex("[^a-z0-9]"), "_").take(24)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashGuard.install(applicationContext)
        enableEdgeToEdge()
        setContent {
            CardiffSchoolTheme {
                CardiffAppContent(
                    onHardReload = {
                        CrashGuard.clearLastCrash(applicationContext)
                        val restartIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        startActivity(restartIntent)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun CardiffAppContent(
    onHardReload: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var startupCrashMessage by remember { mutableStateOf(CrashGuard.consumeLastCrash(context)) }
    if (startupCrashMessage != null) {
        CrashRecoveryScreen(
            errorMessage = startupCrashMessage.orEmpty(),
            onReloadApp = {
                CrashGuard.clearLastCrash(context)
                startupCrashMessage = null
                onHardReload()
            }
        )
        return
    }

    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val firebaseAuth = remember(context) { SafeFirebase.authOrNull(context) }

    // Persisted Google Apps Script Web App URL for live Google Sheets cloud backend
    var savedAppsScriptUrl by remember(context) {
        mutableStateOf(SafePrefs.getString(context, SafePrefs.KEY_APPS_SCRIPT_URL, ""))
    }

    val saveAppsScriptUrl: (String) -> Unit = { newUrl ->
        val trimmed = newUrl.trim()
        SafePrefs.putString(context, SafePrefs.KEY_APPS_SCRIPT_URL, trimmed)
        savedAppsScriptUrl = trimmed
    }

    // Persisted Google Sheets Cloud Portal session
    var cloudSession by remember(context) {
        val uid = SafePrefs.getString(context, SafePrefs.KEY_CLOUD_SESSION_UID, "")
        val email = SafePrefs.getString(context, SafePrefs.KEY_CLOUD_SESSION_EMAIL, "")
        val name = SafePrefs.getString(context, SafePrefs.KEY_CLOUD_SESSION_NAME, "")
        val asPrincipal = SafePrefs.getString(context, SafePrefs.KEY_CLOUD_SESSION_PRINCIPAL, "false") == "true"
        mutableStateOf(
            if (uid.isNotBlank() && email.isNotBlank()) {
                CloudPortalSession(uid = uid, displayName = name.ifBlank { email }, email = email, asPrincipal = asPrincipal)
            } else null
        )
    }

    val signInCloudPortal: (String, String, Boolean) -> Unit = { displayName, email, asPrincipal ->
        val uid = stableCloudUidForEmail(email)
        val cleanName = displayName.trim().ifBlank { email.substringBefore("@") }
        val cleanEmail = email.trim()
        SafePrefs.putString(context, SafePrefs.KEY_CLOUD_SESSION_UID, uid)
        SafePrefs.putString(context, SafePrefs.KEY_CLOUD_SESSION_EMAIL, cleanEmail)
        SafePrefs.putString(context, SafePrefs.KEY_CLOUD_SESSION_NAME, cleanName)
        SafePrefs.putString(context, SafePrefs.KEY_CLOUD_SESSION_PRINCIPAL, asPrincipal.toString())
        cloudSession = CloudPortalSession(uid = uid, displayName = cleanName, email = cleanEmail, asPrincipal = asPrincipal)
    }

    val clearCloudSession: () -> Unit = {
        SafePrefs.remove(context, SafePrefs.KEY_CLOUD_SESSION_UID)
        SafePrefs.remove(context, SafePrefs.KEY_CLOUD_SESSION_EMAIL)
        SafePrefs.remove(context, SafePrefs.KEY_CLOUD_SESSION_NAME)
        SafePrefs.remove(context, SafePrefs.KEY_CLOUD_SESSION_PRINCIPAL)
        cloudSession = null
    }

    // Non-blocking GitHub Releases update state available across auth & logged-in screens
    var savedRepoSlug by remember(context) {
        mutableStateOf(SafePrefs.getString(context, SafePrefs.KEY_GITHUB_REPO, ""))
    }
    var updateOutcome by remember { mutableStateOf<UpdateCheckOutcome>(UpdateCheckOutcome.Idle) }
    var bannerDismissed by remember { mutableStateOf(false) }

    val triggerGitHubCheck: (String, Boolean) -> Unit = { repoInput, isManual ->
        val normalized = GitHubUpdateChecker.normalizeRepoSlug(repoInput)
        if (normalized.isNotBlank()) {
            SafePrefs.putString(context, SafePrefs.KEY_GITHUB_REPO, normalized)
            savedRepoSlug = normalized
        }
        if (GitHubUpdateChecker.isValidRepoSlug(normalized)) {
            scope.launch {
                if (isManual) {
                    updateOutcome = UpdateCheckOutcome.Checking
                }
                val result = GitHubUpdateChecker.checkLatestRelease(
                    repoSlug = normalized,
                    currentVersion = SchoolConstants.APP_VERSION
                )
                if (isManual || result is UpdateCheckOutcome.Available) {
                    updateOutcome = result
                    if (result is UpdateCheckOutcome.Available) {
                        bannerDismissed = false
                    }
                }
            }
        } else if (isManual) {
            updateOutcome = UpdateCheckOutcome.SilentFailure("Enter a valid GitHub repo as owner/repo")
        }
    }

    LaunchedEffect(Unit) {
        if (GitHubUpdateChecker.isValidRepoSlug(savedRepoSlug)) {
            triggerGitHubCheck(savedRepoSlug, false)
        }
        if (firebaseAuth != null && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val authFlow = remember(firebaseAuth) {
        firebaseAuth?.authStateFlow() ?: flowOf(null)
    }
    val firebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    val availableRelease = (updateOutcome as? UpdateCheckOutcome.Available)?.release
    val visibleUpdateRelease = if (!bannerDismissed) availableRelease else null

    val databaseId = remember(context) {
        runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
    }
    val firestore = remember(context, databaseId, firebaseAuth) {
        if (firebaseAuth != null && databaseId.isNotBlank()) {
            SafeFirebase.firestoreOrNull(context, databaseId)
        } else null
    }

    val activeCloudSession = cloudSession
    val appsScriptReady = AppsScriptCloudRepository.isValidAppsScriptUrl(savedAppsScriptUrl)

    when {
        // Mode 1: Authenticated via Firebase Google Sign-In + Firestore real-time backend
        firebaseUser != null && firebaseAuth != null && firestore != null -> {
            val uid = firebaseUser!!.uid
            val email = firebaseUser!!.email.orEmpty()
            val displayName = firebaseUser!!.displayName.orEmpty()

            key("firebase_$uid") {
                val viewModel: MainViewModel = viewModel(
                    key = "firebase_$uid",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val dbId = app.getString(R.string.firestore_database_id)
                            val db = SafeFirebase.firestoreOrNull(app, dbId)
                                ?: throw IllegalStateException("Firestore unavailable")
                            MainViewModel(
                                repository = CardiffRepository(db, firebaseAuth),
                                currentUserId = uid,
                                currentUserEmail = email,
                                currentDisplayName = displayName
                            )
                        }
                    }
                )
                HomePortalShell(
                    viewModel = viewModel,
                    savedAppsScriptUrl = savedAppsScriptUrl,
                    onSaveAppsScriptUrl = saveAppsScriptUrl,
                    savedGitHubRepo = savedRepoSlug,
                    githubUpdateOutcome = updateOutcome,
                    visibleGitHubBanner = visibleUpdateRelease,
                    onDismissGitHubBanner = { bannerDismissed = true },
                    onCheckGitHubUpdates = { repo -> triggerGitHubCheck(repo, true) },
                    onOpenDownloadUrl = { url -> CrashGuard.openSafeHttpsUrl(context, url) },
                    onSignOut = {
                        clearCloudSession()
                        if (credentialManager != null) {
                            signOut(context = context, credentialManager = credentialManager, scope = scope)
                        } else {
                            runCatching { firebaseAuth.signOut() }
                        }
                    }
                )
            }
        }

        // Mode 2: Authenticated via Google Apps Script + Google Sheets Real-Time Cloud Backend
        activeCloudSession != null && appsScriptReady -> {
            val sessionKey = "sheets_${activeCloudSession.uid}_${activeCloudSession.asPrincipal}"
            key(sessionKey) {
                val viewModel: MainViewModel = viewModel(
                    key = sessionKey,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            MainViewModel(
                                repository = AppsScriptCloudRepository(
                                    webAppUrlProvider = { SafePrefs.getString(app, SafePrefs.KEY_APPS_SCRIPT_URL, "") },
                                    currentUid = activeCloudSession.uid,
                                    currentEmail = activeCloudSession.email
                                ),
                                currentUserId = activeCloudSession.uid,
                                currentUserEmail = activeCloudSession.email,
                                currentDisplayName = activeCloudSession.displayName,
                                initialStealthUnlocked = activeCloudSession.asPrincipal
                            )
                        }
                    }
                )
                HomePortalShell(
                    viewModel = viewModel,
                    savedAppsScriptUrl = savedAppsScriptUrl,
                    onSaveAppsScriptUrl = saveAppsScriptUrl,
                    savedGitHubRepo = savedRepoSlug,
                    githubUpdateOutcome = updateOutcome,
                    visibleGitHubBanner = visibleUpdateRelease,
                    onDismissGitHubBanner = { bannerDismissed = true },
                    onCheckGitHubUpdates = { repo -> triggerGitHubCheck(repo, true) },
                    onOpenDownloadUrl = { url -> CrashGuard.openSafeHttpsUrl(context, url) },
                    onSignOut = {
                        clearCloudSession()
                    }
                )
            }
        }

        // Default: Online Sign-In & Campus Showcase Screen
        else -> {
            AuthScreen(
                firebaseConfigured = firebaseAuth != null && firestore != null,
                savedAppsScriptUrl = savedAppsScriptUrl,
                onSaveAppsScriptUrl = saveAppsScriptUrl,
                onCloudPortalSignIn = signInCloudPortal,
                savedRepoSlug = savedRepoSlug,
                updateOutcome = updateOutcome,
                visibleUpdateBanner = visibleUpdateRelease,
                onDismissUpdateBanner = { bannerDismissed = true },
                onCheckGitHubUpdates = { repo -> triggerGitHubCheck(repo, true) },
                onOpenDownloadUrl = { url -> CrashGuard.openSafeHttpsUrl(context, url) },
                onAuthSuccess = {}
            )
        }
    }
}
