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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.firebase.GoogleSignInButton
import com.example.data.model.SchoolConstants
import com.example.ui.components.CampusPhotoGallerySection
import com.example.ui.components.GitHubReleasesUpdateCard
import com.example.ui.components.GitHubUpdateAvailableBanner
import com.example.ui.components.PlatoVisionCard
import com.example.ui.components.PrincipalAndDevelopersSection
import com.example.ui.components.SchoolContactCard
import com.example.ui.components.StealthLogoCrest
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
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
    firebaseReady: Boolean = true,
    blockedAccountNotice: String? = null,
    onDismissBlockedNotice: () -> Unit = {},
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

                if (!blockedAccountNotice.isNullOrBlank()) {
                    item {
                        Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                                border = BorderStroke(1.2.dp, CrimsonAlert.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("blocked_auto_signout_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = null,
                                        tint = CrimsonAlert,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = blockedAccountNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF7F1D1D),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissBlockedNotice) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss blocked notice",
                                            tint = Color(0xFF7F1D1D)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                    ) {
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
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Sign in with your authorized Principal Google account, then tap the crest 5 times inside the portal."
                                            )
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

                                // Firebase Real-Time Online Portal Access Card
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
                                                        text = "FIREBASE LIVE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldVerified
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Sign in with Google to access real-time Principal, Teacher, Parent, and Student portals synced across devices via Firebase.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        GoogleSignInButton(
                                            label = "Sign in with Google",
                                            onAuthSuccess = onAuthSuccess,
                                            onAuthError = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )

                                        if (!firebaseReady) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Info,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Firebase config missing in this APK build. Add GOOGLE_SERVICES_JSON to your GitHub Actions secrets and rebuild to activate Google Sign-In.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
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
}
