package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdmissionApplication
import com.example.data.model.ApprovalStatus
import com.example.data.model.LeaveStatus
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.TeacherLeave
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.GitHubReleasesUpdateCard
import com.example.ui.state.UiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.util.UpdateCheckOutcome

@Composable
fun PrincipalApprovalsAndUsersTab(
    usersState: UiState<List<UserProfile>>,
    admissionsState: UiState<List<AdmissionApplication>>,
    onApproveOrRejectTeacher: (UserProfile, Boolean) -> Unit,
    onSetUserBlocked: (UserProfile, Boolean) -> Unit,
    onReviewAdmission: (AdmissionApplication, String) -> Unit,
    onSeedSchoolData: () -> Unit
) {
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val pendingTeachers = users.filter {
        it.roleEnum() == UserRole.TEACHER && it.approvalEnum() == ApprovalStatus.PENDING
    }
    val admissions = (admissionsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                    border = BorderStroke(1.5.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = RoyalGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Principal Super-Admin Console",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "Full system control • Teacher signup approvals • User access • Live updates without reinstall.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Button(
                            onClick = onSeedSchoolData,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().testTag("seed_school_data_button")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sync Official Cardiff Faculty & Timetables")
                        }
                    }
                }
            }
        }

        // Pending Teacher Signups
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Pending Teacher Approvals (${pendingTeachers.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (pendingTeachers.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("No pending teacher registrations.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }

        items(pendingTeachers, key = { "pending_${it.userId}" }) { teacher ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold),
                    colors = CardDefaults.cardColors(containerColor = AmberContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${teacher.displayName} (${teacher.subject ?: "Teacher"})", style = MaterialTheme.typography.titleMedium)
                        Text("${teacher.email} • ${teacher.designation ?: "Faculty"}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onApproveOrRejectTeacher(teacher, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                                modifier = Modifier.weight(1f).testTag("approve_teacher_${teacher.userId}")
                            ) {
                                Icon(Icons.Default.Check, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onApproveOrRejectTeacher(teacher, false) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Close, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Decline")
                            }
                        }
                    }
                }
            }
        }

        // Admissions Review
        if (admissions.isNotEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text("Online Admission Applications (${admissions.size})", style = MaterialTheme.typography.titleLarge)
                }
            }
            items(admissions, key = { "adm_${it.id}" }) { adm ->
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${adm.studentName} • ${adm.applyingForClass}", style = MaterialTheme.typography.titleMedium)
                                AssistChip(onClick = {}, label = { Text(adm.status) })
                            }
                            Text("Parent: ${adm.parentName} • ${adm.phone}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewAdmission(adm, "APPROVED") },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onReviewAdmission(adm, "UNDER_REVIEW") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Review") }
                            }
                        }
                    }
                }
            }
        }

        // All Users Block/Unblock
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("All Registered Users (${users.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(users, key = { "usr_${it.userId}" }) { user ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${user.displayName} (${user.role})", style = MaterialTheme.typography.titleSmall)
                            Text("${user.email} • ${user.approvalStatus}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = { onSetUserBlocked(user, !user.blocked) },
                            modifier = Modifier.testTag("toggle_block_${user.userId}")
                        ) {
                            Icon(Icons.Default.Block, null, tint = if (user.blocked) EmeraldVerified else CrimsonAlert)
                            Spacer(Modifier.width(4.dp))
                            Text(if (user.blocked) "Unblock" else "Block")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrincipalLeavesReviewTab(
    leavesState: UiState<List<TeacherLeave>>,
    onReviewLeave: (TeacherLeave, Boolean, String) -> Unit
) {
    val leaves = (leavesState as? UiState.Success)?.data.orEmpty()
    var reviewNote by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Teacher Leave Requests (${leaves.size})", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = reviewNote,
                        onValueChange = { reviewNote = it },
                        label = { Text("Optional Principal Review Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (leaves.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("No teacher leave applications yet.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }

        items(leaves, key = { it.id }) { leave ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${leave.teacherName} (${leave.subject})", style = MaterialTheme.typography.titleMedium)
                            Surface(
                                color = when (leave.statusEnum()) {
                                    LeaveStatus.APPROVED -> EmeraldContainer
                                    LeaveStatus.REJECTED -> CrimsonContainer
                                    LeaveStatus.PENDING -> AmberContainer
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(leave.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                            }
                        }
                        Text("${leave.leaveType} • ${leave.fromDate} to ${leave.toDate} (${leave.daysCount} days)", style = MaterialTheme.typography.bodySmall)
                        Text(leave.reason, style = MaterialTheme.typography.bodyMedium)
                        if (leave.statusEnum() == LeaveStatus.PENDING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewLeave(leave, true, reviewNote) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                                    modifier = Modifier.weight(1f).testTag("approve_leave_${leave.id}")
                                ) {
                                    Text("Approve & Notify")
                                }
                                OutlinedButton(
                                    onClick = { onReviewLeave(leave, false, reviewNote) },
                                    modifier = Modifier.weight(1f).testTag("reject_leave_${leave.id}")
                                ) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrincipalLivePushTab(
    configState: UiState<SchoolConfig>,
    savedGitHubRepo: String = "",
    githubUpdateOutcome: UpdateCheckOutcome = UpdateCheckOutcome.Idle,
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenDownloadUrl: (String) -> Unit = {},
    onPublishLiveConfig: (
        bannerTitle: String,
        bannerMessage: String,
        bannerActive: Boolean,
        latestVersionCode: Long,
        latestVersionName: String,
        updateNotes: String,
        apkDownloadUrl: String,
        forceUpdateBanner: Boolean,
        tuitionFee: Long,
        transportFee: Long,
        annualCharges: Long,
        feeAlertThresholdInr: Long,
        contactEmail: String,
        academicCalendarNote: String,
        admissionsOpen: Boolean,
        feePortalEnabled: Boolean,
        faceAttendanceEnabled: Boolean,
        examResultsEnabled: Boolean
    ) -> Unit,
    onPostNotice: (
        authorName: String,
        authorRole: String,
        title: String,
        body: String,
        category: String,
        targetRole: String
    ) -> Unit
) {
    val currentConfig = (configState as? UiState.Success)?.data ?: SchoolConfig()

    var bannerTitle by remember(currentConfig.bannerTitle) { mutableStateOf(currentConfig.bannerTitle) }
    var bannerMessage by remember(currentConfig.bannerMessage) { mutableStateOf(currentConfig.bannerMessage) }
    var bannerActive by remember(currentConfig.bannerActive) { mutableStateOf(currentConfig.bannerActive) }
    var academicCalendarNote by remember(currentConfig.academicCalendarNote) { mutableStateOf(currentConfig.academicCalendarNote) }

    var admissionsOpen by remember(currentConfig.admissionsOpen) { mutableStateOf(currentConfig.admissionsOpen) }
    var feePortalEnabled by remember(currentConfig.feePortalEnabled) { mutableStateOf(currentConfig.feePortalEnabled) }
    var faceAttendanceEnabled by remember(currentConfig.faceAttendanceEnabled) { mutableStateOf(currentConfig.faceAttendanceEnabled) }
    var examResultsEnabled by remember(currentConfig.examResultsEnabled) { mutableStateOf(currentConfig.examResultsEnabled) }

    var contactEmail by remember(currentConfig.contactEmail) { mutableStateOf(currentConfig.contactEmail) }
    var tuition by remember(currentConfig.tuitionFeePerTerm) { mutableStateOf(currentConfig.tuitionFeePerTerm.toString()) }
    var transport by remember(currentConfig.transportFeePerTerm) { mutableStateOf(currentConfig.transportFeePerTerm.toString()) }
    var annual by remember(currentConfig.annualCharges) { mutableStateOf(currentConfig.annualCharges.toString()) }
    var feeAlertThreshold by remember(currentConfig.feeAlertThresholdInr) { mutableStateOf(currentConfig.feeAlertThresholdInr.toString()) }

    var versionCode by remember(currentConfig.latestAppVersionCode) { mutableStateOf(currentConfig.latestAppVersionCode.toString()) }
    var versionName by remember(currentConfig.latestAppVersionName) { mutableStateOf(currentConfig.latestAppVersionName) }
    var updateNotes by remember(currentConfig.updateNotes) { mutableStateOf(currentConfig.updateNotes) }
    var apkDownloadUrl by remember(currentConfig.apkDownloadUrl) { mutableStateOf(currentConfig.apkDownloadUrl) }
    var forceUpdateBanner by remember(currentConfig.forceUpdateBanner) { mutableStateOf(currentConfig.forceUpdateBanner) }

    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.2.dp, RoyalGold),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Live App Control & OTA Updates", style = MaterialTheme.typography.headlineSmall, color = DeepNavy)
                        Text(
                            "Changes saved here push instantly via Firebase Firestore to all Parents, Students, and Teachers — no APK reinstall required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 1. Live Notice & Marquee Ticker
                        Text("Live Notice & Campus Ticker", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                        OutlinedTextField(bannerTitle, { bannerTitle = it }, label = { Text("Live Banner Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(bannerMessage, { bannerMessage = it }, label = { Text("Live Banner Message") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(academicCalendarNote, { academicCalendarNote = it }, label = { Text("Academic Calendar / Marquee Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Show Live Banner & Marquee", style = MaterialTheme.typography.titleSmall)
                            Switch(checked = bannerActive, onCheckedChange = { bannerActive = it })
                        }

                        // 2. Real-Time Feature Toggles
                        Spacer(Modifier.height(4.dp))
                        Text("Dynamic Feature Toggles (Instant OTA)", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Online Admissions Open", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = admissionsOpen,
                                onCheckedChange = { admissionsOpen = it },
                                modifier = Modifier.testTag("toggle_admissions_open")
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Fee Portal & Payment Tracker Active", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = feePortalEnabled,
                                onCheckedChange = { feePortalEnabled = it },
                                modifier = Modifier.testTag("toggle_fee_portal")
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Face-Verified Teacher Attendance Active", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = faceAttendanceEnabled,
                                onCheckedChange = { faceAttendanceEnabled = it },
                                modifier = Modifier.testTag("toggle_face_attendance")
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Exam Results & Report Cards Visible", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = examResultsEnabled,
                                onCheckedChange = { examResultsEnabled = it },
                                modifier = Modifier.testTag("toggle_exam_results")
                            )
                        }

                        // 3. Dynamic School Contact & Fee Rules
                        Spacer(Modifier.height(4.dp))
                        Text("School Contact & Fee Structure", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                        OutlinedTextField(
                            value = contactEmail,
                            onValueChange = { contactEmail = it },
                            label = { Text("Official Contact Email") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                tuition, { if (it.all(Char::isDigit)) tuition = it },
                                label = { Text("Tuition (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                transport, { if (it.all(Char::isDigit)) transport = it },
                                label = { Text("Transport (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                annual, { if (it.all(Char::isDigit)) annual = it },
                                label = { Text("Annual (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            feeAlertThreshold, { if (it.all(Char::isDigit)) feeAlertThreshold = it },
                            label = { Text("Auto Fee Alert Threshold (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // 4. Remote Version & Force-Update Banner
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SystemUpdate, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Text("Remote Version & Force-Update Banner", style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                versionCode, { if (it.all(Char::isDigit)) versionCode = it },
                                label = { Text("Latest Code (Installed: ${SchoolConstants.CURRENT_APP_VERSION_CODE})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                versionName, { versionName = it },
                                label = { Text("Latest Version") },
                                singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            apkDownloadUrl, { apkDownloadUrl = it },
                            label = { Text("GitHub Releases APK URL (https://...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(updateNotes, { updateNotes = it }, label = { Text("Release Notes for Update Banner") }, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Force-Highlight In-App Update Banner", style = MaterialTheme.typography.titleSmall)
                            Switch(checked = forceUpdateBanner, onCheckedChange = { forceUpdateBanner = it })
                        }

                        Button(
                            onClick = {
                                onPublishLiveConfig(
                                    bannerTitle,
                                    bannerMessage,
                                    bannerActive,
                                    versionCode.toLongOrNull() ?: SchoolConstants.CURRENT_APP_VERSION_CODE,
                                    versionName,
                                    updateNotes,
                                    apkDownloadUrl,
                                    forceUpdateBanner,
                                    tuition.toLongOrNull() ?: 6500L,
                                    transport.toLongOrNull() ?: 2400L,
                                    annual.toLongOrNull() ?: 3500L,
                                    feeAlertThreshold.toLongOrNull() ?: SchoolConstants.FEE_ALERT_THRESHOLD_INR,
                                    contactEmail,
                                    academicCalendarNote,
                                    admissionsOpen,
                                    feePortalEnabled,
                                    faceAttendanceEnabled,
                                    examResultsEnabled
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("push_live_config_button")
                        ) {
                            Text("Publish Live OTA Settings Now")
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Broadcast Official School Notice", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(noticeTitle, { noticeTitle = it }, label = { Text("Circular Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(noticeBody, { noticeBody = it }, label = { Text("Circular Message") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onPostNotice(SchoolConstants.PRINCIPAL_NAME, "PRINCIPAL", noticeTitle, noticeBody, "GENERAL", "ALL")
                                noticeTitle = ""
                                noticeBody = ""
                            },
                            enabled = noticeTitle.trim().length >= 2 && noticeBody.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Broadcast Notice to All Portals")
                        }
                    }
                }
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

@Composable
fun AppUpdateTabScreen(
    configState: UiState<SchoolConfig>,
    savedGitHubRepo: String = "",
    githubUpdateOutcome: UpdateCheckOutcome = UpdateCheckOutcome.Idle,
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenDownloadUrl: (String) -> Unit = {}
) {
    val config = (configState as? UiState.Success)?.data ?: SchoolConfig()
    var syncedLocally by remember { mutableStateOf(false) }
    val hasDirectApk = config.apkDownloadUrl.trim().startsWith("https://", ignoreCase = true)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, RoyalGold),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().testTag("app_update_tab_card")
            ) {
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SystemUpdate, null, tint = DeepNavy)
                        Spacer(Modifier.width(10.dp))
                        Text("Cardiff App Update Center", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        text = "Installed: v${SchoolConstants.APP_VERSION} (Build ${SchoolConstants.CURRENT_APP_VERSION_CODE})  →  Live Release: v${config.latestAppVersionName} (Build ${config.latestAppVersionCode})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = config.updateNotes, style = MaterialTheme.typography.bodyMedium)
                    if (hasDirectApk) {
                        Button(
                            onClick = { onOpenDownloadUrl(config.apkDownloadUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_remote_apk_button")
                        ) {
                            Text("Download Latest APK (v${config.latestAppVersionName})")
                        }
                    }
                    Button(
                        onClick = { syncedLocally = true },
                        colors = ButtonDefaults.buttonColors(containerColor = if (syncedLocally) EmeraldVerified else DeepNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (syncedLocally) "Live Firebase Settings Active ✓" else "Confirm Live Settings Synced")
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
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
