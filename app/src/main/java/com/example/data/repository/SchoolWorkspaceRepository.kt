package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.EmploymentStatus
import com.example.data.model.GenderOption
import com.example.data.model.School
import com.example.data.model.SchoolAuditLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.SupportStatus
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.util.ColorUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SchoolWorkspaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun currentEmail(): String =
        auth.currentUser?.email?.trim().orEmpty()

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.trim().orEmpty().ifBlank { currentEmail().substringBefore("@") }

    fun observeSchool(schoolId: String): Flow<School?> = flow {
        val uid = requireUid()
        val path = "schools/$schoolId"
        emitAll(
            db.collection("schools").document(schoolId)
                .snapshots()
                .map { it.toObject(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeClasses(schoolId: String, isSuperAdmin: Boolean): Flow<List<SchoolClass>> =
        observeTenantCollection(
            path = "schools/$schoolId/classes",
            schoolId = schoolId,
            isSuperAdmin = isSuperAdmin,
            roleFilterField = null,
            clazz = SchoolClass::class.java,
        )

    fun observeStudents(schoolId: String, isSuperAdmin: Boolean, userRole: UserRole): Flow<List<Student>> =
        when (userRole) {
            UserRole.PARENT -> observeTenantCollection(
                path = "schools/$schoolId/students",
                schoolId = schoolId,
                isSuperAdmin = false,
                roleFilterField = "parentUid",
                clazz = Student::class.java,
            )
            UserRole.STUDENT -> observeTenantCollection(
                path = "schools/$schoolId/students",
                schoolId = schoolId,
                isSuperAdmin = false,
                roleFilterField = "studentUid",
                clazz = Student::class.java,
            )
            else -> observeTenantCollection(
                path = "schools/$schoolId/students",
                schoolId = schoolId,
                isSuperAdmin = isSuperAdmin,
                roleFilterField = null,
                clazz = Student::class.java,
            )
        }

    fun observeTeachers(schoolId: String, isSuperAdmin: Boolean): Flow<List<Teacher>> =
        observeTenantCollection(
            path = "schools/$schoolId/teachers",
            schoolId = schoolId,
            isSuperAdmin = isSuperAdmin,
            roleFilterField = null,
            clazz = Teacher::class.java,
        )

    fun observeAnnouncements(schoolId: String, isSuperAdmin: Boolean): Flow<List<Announcement>> =
        observeTenantCollection(
            path = "schools/$schoolId/announcements",
            schoolId = schoolId,
            isSuperAdmin = isSuperAdmin,
            roleFilterField = null,
            clazz = Announcement::class.java,
        )

    fun observeAuditLogs(schoolId: String, isSuperAdmin: Boolean): Flow<List<SchoolAuditLog>> =
        observeTenantCollection(
            path = "schools/$schoolId/audit_logs",
            schoolId = schoolId,
            isSuperAdmin = isSuperAdmin,
            roleFilterField = null,
            clazz = SchoolAuditLog::class.java,
        )

    private fun <T : Any> observeTenantCollection(
        path: String,
        schoolId: String,
        isSuperAdmin: Boolean,
        roleFilterField: String?,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        val uid = requireUid()
        val baseRef = db.collection(path)
        val query: Query = when {
            roleFilterField != null -> baseRef.whereEqualTo(roleFilterField, uid)
            isSuperAdmin -> baseRef.whereEqualTo("schoolId", schoolId)
            else -> baseRef.whereEqualTo("schoolId", schoolId).whereArrayContains("adminUids", uid)
        }

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addClass(
        school: School,
        gradeLevel: String,
        section: String,
        academicYear: String,
        classTeacherName: String,
        subjectsSummary: String,
    ): Result<Unit> {
        val path = "schools/${school.id}/classes"
        return try {
            val uid = requireUid()
            require(gradeLevel.trim().length in 2..40) { "Select a valid class level." }
            require(section.trim().length in 1..10) { "Enter a valid section (e.g. A)." }
            val classRef = db.collection(path).document()
            val auditRef = db.collection("schools/${school.id}/audit_logs").document()
            val schoolRef = db.collection("schools").document(school.id)
            val adminUids = effectiveAdminUids(school.adminUids, uid)

            db.runBatch { batch ->
                batch.set(
                    classRef,
                    mapOf(
                        "schoolId" to school.id,
                        "gradeLevel" to gradeLevel.trim(),
                        "section" to section.trim().uppercase(),
                        "academicYear" to academicYear.trim().ifBlank { "2026-2027" },
                        "classTeacherName" to classTeacherName.trim().take(100),
                        "subjectsSummary" to subjectsSummary.trim().take(300),
                        "adminUids" to adminUids,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    schoolRef,
                    mapOf(
                        "classCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    auditRef,
                    auditPayload(
                        schoolId = school.id,
                        action = "CREATE_CLASS",
                        entityType = "CLASS",
                        entityId = classRef.id,
                        summary = "Created $gradeLevel - Section ${section.trim().uppercase()}",
                        uid = uid,
                        adminUids = adminUids,
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStudent(
        school: School,
        admissionNumber: String,
        fullName: String,
        guardianName: String,
        dateOfBirth: String,
        gender: GenderOption,
        gradeLevel: String,
        section: String,
        parentPhone: String,
        parentEmail: String,
        address: String,
        admissionDate: String,
        previousRecord: String,
    ): Result<Unit> {
        val path = "schools/${school.id}/students"
        return try {
            val uid = requireUid()
            require(admissionNumber.trim().length in 1..40) { "Admission number is required." }
            require(fullName.trim().length in 2..100) { "Student full name must be 2–100 characters." }
            require(guardianName.trim().length in 2..100) { "Father/Guardian name is required." }

            val studentRef = db.collection(path).document()
            val auditRef = db.collection("schools/${school.id}/audit_logs").document()
            val schoolRef = db.collection("schools").document(school.id)
            val adminUids = effectiveAdminUids(school.adminUids, uid)

            db.runBatch { batch ->
                batch.set(
                    studentRef,
                    mapOf(
                        "schoolId" to school.id,
                        "admissionNumber" to admissionNumber.trim().take(40),
                        "fullName" to fullName.trim().take(100),
                        "guardianName" to guardianName.trim().take(100),
                        "dateOfBirth" to dateOfBirth.trim().take(30),
                        "gender" to gender.name,
                        "gradeLevel" to gradeLevel.trim().take(40),
                        "section" to section.trim().uppercase().take(10),
                        "parentPhone" to parentPhone.trim().take(30),
                        "parentEmail" to parentEmail.trim().lowercase().take(100),
                        "address" to address.trim().take(250),
                        "admissionDate" to admissionDate.trim().take(30),
                        "previousRecord" to previousRecord.trim().take(300),
                        "status" to "ACTIVE",
                        "adminUids" to adminUids,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    schoolRef,
                    mapOf(
                        "studentCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    auditRef,
                    auditPayload(
                        schoolId = school.id,
                        action = "ADMIT_STUDENT",
                        entityType = "STUDENT",
                        entityId = studentRef.id,
                        summary = "Admitted ${fullName.trim()} (${admissionNumber.trim()}) to $gradeLevel-$section",
                        uid = uid,
                        adminUids = adminUids,
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStudentStatus(school: School, student: Student): Result<Unit> {
        val docPath = "schools/${school.id}/students/${student.id}"
        return try {
            val uid = requireUid()
            val nextStatus = if (student.status == "ACTIVE") "INACTIVE" else "ACTIVE"
            val delta = if (nextStatus == "ACTIVE") 1L else -1L
            val auditRef = db.collection("schools/${school.id}/audit_logs").document()
            val adminUids = effectiveAdminUids(school.adminUids, uid)

            db.runBatch { batch ->
                batch.update(
                    db.document(docPath),
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (school.studentCount + delta >= 0) {
                    batch.update(
                        db.collection("schools").document(school.id),
                        mapOf(
                            "studentCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.set(
                    auditRef,
                    auditPayload(
                        schoolId = school.id,
                        action = if (nextStatus == "INACTIVE") "DEACTIVATE_STUDENT" else "REACTIVATE_STUDENT",
                        entityType = "STUDENT",
                        entityId = student.id,
                        summary = "Set ${student.fullName} (${student.admissionNumber}) status to $nextStatus",
                        uid = uid,
                        adminUids = adminUids,
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTeacher(
        school: School,
        fullName: String,
        phone: String,
        email: String,
        qualification: String,
        assignedSubjects: String,
        assignedClasses: String,
        joiningDate: String,
        employmentStatus: EmploymentStatus,
    ): Result<Unit> {
        val path = "schools/${school.id}/teachers"
        return try {
            val uid = requireUid()
            require(fullName.trim().length in 2..100) { "Teacher name must be 2–100 characters." }

            val teacherRef = db.collection(path).document()
            val auditRef = db.collection("schools/${school.id}/audit_logs").document()
            val schoolRef = db.collection("schools").document(school.id)
            val adminUids = effectiveAdminUids(school.adminUids, uid)

            db.runBatch { batch ->
                batch.set(
                    teacherRef,
                    mapOf(
                        "schoolId" to school.id,
                        "fullName" to fullName.trim().take(100),
                        "phone" to phone.trim().take(30),
                        "email" to email.trim().lowercase().take(100),
                        "qualification" to qualification.trim().take(120),
                        "assignedSubjects" to assignedSubjects.trim().take(200),
                        "assignedClasses" to assignedClasses.trim().take(200),
                        "joiningDate" to joiningDate.trim().take(30),
                        "employmentStatus" to employmentStatus.name,
                        "adminUids" to adminUids,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    schoolRef,
                    mapOf(
                        "teacherCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    auditRef,
                    auditPayload(
                        schoolId = school.id,
                        action = "ADD_TEACHER",
                        entityType = "TEACHER",
                        entityId = teacherRef.id,
                        summary = "Added teacher ${fullName.trim()} (${qualification.trim()})",
                        uid = uid,
                        adminUids = adminUids,
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postAnnouncement(
        school: School,
        title: String,
        body: String,
        targetRole: String,
        targetClass: String,
        authorRole: UserRole,
    ): Result<Unit> {
        val path = "schools/${school.id}/announcements"
        return try {
            val uid = requireUid()
            require(title.trim().length in 2..120) { "Announcement title must be 2–120 characters." }
            require(body.trim().length in 2..1000) { "Announcement message must be 2–1000 characters." }
            val annRef = db.collection(path).document()
            val adminUids = effectiveAdminUids(school.adminUids, uid)

            annRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(1000),
                    "targetRole" to targetRole,
                    "targetClass" to targetClass.trim().take(50),
                    "authorName" to currentDisplayName().take(100),
                    "authorRole" to authorRole.label,
                    "adminUids" to adminUids,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateSchoolBranding(
        school: School,
        name: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        removeLogo: Boolean,
    ): Result<Unit> {
        val docPath = "schools/${school.id}"
        return try {
            val uid = requireUid()
            require(name.trim().length in 2..100) { "School name must be 2–100 characters." }
            require(ColorUtils.isValidHex(primaryColorHex)) { "Invalid primary color (#RRGGBB)." }
            require(ColorUtils.isValidHex(secondaryColorHex)) { "Invalid secondary color (#RRGGBB)." }

            val updates = mutableMapOf<String, Any>(
                "name" to name.trim().take(100),
                "primaryColorHex" to primaryColorHex.uppercase(),
                "secondaryColorHex" to secondaryColorHex.uppercase(),
                "address" to address.trim().take(250),
                "phone" to phone.trim().take(30),
                "email" to email.trim().take(100),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (removeLogo) {
                updates["logoBase64"] = FieldValue.delete()
            } else if (!logoBase64.isNullOrBlank()) {
                require(logoBase64.length <= 150_000) { "Logo exceeds size limit." }
                updates["logoBase64"] = logoBase64
            }

            val auditRef = db.collection("schools/${school.id}/audit_logs").document()
            val adminUids = effectiveAdminUids(school.adminUids, uid)
            db.runBatch { batch ->
                batch.update(db.document(docPath), updates)
                batch.set(
                    auditRef,
                    auditPayload(
                        schoolId = school.id,
                        action = "UPDATE_SCHOOL_BRANDING",
                        entityType = "SCHOOL",
                        entityId = school.id,
                        summary = "Updated school branding for ${name.trim()}",
                        uid = uid,
                        adminUids = adminUids,
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun inviteMember(school: School, email: String, role: UserRole): Result<Unit> {
        val path = "school_invites"
        return try {
            val uid = requireUid()
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.contains("@") && cleanEmail.length in 5..120) {
                "Enter a valid Google email."
            }
            require(role != UserRole.SUPER_ADMIN) { "Cannot invite Super Admin from school workspace." }

            val inviteRef = db.collection(path).document()
            val adminUids = effectiveAdminUids(school.adminUids, uid)
            inviteRef.set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolName" to school.name,
                    "email" to cleanEmail,
                    "role" to role.name,
                    "status" to "PENDING",
                    "invitedByUid" to uid,
                    "adminUids" to adminUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun submitSupportRequest(school: School, subject: String, message: String): Result<Unit> {
        val path = "support_requests"
        return try {
            val uid = requireUid()
            require(subject.trim().length in 2..120) { "Subject must be 2–120 characters." }
            require(message.trim().length in 2..1000) { "Message must be 2–1000 characters." }
            db.collection(path).document().set(
                mapOf(
                    "schoolId" to school.id,
                    "schoolName" to school.name,
                    "requesterUid" to uid,
                    "requesterEmail" to currentEmail().take(120),
                    "subject" to subject.trim().take(120),
                    "message" to message.trim().take(1000),
                    "status" to SupportStatus.OPEN.name,
                    "adminNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    private fun effectiveAdminUids(existing: List<String>, currentUid: String): List<String> =
        if (existing.contains(currentUid)) existing.take(20)
        else (existing + currentUid).distinct().take(20)

    private fun auditPayload(
        schoolId: String,
        action: String,
        entityType: String,
        entityId: String,
        summary: String,
        uid: String,
        adminUids: List<String>,
    ): Map<String, Any> = mapOf(
        "schoolId" to schoolId,
        "action" to action,
        "entityType" to entityType,
        "entityId" to entityId,
        "summary" to summary.take(300),
        "actorUid" to uid,
        "actorEmail" to currentEmail().take(120),
        "adminUids" to adminUids,
        "createdAt" to FieldValue.serverTimestamp(),
    )
}
