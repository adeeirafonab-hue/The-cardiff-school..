package com.example.data.firebase

import com.example.data.model.AcademicSchedule
import com.example.data.model.AdmissionApplication
import com.example.data.model.ExamMark
import com.example.data.model.FacultyMember
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkItem
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolNotice
import com.example.data.model.StudentAttendance
import com.example.data.model.TeacherAttendance
import com.example.data.model.TeacherLeave
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow

/**
 * Common real-time cloud backend interface implemented by:
 * 1) CardiffRepository (Firebase Firestore + Google Sign-In)
 * 2) AppsScriptCloudRepository (Google Apps Script Web App + Google Sheets REST API)
 */
interface SchoolCloudRepository {
    val backendLabel: String

    fun observeMyProfile(uid: String): Flow<UserProfile?>
    fun observeAllUsers(uid: String): Flow<List<UserProfile>>
    fun observeSchoolConfig(uid: String): Flow<SchoolConfig>
    fun observeFaculty(uid: String): Flow<List<FacultyMember>>
    fun observeNotices(uid: String): Flow<List<SchoolNotice>>
    fun observeHomework(uid: String): Flow<List<HomeworkItem>>
    fun observeAcademicSchedules(uid: String): Flow<List<AcademicSchedule>>
    fun observeTeacherLeaves(uid: String, asPrincipal: Boolean): Flow<List<TeacherLeave>>
    fun observeTeacherAttendance(uid: String, asPrincipal: Boolean): Flow<List<TeacherAttendance>>
    fun observeStudentAttendance(uid: String, asPrincipal: Boolean, asTeacher: Boolean): Flow<List<StudentAttendance>>
    fun observeExamMarks(uid: String, asPrincipal: Boolean, asTeacher: Boolean): Flow<List<ExamMark>>
    fun observeFeeRecords(uid: String, asPrincipal: Boolean): Flow<List<FeeRecord>>
    fun observeAdmissions(uid: String, asPrincipal: Boolean): Flow<List<AdmissionApplication>>

    suspend fun triggerLiveSync(): Result<Unit> = Result.success(Unit)
    fun close() {}

    suspend fun registerUserProfile(
        displayName: String,
        email: String,
        role: UserRole,
        linkedEnrollmentId: String?,
        phone: String?,
        subject: String?,
        designation: String?
    ): Result<Unit>

    suspend fun updateEnrollmentLink(enrollmentId: String, phone: String?): Result<Unit>
    suspend fun lockTeacherFaceSignature(signature: String): Result<Unit>

    suspend fun recordTeacherAttendance(
        teacherName: String,
        dateKey: String,
        checkInTimeText: String,
        confidence: Double
    ): Result<Unit>

    suspend fun submitTeacherLeave(
        teacherName: String,
        subject: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        daysCount: Long,
        reason: String
    ): Result<Unit>

    suspend fun markStudentAttendance(
        studentEnrollmentId: String,
        studentName: String,
        className: String,
        dateKey: String,
        present: Boolean,
        remarks: String?,
        linkedMemberUid: String?
    ): Result<Unit>

    suspend fun uploadExamMark(
        studentEnrollmentId: String,
        studentName: String,
        className: String,
        subject: String,
        examName: String,
        marksObtained: Long,
        maxMarks: Long,
        grade: String,
        remarks: String?,
        linkedMemberUid: String?
    ): Result<Unit>

    suspend fun postHomework(
        teacherName: String,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String
    ): Result<Unit>

    suspend fun postNotice(
        authorName: String,
        authorRole: String,
        title: String,
        body: String,
        category: String,
        targetRole: String
    ): Result<Unit>

    suspend fun submitAdmissionApplication(
        studentName: String,
        parentName: String,
        phone: String,
        email: String,
        applyingForClass: String,
        previousSchool: String,
        address: String,
        dob: String
    ): Result<Unit>

    suspend fun createOrGetMyFeeRecord(
        enrollmentId: String,
        studentName: String,
        className: String,
        config: SchoolConfig
    ): Result<Unit>

    suspend fun recordFeePayment(feeRecord: FeeRecord, paymentAmount: Long): Result<Boolean>
    suspend fun approveOrRejectTeacher(teacherUser: UserProfile, approve: Boolean): Result<Unit>
    suspend fun setUserBlocked(user: UserProfile, blocked: Boolean): Result<Unit>
    suspend fun reviewTeacherLeave(leave: TeacherLeave, approve: Boolean, reviewNote: String): Result<Unit>
    suspend fun reviewAdmission(admission: AdmissionApplication, newStatus: String): Result<Unit>

    suspend fun publishLiveSchoolConfig(
        bannerTitle: String,
        bannerMessage: String,
        bannerActive: Boolean,
        latestAppVersionCode: Long,
        latestAppVersionName: String,
        updateNotes: String,
        forceUpdateBanner: Boolean,
        tuitionFeePerTerm: Long,
        transportFeePerTerm: Long,
        annualCharges: Long
    ): Result<Unit>

    suspend fun seedOfficialSchoolData(): Result<Unit>
}
