package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Membership
import com.example.data.model.PlatformActivity
import com.example.data.model.School
import com.example.data.model.SchoolInvite
import com.example.data.model.SchoolStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportRequest
import com.example.data.model.SupportStatus
import com.example.data.model.UserRole
import com.example.util.ColorUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.concurrent.TimeUnit

class SuperAdminRepository(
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

    fun observeSchools(): Flow<List<School>> = flow {
        val uid = requireUid()
        val path = "schools"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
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

    fun observePlatformActivity(): Flow<List<PlatformActivity>> = flow {
        val uid = requireUid()
        val path = "platform_activity"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PlatformActivity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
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

    fun observeSupportRequests(): Flow<List<SupportRequest>> = flow {
        val uid = requireUid()
        val path = "support_requests"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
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

    suspend fun createSchool(
        name: String,
        code: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        plan: SubscriptionPlan,
        subscriptionStatus: SubscriptionStatus,
        customStudentLimit: Int? = null,
    ): Result<String> {
        var docPath = "schools"
        return try {
            val uid = requireUid()
            val cleanName = name.trim()
            val cleanCode = code.trim().uppercase()
            require(cleanName.length in 2..100) { "School name must be 2–100 characters." }
            require(cleanCode.length in 2..20) { "School code must be 2–20 characters." }
            require(ColorUtils.isValidHex(primaryColorHex)) { "Invalid primary hex color (use #RRGGBB)." }
            require(ColorUtils.isValidHex(secondaryColorHex)) { "Invalid secondary hex color (use #RRGGBB)." }
            if (logoBase64 != null) {
                require(logoBase64.length <= 150_000) { "School logo exceeds maximum allowed size." }
            }

            val nowMillis = System.currentTimeMillis()
            val expiryMillis = nowMillis + TimeUnit.DAYS.toMillis(365)
            val studentLimit = (customStudentLimit ?: plan.defaultStudentLimit).coerceIn(1, 100_000)
            val monthlyFee = plan.defaultMonthlyFeePkr

            val schoolRef = db.collection("schools").document()
            docPath = schoolRef.path
            val activityRef = db.collection("platform_activity").document()

            val payload = mapOf(
                "name" to cleanName,
                "code" to cleanCode,
                "primaryColorHex" to primaryColorHex.uppercase(),
                "secondaryColorHex" to secondaryColorHex.uppercase(),
                "address" to address.trim().take(250),
                "phone" to phone.trim().take(30),
                "email" to email.trim().take(100),
                "logoBase64" to logoBase64?.takeIf { it.isNotBlank() },
                "status" to SchoolStatus.ACTIVE.name,
                "subscriptionPlan" to plan.name,
                "subscriptionStatus" to subscriptionStatus.name,
                "studentLimit" to studentLimit,
                "monthlyFeePkr" to monthlyFee,
                "subscriptionStartMillis" to nowMillis,
                "subscriptionExpiryMillis" to expiryMillis,
                "studentCount" to 0,
                "teacherCount" to 0,
                "classCount" to 0,
                "adminUids" to emptyList<String>(),
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val activityPayload = mapOf(
                "action" to "CREATE_SCHOOL",
                "schoolId" to schoolRef.id,
                "schoolName" to cleanName,
                "summary" to "Onboarded $cleanName ($cleanCode) on ${plan.label} plan",
                "actorUid" to uid,
                "actorEmail" to currentEmail().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
            )

            db.runBatch { batch ->
                batch.set(schoolRef, payload)
                batch.set(activityRef, activityPayload)
            }.await()

            Result.success(schoolRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSchoolBrandingAndDetails(
        school: School,
        name: String,
        code: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        removeLogo: Boolean = false,
    ): Result<Unit> {
        val docPath = "schools/${school.id}"
        return try {
            val uid = requireUid()
            require(school.id.isNotBlank()) { "Missing school ID" }
            val cleanName = name.trim()
            val cleanCode = code.trim().uppercase()
            require(cleanName.length in 2..100) { "School name must be 2–100 characters." }
            require(cleanCode.length in 2..20) { "School code must be 2–20 characters." }
            require(ColorUtils.isValidHex(primaryColorHex)) { "Invalid primary color (#RRGGBB)." }
            require(ColorUtils.isValidHex(secondaryColorHex)) { "Invalid secondary color (#RRGGBB)." }

            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "code" to cleanCode,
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

            val activityRef = db.collection("platform_activity").document()
            val activityPayload = mapOf(
                "action" to "UPDATE_BRANDING",
                "schoolId" to school.id,
                "schoolName" to cleanName,
                "summary" to "Updated branding & profile for $cleanName",
                "actorUid" to uid,
                "actorEmail" to currentEmail().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
            )

            db.runBatch { batch ->
                batch.update(db.collection("schools").document(school.id), updates)
                batch.set(activityRef, activityPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSchoolStatus(school: School): Result<Unit> {
        val docPath = "schools/${school.id}"
        return try {
            val uid = requireUid()
            val nextStatus = if (school.status == SchoolStatus.ACTIVE.name) {
                SchoolStatus.INACTIVE.name
            } else {
                SchoolStatus.ACTIVE.name
            }
            val activityRef = db.collection("platform_activity").document()
            db.runBatch { batch ->
                batch.update(
                    db.collection("schools").document(school.id),
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    activityRef,
                    mapOf(
                        "action" to "TOGGLE_STATUS",
                        "schoolId" to school.id,
                        "schoolName" to school.name,
                        "summary" to "${school.name} set to $nextStatus",
                        "actorUid" to uid,
                        "actorEmail" to currentEmail().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateSubscription(
        school: School,
        plan: SubscriptionPlan,
        status: SubscriptionStatus,
        studentLimit: Int,
        monthlyFeePkr: Int,
    ): Result<Unit> {
        val docPath = "schools/${school.id}"
        return try {
            val uid = requireUid()
            require(studentLimit in 1..100_000) { "Student limit must be between 1 and 100,000." }
            require(monthlyFeePkr in 0..10_000_000) { "Monthly fee is out of range." }
            val now = System.currentTimeMillis()
            val expiry = if (status == SubscriptionStatus.EXPIRED) {
                now - TimeUnit.DAYS.toMillis(1)
            } else {
                now + TimeUnit.DAYS.toMillis(365)
            }

            val activityRef = db.collection("platform_activity").document()
            db.runBatch { batch ->
                batch.update(
                    db.collection("schools").document(school.id),
                    mapOf(
                        "subscriptionPlan" to plan.name,
                        "subscriptionStatus" to status.name,
                        "studentLimit" to studentLimit,
                        "monthlyFeePkr" to monthlyFeePkr,
                        "subscriptionStartMillis" to now,
                        "subscriptionExpiryMillis" to expiry,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    activityRef,
                    mapOf(
                        "action" to "UPDATE_SUBSCRIPTION",
                        "schoolId" to school.id,
                        "schoolName" to school.name,
                        "summary" to "Updated ${school.name} to ${plan.label} (${status.label})",
                        "actorUid" to uid,
                        "actorEmail" to currentEmail().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun inviteSchoolAdmin(school: School, adminEmail: String): Result<Unit> {
        val docPath = "school_invites"
        return try {
            val uid = requireUid()
            val cleanEmail = adminEmail.trim().lowercase()
            require(cleanEmail.contains("@") && cleanEmail.length in 5..120) {
                "Enter a valid Google account email."
            }
            val inviteRef = db.collection("school_invites").document()
            val activityRef = db.collection("platform_activity").document()
            db.runBatch { batch ->
                batch.set(
                    inviteRef,
                    mapOf(
                        "schoolId" to school.id,
                        "schoolName" to school.name,
                        "email" to cleanEmail,
                        "role" to UserRole.SCHOOL_ADMIN.name,
                        "status" to "PENDING",
                        "invitedByUid" to uid,
                        "adminUids" to school.adminUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    activityRef,
                    mapOf(
                        "action" to "INVITE_ADMIN",
                        "schoolId" to school.id,
                        "schoolName" to school.name,
                        "summary" to "Invited $cleanEmail as School Admin for ${school.name}",
                        "actorUid" to uid,
                        "actorEmail" to currentEmail().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSupportRequest(
        requestId: String,
        status: SupportStatus,
        adminNotes: String,
    ): Result<Unit> {
        val docPath = "support_requests/$requestId"
        return try {
            requireUid()
            db.collection("support_requests").document(requestId).update(
                mapOf(
                    "status" to status.name,
                    "adminNotes" to adminNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeSchoolAdmins(): Flow<List<Membership>> = flow {
        val uid = requireUid()
        val path = "memberships"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Membership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.role == UserRole.SCHOOL_ADMIN.name }
                        .sortedBy { it.userEmail.lowercase() }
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
                    emit(emptyList())
                }
        )
    }

    fun observeSchoolAdminInvites(): Flow<List<SchoolInvite>> = flow {
        val uid = requireUid()
        val path = "school_invites"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SchoolInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.role == UserRole.SCHOOL_ADMIN.name && it.status == "PENDING" }
                        .sortedBy { it.email.lowercase() }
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
                    emit(emptyList())
                }
        )
    }

    suspend fun revokeAdminInvite(invite: SchoolInvite): Result<Unit> {
        val docPath = "school_invites/${invite.id}"
        return try {
            val uid = requireUid()
            require(invite.id.isNotBlank()) { "Missing invite ID" }
            val activityRef = db.collection("platform_activity").document()
            db.runBatch { batch ->
                batch.update(
                    db.collection("school_invites").document(invite.id),
                    mapOf(
                        "status" to "REVOKED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    activityRef,
                    mapOf(
                        "action" to "REVOKE_ADMIN_INVITE",
                        "schoolId" to invite.schoolId,
                        "schoolName" to invite.schoolName,
                        "summary" to "Revoked School Admin invite for ${invite.email}",
                        "actorUid" to uid,
                        "actorEmail" to currentEmail().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleSchoolAdminMembership(membership: Membership): Result<Unit> {
        val docPath = "memberships/${membership.id}"
        return try {
            val uid = requireUid()
            require(membership.id.isNotBlank()) { "Missing membership ID" }
            val nextStatus = if (membership.status == "ACTIVE") "INACTIVE" else "ACTIVE"
            val activityRef = db.collection("platform_activity").document()
            db.runBatch { batch ->
                batch.update(
                    db.collection("memberships").document(membership.id),
                    mapOf(
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    activityRef,
                    mapOf(
                        "action" to "UPDATE_ADMIN_ACCESS",
                        "schoolId" to membership.schoolId,
                        "schoolName" to membership.schoolName,
                        "summary" to "Set School Admin ${membership.userEmail} to $nextStatus",
                        "actorUid" to uid,
                        "actorEmail" to currentEmail().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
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
}
