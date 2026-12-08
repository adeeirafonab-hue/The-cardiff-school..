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
                // Fail silently on startup; show status on manual checks or when an update is available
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

    // Silent, non-blocking startup check (never blocks UI or crashes if offline/unconfigured)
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
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    val availableRelease = (updateOutcome as? UpdateCheckOutcome.Available)?.release
    val visibleUpdateRelease = if (!bannerDismissed) availableRelease else null

    val user = currentUser
    if (user == null || firebaseAuth == null) {
        AuthScreen(
            cloudConfigured = firebaseAuth != null,
            savedRepoSlug = savedRepoSlug,
            updateOutcome = updateOutcome,
            visibleUpdateBanner = visibleUpdateRelease,
            onDismissUpdateBanner = { bannerDismissed = true },
            onCheckGitHubUpdates = { repo -> triggerGitHubCheck(repo, true) },
            onOpenDownloadUrl = { url -> CrashGuard.openSafeHttpsUrl(context, url) },
            onAuthSuccess = {}
        )
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        val displayName = user.displayName.orEmpty()
        val databaseId = remember(context) {
            runCatching { context.getString(R.string.firestore_database_id) }.getOrNull().orEmpty()
        }
        val firestore = remember(context, databaseId) {
            if (databaseId.isNotBlank()) SafeFirebase.firestoreOrNull(context, databaseId) else null
        }

        if (firestore == null) {
            CrashRecoveryScreen(
                errorMessage = "Cloud database configuration is unavailable in this build. Tap Reload App or sign out to browse Campus Explorer.",
                onReloadApp = onHardReload
            )
        } else {
            key(uid) {
                val viewModel: MainViewModel = viewModel(
                    key = uid,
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
                    savedGitHubRepo = savedRepoSlug,
                    githubUpdateOutcome = updateOutcome,
                    visibleGitHubBanner = visibleUpdateRelease,
                    onDismissGitHubBanner = { bannerDismissed = true },
                    onCheckGitHubUpdates = { repo -> triggerGitHubCheck(repo, true) },
                    onOpenDownloadUrl = { url -> CrashGuard.openSafeHttpsUrl(context, url) },
                    onSignOut = {
                        if (credentialManager != null) {
                            signOut(context = context, credentialManager = credentialManager, scope = scope)
                        } else {
                            runCatching { firebaseAuth.signOut() }
                        }
                    }
                )
            }
        }
    }
}
