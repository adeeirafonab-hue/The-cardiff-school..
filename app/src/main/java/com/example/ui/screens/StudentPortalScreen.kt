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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Map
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicSchedule
import com.example.data.model.ExamMark
import com.example.data.model.HomeworkItem
import com.example.data.model.SchoolConfig
import com.example.data.model.StudentAttendance
import com.example.data.model.UserProfile
import com.example.ui.components.ModulePausedCard
import com.example.ui.state.UiState
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold

@Composable
fun StudentReportCardTab(
    profile: UserProfile?,
    config: SchoolConfig = SchoolConfig(),
    marksState: UiState<List<ExamMark>>,
    attendanceState: UiState<List<StudentAttendance>>
) {
    if (!config.examResultsEnabled) {
        ModulePausedCard(
            moduleTitle = "Exam Results & Report Cards",
            message = "Digital report cards are temporarily paused by the Principal until official result publication.",
            contactEmail = config.contactEmail
        )
        return
    }
    val marks = (marksState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()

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
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Badge, null, tint = RoyalGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Student Digital Report Card",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Text(
                            text = "${profile?.displayName.orEmpty()} • Enrollment ID: ${profile?.linkedEnrollmentId ?: "Not Linked"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGold
                        )
                        val presentCount = attendance.count { it.present }
                        Text(
                            text = "Recorded Attendance: $presentCount / ${attendance.size} days present",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        if (marks.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No exam marks published for your Enrollment ID yet. Subject-wise scores uploaded by teachers appear here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        items(marks, key = { it.id }) { mark ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("report_card_mark_${mark.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Grade, null, tint = RoyalGold)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(mark.subject, style = MaterialTheme.typography.titleMedium)
                                Text("${mark.examName} • ${mark.className}", style = MaterialTheme.typography.bodySmall)
                                mark.remarks?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Surface(color = EmeraldContainer, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "${mark.marksObtained}/${mark.maxMarks} (${mark.grade})",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldVerified,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (attendance.isNotEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Text("Recent Attendance Log", style = MaterialTheme.typography.titleLarge)
                }
            }
            items(attendance, key = { it.id }) { att ->
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null, tint = if (att.present) EmeraldVerified else MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text("${att.dateKey} • ${att.className}", style = MaterialTheme.typography.bodyMedium)
                            }
                            AssistChip(onClick = {}, label = { Text(if (att.present) "Present" else "Absent") })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentTimetableAndRoadmapTab(
    schedulesState: UiState<List<AcademicSchedule>>
) {
    val schedules = (schedulesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = "Class Timetable, Past History & Syllabus Roadmap",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        if (schedules.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Timetables and syllabus roadmaps will appear here once published by the Principal.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        items(schedules, key = { it.id }) { sched ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sched.className, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            AssistChip(onClick = {}, label = { Text("Next: ${sched.nextClass}") })
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.CalendarMonth, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Daily Timetable", style = MaterialTheme.typography.labelMedium)
                                Text(sched.timetableSummary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.HistoryEdu, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Past Academic History (${sched.pastClass})", style = MaterialTheme.typography.labelMedium)
                                Text(sched.pastSubjects, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Map, null, tint = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Upcoming Syllabus Roadmap", style = MaterialTheme.typography.labelMedium)
                                Text(sched.upcomingSyllabus, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentHomeworkTab(
    homeworkState: UiState<List<HomeworkItem>>
) {
    val homework = (homeworkState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text("Daily Homework & Assignments", style = MaterialTheme.typography.headlineSmall)
            }
        }

        if (homework.isEmpty()) {
            item {
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No homework posted yet. Assignments published by teachers appear here immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        items(homework, key = { it.id }) { hw ->
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Assignment, null, tint = DeepNavy)
                                Spacer(Modifier.width(8.dp))
                                Text(hw.title, style = MaterialTheme.typography.titleMedium)
                            }
                            AssistChip(onClick = {}, label = { Text("${hw.className} • ${hw.subject}") })
                        }
                        Text(hw.description, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Due: ${hw.dueDate} • Assigned by ${hw.teacherName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
