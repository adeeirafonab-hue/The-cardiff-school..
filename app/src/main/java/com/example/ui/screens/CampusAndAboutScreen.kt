package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FacultyMember
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.SchoolNotice
import com.example.ui.components.CampusPhotoGallerySection
import com.example.ui.components.GitHubReleasesUpdateCard
import com.example.ui.components.LiveSchoolBanner
import com.example.ui.components.PlatoVisionCard
import com.example.ui.components.PrincipalAndDevelopersSection
import com.example.ui.components.SchoolContactCard
import com.example.ui.state.UiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.util.UpdateCheckOutcome

@Composable
fun CampusAndAboutScreen(
    schoolConfigState: UiState<SchoolConfig>,
    facultyState: UiState<List<FacultyMember>>,
    noticesState: UiState<List<SchoolNotice>>,
    savedGitHubRepo: String = "",
    githubUpdateOutcome: UpdateCheckOutcome = UpdateCheckOutcome.Idle,
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenDownloadUrl: (String) -> Unit = {}
) {
    val config = (schoolConfigState as? UiState.Success)?.data ?: SchoolConfig()
    val faculty = (facultyState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                LiveSchoolBanner(config = config)
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                CampusPhotoGallerySection()
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                PlatoVisionCard()
            }
        }

        // Live Notices & Teacher Leave Announcements
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Live School Notices & Circulars",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (notices.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No school notices posted yet. Principal and faculty announcements appear here in real time.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }

        items(notices, key = { it.id }) { notice ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (notice.category == "TEACHER_LEAVE") RoyalGold else MaterialTheme.colorScheme.outline
                    ),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("notice_card_${notice.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (notice.category == "TEACHER_LEAVE") Icons.Default.EventBusy else Icons.Default.Campaign,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            AssistChip(
                                onClick = {},
                                label = { Text(notice.category.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(text = notice.body, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "By ${notice.authorName} (${notice.authorRole}) • Target: ${notice.targetRole}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Complete Teachers Directory
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Complete Teachers & Faculty Directory",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (faculty.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Faculty directory is ready to be populated from the Principal Super-Admin panel.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }

        items(faculty, key = { it.id }) { member ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().testTag("faculty_card_${member.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(DeepNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, null, tint = RoyalGold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${member.designation} • ${member.subject}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${member.qualification} • ${member.experienceYears} yrs exp",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (member.onLeaveToday) AmberContainer else EmeraldContainer
                        ) {
                            Text(
                                text = if (member.onLeaveToday) "On Leave" else "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (member.onLeaveToday) MaterialTheme.colorScheme.onSurface else EmeraldVerified,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                PrincipalAndDevelopersSection()
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                SchoolContactCard(contactEmail = config.contactEmail)
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                GitHubReleasesUpdateCard(
                    currentVersion = SchoolConstants.APP_VERSION,
                    savedRepoSlug = savedGitHubRepo,
                    outcome = githubUpdateOutcome,
                    onCheckNow = onCheckGitHubUpdates,
                    onOpenDownload = onOpenDownloadUrl
                )
            }
        }
    }
}
