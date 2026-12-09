package com.example.data.cloud

import android.util.Log
import com.example.data.firebase.SchoolCloudRepository
import com.example.data.model.AcademicSchedule
import com.example.data.model.AdmissionApplication
import com.example.data.model.ApprovalStatus
import com.example.data.model.ExamMark
import com.example.data.model.FacultyMember
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkItem
import com.example.data.model.LeaveStatus
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.SchoolNotice
import com.example.data.model.StudentAttendance
import com.example.data.model.TeacherAttendance
import com.example.data.model.TeacherLeave
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class CloudDatabaseSnapshot(
    val users: List<UserProfile> = emptyList(),
    val schoolConfig: SchoolConfig = SchoolConfig(),
    val faculty: List<FacultyMember> = emptyList(),
    val notices: List<SchoolNotice> = emptyList(),
    val homework: List<HomeworkItem> = emptyList(),
    val schedules: List<AcademicSchedule> = emptyList(),
    val teacherLeaves: List<TeacherLeave> = emptyList(),
    val teacherAttendance: List<TeacherAttendance> = emptyList(),
    val studentAttendance: List<StudentAttendance> = emptyList(),
    val examMarks: List<ExamMark> = emptyList(),
    val feeRecords: List<FeeRecord> = emptyList(),
    val admissions: List<AdmissionApplication> = emptyList(),
    val loadedOnce: Boolean = false
)

/**
 * Real-time online repository backed by a Google Apps Script Web App + Google Sheets database.
 * Supports instant writes via HTTPS POST and live multi-device polling sync without reinstalling the APK.
 */
class AppsScriptCloudRepository(
    private val webAppUrlProvider: () -> String,
    private val currentUid: String,
    private val currentEmail: String
) : SchoolCloudRepository {

    override val backendLabel: String = "Google Sheets Cloud"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val snapshot = MutableStateFlow(CloudDatabaseSnapshot())

    init {
        // Real-time background sync loop (every 10 seconds) so Principal/Teacher/Parent/Student
        // changes propagate across devices automatically without reinstalling the APK.
        syncScope.launch {
            while (isActive) {
                if (isValidAppsScriptUrl(webAppUrlProvider())) {
                    runCatching { fetchFullSnapshot() }
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    override suspend fun triggerLiveSync(): Result<Unit> = fetchFullSnapshot()

    override fun close() {
        syncScope.cancel()
    }

    private suspend fun fetchFullSnapshot(): Result<Unit> = withContext(Dispatchers.IO) {
        val baseUrl = webAppUrlProvider().trim()
        if (!isValidAppsScriptUrl(baseUrl)) {
            return@withContext Result.failure(
                IllegalStateException("Enter your Google Apps Script Web App URL in Cloud Settings to enable live Google Sheets sync.")
            )
        }
        try {
            val separator = if (baseUrl.contains("?")) "&" else "?"
            val queryUrl = "${baseUrl}${separator}action=sync&schoolId=${URLEncoder.encode(SchoolConstants.SCHOOL_ID, "UTF-8")}&uid=${URLEncoder.encode(currentUid, "UTF-8")}"
            val raw = executeHttpRequest(queryUrl, method = "GET", jsonBody = null)
            val root = JSONObject(raw)
            if (!root.optBoolean("ok", true)) {
                return@withContext Result.failure(
                    IllegalStateException(root.optString("error", "Cloud sync returned an error"))
                )
            }
            val parsed = parseSnapshot(root)
            snapshot.value = parsed
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Apps Script sync error", e)
            Result.failure(e)
        }
    }

    private suspend fun postMutation(action: String, payload: JSONObject): Result<JSONObject> =
        withContext(Dispatchers.IO) {
            val baseUrl = webAppUrlProvider().trim()
            if (!isValidAppsScriptUrl(baseUrl)) {
                return@withContext Result.failure(
                    IllegalStateException("Configure your Google Apps Script Web App URL in Cloud Settings first.")
                )
            }
            try {
                payload.put("action", action)
                payload.put("schoolId", SchoolConstants.SCHOOL_ID)
                payload.put("actorUid", currentUid)
                payload.put("actorEmail", currentEmail)
                val raw = executeHttpRequest(baseUrl, method = "POST", jsonBody = payload.toString())
                val resp = JSONObject(raw)
                if (!resp.optBoolean("ok", false)) {
                    return@withContext Result.failure(
                        IllegalStateException(resp.optString("error", "Cloud action '$action' failed"))
                    )
                }
                // Immediately refresh snapshot so all UI portals update live
                fetchFullSnapshot()
                Result.success(resp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Apps Script mutation '$action' failed", e)
                Result.failure(e)
            }
        }

    override fun observeMyProfile(uid: String): Flow<UserProfile?> =
        snapshot.map { state ->
            state.users.firstOrNull {
                it.userId == uid || (currentEmail.isNotBlank() && it.email.equals(currentEmail, ignoreCase = true))
            }
        }

    override fun observeAllUsers(uid: String): Flow<List<UserProfile>> =
        snapshot.map { it.users }

    override fun observeSchoolConfig(uid: String): Flow<SchoolConfig> =
        snapshot.map { it.schoolConfig }

    override fun observeFaculty(uid: String): Flow<List<FacultyMember>> =
        snapshot.map { it.faculty }

    override fun observeNotices(uid: String): Flow<List<SchoolNotice>> =
        snapshot.map { it.notices }

    override fun observeHomework(uid: String): Flow<List<HomeworkItem>> =
        snapshot.map { it.homework }

    override fun observeAcademicSchedules(uid: String): Flow<List<AcademicSchedule>> =
        snapshot.map { it.schedules }

    override fun observeTeacherLeaves(uid: String, asPrincipal: Boolean): Flow<List<TeacherLeave>> =
        snapshot.map { state ->
            if (asPrincipal) state.teacherLeaves
            else state.teacherLeaves.filter { it.teacherUid == uid }
        }

    override fun observeTeacherAttendance(uid: String, asPrincipal: Boolean): Flow<List<TeacherAttendance>> =
        snapshot.map { state ->
            if (asPrincipal) state.teacherAttendance
            else state.teacherAttendance.filter { it.teacherUid == uid }
        }

    override fun observeStudentAttendance(
        uid: String,
        asPrincipal: Boolean,
        asTeacher: Boolean
    ): Flow<List<StudentAttendance>> =
        snapshot.map { state ->
            when {
                asPrincipal -> state.studentAttendance
                asTeacher -> state.studentAttendance.filter { it.teacherUid == uid }
                else -> {
                    val myEnrollment = state.users.firstOrNull { it.userId == uid }?.linkedEnrollmentId
                    state.studentAttendance.filter {
                        uid in it.memberUids || (!myEnrollment.isNullOrBlank() && it.studentEnrollmentId.equals(myEnrollment, ignoreCase = true))
                    }
                }
            }
        }

    override fun observeExamMarks(
        uid: String,
        asPrincipal: Boolean,
        asTeacher: Boolean
    ): Flow<List<ExamMark>> =
        snapshot.map { state ->
            when {
                asPrincipal -> state.examMarks
                asTeacher -> state.examMarks.filter { it.teacherUid == uid }
                else -> {
                    val myEnrollment = state.users.firstOrNull { it.userId == uid }?.linkedEnrollmentId
                    state.examMarks.filter {
                        uid in it.memberUids || (!myEnrollment.isNullOrBlank() && it.studentEnrollmentId.equals(myEnrollment, ignoreCase = true))
                    }
                }
            }
        }

    override fun observeFeeRecords(uid: String, asPrincipal: Boolean): Flow<List<FeeRecord>> =
        snapshot.map { state ->
            if (asPrincipal) state.feeRecords
            else state.feeRecords.filter { it.parentUid == uid || uid in it.memberUids }
        }

    override fun observeAdmissions(uid: String, asPrincipal: Boolean): Flow<List<AdmissionApplication>> =
        snapshot.map { state ->
            if (asPrincipal) state.admissions
            else state.admissions.filter { it.parentUid == uid }
        }

    override suspend fun registerUserProfile(
        displayName: String,
        email: String,
        role: UserRole,
        linkedEnrollmentId: String?,
        phone: String?,
        subject: String?,
        designation: String?
    ): Result<Unit> {
        val safeApproval = if (role == UserRole.TEACHER) ApprovalStatus.PENDING else ApprovalStatus.ACTIVE
        val json = JSONObject().apply {
            put("userId", currentUid)
            put("displayName", displayName.trim().take(100))
            put("email", email.trim().take(120))
            put("role", role.name)
            put("approvalStatus", safeApproval.name)
            put("blocked", false)
            put("linkedEnrollmentId", linkedEnrollmentId?.trim().orEmpty().take(40))
            put("phone", phone?.trim().orEmpty().take(24))
            put("subject", subject?.trim().orEmpty().take(80))
            put("designation", designation?.trim().orEmpty().take(80))
            put("faceLocked", false)
            put("faceSignature", "")
        }
        return postMutation("registerUser", json).map { }
    }

    override suspend fun updateEnrollmentLink(enrollmentId: String, phone: String?): Result<Unit> {
        val json = JSONObject().apply {
            put("userId", currentUid)
            put("linkedEnrollmentId", enrollmentId.trim().take(40))
            put("phone", phone?.trim().orEmpty().take(24))
        }
        return postMutation("updateEnrollmentLink", json).map { }
    }

    override suspend fun lockTeacherFaceSignature(signature: String): Result<Unit> {
        val json = JSONObject().apply {
            put("userId", currentUid)
            put("faceLocked", true)
            put("faceSignature", signature.trim().take(500))
        }
        return postMutation("lockTeacherFace", json).map { }
    }

    override suspend fun recordTeacherAttendance(
        teacherName: String,
        dateKey: String,
        checkInTimeText: String,
        confidence: Double
    ): Result<Unit> {
        val safeId = "${currentUid}_${dateKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val json = JSONObject().apply {
            put("id", safeId)
            put("teacherUid", currentUid)
            put("teacherName", teacherName.trim().take(100))
            put("dateKey", dateKey.trim().take(20))
            put("checkInTimeText", checkInTimeText.trim().take(30))
            put("faceConfidence", confidence.coerceIn(0.0, 1.0))
            put("faceVerified", true)
            put("status", "PRESENT")
        }
        return postMutation("recordTeacherAttendance", json).map { }
    }

    override suspend fun submitTeacherLeave(
        teacherName: String,
        subject: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        daysCount: Long,
        reason: String
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("id", "lv_${UUID.randomUUID().toString().take(8)}")
            put("teacherUid", currentUid)
            put("teacherName", teacherName.trim().take(100))
            put("subject", subject.trim().ifEmpty { "Faculty" }.take(80))
            put("leaveType", leaveType)
            put("fromDate", fromDate.trim().take(30))
            put("toDate", toDate.trim().take(30))
            put("daysCount", daysCount)
            put("reason", reason.trim().take(500))
            put("status", LeaveStatus.PENDING.name)
        }
        return postMutation("submitLeave", json).map { }
    }

    override suspend fun markStudentAttendance(
        studentEnrollmentId: String,
        studentName: String,
        className: String,
        dateKey: String,
        present: Boolean,
        remarks: String?,
        linkedMemberUid: String?
    ): Result<Unit> {
        val members = JSONArray().apply {
            put(currentUid)
            linkedMemberUid?.takeIf { it.isNotBlank() && it != currentUid }?.let { put(it) }
        }
        val json = JSONObject().apply {
            put("id", "satt_${UUID.randomUUID().toString().take(8)}")
            put("teacherUid", currentUid)
            put("memberUids", members)
            put("studentEnrollmentId", studentEnrollmentId.trim().take(40))
            put("studentName", studentName.trim().take(100))
            put("className", className.trim().take(40))
            put("dateKey", dateKey.trim().take(20))
            put("present", present)
            put("remarks", remarks?.trim().orEmpty().take(200))
        }
        return postMutation("markStudentAttendance", json).map { }
    }

    override suspend fun uploadExamMark(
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
    ): Result<Unit> {
        val members = JSONArray().apply {
            put(currentUid)
            linkedMemberUid?.takeIf { it.isNotBlank() && it != currentUid }?.let { put(it) }
        }
        val json = JSONObject().apply {
            put("id", "mk_${UUID.randomUUID().toString().take(8)}")
            put("teacherUid", currentUid)
            put("memberUids", members)
            put("studentEnrollmentId", studentEnrollmentId.trim().take(40))
            put("studentName", studentName.trim().take(100))
            put("className", className.trim().take(40))
            put("subject", subject.trim().take(80))
            put("examName", examName.trim().take(80))
            put("marksObtained", marksObtained)
            put("maxMarks", maxMarks)
            put("grade", grade.trim().take(16))
            put("remarks", remarks?.trim().orEmpty().take(200))
        }
        return postMutation("uploadExamMark", json).map { }
    }

    override suspend fun postHomework(
        teacherName: String,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("id", "hw_${UUID.randomUUID().toString().take(8)}")
            put("teacherUid", currentUid)
            put("teacherName", teacherName.trim().take(100))
            put("className", className.trim().take(40))
            put("subject", subject.trim().take(80))
            put("title", title.trim().take(140))
            put("description", description.trim().take(800))
            put("dueDate", dueDate.trim().take(30))
        }
        return postMutation("postHomework", json).map { }
    }

    override suspend fun postNotice(
        authorName: String,
        authorRole: String,
        title: String,
        body: String,
        category: String,
        targetRole: String
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("id", "nt_${UUID.randomUUID().toString().take(8)}")
            put("authorId", currentUid)
            put("authorName", authorName.trim().take(100))
            put("authorRole", authorRole.trim().take(30))
            put("title", title.trim().take(140))
            put("body", body.trim().take(1200))
            put("category", category)
            put("targetRole", targetRole)
        }
        return postMutation("postNotice", json).map { }
    }

    override suspend fun submitAdmissionApplication(
        studentName: String,
        parentName: String,
        phone: String,
        email: String,
        applyingForClass: String,
        previousSchool: String,
        address: String,
        dob: String
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("id", "adm_${UUID.randomUUID().toString().take(8)}")
            put("parentUid", currentUid)
            put("studentName", studentName.trim().take(100))
            put("parentName", parentName.trim().take(100))
            put("phone", phone.trim().take(24))
            put("email", email.trim().take(120))
            put("applyingForClass", applyingForClass.trim().take(40))
            put("previousSchool", previousSchool.trim().take(120))
            put("address", address.trim().take(240))
            put("dob", dob.trim().take(30))
            put("status", "SUBMITTED")
        }
        return postMutation("submitAdmission", json).map { }
    }

    override suspend fun createOrGetMyFeeRecord(
        enrollmentId: String,
        studentName: String,
        className: String,
        config: SchoolConfig
    ): Result<Unit> {
        val totalFee = config.tuitionFeePerTerm + config.transportFeePerTerm + config.annualCharges
        val json = JSONObject().apply {
            put("id", "fee_${UUID.randomUUID().toString().take(8)}")
            put("parentUid", currentUid)
            put("memberUids", JSONArray().put(currentUid))
            put("studentEnrollmentId", enrollmentId.trim().take(40))
            put("studentName", studentName.trim().take(100))
            put("className", className.trim().take(40))
            put("termLabel", "2026-27 Academic Term")
            put("totalFee", totalFee)
            put("paidAmount", 0L)
            put("pendingBalance", totalFee)
            put("lastPaymentAmount", 0L)
            put("feeAlertTriggered", totalFee >= SchoolConstants.FEE_ALERT_THRESHOLD_INR)
        }
        return postMutation("createFeeRecord", json).map { }
    }

    override suspend fun recordFeePayment(feeRecord: FeeRecord, paymentAmount: Long): Result<Boolean> {
        val newPaid = feeRecord.paidAmount + paymentAmount
        val newPending = (feeRecord.totalFee - newPaid).coerceAtLeast(0L)
        val alertTriggered = paymentAmount >= SchoolConstants.FEE_ALERT_THRESHOLD_INR ||
            newPending >= SchoolConstants.FEE_ALERT_THRESHOLD_INR
        val json = JSONObject().apply {
            put("id", feeRecord.id)
            put("paidAmount", newPaid)
            put("pendingBalance", newPending)
            put("lastPaymentAmount", paymentAmount)
            put("feeAlertTriggered", alertTriggered)
        }
        return postMutation("recordFeePayment", json).map { alertTriggered }
    }

    override suspend fun approveOrRejectTeacher(teacherUser: UserProfile, approve: Boolean): Result<Unit> {
        val json = JSONObject().apply {
            put("userId", teacherUser.userId)
            put("displayName", teacherUser.displayName)
            put("subject", teacherUser.subject.orEmpty())
            put("designation", teacherUser.designation.orEmpty())
            put("approve", approve)
        }
        return postMutation("approveOrRejectTeacher", json).map { }
    }

    override suspend fun setUserBlocked(user: UserProfile, blocked: Boolean): Result<Unit> {
        val json = JSONObject().apply {
            put("userId", user.userId)
            put("blocked", blocked)
        }
        return postMutation("setUserBlocked", json).map { }
    }

    override suspend fun reviewTeacherLeave(
        leave: TeacherLeave,
        approve: Boolean,
        reviewNote: String
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("id", leave.id)
            put("teacherName", leave.teacherName)
            put("subject", leave.subject)
            put("leaveType", leave.leaveType)
            put("fromDate", leave.fromDate)
            put("toDate", leave.toDate)
            put("approve", approve)
            put("reviewedBy", SchoolConstants.PRINCIPAL_NAME)
            put("reviewNote", reviewNote.trim().take(300))
        }
        return postMutation("reviewLeave", json).map { }
    }

    override suspend fun reviewAdmission(admission: AdmissionApplication, newStatus: String): Result<Unit> {
        val json = JSONObject().apply {
            put("id", admission.id)
            put("status", newStatus)
        }
        return postMutation("reviewAdmission", json).map { }
    }

    override suspend fun publishLiveSchoolConfig(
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
    ): Result<Unit> {
        val json = JSONObject().apply {
            put("bannerTitle", bannerTitle.trim().ifEmpty { "School Update" }.take(120))
            put("bannerMessage", bannerMessage.trim().ifEmpty { "Live update from Principal office." }.take(600))
            put("bannerActive", bannerActive)
            put("latestAppVersionCode", latestAppVersionCode.coerceIn(1L, 9999L))
            put("latestAppVersionName", latestAppVersionName.trim().ifEmpty { SchoolConstants.APP_VERSION }.take(32))
            put("updateNotes", updateNotes.trim().ifEmpty { "Performance & academic portal improvements." }.take(600))
            put("forceUpdateBanner", forceUpdateBanner)
            put("tuitionFeePerTerm", tuitionFeePerTerm.coerceIn(0L, 500000L))
            put("transportFeePerTerm", transportFeePerTerm.coerceIn(0L, 500000L))
            put("annualCharges", annualCharges.coerceIn(0L, 500000L))
            put("updatedBy", SchoolConstants.PRINCIPAL_NAME)
        }
        return postMutation("publishLiveConfig", json).map { }
    }

    override suspend fun seedOfficialSchoolData(): Result<Unit> {
        val json = JSONObject().apply {
            put("principalName", SchoolConstants.PRINCIPAL_NAME)
            put("currentAppVersionCode", SchoolConstants.CURRENT_APP_VERSION_CODE)
            put("currentAppVersionName", SchoolConstants.APP_VERSION)
        }
        return postMutation("seedOfficialSchoolData", json).map { }
    }

    private fun parseSnapshot(root: JSONObject): CloudDatabaseSnapshot {
        val users = root.optJSONArray("users").toList { obj ->
            UserProfile(
                userId = obj.optString("userId"),
                displayName = obj.optString("displayName"),
                email = obj.optString("email"),
                role = obj.optString("role", UserRole.PARENT.name),
                approvalStatus = obj.optString("approvalStatus", ApprovalStatus.ACTIVE.name),
                blocked = obj.optBoolean("blocked", false),
                linkedEnrollmentId = obj.optString("linkedEnrollmentId").ifBlank { null },
                phone = obj.optString("phone").ifBlank { null },
                subject = obj.optString("subject").ifBlank { null },
                designation = obj.optString("designation").ifBlank { null },
                faceLocked = obj.optBoolean("faceLocked", false),
                faceSignature = obj.optString("faceSignature").ifBlank { null }
            )
        }

        val cfgObj = root.optJSONObject("schoolConfig")
        val config = if (cfgObj != null) {
            SchoolConfig(
                id = "live_settings",
                schoolId = cfgObj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                bannerTitle = cfgObj.optString("bannerTitle", "Welcome to The Cardiff School"),
                bannerMessage = cfgObj.optString("bannerMessage", SchoolConstants.CORE_MISSION),
                bannerActive = cfgObj.optBoolean("bannerActive", true),
                latestAppVersionCode = cfgObj.optLong("latestAppVersionCode", SchoolConstants.CURRENT_APP_VERSION_CODE),
                latestAppVersionName = cfgObj.optString("latestAppVersionName", SchoolConstants.APP_VERSION),
                updateNotes = cfgObj.optString("updateNotes", "Connected live via Google Sheets backend."),
                forceUpdateBanner = cfgObj.optBoolean("forceUpdateBanner", false),
                tuitionFeePerTerm = cfgObj.optLong("tuitionFeePerTerm", 6500L),
                transportFeePerTerm = cfgObj.optLong("transportFeePerTerm", 2400L),
                annualCharges = cfgObj.optLong("annualCharges", 3500L),
                updatedBy = cfgObj.optString("updatedBy", SchoolConstants.PRINCIPAL_NAME)
            )
        } else {
            SchoolConfig()
        }

        val faculty = root.optJSONArray("faculty").toList { obj ->
            FacultyMember(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                ownerId = obj.optString("ownerId"),
                name = obj.optString("name"),
                designation = obj.optString("designation"),
                subject = obj.optString("subject"),
                qualification = obj.optString("qualification"),
                experienceYears = obj.optLong("experienceYears", 3L),
                onLeaveToday = obj.optBoolean("onLeaveToday", false)
            )
        }

        val notices = root.optJSONArray("notices").toList { obj ->
            SchoolNotice(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                authorId = obj.optString("authorId"),
                authorName = obj.optString("authorName"),
                authorRole = obj.optString("authorRole"),
                title = obj.optString("title"),
                body = obj.optString("body"),
                category = obj.optString("category", "GENERAL"),
                targetRole = obj.optString("targetRole", "ALL")
            )
        }

        val homework = root.optJSONArray("homework").toList { obj ->
            HomeworkItem(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                teacherUid = obj.optString("teacherUid"),
                teacherName = obj.optString("teacherName"),
                className = obj.optString("className"),
                subject = obj.optString("subject"),
                title = obj.optString("title"),
                description = obj.optString("description"),
                dueDate = obj.optString("dueDate")
            )
        }

        val schedules = root.optJSONArray("academicSchedules").toList { obj ->
            AcademicSchedule(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                authorUid = obj.optString("authorUid"),
                className = obj.optString("className"),
                pastClass = obj.optString("pastClass"),
                nextClass = obj.optString("nextClass"),
                pastSubjects = obj.optString("pastSubjects"),
                currentSubjects = obj.optString("currentSubjects"),
                upcomingSyllabus = obj.optString("upcomingSyllabus"),
                timetableSummary = obj.optString("timetableSummary")
            )
        }

        val leaves = root.optJSONArray("teacherLeaves").toList { obj ->
            TeacherLeave(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                teacherUid = obj.optString("teacherUid"),
                teacherName = obj.optString("teacherName"),
                subject = obj.optString("subject"),
                leaveType = obj.optString("leaveType", "CASUAL"),
                fromDate = obj.optString("fromDate"),
                toDate = obj.optString("toDate"),
                daysCount = obj.optLong("daysCount", 1L),
                reason = obj.optString("reason"),
                status = obj.optString("status", LeaveStatus.PENDING.name),
                reviewedBy = obj.optString("reviewedBy").ifBlank { null },
                reviewNote = obj.optString("reviewNote").ifBlank { null }
            )
        }

        val tAtt = root.optJSONArray("teacherAttendance").toList { obj ->
            TeacherAttendance(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                teacherUid = obj.optString("teacherUid"),
                teacherName = obj.optString("teacherName"),
                dateKey = obj.optString("dateKey"),
                checkInTimeText = obj.optString("checkInTimeText"),
                faceConfidence = obj.optDouble("faceConfidence", 0.95),
                faceVerified = obj.optBoolean("faceVerified", true),
                status = obj.optString("status", "PRESENT")
            )
        }

        val sAtt = root.optJSONArray("studentAttendance").toList { obj ->
            StudentAttendance(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                teacherUid = obj.optString("teacherUid"),
                memberUids = parseStringList(obj.opt("memberUids")),
                studentEnrollmentId = obj.optString("studentEnrollmentId"),
                studentName = obj.optString("studentName"),
                className = obj.optString("className"),
                dateKey = obj.optString("dateKey"),
                present = obj.optBoolean("present", true),
                remarks = obj.optString("remarks").ifBlank { null }
            )
        }

        val marks = root.optJSONArray("examMarks").toList { obj ->
            ExamMark(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                teacherUid = obj.optString("teacherUid"),
                memberUids = parseStringList(obj.opt("memberUids")),
                studentEnrollmentId = obj.optString("studentEnrollmentId"),
                studentName = obj.optString("studentName"),
                className = obj.optString("className"),
                subject = obj.optString("subject"),
                examName = obj.optString("examName"),
                marksObtained = obj.optLong("marksObtained", 0L),
                maxMarks = obj.optLong("maxMarks", 100L),
                grade = obj.optString("grade", "A"),
                remarks = obj.optString("remarks").ifBlank { null }
            )
        }

        val fees = root.optJSONArray("feeRecords").toList { obj ->
            FeeRecord(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                parentUid = obj.optString("parentUid"),
                memberUids = parseStringList(obj.opt("memberUids")),
                studentEnrollmentId = obj.optString("studentEnrollmentId"),
                studentName = obj.optString("studentName"),
                className = obj.optString("className"),
                termLabel = obj.optString("termLabel"),
                totalFee = obj.optLong("totalFee", 0L),
                paidAmount = obj.optLong("paidAmount", 0L),
                pendingBalance = obj.optLong("pendingBalance", 0L),
                lastPaymentAmount = obj.optLong("lastPaymentAmount", 0L),
                feeAlertTriggered = obj.optBoolean("feeAlertTriggered", false)
            )
        }

        val admissions = root.optJSONArray("admissions").toList { obj ->
            AdmissionApplication(
                id = obj.optString("id"),
                schoolId = obj.optString("schoolId", SchoolConstants.SCHOOL_ID),
                parentUid = obj.optString("parentUid"),
                studentName = obj.optString("studentName"),
                parentName = obj.optString("parentName"),
                phone = obj.optString("phone"),
                email = obj.optString("email"),
                applyingForClass = obj.optString("applyingForClass"),
                previousSchool = obj.optString("previousSchool"),
                address = obj.optString("address"),
                dob = obj.optString("dob"),
                status = obj.optString("status", "SUBMITTED")
            )
        }

        return CloudDatabaseSnapshot(
            users = users,
            schoolConfig = config,
            faculty = faculty,
            notices = notices,
            homework = homework,
            schedules = schedules,
            teacherLeaves = leaves,
            teacherAttendance = tAtt,
            studentAttendance = sAtt,
            examMarks = marks,
            feeRecords = fees,
            admissions = admissions,
            loadedOnce = true
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val obj = optJSONObject(i) ?: continue
                add(mapper(obj))
            }
        }
    }

    private fun parseStringList(raw: Any?): List<String> = when (raw) {
        is JSONArray -> buildList {
            for (i in 0 until raw.length()) {
                raw.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
        is String -> raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        else -> emptyList()
    }

    companion object {
        private const val TAG = "AppsScriptCloudRepo"
        private const val POLL_INTERVAL_MS = 10_000L

        fun isValidAppsScriptUrl(url: String): Boolean {
            val trimmed = url.trim()
            return trimmed.startsWith("https://script.google.com/", ignoreCase = true) ||
                trimmed.startsWith("https://script.googleusercontent.com/", ignoreCase = true)
        }

        suspend fun testConnection(webAppUrl: String): Result<String> = withContext(Dispatchers.IO) {
            val trimmed = webAppUrl.trim()
            if (!isValidAppsScriptUrl(trimmed)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Paste a valid Google Apps Script Web App URL starting with https://script.google.com/macros/s/...")
                )
            }
            try {
                val sep = if (trimmed.contains("?")) "&" else "?"
                val raw = executeHttpRequest("${trimmed}${sep}action=ping", method = "GET", jsonBody = null)
                val obj = JSONObject(raw)
                if (obj.optBoolean("ok", false)) {
                    Result.success(obj.optString("message", "Connected to The Cardiff School Google Sheets Cloud"))
                } else {
                    Result.failure(IllegalStateException(obj.optString("error", "Web App responded without ok=true")))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        /**
         * Executes HTTPS GET/POST against Google Apps Script Web Apps, properly handling
         * Google's 302 redirect from script.google.com to script.googleusercontent.com.
         */
        private fun executeHttpRequest(urlString: String, method: String, jsonBody: String?): String {
            var currentUrl = urlString
            var currentMethod = method
            var redirects = 0
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = currentMethod
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "TheCardiffSchool-Android/${SchoolConstants.APP_VERSION}")
                    if (currentMethod == "POST" && jsonBody != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                }
                try {
                    if (currentMethod == "POST" && jsonBody != null) {
                        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(jsonBody)
                            writer.flush()
                        }
                    }
                    val status = conn.responseCode
                    if (status in listOf(301, 302, 303, 307, 308)) {
                        val location = conn.getHeaderField("Location")
                            ?: throw IllegalStateException("Redirect location missing from Apps Script response")
                        currentUrl = location
                        // Google Apps Script executes doPost and redirects to GET for the JSON payload
                        currentMethod = "GET"
                        redirects++
                        continue
                    }
                    val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.let { s ->
                        BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
                    }.orEmpty()
                    if (status !in 200..299) {
                        throw IllegalStateException("Cloud server HTTP $status: ${body.take(160)}")
                    }
                    return body
                } finally {
                    conn.disconnect()
                }
            }
            throw IllegalStateException("Too many redirects from Google Apps Script Web App")
        }
    }
}
