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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeepNavyDark
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldSoft
import com.example.util.GitHubReleaseInfo
import com.example.util.UpdateCheckOutcome
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    cloudConfigured: Boolean = true,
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
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Sign in with your authorized Principal Google account first, then tap the crest 5 times inside the portal."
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

                                // Portal Access Card
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Access School Portals",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Sign in securely with Google to enter your Teachers, Parents, or Students portal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!cloudConfigured) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = AmberContainer,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Offline Campus Explorer mode: Firebase config (google-services.json) is not bundled in this APK. All school details, campus gallery, and update checks remain available.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DeepNavy,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                        GoogleSignInButton(
                                            label = "Sign in with Google",
                                            onAuthSuccess = onAuthSuccess,
                                            onAuthError = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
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
