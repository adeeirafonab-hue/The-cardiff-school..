package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.StealthLogoCrest
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.RoyalGold

@Composable
fun RoleOnboardingScreen(
    defaultDisplayName: String,
    email: String,
    onFiveRapidLogoTaps: () -> Unit,
    onRegister: (
        displayName: String,
        role: UserRole,
        linkedEnrollmentId: String?,
        phone: String?,
        subject: String?,
        designation: String?
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedRole by remember { mutableStateOf(UserRole.PARENT) }
    var displayName by remember { mutableStateOf(defaultDisplayName.ifBlank { email.substringBefore("@") }) }
    var enrollmentId by remember { mutableStateOf("TCS-2026-001") }
    var phone by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("Subject Teacher") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StealthLogoCrest(onFiveRapidTaps = onFiveRapidLogoTaps, heightDp = 56)

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Complete Your Cardiff Portal Setup",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Signed in as $email. Choose your school portal role below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedRole == UserRole.PARENT,
                            onClick = { selectedRole = UserRole.PARENT },
                            label = { Text("Parent") },
                            leadingIcon = { Icon(Icons.Default.FamilyRestroom, null, Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("role_chip_parent")
                        )
                        FilterChip(
                            selected = selectedRole == UserRole.STUDENT,
                            onClick = { selectedRole = UserRole.STUDENT },
                            label = { Text("Student") },
                            leadingIcon = { Icon(Icons.Default.MenuBook, null, Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("role_chip_student")
                        )
                        FilterChip(
                            selected = selectedRole == UserRole.TEACHER,
                            onClick = { selectedRole = UserRole.TEACHER },
                            label = { Text("Teacher") },
                            leadingIcon = { Icon(Icons.Default.School, null, Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f).testTag("role_chip_teacher")
                        )
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                    )

                    if (selectedRole == UserRole.PARENT || selectedRole == UserRole.STUDENT) {
                        OutlinedTextField(
                            value = enrollmentId,
                            onValueChange = { enrollmentId = it },
                            label = { Text("Student Enrollment ID (e.g. TCS-2026-001)") },
                            leadingIcon = { Icon(Icons.Default.Badge, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_enrollment_input")
                        )
                    }

                    if (selectedRole == UserRole.PARENT) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile Number (for Fee & School Alerts)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (selectedRole == UserRole.TEACHER) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Primary Subject (e.g. Mathematics, Science)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_subject_input")
                        )
                        OutlinedTextField(
                            value = designation,
                            onValueChange = { designation = it },
                            label = { Text("Designation") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Note: Faculty registrations require mandatory Principal approval and one-time biometric face lock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onRegister(
                                displayName,
                                selectedRole,
                                if (selectedRole == UserRole.TEACHER) null else enrollmentId,
                                phone.ifBlank { null },
                                subject.ifBlank { null },
                                designation.ifBlank { null }
                            )
                        },
                        enabled = displayName.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("complete_onboarding_button")
                    ) {
                        Text(
                            if (selectedRole == UserRole.TEACHER) "Submit Teacher Application"
                            else "Enter ${selectedRole.name.lowercase().replaceFirstChar { it.uppercase() }} Portal"
                        )
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Switch Google Account")
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherPendingApprovalCard(
    profile: UserProfile,
    onFiveRapidLogoTaps: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = AmberContainer),
            border = BorderStroke(1.dp, RoyalGold),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("teacher_pending_card")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StealthLogoCrest(onFiveRapidTaps = onFiveRapidLogoTaps, heightDp = 50)
                Icon(
                    imageVector = Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = DeepNavy,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = if (profile.approvalStatus == "REJECTED") {
                        "Faculty Application Declined"
                    } else {
                        "Awaiting Principal Approval"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = DeepNavy
                )
                Text(
                    text = if (profile.approvalStatus == "REJECTED") {
                        "Your teacher registration (${profile.email}) was declined by the Principal. Please contact ${com.example.data.model.SchoolConstants.OFFICIAL_EMAIL}."
                    } else {
                        "Thank you, ${profile.displayName}. For campus security, teacher accounts require approval from Dr. Owais Mattoo (Principal) before accessing attendance and marks tools."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = DeepNavy
                )
                OutlinedButton(onClick = onSignOut) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun BlockedAccountCard(
    profile: UserProfile,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
            border = BorderStroke(1.dp, CrimsonAlert),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("blocked_account_card")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Block, null, tint = CrimsonAlert, modifier = Modifier.size(42.dp))
                Text(
                    text = "Account Access Suspended",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonAlert
                )
                Text(
                    text = "Access for ${profile.displayName} (${profile.email}) has been restricted by the Principal Super-Admin. Contact ${com.example.data.model.SchoolConstants.OFFICIAL_EMAIL} for assistance.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert)
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
