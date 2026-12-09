package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    PARENT,
    STUDENT,
    TEACHER,
    PRINCIPAL;

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PARENT
    }
}

enum class ApprovalStatus {
    ACTIVE,
    PENDING,
    REJECTED;

    companion object {
        fun safeValueOf(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class LeaveStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun safeValueOf(raw: String?): LeaveStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.PARENT.name,
    val approvalStatus: String = ApprovalStatus.ACTIVE.name,
    val blocked: Boolean = false,
    val linkedEnrollmentId: String? = null,
    val phone: String? = null,
    val subject: String? = null,
    val designation: String? = null,
    val faceLocked: Boolean = false,
    val faceSignature: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.safeValueOf(role)
    fun approvalEnum(): ApprovalStatus = ApprovalStatus.safeValueOf(approvalStatus)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName,
        "email" to email,
        "role" to role,
        "approvalStatus" to approvalStatus,
        "blocked" to blocked,
        "linkedEnrollmentId" to linkedEnrollmentId?.takeIf { it.isNotBlank() },
        "phone" to phone?.takeIf { it.isNotBlank() },
        "subject" to subject?.takeIf { it.isNotBlank() },
        "designation" to designation?.takeIf { it.isNotBlank() },
        "faceLocked" to faceLocked,
        "faceSignature" to faceSignature?.takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class SchoolConfig(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val bannerTitle: String = "Welcome to The Cardiff School",
    val bannerMessage: String = "Admissions Open for 2026-27 Session • Gulshan Abad, Charar-i-Sharief",
    val bannerActive: Boolean = true,
    val latestAppVersionCode: Long = SchoolConstants.CURRENT_APP_VERSION_CODE,
    val latestAppVersionName: String = SchoolConstants.CURRENT_APP_VERSION_NAME,
    val updateNotes: String = "Current release is up to date.",
    val apkDownloadUrl: String = "",
    val forceUpdateBanner: Boolean = false,
    val tuitionFeePerTerm: Long = 6500L,
    val transportFeePerTerm: Long = 2400L,
    val annualCharges: Long = 3500L,
    val feeAlertThresholdInr: Long = SchoolConstants.FEE_ALERT_THRESHOLD_INR,
    val contactEmail: String = SchoolConstants.OFFICIAL_EMAIL,
    val academicCalendarNote: String = "Session 2026-27 • Term 1 Active",
    val admissionsOpen: Boolean = true,
    val feePortalEnabled: Boolean = true,
    val faceAttendanceEnabled: Boolean = true,
    val examResultsEnabled: Boolean = true,
    val updatedBy: String = SchoolConstants.PRINCIPAL_NAME,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FacultyMember(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val ownerId: String = "",
    val name: String = "",
    val designation: String = "",
    val subject: String = "",
    val qualification: String = "",
    val experienceYears: Long = 1L,
    val onLeaveToday: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "PRINCIPAL",
    val title: String = "",
    val body: String = "",
    val category: String = "GENERAL",
    val targetRole: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherLeave(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val teacherUid: String = "",
    val teacherName: String = "",
    val subject: String = "",
    val leaveType: String = "CASUAL",
    val fromDate: String = "",
    val toDate: String = "",
    val daysCount: Long = 1L,
    val reason: String = "",
    val status: String = LeaveStatus.PENDING.name,
    val reviewedBy: String? = null,
    val reviewNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): LeaveStatus = LeaveStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class TeacherAttendance(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val teacherUid: String = "",
    val teacherName: String = "",
    val dateKey: String = "",
    val checkInTimeText: String = "",
    val faceConfidence: Double = 1.0,
    val faceVerified: Boolean = true,
    val status: String = "PRESENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentAttendance(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val teacherUid: String = "",
    val memberUids: List<String> = emptyList(),
    val studentEnrollmentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val dateKey: String = "",
    val present: Boolean = true,
    val remarks: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamMark(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val teacherUid: String = "",
    val memberUids: List<String> = emptyList(),
    val studentEnrollmentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val subject: String = "",
    val examName: String = "",
    val marksObtained: Long = 0L,
    val maxMarks: Long = 100L,
    val grade: String = "A",
    val remarks: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeworkItem(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val teacherUid: String = "",
    val teacherName: String = "",
    val className: String = "",
    val subject: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val parentUid: String = "",
    val memberUids: List<String> = emptyList(),
    val studentEnrollmentId: String = "",
    val studentName: String = "",
    val className: String = "",
    val termLabel: String = "",
    val totalFee: Long = 0L,
    val paidAmount: Long = 0L,
    val pendingBalance: Long = 0L,
    val lastPaymentAmount: Long = 0L,
    val feeAlertTriggered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdmissionApplication(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val parentUid: String = "",
    val studentName: String = "",
    val parentName: String = "",
    val phone: String = "",
    val email: String = "",
    val applyingForClass: String = "",
    val previousSchool: String = "",
    val address: String = "",
    val dob: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AcademicSchedule(
    @DocumentId val id: String = "",
    val schoolId: String = SchoolConstants.SCHOOL_ID,
    val authorUid: String = "",
    val className: String = "",
    val nextClass: String = "",
    val pastClass: String = "",
    val pastSubjects: String = "",
    val currentSubjects: String = "",
    val upcomingSyllabus: String = "",
    val timetableSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
