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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.LeaveStatus
import com.example.data.model.SchoolConfig
import com.example.data.model.TeacherAttendance
import com.example.data.model.TeacherLeave
import com.example.data.model.UserProfile
import com.example.ui.components.FaceBiometricDialog
import com.example.ui.components.ModulePausedCard
import com.example.ui.state.UiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeacherBiometricAttendanceTab(
    profile: UserProfile?,
    config: SchoolConfig = SchoolConfig(),
    teacherAttendanceState: UiState<List<TeacherAttendance>>,
    onLockFaceSignature: (String) -> Unit,
    onRecordCheckIn: (teacherName: String, dateKey: String, timeText: String, confidence: Double) -> Unit
) {
    if (!config.faceAttendanceEnabled) {
        ModulePausedCard(
            moduleTitle = "Face-Verified Attendance",
            message = "Biometric face check-in has been temporarily paused by the Principal from Live App Control.",
            contactEmail = config.contactEmail
        )
        return
    }
    var showFaceDialog by remember { mutableStateOf(false) }
    val records = (teacherAttendanceState as? UiState.Success)?.data.orEmpty()
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val timeText = remember { SimpleDateFormat("hh:mm a", Locale.US).format(Date()) }
    val checkedInToday = records.any { it.dateKey == todayKey }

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
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Face, null, tint = RoyalGold, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Biometric Face-Detection Attendance",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = if (profile?.faceLocked == true) {
                                        "Reference biometric selfie locked & active"
                                    } else {
                                        "First-time setup: lock your reference selfie"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalGold
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (profile?.faceLocked == true) Icons.Default.Lock else Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (checkedInToday) EmeraldVerified else RoyalGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (checkedInToday) {
                                    "Checked in today ($todayKey) with verified biometric face match."
                                } else {
                                    "Ready for today's ($todayKey) live camera verification."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            )
                        }

                        Button(
                            onClick = { showFaceDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = DeepNavy
                            ),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_face_checkin_button")
                        ) {
                            Icon(Icons.Default.Face, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (profile?.faceLocked != true) {
                                    "Capture & Lock Reference Face"
                                } else {
                                    "Verify Live Face & Check In"
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Faculty Check-In History (${records.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(records, key = { it.id }) { rec ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = EmeraldVerified)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${rec.dateKey} • ${rec.checkInTimeText}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Confidence: ${(rec.faceConfidence * 100).toInt()}% • ${rec.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(color = EmeraldContainer, shape = RoundedCornerShape(10.dp)) {
                            Text("Verified", color = EmeraldVerified, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        }
    }

    if (showFaceDialog) {
        FaceBiometricDialog(
            isFirstTimeLock = profile?.faceLocked != true,
            lockedSignature = profile?.faceSignature,
            onDismiss = { showFaceDialog = false },
            onLockSuccess = { sig ->
                onLockFaceSignature(sig)
                onRecordCheckIn(profile?.displayName ?: "Faculty", todayKey, timeText, 1.0)
            },
            onCheckInVerified = { confidence ->
                onRecordCheckIn(profile?.displayName ?: "Faculty", todayKey, timeText, confidence)
            }
        )
    }
}

@Composable
fun TeacherClassesAndMarksTab(
    profile: UserProfile?,
    onMarkStudentAttendance: (
        enrollmentId: String,
        studentName: String,
        className: String,
        dateKey: String,
        present: Boolean,
        remarks: String?
    ) -> Unit,
    onUploadExamMark: (
        enrollmentId: String,
        studentName: String,
        className: String,
        subject: String,
        examName: String,
        marksObtained: Long,
        maxMarks: Long,
        remarks: String?
    ) -> Unit,
    onPostHomework: (
        teacherName: String,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String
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
    var sectionIndex by remember { mutableIntStateOf(0) }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    // Attendance state
    var attEnrollment by remember { mutableStateOf("TCS-2026-001") }
    var attStudentName by remember { mutableStateOf("") }
    var attClassName by remember { mutableStateOf("Class 5") }
    var attPresent by remember { mutableStateOf(true) }
    var attRemarks by remember { mutableStateOf("") }

    // Marks state
    var markEnrollment by remember { mutableStateOf("TCS-2026-001") }
    var markStudentName by remember { mutableStateOf("") }
    var markClassName by remember { mutableStateOf("Class 5") }
    var markSubject by remember { mutableStateOf(profile?.subject ?: "Mathematics") }
    var markExamName by remember { mutableStateOf("Mid-Term Examination") }
    var markObtained by remember { mutableStateOf("88") }
    var markMax by remember { mutableStateOf("100") }

    // Homework state
    var hwClass by remember { mutableStateOf("Class 5") }
    var hwSubject by remember { mutableStateOf(profile?.subject ?: "Mathematics") }
    var hwTitle by remember { mutableStateOf("") }
    var hwDesc by remember { mutableStateOf("") }
    var hwDue by remember { mutableStateOf("2026-12-12") }

    // Notice state
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = sectionIndex == 0,
                        onClick = { sectionIndex = 0 },
                        label = { Text("Attendance") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sectionIndex == 1,
                        onClick = { sectionIndex = 1 },
                        label = { Text("Marks") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sectionIndex == 2,
                        onClick = { sectionIndex = 2 },
                        label = { Text("Homework") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = sectionIndex == 3,
                        onClick = { sectionIndex = 3 },
                        label = { Text("Notice") },
                        modifier = Modifier.weight(1f)
                    )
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
                        when (sectionIndex) {
                            0 -> {
                                Text("Daily Class Student Attendance ($todayKey)", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(attEnrollment, { attEnrollment = it }, label = { Text("Enrollment ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(attStudentName, { attStudentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(attClassName, { attClassName = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(if (attPresent) "Status: Present" else "Status: Absent", style = MaterialTheme.typography.titleSmall)
                                    Switch(checked = attPresent, onCheckedChange = { attPresent = it })
                                }
                                OutlinedTextField(attRemarks, { attRemarks = it }, label = { Text("Remarks (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onMarkStudentAttendance(attEnrollment, attStudentName, attClassName, todayKey, attPresent, attRemarks.ifBlank { null })
                                        attStudentName = ""
                                        attRemarks = ""
                                    },
                                    enabled = attEnrollment.trim().length >= 2 && attStudentName.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    modifier = Modifier.fillMaxWidth().testTag("submit_student_attendance_button")
                                ) {
                                    Text("Save Student Attendance")
                                }
                            }
                            1 -> {
                                Text("Subject-Wise Exam Marks Entry", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(markEnrollment, { markEnrollment = it }, label = { Text("Enrollment ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(markStudentName, { markStudentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(markClassName, { markClassName = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(markSubject, { markSubject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(markExamName, { markExamName = it }, label = { Text("Exam Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        markObtained,
                                        { if (it.all(Char::isDigit)) markObtained = it },
                                        label = { Text("Obtained") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        markMax,
                                        { if (it.all(Char::isDigit)) markMax = it },
                                        label = { Text("Max Marks") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        val obt = markObtained.toLongOrNull() ?: 0L
                                        val mx = markMax.toLongOrNull() ?: 100L
                                        onUploadExamMark(markEnrollment, markStudentName, markClassName, markSubject, markExamName, obt, mx, null)
                                        markStudentName = ""
                                    },
                                    enabled = markStudentName.trim().length >= 2 && markSubject.trim().isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    modifier = Modifier.fillMaxWidth().testTag("submit_exam_mark_button")
                                ) {
                                    Text("Upload Exam Marks")
                                }
                            }
                            2 -> {
                                Text("Assign Class Homework", style = MaterialTheme.typography.titleLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(hwClass, { hwClass = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(hwSubject, { hwSubject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(hwTitle, { hwTitle = it }, label = { Text("Homework Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(hwDesc, { hwDesc = it }, label = { Text("Instructions & Pages") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(hwDue, { hwDue = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onPostHomework(profile?.displayName ?: "Teacher", hwClass, hwSubject, hwTitle, hwDesc, hwDue)
                                        hwTitle = ""
                                        hwDesc = ""
                                    },
                                    enabled = hwTitle.trim().length >= 2 && hwDesc.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Publish Homework")
                                }
                            }
                            else -> {
                                Text("Post Class / School Notice", style = MaterialTheme.typography.titleLarge)
                                OutlinedTextField(noticeTitle, { noticeTitle = it }, label = { Text("Notice Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(noticeBody, { noticeBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onPostNotice(profile?.displayName ?: "Faculty", "TEACHER", noticeTitle, noticeBody, "GENERAL", "ALL")
                                        noticeTitle = ""
                                        noticeBody = ""
                                    },
                                    enabled = noticeTitle.trim().length >= 2 && noticeBody.trim().length >= 2,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Publish Notice")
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
fun TeacherLeavesTab(
    profile: UserProfile?,
    leavesState: UiState<List<TeacherLeave>>,
    onSubmitLeave: (
        teacherName: String,
        subject: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        daysCount: Long,
        reason: String
    ) -> Unit
) {
    val leaves = (leavesState as? UiState.Success)?.data.orEmpty()
    val approvedDays = leaves.filter { it.statusEnum() == LeaveStatus.APPROVED }.sumOf { it.daysCount }
    val remainingAnnualPool = (24L - approvedDays).coerceAtLeast(0L)

    var leaveType by remember { mutableStateOf("CASUAL") }
    var fromDate by remember { mutableStateOf("2026-12-10") }
    var toDate by remember { mutableStateOf("2026-12-11") }
    var daysCount by remember { mutableStateOf("2") }
    var reason by remember { mutableStateOf("") }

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
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EventNote, null, tint = DeepNavy)
                                Spacer(Modifier.width(8.dp))
                                Text("Faculty Leave Portal", style = MaterialTheme.typography.headlineSmall)
                            }
                            AssistChip(onClick = {}, label = { Text("Balance: $remainingAnnualPool days") })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("CASUAL", "MEDICAL", "EARNED", "OFFICIAL").forEach { type ->
                                FilterChip(
                                    selected = leaveType == type,
                                    onClick = { leaveType = type },
                                    label = { Text(type.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(fromDate, { fromDate = it }, label = { Text("From Date") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(toDate, { toDate = it }, label = { Text("To Date") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                daysCount,
                                { if (it.all(Char::isDigit)) daysCount = it },
                                label = { Text("Days") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.width(76.dp)
                            )
                        }
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason for Leave") },
                            modifier = Modifier.fillMaxWidth().testTag("leave_reason_input")
                        )
                        Button(
                            onClick = {
                                onSubmitLeave(
                                    profile?.displayName ?: "Faculty",
                                    profile?.subject ?: "General",
                                    leaveType,
                                    fromDate,
                                    toDate,
                                    daysCount.toLongOrNull()?.coerceIn(1L, 180L) ?: 1L,
                                    reason
                                )
                                reason = ""
                            },
                            enabled = reason.trim().length >= 3,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_leave_button")
                        ) {
                            Text("Submit Leave Request to Principal")
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("My Leave Status & History (${leaves.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        items(leaves, key = { it.id }) { leave ->
            val bg = when (leave.statusEnum()) {
                LeaveStatus.APPROVED -> EmeraldContainer
                LeaveStatus.REJECTED -> CrimsonContainer
                LeaveStatus.PENDING -> AmberContainer
            }
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${leave.leaveType} • ${leave.daysCount} day(s)", style = MaterialTheme.typography.titleSmall)
                            Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                                Text(leave.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text("${leave.fromDate} to ${leave.toDate}", style = MaterialTheme.typography.bodySmall)
                        Text(leave.reason, style = MaterialTheme.typography.bodyMedium)
                        leave.reviewNote?.let {
                            Text("Principal Note: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
