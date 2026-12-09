package com.example.data.firebase

import android.content.Context
import com.example.R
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CardiffRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logAndRethrow(uid: String, operationType: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operationType, path)
            }
            throw error
        }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeSchoolConfig(uid: String): Flow<SchoolConfig> = flow {
        requireUserId()
        val path = "school_config"
        emitAll(
            db.collection("school_config")
                .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull() ?: SchoolConfig()
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeFaculty(uid: String): Flow<List<FacultyMember>> = flow {
        requireUserId()
        val path = "faculty"
        emitAll(
            db.collection("faculty")
                .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FacultyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.experienceYears }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeNotices(uid: String): Flow<List<SchoolNotice>> = flow {
        requireUserId()
        val path = "notices"
        emitAll(
            db.collection("notices")
                .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SchoolNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeHomework(uid: String): Flow<List<HomeworkItem>> = flow {
        requireUserId()
        val path = "homework"
        emitAll(
            db.collection("homework")
                .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HomeworkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAcademicSchedules(uid: String): Flow<List<AcademicSchedule>> = flow {
        requireUserId()
        val path = "academic_schedules"
        emitAll(
            db.collection("academic_schedules")
                .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademicSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.className }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeTeacherLeaves(uid: String, asPrincipal: Boolean): Flow<List<TeacherLeave>> = flow {
        requireUserId()
        val path = "teacher_leaves"
        val query = if (asPrincipal) {
            db.collection("teacher_leaves").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
        } else {
            db.collection("teacher_leaves").whereEqualTo("teacherUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TeacherLeave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeTeacherAttendance(uid: String, asPrincipal: Boolean): Flow<List<TeacherAttendance>> = flow {
        requireUserId()
        val path = "teacher_attendance"
        val query = if (asPrincipal) {
            db.collection("teacher_attendance").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
        } else {
            db.collection("teacher_attendance").whereEqualTo("teacherUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TeacherAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeStudentAttendance(uid: String, asPrincipal: Boolean, asTeacher: Boolean): Flow<List<StudentAttendance>> = flow {
        requireUserId()
        val path = "student_attendance"
        val query = when {
            asPrincipal -> db.collection("student_attendance").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
            asTeacher -> db.collection("student_attendance").whereEqualTo("teacherUid", uid)
            else -> db.collection("student_attendance").whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StudentAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeExamMarks(uid: String, asPrincipal: Boolean, asTeacher: Boolean): Flow<List<ExamMark>> = flow {
        requireUserId()
        val path = "exam_marks"
        val query = when {
            asPrincipal -> db.collection("exam_marks").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
            asTeacher -> db.collection("exam_marks").whereEqualTo("teacherUid", uid)
            else -> db.collection("exam_marks").whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ExamMark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeFeeRecords(uid: String, asPrincipal: Boolean): Flow<List<FeeRecord>> = flow {
        requireUserId()
        val path = "fee_records"
        val query = if (asPrincipal) {
            db.collection("fee_records").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
        } else {
            db.collection("fee_records").whereArrayContains("memberUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(FeeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeAdmissions(uid: String, asPrincipal: Boolean): Flow<List<AdmissionApplication>> = flow {
        requireUserId()
        val path = "admissions"
        val query = if (asPrincipal) {
            db.collection("admissions").whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
        } else {
            db.collection("admissions").whereEqualTo("parentUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AdmissionApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // --- MUTATIONS ---

    suspend fun registerUserProfile(
        displayName: String,
        email: String,
        role: UserRole,
        linkedEnrollmentId: String?,
        phone: String?,
        subject: String?,
        designation: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(displayName.trim().isNotEmpty()) { "Display name is required" }
            require(email.trim().length >= 3) { "Valid email is required" }
            val safeApproval = if (role == UserRole.TEACHER) ApprovalStatus.PENDING else ApprovalStatus.ACTIVE
            val profile = UserProfile(
                userId = uid,
                displayName = displayName.trim().take(100),
                email = email.trim().take(120),
                role = role.name,
                approvalStatus = safeApproval.name,
                blocked = false,
                linkedEnrollmentId = linkedEnrollmentId?.trim()?.take(40),
                phone = phone?.trim()?.take(24),
                subject = subject?.trim()?.take(80),
                designation = designation?.trim()?.take(80),
                faceLocked = false,
                faceSignature = null
            )
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.set(profile.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEnrollmentLink(enrollmentId: String, phone: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(enrollmentId.trim().length in 2..40) { "Enter a valid Enrollment ID (2-40 chars)" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "linkedEnrollmentId" to enrollmentId.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            phone?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["phone"] = it.take(24) }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun lockTeacherFaceSignature(signature: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            require(signature.isNotBlank() && signature.length <= 500) { "Invalid face signature" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "faceLocked" to true,
                    "faceSignature" to signature,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTeacherAttendance(
        teacherName: String,
        dateKey: String,
        checkInTimeText: String,
        confidence: Double
    ): Result<Unit> {
        var path = "teacher_attendance"
        return try {
            val uid = requireUserId()
            val safeId = "${uid}_${dateKey}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val docRef = db.collection("teacher_attendance").document(safeId)
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(100),
                    "dateKey" to dateKey.trim().take(20),
                    "checkInTimeText" to checkInTimeText.trim().take(30),
                    "faceConfidence" to confidence.coerceIn(0.0, 1.0),
                    "faceVerified" to true,
                    "status" to "PRESENT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTeacherLeave(
        teacherName: String,
        subject: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        daysCount: Long,
        reason: String
    ): Result<Unit> {
        var path = "teacher_leaves"
        return try {
            val uid = requireUserId()
            require(fromDate.trim().length >= 4 && toDate.trim().length >= 4) { "Enter valid From and To dates" }
            require(daysCount in 1..180) { "Days count must be between 1 and 180" }
            require(reason.trim().length in 3..500) { "Reason must be at least 3 characters" }
            val docRef = db.collection("teacher_leaves").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(100),
                    "subject" to subject.trim().ifEmpty { "Faculty" }.take(80),
                    "leaveType" to leaveType,
                    "fromDate" to fromDate.trim().take(30),
                    "toDate" to toDate.trim().take(30),
                    "daysCount" to daysCount,
                    "reason" to reason.trim().take(500),
                    "status" to LeaveStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStudentAttendance(
        studentEnrollmentId: String,
        studentName: String,
        className: String,
        dateKey: String,
        present: Boolean,
        remarks: String?,
        linkedMemberUid: String?
    ): Result<Unit> {
        var path = "student_attendance"
        return try {
            val uid = requireUserId()
            require(studentEnrollmentId.trim().length >= 2) { "Enrollment ID required" }
            require(studentName.trim().length >= 2) { "Student name required" }
            val members = buildList {
                add(uid)
                linkedMemberUid?.takeIf { it.isNotBlank() && it != uid }?.let { add(it) }
            }
            val docRef = db.collection("student_attendance").document()
            path = docRef.path
            val payload = mapOf(
                "schoolId" to SchoolConstants.SCHOOL_ID,
                "teacherUid" to uid,
                "memberUids" to members,
                "studentEnrollmentId" to studentEnrollmentId.trim().take(40),
                "studentName" to studentName.trim().take(100),
                "className" to className.trim().take(40),
                "dateKey" to dateKey.trim().take(20),
                "present" to present,
                "remarks" to remarks?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var path = "exam_marks"
        return try {
            val uid = requireUserId()
            require(studentEnrollmentId.trim().length >= 2) { "Enrollment ID required" }
            require(studentName.trim().length >= 2) { "Student name required" }
            require(subject.trim().isNotEmpty()) { "Subject required" }
            require(marksObtained in 0..maxMarks && maxMarks in 1..1000) { "Marks must be 0..$maxMarks" }
            val members = buildList {
                add(uid)
                linkedMemberUid?.takeIf { it.isNotBlank() && it != uid }?.let { add(it) }
            }
            val docRef = db.collection("exam_marks").document()
            path = docRef.path
            val payload = mapOf(
                "schoolId" to SchoolConstants.SCHOOL_ID,
                "teacherUid" to uid,
                "memberUids" to members,
                "studentEnrollmentId" to studentEnrollmentId.trim().take(40),
                "studentName" to studentName.trim().take(100),
                "className" to className.trim().take(40),
                "subject" to subject.trim().take(80),
                "examName" to examName.trim().take(80),
                "marksObtained" to marksObtained,
                "maxMarks" to maxMarks,
                "grade" to grade.trim().take(16),
                "remarks" to remarks?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.mapValues { it.value!! }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postHomework(
        teacherName: String,
        className: String,
        subject: String,
        title: String,
        description: String,
        dueDate: String
    ): Result<Unit> {
        var path = "homework"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Homework title required" }
            require(description.trim().length >= 2) { "Homework description required" }
            val docRef = db.collection("homework").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().take(100),
                    "className" to className.trim().take(40),
                    "subject" to subject.trim().take(80),
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(800),
                    "dueDate" to dueDate.trim().take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postNotice(
        authorName: String,
        authorRole: String,
        title: String,
        body: String,
        category: String,
        targetRole: String
    ): Result<Unit> {
        var path = "notices"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Notice title required" }
            require(body.trim().length >= 2) { "Notice body required" }
            val docRef = db.collection("notices").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "authorId" to uid,
                    "authorName" to authorName.trim().take(100),
                    "authorRole" to authorRole.trim().take(30),
                    "title" to title.trim().take(140),
                    "body" to body.trim().take(1200),
                    "category" to category,
                    "targetRole" to targetRole,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAdmissionApplication(
        studentName: String,
        parentName: String,
        phone: String,
        email: String,
        applyingForClass: String,
        previousSchool: String,
        address: String,
        dob: String
    ): Result<Unit> {
        var path = "admissions"
        return try {
            val uid = requireUserId()
            require(studentName.trim().length >= 2) { "Student name must be at least 2 characters" }
            require(parentName.trim().length >= 2) { "Parent name must be at least 2 characters" }
            require(phone.trim().length >= 6) { "Enter a valid phone number" }
            require(address.trim().length >= 3) { "Address is required" }
            require(dob.trim().length >= 4) { "Date of birth is required" }
            val docRef = db.collection("admissions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "parentUid" to uid,
                    "studentName" to studentName.trim().take(100),
                    "parentName" to parentName.trim().take(100),
                    "phone" to phone.trim().take(24),
                    "email" to email.trim().take(120),
                    "applyingForClass" to applyingForClass.trim().take(40),
                    "previousSchool" to previousSchool.trim().take(120),
                    "address" to address.trim().take(240),
                    "dob" to dob.trim().take(30),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOrGetMyFeeRecord(
        enrollmentId: String,
        studentName: String,
        className: String,
        config: SchoolConfig
    ): Result<Unit> {
        var path = "fee_records"
        return try {
            val uid = requireUserId()
            val totalFee = config.tuitionFeePerTerm + config.transportFeePerTerm + config.annualCharges
            val paid = 0L
            val pending = totalFee
            val alertThreshold = config.feeAlertThresholdInr.coerceAtLeast(0L)
            val alertTriggered = pending >= alertThreshold
            val docRef = db.collection("fee_records").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "schoolId" to SchoolConstants.SCHOOL_ID,
                    "parentUid" to uid,
                    "memberUids" to listOf(uid),
                    "studentEnrollmentId" to enrollmentId.trim().take(40),
                    "studentName" to studentName.trim().take(100),
                    "className" to className.trim().take(40),
                    "termLabel" to "2026-27 Academic Term",
                    "totalFee" to totalFee,
                    "paidAmount" to paid,
                    "pendingBalance" to pending,
                    "lastPaymentAmount" to 0L,
                    "feeAlertTriggered" to alertTriggered,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFeePayment(
        feeRecord: FeeRecord,
        paymentAmount: Long,
        alertThresholdInr: Long = SchoolConstants.FEE_ALERT_THRESHOLD_INR
    ): Result<Boolean> {
        var path = "fee_records/${feeRecord.id}"
        return try {
            requireUserId()
            require(feeRecord.id.isNotBlank()) { "Fee record ID missing" }
            require(paymentAmount in 1..feeRecord.pendingBalance) {
                "Payment must be between ₹1 and ₹${feeRecord.pendingBalance}"
            }
            val newPaid = feeRecord.paidAmount + paymentAmount
            val newPending = (feeRecord.totalFee - newPaid).coerceAtLeast(0L)
            val threshold = alertThresholdInr.coerceAtLeast(0L)
            val alertTriggered = paymentAmount >= threshold || newPending >= threshold
            val docRef = db.collection("fee_records").document(feeRecord.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "paidAmount" to newPaid,
                    "pendingBalance" to newPending,
                    "lastPaymentAmount" to paymentAmount,
                    "feeAlertTriggered" to alertTriggered,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(alertTriggered)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PRINCIPAL SUPER-ADMIN CONTROLS ---

    suspend fun approveOrRejectTeacher(teacherUser: UserProfile, approve: Boolean): Result<Unit> {
        var path = "users/${teacherUser.userId}"
        return try {
            val principalUid = requireUserId()
            val newStatus = if (approve) ApprovalStatus.ACTIVE.name else ApprovalStatus.REJECTED.name
            val docRef = db.collection("users").document(teacherUser.userId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "approvalStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approve) {
                val facRef = db.collection("faculty").document("fac_${teacherUser.userId}")
                facRef.set(
                    mapOf(
                        "schoolId" to SchoolConstants.SCHOOL_ID,
                        "ownerId" to principalUid,
                        "name" to teacherUser.displayName.ifBlank { "Faculty Member" },
                        "designation" to (teacherUser.designation?.ifBlank { "Subject Teacher" } ?: "Subject Teacher"),
                        "subject" to (teacherUser.subject?.ifBlank { "General Studies" } ?: "General Studies"),
                        "qualification" to "B.Ed / Post-Graduate",
                        "experienceYears" to 3L,
                        "onLeaveToday" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserBlocked(user: UserProfile, blocked: Boolean): Result<Unit> {
        var path = "users/${user.userId}"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(user.userId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "blocked" to blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewTeacherLeave(
        leave: TeacherLeave,
        approve: Boolean,
        reviewNote: String
    ): Result<Unit> {
        var path = "teacher_leaves/${leave.id}"
        return try {
            val uid = requireUserId()
            val newStatus = if (approve) LeaveStatus.APPROVED.name else LeaveStatus.REJECTED.name
            val docRef = db.collection("teacher_leaves").document(leave.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to SchoolConstants.PRINCIPAL_NAME,
                    "reviewNote" to reviewNote.trim().ifEmpty {
                        if (approve) "Leave approved by Principal." else "Leave declined by Principal."
                    }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approve) {
                // Automatically publish a teacher leave notice for parents & students
                db.collection("notices").document().set(
                    mapOf(
                        "schoolId" to SchoolConstants.SCHOOL_ID,
                        "authorId" to uid,
                        "authorName" to SchoolConstants.PRINCIPAL_NAME,
                        "authorRole" to "PRINCIPAL",
                        "title" to "Faculty Leave Notice: ${leave.teacherName}",
                        "body" to "${leave.teacherName} (${leave.subject}) is on ${leave.leaveType.lowercase()} leave from ${leave.fromDate} to ${leave.toDate}. Substitute arrangements are active.",
                        "category" to "TEACHER_LEAVE",
                        "targetRole" to "ALL",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewAdmission(admission: AdmissionApplication, newStatus: String): Result<Unit> {
        var path = "admissions/${admission.id}"
        return try {
            requireUserId()
            val docRef = db.collection("admissions").document(admission.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishLiveSchoolConfig(
        bannerTitle: String,
        bannerMessage: String,
        bannerActive: Boolean,
        latestAppVersionCode: Long,
        latestAppVersionName: String,
        updateNotes: String,
        apkDownloadUrl: String,
        forceUpdateBanner: Boolean,
        tuitionFeePerTerm: Long,
        transportFeePerTerm: Long,
        annualCharges: Long,
        feeAlertThresholdInr: Long,
        contactEmail: String,
        academicCalendarNote: String,
        admissionsOpen: Boolean,
        feePortalEnabled: Boolean,
        faceAttendanceEnabled: Boolean,
        examResultsEnabled: Boolean
    ): Result<Unit> {
        var path = "school_config/live_settings"
        return try {
            requireUserId()
            val docRef = db.collection("school_config").document("live_settings")
            path = docRef.path
            val existing = docRef.get().await()
            val safeContactEmail = contactEmail.trim().takeIf { it.length >= 3 }
                ?.take(120) ?: SchoolConstants.OFFICIAL_EMAIL
            val baseMap = mutableMapOf<String, Any>(
                "schoolId" to SchoolConstants.SCHOOL_ID,
                "bannerTitle" to bannerTitle.trim().ifEmpty { "School Update" }.take(120),
                "bannerMessage" to bannerMessage.trim().ifEmpty { "Live update from Principal office." }.take(600),
                "bannerActive" to bannerActive,
                "latestAppVersionCode" to latestAppVersionCode.coerceIn(1L, 9999L),
                "latestAppVersionName" to latestAppVersionName.trim().ifEmpty { SchoolConstants.APP_VERSION }.take(32),
                "updateNotes" to updateNotes.trim().ifEmpty { "Performance & academic portal improvements." }.take(600),
                "apkDownloadUrl" to apkDownloadUrl.trim().take(400),
                "forceUpdateBanner" to forceUpdateBanner,
                "tuitionFeePerTerm" to tuitionFeePerTerm.coerceIn(0L, 500000L),
                "transportFeePerTerm" to transportFeePerTerm.coerceIn(0L, 500000L),
                "annualCharges" to annualCharges.coerceIn(0L, 500000L),
                "feeAlertThresholdInr" to feeAlertThresholdInr.coerceIn(0L, 500000L),
                "contactEmail" to safeContactEmail,
                "academicCalendarNote" to academicCalendarNote.trim().take(240),
                "admissionsOpen" to admissionsOpen,
                "feePortalEnabled" to feePortalEnabled,
                "faceAttendanceEnabled" to faceAttendanceEnabled,
                "examResultsEnabled" to examResultsEnabled,
                "updatedBy" to SchoolConstants.PRINCIPAL_NAME,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(baseMap).await()
            } else {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedOfficialSchoolData(): Result<Unit> {
        var path = "school_config/live_settings"
        return try {
            val uid = requireUserId()
            // 1. Live school config
            publishLiveSchoolConfig(
                bannerTitle = "Admissions Open 2026-27 • The Cardiff School",
                bannerMessage = "Welcome to our Charar-i-Sharief campus portal. Check timetables, fee alerts, and notices live.",
                bannerActive = true,
                latestAppVersionCode = SchoolConstants.CURRENT_APP_VERSION_CODE,
                latestAppVersionName = SchoolConstants.CURRENT_APP_VERSION_NAME,
                updateNotes = "Official Firebase real-time release with all 4 role portals & biometric attendance.",
                apkDownloadUrl = "",
                forceUpdateBanner = false,
                tuitionFeePerTerm = 6500L,
                transportFeePerTerm = 2400L,
                annualCharges = 3500L,
                feeAlertThresholdInr = SchoolConstants.FEE_ALERT_THRESHOLD_INR,
                contactEmail = SchoolConstants.OFFICIAL_EMAIL,
                academicCalendarNote = "Session 2026-27 • Term 1 Active",
                admissionsOpen = true,
                feePortalEnabled = true,
                faceAttendanceEnabled = true,
                examResultsEnabled = true
            ).getOrThrow()

            // 2. Faculty directory
            val defaultFaculty = listOf(
                Triple("fac_principal", SchoolConstants.PRINCIPAL_NAME, "Founder & Principal" to "Leadership & Global Studies"),
                Triple("fac_math", "Prof. Tariq Ahmad Bhat", "Senior Mathematics Head" to "Mathematics & Olympiad"),
                Triple("fac_science", "Ms. Nusrat Jan", "Science Coordinator" to "Physics, Chemistry & Environmental Science"),
                Triple("fac_english", "Mr. Bilal Rasool", "Senior English Educator" to "English Literature & Debate"),
                Triple("fac_cs", "Ms. Saima Ashraf", "Computer Science Lead" to "Coding, ICT & Robotics"),
                Triple("fac_kashmiri", "Mr. Farooq Ahmad Mir", "Languages & Humanities" to "Urdu, Kashmiri & Social Studies")
            )
            defaultFaculty.forEachIndexed { idx, (docId, name, roleSubj) ->
                path = "faculty/$docId"
                val ref = db.collection("faculty").document(docId)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "schoolId" to SchoolConstants.SCHOOL_ID,
                            "ownerId" to uid,
                            "name" to name,
                            "designation" to roleSubj.first,
                            "subject" to roleSubj.second,
                            "qualification" to if (idx == 0) "Ph.D / MBA (UK)" else "M.Sc / M.A, B.Ed",
                            "experienceYears" to (12L - idx),
                            "onLeaveToday" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 3. Academic Schedules & Past/Upcoming Roadmap
            val schedules = listOf(
                mapOf(
                    "id" to "sched_class_5",
                    "className" to "Class 5",
                    "pastClass" to "Class 4",
                    "nextClass" to "Class 6 (Middle Wing)",
                    "pastSubjects" to "English Grammar, Arithmetic Foundations, General Science, Urdu, Kashmiri, Moral Values",
                    "currentSubjects" to "English Literature, Mathematics, Science & Discovery, Social Studies, Computer Science, Urdu",
                    "upcomingSyllabus" to "Term 2: Fractions & Decimals, Plant Ecosystems, Valley Geography, Scratch Coding, Essay Writing",
                    "timetableSummary" to "09:00 Assembly • 09:20 Math • 10:10 English • 11:00 Science • 12:15 Computer Lab • 13:15 Urdu & Games"
                ),
                mapOf(
                    "id" to "sched_class_8",
                    "className" to "Class 8",
                    "pastClass" to "Class 7",
                    "nextClass" to "Class 9 (Secondary Board Prep)",
                    "pastSubjects" to "Pre-Algebra, Integrated Science, World History, English Composition, ICT Basics",
                    "currentSubjects" to "Algebra & Geometry, Physics & Chemistry, Biology, English, History & Civics, Python Foundations",
                    "upcomingSyllabus" to "Term 2: Linear Equations, Force & Pressure, Cell Structure, Modern Indian History, Algorithms",
                    "timetableSummary" to "09:00 Assembly • 09:20 Physics/Chem • 10:15 Math • 11:10 English • 12:30 Social Sci • 13:30 Coding"
                ),
                mapOf(
                    "id" to "sched_class_10",
                    "className" to "Class 10",
                    "pastClass" to "Class 9",
                    "nextClass" to "Class 11 (Senior Secondary Streams)",
                    "pastSubjects" to "Number Systems, Motion & Gravitation, Democratic Politics, English Literature, IT Skills",
                    "currentSubjects" to "Board Mathematics, Physical & Life Sciences, English, Social Science, Information Technology",
                    "upcomingSyllabus" to "Board Revision: Trigonometry, Chemical Equations, Carbon Compounds, Contemporary World, Mock Tests",
                    "timetableSummary" to "08:50 Morning Brief • 09:10 Board Math • 10:10 Science Lab • 11:15 English • 12:30 Social Sci • 13:30 Mock Clinic"
                )
            )
            schedules.forEach { item ->
                val docId = item["id"]!!
                path = "academic_schedules/$docId"
                val ref = db.collection("academic_schedules").document(docId)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "schoolId" to SchoolConstants.SCHOOL_ID,
                            "authorUid" to uid,
                            "className" to item["className"]!!,
                            "pastClass" to item["pastClass"]!!,
                            "nextClass" to item["nextClass"]!!,
                            "pastSubjects" to item["pastSubjects"]!!,
                            "currentSubjects" to item["currentSubjects"]!!,
                            "upcomingSyllabus" to item["upcomingSyllabus"]!!,
                            "timetableSummary" to item["timetableSummary"]!!,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 4. Welcome notice
            path = "notices/welcome_2026"
            val noticeRef = db.collection("notices").document("welcome_2026")
            if (!noticeRef.get().await().exists()) {
                noticeRef.set(
                    mapOf(
                        "schoolId" to SchoolConstants.SCHOOL_ID,
                        "authorId" to uid,
                        "authorName" to SchoolConstants.PRINCIPAL_NAME,
                        "authorRole" to "PRINCIPAL",
                        "title" to "Welcome to The Cardiff School Digital Ecosystem",
                        "body" to "Parents, students, and faculty can now access real-time attendance, report cards, fee alerts (₹3,000+ auto-notifications), and campus updates.",
                        "category" to "GENERAL",
                        "targetRole" to "ALL",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
