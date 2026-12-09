package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ApprovalStatus
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.GitHubUpdateAvailableBanner
import com.example.ui.components.RemoteForceUpdateBanner
import com.example.ui.components.StealthLogoCrest
import com.example.ui.components.StealthPrincipalDialog
import com.example.ui.state.MainViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.RoyalGold
import com.example.util.GitHubReleaseInfo
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckOutcome

private data class PortalTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePortalShell(
    viewModel: MainViewModel,
    savedGitHubRepo: String = "",
    githubUpdateOutcome: UpdateCheckOutcome = UpdateCheckOutcome.Idle,
    visibleGitHubBanner: GitHubReleaseInfo? = null,
    onDismissGitHubBanner: () -> Unit = {},
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenDownloadUrl: (String) -> Unit = {},
    onBlockedAutoSignOut: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val configState by viewModel.schoolConfig.collectAsStateWithLifecycle()
    val facultyState by viewModel.facultyList.collectAsStateWithLifecycle()
    val noticesState by viewModel.notices.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkList.collectAsStateWithLifecycle()
    val schedulesState by viewModel.academicSchedules.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsers.collectAsStateWithLifecycle()
    val teacherLeavesState by viewModel.teacherLeaves.collectAsStateWithLifecycle()
    val teacherAttendanceState by viewModel.teacherAttendance.collectAsStateWithLifecycle()
    val studentAttendanceState by viewModel.studentAttendance.collectAsStateWithLifecycle()
    val examMarksState by viewModel.examMarks.collectAsStateWithLifecycle()
    val feeRecordsState by viewModel.feeRecords.collectAsStateWithLifecycle()
    val admissionsState by viewModel.admissions.collectAsStateWithLifecycle()
    val stealthUnlocked by viewModel.stealthAdminUnlocked.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val feeAlertBanner by viewModel.feeAlertBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showStealthDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val config = (configState as? UiState.Success)?.data ?: SchoolConfig()
    val remoteVersionNewer = config.latestAppVersionCode > SchoolConstants.CURRENT_APP_VERSION_CODE ||
        GitHubUpdateChecker.isNewerVersion(SchoolConstants.APP_VERSION, config.latestAppVersionName)
    val updateAvailable = remoteVersionNewer ||
        config.forceUpdateBanner ||
        githubUpdateOutcome is UpdateCheckOutcome.Available

    val currentLoadedProfile = (profileState as? UiState.Success)?.data
    LaunchedEffect(currentLoadedProfile?.blocked, stealthUnlocked) {
        if (currentLoadedProfile?.blocked == true && !stealthUnlocked) {
            onBlockedAutoSignOut(currentLoadedProfile.email.ifBlank { viewModel.currentUserEmail })
        }
    }

    val handleLogoFiveTaps: () -> Unit = {
        if (stealthUnlocked) {
            viewModel.lockStealthPrincipal()
        } else {
            showStealthDialog = true
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Unable to load profile: ${pState.message}", style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign out")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile: UserProfile? = pState.data
            if (profile?.blocked == true && !stealthUnlocked) {
                BlockedAccountCard(profile = profile, onSignOut = onSignOut)
            } else if (profile == null && !stealthUnlocked) {
                RoleOnboardingScreen(
                    defaultDisplayName = viewModel.currentDisplayName,
                    email = viewModel.currentUserEmail,
                    onFiveRapidLogoTaps = handleLogoFiveTaps,
                    onRegister = { name, role, enrollment, phone, subject, designation ->
                        viewModel.registerProfile(name, role, enrollment, phone, subject, designation)
                    },
                    onSignOut = onSignOut
                )
            } else if (
                profile != null &&
                profile.roleEnum() == UserRole.TEACHER &&
                profile.approvalEnum() != ApprovalStatus.ACTIVE &&
                !stealthUnlocked
            ) {
                TeacherPendingApprovalCard(
                    profile = profile,
                    onFiveRapidLogoTaps = handleLogoFiveTaps,
                    onSignOut = onSignOut
                )
            } else {
                val activeRole = if (stealthUnlocked) {
                    UserRole.PRINCIPAL
                } else {
                    profile?.roleEnum() ?: UserRole.PARENT
                }

                val baseTabs = when (activeRole) {
                    UserRole.PRINCIPAL -> listOf(
                        PortalTab("principal_approvals", "Approvals", Icons.Default.AdminPanelSettings),
                        PortalTab("principal_leaves", "Leaves", Icons.Default.EventNote),
                        PortalTab("principal_push", "Live Push", Icons.Default.Campaign),
                        PortalTab("campus", "Directory", Icons.Default.School)
                    )
                    UserRole.TEACHER -> listOf(
                        PortalTab("teacher_face", "Check-In", Icons.Default.Face),
                        PortalTab("teacher_classes", "Classes", Icons.Default.MenuBook),
                        PortalTab("teacher_leaves", "Leaves", Icons.Default.EventNote),
                        PortalTab("campus", "Campus", Icons.Default.School)
                    )
                    UserRole.STUDENT -> listOf(
                        PortalTab("student_report", "Reports", Icons.Default.Grade),
                        PortalTab("student_timetable", "Roadmap", Icons.Default.CalendarMonth),
                        PortalTab("student_homework", "Homework", Icons.Default.Assignment),
                        PortalTab("campus", "Campus", Icons.Default.School)
                    )
                    UserRole.PARENT -> listOf(
                        PortalTab("campus", "Campus", Icons.Default.School),
                        PortalTab("parent_admissions", "Admit", Icons.Default.AssignmentInd),
                        PortalTab("parent_fees", "Fees ₹", Icons.Default.AccountBalanceWallet),
                        PortalTab("parent_progress", "Progress", Icons.Default.TrendingUp)
                    )
                }

                val tabs = if (updateAvailable) {
                    baseTabs + PortalTab("app_update", "Update", Icons.Default.SystemUpdate)
                } else {
                    baseTabs
                }

                var selectedTabIndex by rememberSaveable(activeRole, tabs.size) { mutableIntStateOf(0) }
                val safeIndex = selectedTabIndex.coerceIn(0, tabs.lastIndex)
                val currentTab = tabs[safeIndex]

                BackHandler(enabled = safeIndex != 0 || stealthUnlocked) {
                    if (safeIndex != 0) {
                        selectedTabIndex = 0
                    } else if (stealthUnlocked) {
                        viewModel.lockStealthPrincipal()
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    titleContentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StealthLogoCrest(
                                            onFiveRapidTaps = handleLogoFiveTaps,
                                            heightDp = 38
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = SchoolConstants.SCHOOL_NAME,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (stealthUnlocked) "Principal Super-Admin"
                                                else "${activeRole.name.lowercase().replaceFirstChar { it.uppercase() }} Portal",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (stealthUnlocked) RoyalGold else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    if (stealthUnlocked) {
                                        AssistChip(
                                            onClick = { viewModel.lockStealthPrincipal() },
                                            label = { Text("Exit Admin") },
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                            contentDescription = "Sign out",
                                            tint = DeepNavy
                                        )
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    tabs.forEachIndexed { idx, tab ->
                                        NavigationBarItem(
                                            selected = safeIndex == idx,
                                            onClick = { selectedTabIndex = idx },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.testTag("nav_tab_${tab.id}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail {
                                    tabs.forEachIndexed { idx, tab ->
                                        NavigationRailItem(
                                            selected = safeIndex == idx,
                                            onClick = { selectedTabIndex = idx },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("nav_rail_${tab.id}")
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier.weight(1f).fillMaxSize()
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    if (visibleGitHubBanner != null) {
                                        GitHubUpdateAvailableBanner(
                                            release = visibleGitHubBanner,
                                            onDownloadClick = { onOpenDownloadUrl(visibleGitHubBanner.downloadUrl) },
                                            onDismiss = onDismissGitHubBanner,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    } else if ((remoteVersionNewer || config.forceUpdateBanner) && currentTab.id != "app_update") {
                                        RemoteForceUpdateBanner(
                                            config = config,
                                            onOpenDownloadUrl = onOpenDownloadUrl,
                                            onOpenUpdateTab = {
                                                val updateTabIdx = tabs.indexOfFirst { it.id == "app_update" }
                                                if (updateTabIdx >= 0) selectedTabIndex = updateTabIdx
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        when (currentTab.id) {
                                            "campus" -> CampusAndAboutScreen(
                                                schoolConfigState = configState,
                                                facultyState = facultyState,
                                                noticesState = noticesState,
                                                savedGitHubRepo = savedGitHubRepo,
                                                githubUpdateOutcome = githubUpdateOutcome,
                                                onCheckGitHubUpdates = onCheckGitHubUpdates,
                                                onOpenDownloadUrl = onOpenDownloadUrl
                                            )
                                            "parent_admissions" -> ParentAdmissionsTab(
                                                profile = profile,
                                                config = config,
                                                admissionsState = admissionsState,
                                                onSubmitAdmission = viewModel::submitAdmission
                                            )
                                            "parent_fees" -> ParentFeesTab(
                                                profile = profile,
                                                configState = configState,
                                                feeRecordsState = feeRecordsState,
                                                feeAlertBanner = feeAlertBanner,
                                                onDismissFeeAlert = viewModel::clearFeeAlertBanner,
                                                onInitializeLedger = viewModel::initializeFeeLedger,
                                                onPayFee = viewModel::payFee
                                            )
                                            "parent_progress" -> ParentProgressTab(
                                                profile = profile,
                                                config = config,
                                                schedulesState = schedulesState,
                                                marksState = examMarksState,
                                                noticesState = noticesState,
                                                onLinkEnrollment = { eid -> viewModel.linkEnrollmentId(eid, profile?.phone) }
                                            )
                                            "student_report" -> StudentReportCardTab(
                                                profile = profile,
                                                config = config,
                                                marksState = examMarksState,
                                                attendanceState = studentAttendanceState
                                            )
                                            "student_timetable" -> StudentTimetableAndRoadmapTab(
                                                schedulesState = schedulesState
                                            )
                                            "student_homework" -> StudentHomeworkTab(
                                                homeworkState = homeworkState
                                            )
                                            "teacher_face" -> TeacherBiometricAttendanceTab(
                                                profile = profile,
                                                config = config,
                                                teacherAttendanceState = teacherAttendanceState,
                                                onLockFaceSignature = viewModel::lockTeacherFace,
                                                onRecordCheckIn = viewModel::markTeacherSelfAttendance
                                            )
                                            "teacher_classes" -> TeacherClassesAndMarksTab(
                                                profile = profile,
                                                onMarkStudentAttendance = viewModel::markStudentAttendance,
                                                onUploadExamMark = viewModel::uploadExamMark,
                                                onPostHomework = viewModel::postHomework,
                                                onPostNotice = viewModel::postNotice
                                            )
                                            "teacher_leaves" -> TeacherLeavesTab(
                                                profile = profile,
                                                leavesState = teacherLeavesState,
                                                onSubmitLeave = viewModel::submitLeave
                                            )
                                            "principal_approvals" -> PrincipalApprovalsAndUsersTab(
                                                usersState = allUsersState,
                                                admissionsState = admissionsState,
                                                onApproveOrRejectTeacher = viewModel::approveOrRejectTeacher,
                                                onSetUserBlocked = viewModel::setUserBlocked,
                                                onReviewAdmission = viewModel::reviewAdmission,
                                                onSeedSchoolData = viewModel::seedOfficialSchoolData
                                            )
                                            "principal_leaves" -> PrincipalLeavesReviewTab(
                                                leavesState = teacherLeavesState,
                                                onReviewLeave = viewModel::reviewLeave
                                            )
                                            "principal_push" -> PrincipalLivePushTab(
                                                configState = configState,
                                                savedGitHubRepo = savedGitHubRepo,
                                                githubUpdateOutcome = githubUpdateOutcome,
                                                onCheckGitHubUpdates = onCheckGitHubUpdates,
                                                onOpenDownloadUrl = onOpenDownloadUrl,
                                                onPublishLiveConfig = viewModel::publishLiveConfig,
                                                onPostNotice = viewModel::postNotice
                                            )
                                            "app_update" -> AppUpdateTabScreen(
                                                configState = configState,
                                                savedGitHubRepo = savedGitHubRepo,
                                                githubUpdateOutcome = githubUpdateOutcome,
                                                onCheckGitHubUpdates = onCheckGitHubUpdates,
                                                onOpenDownloadUrl = onOpenDownloadUrl
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStealthDialog) {
        StealthPrincipalDialog(
            signedInEmail = viewModel.currentUserEmail,
            canAccessPrincipal = viewModel.canAccessStealthPrincipal(),
            onDismiss = { showStealthDialog = false },
            onUnlock = { email, pin ->
                viewModel.unlockStealthPrincipal(email, pin)
            }
        )
    }
}
