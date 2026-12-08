package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SchoolConstants
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeepNavyDark
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.RoyalGoldSoft
import com.example.util.GitHubReleaseInfo
import com.example.util.UpdateCheckOutcome

@Composable
fun CrashRecoveryScreen(
    errorMessage: String,
    onReloadApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepNavyDark, DeepNavy)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, RoyalGold),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("crash_recovery_card")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cardiff_logo_crest),
                    contentDescription = "${SchoolConstants.SCHOOL_NAME} Crest",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(64.dp)
                )
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Safe Recovery Mode",
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepNavy,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${SchoolConstants.SCHOOL_NAME} recovered from an unexpected startup or runtime issue so the app won't close or show a blank screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.ifBlank { "Runtime state reset for safety." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Button(
                    onClick = onReloadApp,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("reload_app_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reload App")
                }
            }
        }
    }
}

@Composable
fun GitHubUpdateAvailableBanner(
    release: GitHubReleaseInfo,
    onDownloadClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeepNavy,
        border = BorderStroke(1.2.dp, RoyalGold),
        modifier = modifier
            .fillMaxWidth()
            .testTag("github_update_available_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = RoyalGoldSoft,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Update Available (${release.tagName})",
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalGoldSoft
                )
                Text(
                    text = "Installed v${SchoolConstants.APP_VERSION} • Tap Download for latest APK",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
            Button(
                onClick = onDownloadClick,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy),
                modifier = Modifier.testTag("github_update_download_button")
            ) {
                Text("Download")
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss update banner",
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun GitHubReleasesUpdateCard(
    currentVersion: String,
    savedRepoSlug: String,
    outcome: UpdateCheckOutcome,
    onCheckNow: (String) -> Unit,
    onOpenDownload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var repoInput by remember(savedRepoSlug) { mutableStateOf(savedRepoSlug) }

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("github_releases_update_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, tint = DeepNavy)
                    Spacer(Modifier.width(8.dp))
                    Text("App Version & GitHub Releases", style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "v$currentVersion",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepNavy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Non-blocking release checker fetches the latest APK from GitHub Releases without blocking startup if offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                label = { Text("GitHub Repository (owner/repo)") },
                placeholder = { Text("e.g. username/cardiff-school-app") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_repo_slug_input")
            )

            when (outcome) {
                is UpdateCheckOutcome.Checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Checking GitHub Releases...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UpdateCheckOutcome.Available -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                        border = BorderStroke(1.dp, RoyalGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Update Available: ${outcome.release.releaseName} (${outcome.release.tagName})",
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepNavy
                            )
                            Text(
                                text = outcome.release.releaseNotes,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = { onOpenDownload(outcome.release.downloadUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("download_latest_apk_button")
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (outcome.release.isApkDirectLink) "Download Latest APK" else "Open GitHub Release")
                            }
                        }
                    }
                }
                is UpdateCheckOutcome.UpToDate -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "You are on the latest version (installed v$currentVersion, latest ${outcome.latestTag}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavy
                            )
                        }
                    }
                }
                is UpdateCheckOutcome.SilentFailure -> {
                    Text(
                        text = "Update check skipped (${outcome.reason}). App continues normally offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                UpdateCheckOutcome.Idle -> Unit
            }

            OutlinedButton(
                onClick = { onCheckNow(repoInput) },
                enabled = outcome !is UpdateCheckOutcome.Checking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("check_github_updates_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Check for Updates")
            }
        }
    }
}
