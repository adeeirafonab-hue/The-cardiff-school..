package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CardiffRepository
import com.example.data.model.AcademicSchedule
import com.example.data.model.AdmissionApplication
import com.example.data.model.ApprovalStatus
import com.example.data.model.ExamMark
import com.example.data.model.FacultyMember
import com.example.data.model.FeeRecord
import com.example.data.model.HomeworkItem
import com.example.data.model.SchoolConfig
import com.example.data.model.SchoolConstants
import com.example.data.model.SchoolNotice
import com.example.data.model.StudentAttendance
import com.example.data.model.TeacherAttendance
import com.example.data.model.TeacherLeave
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: CardiffRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentDisplayName: String
) : ViewModel() {

    private val isBootstrappedPrincipal: Boolean =
        currentUserEmail.equals(SchoolConstants.DEVELOPER_ADMIN_EMAIL, ignoreCase = true) ||
            currentUserEmail.equals(SchoolConstants.DEFAULT_ADMIN_EMAIL, ignoreCase = true)

    private val _stealthAdminUnlocked = MutableStateFlow(false)
    val stealthAdminUnlocked: StateFlow<Boolean> = _stealthAdminUnlocked.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _feeAlertBanner = MutableStateFlow<String?>(null)
    val feeAlertBanner: StateFlow<String?> = _feeAlertBanner.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(tag: String, defaultValue: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = defaultValue
            )

    val myProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId)
            .toUiStateFlow("profile")

    val schoolConfig: StateFlow<UiState<SchoolConfig>> =
        repository.observeSchoolConfig(currentUserId)
            .toUiStateFlow("school_config")

    val facultyList: StateFlow<UiState<List<FacultyMember>>> =
        repository.observeFaculty(currentUserId)
            .toUiStateFlow("faculty")

    val notices: StateFlow<UiState<List<SchoolNotice>>> =
        repository.observeNotices(currentUserId)
            .toUiStateFlow("notices")

    val homeworkList: StateFlow<UiState<List<HomeworkItem>>> =
        repository.observeHomework(currentUserId)
            .toUiStateFlow("homework")

    val academicSchedules: StateFlow<UiState<List<AcademicSchedule>>> =
        repository.observeAcademicSchedules(currentUserId)
            .toUiStateFlow("academic_schedules")

    private val principalQueryGate: Flow<Boolean> =
        combine(myProfile, stealthAdminUnlocked) { profileState, unlocked ->
            val profileRole = (profileState as? UiState.Success)?.data?.roleEnum()
            isBootstrappedPrincipal && (unlocked || profileRole == UserRole.PRINCIPAL)
        }

    val allUsers: StateFlow<UiState<List<UserProfile>>> =
        principalQueryGate.flatMapLatest { asPrincipal ->
            if (asPrincipal) repository.observeAllUsers(currentUserId) else flowOf(emptyList())
        }.toUiStateFlow("all_users", UiState.Success(emptyList()))

    val teacherLeaves: StateFlow<UiState<List<TeacherLeave>>> =
        principalQueryGate.flatMapLatest { asPrincipal ->
            repository.observeTeacherLeaves(currentUserId, asPrincipal)
        }.toUiStateFlow("teacher_leaves")

    val teacherAttendance: StateFlow<UiState<List<TeacherAttendance>>> =
        principalQueryGate.flatMapLatest { asPrincipal ->
            repository.observeTeacherAttendance(currentUserId, asPrincipal)
        }.toUiStateFlow("teacher_attendance")

    val studentAttendance: StateFlow<UiState<List<StudentAttendance>>> =
        combine(myProfile, principalQueryGate) { profileState, asPrincipal ->
            val p = (profileState as? UiState.Success)?.data
            val asTeacher = p?.roleEnum() == UserRole.TEACHER && p.approvalEnum() == ApprovalStatus.ACTIVE
            asPrincipal to asTeacher
        }.flatMapLatest { (asPrincipal, asTeacher) ->
            repository.observeStudentAttendance(currentUserId, asPrincipal, asTeacher)
        }.toUiStateFlow("student_attendance")

    val examMarks: StateFlow<UiState<List<ExamMark>>> =
        combine(myProfile, principalQueryGate) { profileState, asPrincipal ->
            val p = (profileState as? UiState.Success)?.data
            val asTeacher = p?.roleEnum() == UserRole.TEACHER && p.approvalEnum() == ApprovalStatus.ACTIVE
            asPrincipal to asTeacher
        }.flatMapLatest { (asPrincipal, asTeacher) ->
            repository.observeExamMarks(currentUserId, asPrincipal, asTeacher)
        }.toUiStateFlow("exam_marks")

    val feeRecords: StateFlow<UiState<List<FeeRecord>>> =
        principalQueryGate.flatMapLatest { asPrincipal ->
            repository.observeFeeRecords(currentUserId, asPrincipal)
        }.toUiStateFlow("fee_records")

    val admissions: StateFlow<UiState<List<AdmissionApplication>>> =
        principalQueryGate.flatMapLatest { asPrincipal ->
            repository.observeAdmissions(currentUserId, asPrincipal)
        }.toUiStateFlow("admissions")

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun clearFeeAlertBanner() {
        _feeAlertBanner.value = null
    }

    fun canAccessStealthPrincipal(): Boolean = isBootstrappedPrincipal

    fun unlockStealthPrincipal(enteredEmail: String, enteredPin: String): Boolean {
        val emailValid = enteredEmail.trim().equals(SchoolConstants.DEFAULT_ADMIN_EMAIL, ignoreCase = true) ||
            enteredEmail.trim().equals(SchoolConstants.DEVELOPER_ADMIN_EMAIL, ignoreCase = true)
        val pinValid = enteredPin.trim() == SchoolConstants.PRINCIPAL_SECURITY_PIN
        return if (!isBootstrappedPrincipal) {
            _actionMessage.value = "Server verification denied: signed-in Google account ($currentUserEmail) does not hold Principal privileges."
            false
        } else if (!emailValid || !pinValid) {
            _actionMessage.value = "Invalid Admin Email or 6-digit Security PIN."
            false
        } else {
            _stealthAdminUnlocked.value = true
            _actionMessage.value = "Principal Super-Admin Portal unlocked."
            true
        }
    }

    fun lockStealthPrincipal() {
        _stealthAdminUnlocked.value = false
    }

    fun registerProfile(
        displayName: String,
        role: UserRole,
        linkedEnrollmentId: String?,
        phone: String?,
        subject: String?,
        designation: String?
    ) {
        viewModelScope.launch {
            val result = repository.registerUserProfile(
                displayName = displayName,
                email = currentUserEmail,
                role = role,
                linkedEnrollmentId = linkedEnrollmentId,
                phone = phone,
                subject = subject,
                designation = designation
            )
            _actionMessage.value = result.fold(
                onSuccess = {
                    if (role == UserRole.TEACHER) {
                        "Teacher registration submitted. Awaiting Principal approval."
                    } else {
                        "Welcome to The Cardiff School ${role.name.lowercase().replaceFirstChar { it.uppercase() }} Portal!"
                    }
                },
                onFailure = { it.localizedMessage ?: "Failed to save profile" }
            )
        }
    }

    fun linkEnrollmentId(enrollmentId: String, phone: String?) {
        viewModelScope.launch {
            val result = repository.updateEnrollmentLink(enrollmentId, phone)
            _actionMessage.value = result.fold(
                onSuccess = { "Enrollment ID $enrollmentId linked." },
                onFailure = { it.localizedMessage ?: "Failed to link Enrollment ID" }
            )
        }
    }

    fun lockTeacherFace(signature: String) {
        viewModelScope.launch {
            val result = repository.lockTeacherFaceSignature(signature)
            _actionMessage.value = result.fold(
                onSuccess = { "Reference biometric face locked to your faculty profile." },
                onFailure = { it.localizedMessage ?: "Failed to lock biometric face" }
            )
        }
    }

    fun markTeacherSelfAttendance(teacherName: String, dateKey: String, timeText: String, confidence: Double) {
        viewModelScope.launch {
            val result = repository.recordTeacherAttendance(teacherName, dateKey, timeText, confidence)
            _actionMessage.value = result.fold(
                onSuccess = { "Biometric check-in recorded for $dateKey (${(confidence * 100).toInt()}% match)." },
                onFailure = { it.localizedMessage ?: "Failed to record attendance" }
            )
        }
    }

    fun submitLeave(
        teacherName: String,
        subject: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        daysCount: Long,
        reason: String
    ) {
        viewModelScope.launch {
            val result = repository.submitTeacherLeave(teacherName, subject, leaveType, fromDate, toDate, daysCount, reason)
            _actionMessage.value = result.fold(
                onSuccess = { "Leave application submitted to Principal." },
                onFailure = { it.localizedMessage ?: "Failed to submit leave" }
            )
        }
    }

    fun markStudentAttendance(
        enrollmentId: String,
        studentName: String,
        className: String,
        dateKey: String,
        present: Boolean,
        remarks: String?
    ) {
        viewModelScope.launch {
            val result = repository.markStudentAttendance(enrollmentId, studentName, className, dateKey, present, remarks, null)
            _actionMessage.value = result.fold(
                onSuccess = { "Marked $studentName ($enrollmentId) as ${if (present) "Present" else "Absent"}." },
                onFailure = { it.localizedMessage ?: "Failed to mark student attendance" }
            )
        }
    }

    fun uploadExamMark(
        enrollmentId: String,
        studentName: String,
        className: String,
        subject: String,
        examName: String,
        marksObtained: Long,
        maxMarks: Long,
        remarks: String?
    ) {
        val pct = if (maxMarks > 0) (marksObtained * 100) / maxMarks else 0L
        val grade = when {
            pct >= 90 -> "A+"
            pct >= 80 -> "A"
            pct >= 70 -> "B+"
            pct >= 60 -> "B"
            pct >= 50 -> "C"
            pct >= 35 -> "D"
            else -> "E"
        }
        viewModelScope.launch {
            val result = repository.uploadExamMark(
                studentEnrollmentId = enrollmentId,
                studentName = studentName,
                className = className,
                subject = subject,
                examName = examName,
                marksObtained = marksObtained,
                maxMarks = maxMarks,
                grade = grade,
                remarks = remarks,
                linkedMemberUid = null
            )
            _actionMessage.value = result.fold(
                onSuccess = { "Uploaded $subject marks ($marksObtained/$maxMarks, Grade $grade) for $studentName." },
                onFailure = { it.localizedMessage ?: "Failed to upload exam marks" }
            )
        }
    }

    fun postHomework(teacherName: String, className: String, subject: String, title: String, description: String, dueDate: String) {
        viewModelScope.launch {
            val result = repository.postHomework(teacherName, className, subject, title, description, dueDate)
            _actionMessage.value = result.fold(
                onSuccess = { "Homework posted for $className ($subject)." },
                onFailure = { it.localizedMessage ?: "Failed to post homework" }
            )
        }
    }

    fun postNotice(authorName: String, authorRole: String, title: String, body: String, category: String, targetRole: String) {
        viewModelScope.launch {
            val result = repository.postNotice(authorName, authorRole, title, body, category, targetRole)
            _actionMessage.value = result.fold(
                onSuccess = { "Notice published live." },
                onFailure = { it.localizedMessage ?: "Failed to publish notice" }
            )
        }
    }

    fun submitAdmission(
        studentName: String,
        parentName: String,
        phone: String,
        email: String,
        applyingForClass: String,
        previousSchool: String,
        address: String,
        dob: String
    ) {
        viewModelScope.launch {
            val result = repository.submitAdmissionApplication(
                studentName, parentName, phone, email, applyingForClass, previousSchool, address, dob
            )
            _actionMessage.value = result.fold(
                onSuccess = { "Online admission form submitted for $studentName ($applyingForClass)." },
                onFailure = { it.localizedMessage ?: "Failed to submit admission form" }
            )
        }
    }

    fun initializeFeeLedger(enrollmentId: String, studentName: String, className: String, config: SchoolConfig) {
        viewModelScope.launch {
            val result = repository.createOrGetMyFeeRecord(enrollmentId, studentName, className, config)
            _actionMessage.value = result.fold(
                onSuccess = {
                    val total = config.tuitionFeePerTerm + config.transportFeePerTerm + config.annualCharges
                    val threshold = config.feeAlertThresholdInr.coerceAtLeast(0L)
                    if (total >= threshold) {
                        _feeAlertBanner.value = "₹$threshold+ Fee Alert: ₹$total due for $studentName ($enrollmentId)."
                    }
                    "Fee ledger created for $studentName."
                },
                onFailure = { it.localizedMessage ?: "Failed to initialize fee ledger" }
            )
        }
    }

    fun payFee(feeRecord: FeeRecord, amount: Long, onTriggerNotification: (String, String) -> Unit) {
        val currentThreshold = ((schoolConfig.value as? UiState.Success)?.data?.feeAlertThresholdInr
            ?: SchoolConstants.FEE_ALERT_THRESHOLD_INR).coerceAtLeast(0L)
        viewModelScope.launch {
            val result = repository.recordFeePayment(feeRecord, amount, currentThreshold)
            result.fold(
                onSuccess = { alertTriggered ->
                    val remaining = (feeRecord.pendingBalance - amount).coerceAtLeast(0L)
                    if (alertTriggered) {
                        val title = "Cardiff Fee Alert (₹$currentThreshold+)"
                        val msg = "Payment of ₹$amount recorded for ${feeRecord.studentName}. Remaining balance: ₹$remaining."
                        _feeAlertBanner.value = msg
                        onTriggerNotification(title, msg)
                    }
                    _actionMessage.value = "Fee payment of ₹$amount recorded."
                },
                onFailure = {
                    _actionMessage.value = it.localizedMessage ?: "Failed to record fee payment"
                }
            )
        }
    }

    fun approveOrRejectTeacher(teacher: UserProfile, approve: Boolean) {
        viewModelScope.launch {
            val result = repository.approveOrRejectTeacher(teacher, approve)
            _actionMessage.value = result.fold(
                onSuccess = { if (approve) "${teacher.displayName} approved as Faculty." else "${teacher.displayName} rejected." },
                onFailure = { it.localizedMessage ?: "Failed to update teacher status" }
            )
        }
    }

    fun setUserBlocked(user: UserProfile, blocked: Boolean) {
        viewModelScope.launch {
            val result = repository.setUserBlocked(user, blocked)
            _actionMessage.value = result.fold(
                onSuccess = { if (blocked) "${user.displayName} blocked." else "${user.displayName} unblocked." },
                onFailure = { it.localizedMessage ?: "Failed to update block state" }
            )
        }
    }

    fun reviewLeave(leave: TeacherLeave, approve: Boolean, note: String) {
        viewModelScope.launch {
            val result = repository.reviewTeacherLeave(leave, approve, note)
            _actionMessage.value = result.fold(
                onSuccess = { if (approve) "Leave approved & notice published." else "Leave request rejected." },
                onFailure = { it.localizedMessage ?: "Failed to review leave" }
            )
        }
    }

    fun reviewAdmission(admission: AdmissionApplication, status: String) {
        viewModelScope.launch {
            val result = repository.reviewAdmission(admission, status)
            _actionMessage.value = result.fold(
                onSuccess = { "Admission status updated to $status." },
                onFailure = { it.localizedMessage ?: "Failed to update admission" }
            )
        }
    }

    fun publishLiveConfig(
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
    ) {
        viewModelScope.launch {
            val result = repository.publishLiveSchoolConfig(
                bannerTitle = bannerTitle,
                bannerMessage = bannerMessage,
                bannerActive = bannerActive,
                latestAppVersionCode = latestVersionCode,
                latestAppVersionName = latestVersionName,
                updateNotes = updateNotes,
                apkDownloadUrl = apkDownloadUrl,
                forceUpdateBanner = forceUpdateBanner,
                tuitionFeePerTerm = tuitionFee,
                transportFeePerTerm = transportFee,
                annualCharges = annualCharges,
                feeAlertThresholdInr = feeAlertThresholdInr,
                contactEmail = contactEmail,
                academicCalendarNote = academicCalendarNote,
                admissionsOpen = admissionsOpen,
                feePortalEnabled = feePortalEnabled,
                faceAttendanceEnabled = faceAttendanceEnabled,
                examResultsEnabled = examResultsEnabled
            )
            _actionMessage.value = result.fold(
                onSuccess = { "Live app settings & OTA updates pushed to all users in real time." },
                onFailure = { it.localizedMessage ?: "Failed to publish live configuration" }
            )
        }
    }

    fun seedOfficialSchoolData() {
        viewModelScope.launch {
            val result = repository.seedOfficialSchoolData()
            _actionMessage.value = result.fold(
                onSuccess = { "Official Cardiff School faculty, timetables & syllabus synced." },
                onFailure = { it.localizedMessage ?: "Failed to seed school data" }
            )
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
