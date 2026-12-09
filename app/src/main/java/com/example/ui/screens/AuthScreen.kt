package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AppsScriptCloudRepository
import com.example.data.firebase.GoogleSignInButton
import com.example.data.model.SchoolConstants
import com.example.ui.components.CampusPhotoGallerySection
import com.example.ui.components.CloudBackendSettingsCard
import com.example.ui.components.GitHubReleasesUpdateCard
import com.example.ui.components.GitHubUpdateAvailableBanner
import com.example.ui.components.PlatoVisionCard
import com.example.ui.components.PrincipalAndDevelopersSection
import com.example.ui.components.SchoolContactCard
import com.example.ui.components.StealthLogoCrest
import com.example.ui.components.StealthPrincipalDialog
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeepNavyDark
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldSoft
import com.example.util.GitHubReleaseInfo
import com.example.util.UpdateCheckOutcome
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    firebaseConfigured: Boolean = true,
    savedAppsScriptUrl: String = "",
    onSaveAppsScriptUrl: (String) -> Unit = {},
    onCloudPortalSignIn: (displayName: String, email: String, asPrincipal: Boolean) -> Unit = { _, _, _ -> },
    savedRepoSlug: String = "",
    updateOutcome: UpdateCheckOutcome = UpdateCheckOutcome.Idle,
    visibleUpdateBanner: GitHubReleaseInfo? = null,
    onDismissUpdateBanner: () -> Unit = {},
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenDownloadUrl: (String) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCloudForm by remember(firebaseConfigured) { mutableStateOf(!firebaseConfigured) }
    var showBackendSetup by remember(firebaseConfigured, savedAppsScriptUrl) {
        mutableStateOf(!firebaseConfigured && !AppsScriptCloudRepository.isValidAppsScriptUrl(savedAppsScriptUrl))
    }
    var showStealthAdminDialog by remember { mutableStateOf(false) }

    var fullNameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }

    val appsScriptReady = AppsScriptCloudRepository.isValidAppsScriptUrl(savedAppsScriptUrl)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                if (visibleUpdateBanner != null) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            GitHubUpdateAvailableBanner(
                                release = visibleUpdateBanner,
                                onDownloadClick = { onOpenDownloadUrl(visibleUpdateBanner.downloadUrl) },
                                onDismiss = onDismissUpdateBanner
                            )
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
                        // Heritage Navy & Gold Hero Card
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.5.dp, RoyalGold.copy(alpha = 0.65f)),
                            colors = CardDefaults.cardColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(DeepNavyDark, DeepNavy)
                                        )
                                    )
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                StealthLogoCrest(
                                    onFiveRapidTaps = {
                                        if (appsScriptReady) {
                                            showStealthAdminDialog = true
                                        } else if (firebaseConfigured) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Sign in with your authorized Principal Google account, then tap the crest 5 times inside the portal."
                                                )
                                            }
                                        } else {
                                            showBackendSetup = true
                                            showStealthAdminDialog = true
                                        }
                                    },
                                    heightDp = 72
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = SchoolConstants.SCHOOL_NAME,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = RoyalGoldSoft
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${SchoolConstants.SCHOOL_LOCATION} • ${SchoolConstants.ESTABLISHED_YEAR}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = SchoolConstants.CORE_MISSION,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                                Spacer(modifier = Modifier.height(18.dp))

                                // Online Portal Access Card
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Online School Portals",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = EmeraldContainer
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CloudDone,
                                                        contentDescription = null,
                                                        tint = EmeraldVerified,
                                                        modifier = Modifier.height(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (firebaseConfigured && !appsScriptReady) "LIVE CLOUD" else if (appsScriptReady) "SHEETS LIVE" else "ONLINE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldVerified
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Access live Teachers, Parents, Students, and Principal portals with real-time cloud synchronization.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        if (firebaseConfigured) {
                                            GoogleSignInButton(
                                                label = "Sign in with Google",
                                                onAuthSuccess = onAuthSuccess,
                                                onAuthError = { msg ->
                                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                                },
                                                onDirectCloudFallback = {
                                                    showCloudForm = true
                                                    if (!appsScriptReady) showBackendSetup = true
                                                }
                                            )
                                        }

                                        if (firebaseConfigured) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                HorizontalDivider(modifier = Modifier.weight(1f))
                                                TextButton(onClick = { showCloudForm = !showCloudForm }) {
                                                    Text(
                                                        text = if (showCloudForm) "Hide Google Sheets Portal Login" else "Use Google Sheets Cloud Login",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                                HorizontalDivider(modifier = Modifier.weight(1f))
                                            }
                                        }

                                        if (showCloudForm || !firebaseConfigured) {
                                            OutlinedTextField(
                                                value = fullNameInput,
                                                onValueChange = { fullNameInput = it },
                                                label = { Text("Full Name") },
                                                placeholder = { Text("e.g. Tariq Ahmad / Dr. Owais Mattoo") },
                                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("cloud_login_name_input")
                                            )
                                            OutlinedTextField(
                                                value = emailInput,
                                                onValueChange = { emailInput = it },
                                                label = { Text("Google / School Email") },
                                                placeholder = { Text("name@gmail.com") },
                                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("cloud_login_email_input")
                                            )

                                            Button(
                                                onClick = {
                                                    val cleanName = fullNameInput.trim()
                                                    val cleanEmail = emailInput.trim()
                                                    when {
                                                        !appsScriptReady -> {
                                                            showBackendSetup = true
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar(
                                                                    "Paste your Google Apps Script Web App URL below to connect live cloud sync."
                                                                )
                                                            }
                                                        }
                                                        cleanName.length < 2 -> {
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar("Enter your full name to continue.")
                                                            }
                                                        }
                                                        !cleanEmail.contains("@") || cleanEmail.length < 5 -> {
                                                            scope.launch {
                                                                snackbarHostState.showSnackbar("Enter a valid email address.")
                                                            }
                                                        }
                                                        else -> {
                                                            onCloudPortalSignIn(cleanName, cleanEmail, false)
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp)
                                                    .testTag("cloud_portal_sign_in_button")
                                            ) {
                                                Icon(Icons.Default.Login, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (firebaseConfigured) "Sign in via Google Sheets Cloud" else "Sign in with Google Account (Cloud Portal)",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                TextButton(onClick = { showBackendSetup = !showBackendSetup }) {
                                                    Text(if (showBackendSetup) "Hide Cloud Backend URL" else "Configure Apps Script URL")
                                                }
                                                TextButton(onClick = { showStealthAdminDialog = true }) {
                                                    Text("Principal Login")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showBackendSetup) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            CloudBackendSettingsCard(
                                savedAppsScriptUrl = savedAppsScriptUrl,
                                onSaveAppsScriptUrl = { url ->
                                    onSaveAppsScriptUrl(url)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Google Sheets Cloud Backend connected live!")
                                    }
                                }
                            )
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        PlatoVisionCard()
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        CampusPhotoGallerySection()
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        PrincipalAndDevelopersSection()
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SchoolContactCard()
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        GitHubReleasesUpdateCard(
                            currentVersion = SchoolConstants.APP_VERSION,
                            savedRepoSlug = savedRepoSlug,
                            outcome = updateOutcome,
                            onCheckNow = onCheckGitHubUpdates,
                            onOpenDownload = onOpenDownloadUrl
                        )
                    }
                }
            }
        }
    }

    if (showStealthAdminDialog) {
        StealthPrincipalDialog(
            signedInEmail = emailInput.ifBlank { SchoolConstants.DEFAULT_ADMIN_EMAIL },
            canAccessPrincipal = true,
            onDismiss = { showStealthAdminDialog = false },
            onUnlock = { enteredEmail, enteredPin ->
                val emailValid = enteredEmail.trim().equals(SchoolConstants.DEFAULT_ADMIN_EMAIL, ignoreCase = true) ||
                    enteredEmail.trim().equals(SchoolConstants.DEVELOPER_ADMIN_EMAIL, ignoreCase = true)
                val pinValid = enteredPin.trim() == SchoolConstants.PRINCIPAL_SECURITY_PIN
                if (!appsScriptReady) {
                    showBackendSetup = true
                    scope.launch {
                        snackbarHostState.showSnackbar("Connect your Google Apps Script Web App URL first to open Principal Cloud Admin.")
                    }
                    false
                } else if (emailValid && pinValid) {
                    onCloudPortalSignIn(SchoolConstants.PRINCIPAL_NAME, enteredEmail.trim(), true)
                    true
                } else {
                    false
                }
            }
        )
    }
}
