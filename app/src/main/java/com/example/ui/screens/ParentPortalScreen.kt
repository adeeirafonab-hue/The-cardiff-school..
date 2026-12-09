package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicSchedule
import com.example.data.model.AdmissionApplication
import com.example.data.model.ExamMark
import com.example.data.model.FeeRecord
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.SchoolNotice
import com.example.data.model.UserProfile
import com.example.ui.components.FeeAlertBanner
import com.example.ui.components.ModulePausedCard
import com.example.ui.state.UiState
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import com.example.util.FeeNotificationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentAdmissionsTab(
    profile: UserProfile?,
    config: SchoolConfig = SchoolConfig(),
    admissionsState: UiState<List<AdmissionApplication>>,
    onSubmitAdmission: (
        studentName: String,
        parentName: String,
        phone: String,
        email: String,
        applyingForClass: String,
        previousSchool: String,
        address: String,
        dob: String
    ) -> Unit
) {
    if (!config.admissionsOpen) {
        ModulePausedCard(
            moduleTitle = "Online Admissions",
            message = "Online new student admissions are currently closed by the Principal. They will reopen automatically once enabled in Live App Control.",
            contactEmail = config.contactEmail
        )
        return
    }
    var studentName by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var email by remember { mutableStateOf(profile?.email.orEmpty()) }
    var applyingForClass by remember { mutableStateOf("Class 1") }
    var classDropdownExpanded by remember { mutableStateOf(false) }
    var previousSchool by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("Gulshan Abad, Charar-i-Sharief, Budgam") }
    var dob by remember { mutableStateOf("2019-04-12") }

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
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AssignmentInd, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Online New Student Admission Form",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Apply online for 2026-27 admission at The Cardiff School, Charar-i-Sharief.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = studentName,
                            onValueChange = { studentName = it },
                            label = { Text("Student Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admission_student_name")
                        )
                        OutlinedTextField(
                            value = parentName,
                            onValueChange = { parentName = it },
                            label = { Text("Parent / Guardian Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admission_parent_name")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f).testTag("admission_phone")
                            )
                            OutlinedTextField(
                                value = dob,
                                onValueChange = { dob = it },
                                label = { Text("Date of Birth") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ExposedDropdownMenuBox(
                            expanded = classDropdownExpanded,
                            onExpandedChange = { classDropdownExpanded = !classDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = applyingForClass,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Applying For Class") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = classDropdownExpanded,
                                onDismissRequest = { classDropdownExpanded = false }
                            ) {
                                SchoolConstants.SCHOOL_CLASSES.forEach { cls ->
                                    DropdownMenuItem(
                                        text = { Text(cls) },
                                        onClick = {
                                            applyingForClass = cls
                                            classDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = previousSchool,
                            onValueChange = { previousSchool = it },
                            label = { Text("Previous School (if any)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Residential Address") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSubmitAdmission(
                                    studentName, parentName, phone, email,
                                    applyingForClass, previousSchool, address, dob
                                )
                                studentName = ""
                                previousSchool = ""
                            },
                            enabled = studentName.trim().length >= 2 && parentName.trim().length >= 2 && phone.trim().length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_admission_button")
                        ) {
                            Text("Submit Online Admission Form")
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = "Submitted Admission Applications (${admissions.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        items(admissions, key = { it.id }) { item ->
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
                            Text("${item.studentName} • ${item.applyingForClass}", style = MaterialTheme.typography.titleMedium)
                            Text("Parent: ${item.parentName} • ${item.phone}", style = MaterialTheme.typography.bodySmall)
                            Text("Address: ${item.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AssistChip(onClick = {}, label = { Text(item.status) })
                    }
                }
            }
        }
    }
}

@Composable
fun ParentFeesTab(
    profile: UserProfile?,
    configState: UiState<SchoolConfig>,
    feeRecordsState: UiState<List<FeeRecord>>,
    feeAlertBanner: String?,
    onDismissFeeAlert: () -> Unit,
    onInitializeLedger: (enrollmentId: String, studentName: String, className: String, config: SchoolConfig) -> Unit,
    onPayFee: (FeeRecord, Long, (String, String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val config = (configState as? UiState.Success)?.data ?: SchoolConfig()
    if (!config.feePortalEnabled) {
        ModulePausedCard(
            moduleTitle = "Fee Portal",
            message = "The Fee Portal & Payment Tracker is temporarily paused by the Principal for fee schedule updates.",
            contactEmail = config.contactEmail
        )
        return
    }
    val fees = (feeRecordsState as? UiState.Success)?.data.orEmpty()
    val threshold = config.feeAlertThresholdInr.coerceAtLeast(0L)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var childName by remember { mutableStateOf("") }
    var enrollmentId by remember { mutableStateOf(profile?.linkedEnrollmentId ?: "TCS-2026-001") }
    var className by remember { mutableStateOf("Class 5") }
    var payAmountText by remember(threshold) { mutableStateOf(threshold.coerceAtLeast(1000L).toString()) }

    val hasHighPending = fees.any { it.pendingBalance >= threshold || it.feeAlertTriggered }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        if (feeAlertBanner != null) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    FeeAlertBanner(
                        message = feeAlertBanner,
                        thresholdInr = threshold,
                        onDismiss = onDismissFeeAlert
                    )
                }
            }
        } else if (hasHighPending) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    FeeAlertBanner(
                        message = "Automatic Fee Alert: Pending dues or recent payment of ₹$threshold+ detected on your child's ledger.",
                        thresholdInr = threshold
                    )
                }
            }
        }

        // Official Fee Structure Card (Live from Principal config)
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Text("Official Fee Structure & Smart Tracker", style = MaterialTheme.typography.headlineSmall)
                        }
                        Text(
                            text = "Tuition/Term: ₹${config.tuitionFeePerTerm} • Transport/Term: ₹${config.transportFeePerTerm} • Annual Charges: ₹${config.annualCharges}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Automatic in-app alert & push notification triggers whenever ₹$threshold or more is paid or due.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (fees.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Link Student Fee Ledger", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = enrollmentId,
                                onValueChange = { enrollmentId = it },
                                label = { Text("Student Enrollment ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = childName,
                                onValueChange = { childName = it },
                                label = { Text("Student Full Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("fee_child_name_input")
                            )
                            OutlinedTextField(
                                value = className,
                                onValueChange = { className = it },
                                label = { Text("Class (e.g. Class 5)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onInitializeLedger(enrollmentId, childName, className, config) },
                                enabled = enrollmentId.trim().length >= 2 && childName.trim().length >= 2,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                modifier = Modifier.fillMaxWidth().testTag("init_fee_ledger_button")
                            ) {
                                Text("Create / Sync Fee Ledger")
                            }
                        }
                    }
                }
            }
        }

        items(fees, key = { it.id }) { fee ->
            val progress = if (fee.totalFee > 0) (fee.paidAmount.toFloat() / fee.totalFee.toFloat()).coerceIn(0f, 1f) else 1f
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("fee_record_card_${fee.id}")
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${fee.studentName} (${fee.className})", style = MaterialTheme.typography.titleMedium)
                                Text("${fee.studentEnrollmentId} • ${fee.termLabel}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (fee.pendingBalance == 0L) {
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(10.dp)) {
                                    Text("PAID", color = EmeraldVerified, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = EmeraldVerified
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Total Fees", style = MaterialTheme.typography.bodySmall)
                                Text("₹${fee.totalFee}", style = MaterialTheme.typography.titleMedium)
                            }
                            Column {
                                Text("Paid Amount", style = MaterialTheme.typography.bodySmall)
                                Text("₹${fee.paidAmount}", style = MaterialTheme.typography.titleMedium, color = EmeraldVerified)
                            }
                            Column {
                                Text("Pending Balance", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "₹${fee.pendingBalance}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (fee.pendingBalance > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = payAmountText,
                                    onValueChange = { if (it.all(Char::isDigit)) payAmountText = it },
                                    label = { Text("Amount (₹)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("fee_pay_amount_input")
                                )
                                Button(
                                    onClick = {
                                        val amt = payAmountText.toLongOrNull() ?: 0L
                                        if (amt in 1..fee.pendingBalance) {
                                            onPayFee(fee, amt) { title, msg ->
                                                FeeNotificationHelper.postFeeAlertIfPermitted(context, title, msg)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    modifier = Modifier.height(52.dp).testTag("pay_fee_button")
                                ) {
                                    Text("Record Payment")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { payAmountText = "3000" }) {
                                    Text("₹3,000 Preset")
                                }
                                OutlinedButton(onClick = { payAmountText = fee.pendingBalance.toString() }) {
                                    Text("Full ₹${fee.pendingBalance}")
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
fun ParentProgressTab(
    profile: UserProfile?,
    config: SchoolConfig = SchoolConfig(),
    schedulesState: UiState<List<AcademicSchedule>>,
    marksState: UiState<List<ExamMark>>,
    noticesState: UiState<List<SchoolNotice>>,
    onLinkEnrollment: (String) -> Unit
) {
    val schedules = (schedulesState as? UiState.Success)?.data.orEmpty()
    val marks = (marksState as? UiState.Success)?.data.orEmpty()
    val leaveNotices = (noticesState as? UiState.Success)?.data.orEmpty()
        .filter { it.category == "TEACHER_LEAVE" }

    var enrollmentInput by remember { mutableStateOf(profile?.linkedEnrollmentId.orEmpty()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Linked Child Enrollment ID", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = enrollmentInput,
                                onValueChange = { enrollmentInput = it },
                                label = { Text("Enrollment ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onLinkEnrollment(enrollmentInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)
                            ) {
                                Text("Update")
                            }
                        }
                    }
                }
            }
        }

        // Teacher Leave Notices for Parents
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EventBusy, null, tint = DeepNavy)
                        Spacer(Modifier.width(8.dp))
                        Text("Teacher Leave Notices", style = MaterialTheme.typography.headlineSmall)
                    }
                    if (leaveNotices.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "All scheduled faculty members are currently on duty.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        items(leaveNotices, key = { it.id }) { notice ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoyalGold),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(notice.title, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(notice.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Academic History & Next-Class Progression
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TrendingUp, null, tint = DeepNavy)
                    Spacer(Modifier.width(8.dp))
                    Text("Past Studied Subjects & Next-Class Progression", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }

        items(schedules, key = { it.id }) { sched ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${sched.className}  →  Next: ${sched.nextClass}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Past Grade (${sched.pastClass}) Subjects: ${sched.pastSubjects}", style = MaterialTheme.typography.bodySmall)
                        Text("Current Subjects: ${sched.currentSubjects}", style = MaterialTheme.typography.bodySmall)
                        Text("Upcoming Syllabus: ${sched.upcomingSyllabus}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (!config.examResultsEnabled) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Exam marks publication is temporarily paused by the Principal.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        } else if (marks.isNotEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text("Child Exam Marks", style = MaterialTheme.typography.headlineSmall)
                }
            }
            items(marks, key = { it.id }) { m ->
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${m.subject} (${m.examName})", style = MaterialTheme.typography.titleSmall)
                                Text("${m.studentName} • ${m.className}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("${m.marksObtained}/${m.maxMarks} (${m.grade})", style = MaterialTheme.typography.titleMedium, color = EmeraldVerified)
                        }
                    }
                }
            }
        }
    }
}
