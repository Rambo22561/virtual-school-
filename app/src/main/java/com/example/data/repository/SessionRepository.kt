package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Membership
import com.example.data.model.School
import com.example.data.model.SchoolInvite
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

class SessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_SUPER_ADMIN_EMAIL = "khan561salman@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun syncSignedInUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val existing = docRef.get().await()
            val email = user.email?.trim().orEmpty().ifBlank { "${user.uid}@campusgrid.local" }
            val displayName = user.displayName?.trim().orEmpty().ifBlank { email.substringBefore("@") }
            val photoUrl = user.photoUrl?.toString()?.take(580)

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "email" to email,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "email" to email,
                    "displayName" to displayName,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsSuperAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        try {
            user.getIdToken(false).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Continue with cached user state if offline
        }
        if (user.isEmailVerified && user.email.equals(BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        val path = "super_admins/${user.uid}"
        return try {
            db.collection("super_admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    fun observeMemberships(userId: String): Flow<List<Membership>> = flow {
        val uid = auth.currentUser?.uid ?: error("Unauthenticated")
        check(uid == userId) { "Session mismatch" }
        val path = "memberships"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Membership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "ACTIVE" }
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

    fun observePendingInvites(userEmail: String): Flow<List<SchoolInvite>> = flow {
        val uid = auth.currentUser?.uid ?: error("Unauthenticated")
        val normalizedEmail = userEmail.trim().lowercase()
        if (normalizedEmail.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "school_invites"
        emitAll(
            db.collection(path)
                .whereEqualTo("email", normalizedEmail)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SchoolInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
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

    suspend fun acceptInvite(invite: SchoolInvite): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val email = user.email?.trim()?.lowercase().orEmpty()
        val membershipId = "${invite.schoolId}_${user.uid}"
        val path = "memberships/$membershipId"
        return try {
            require(invite.id.isNotBlank() && invite.schoolId.isNotBlank()) { "Invalid invite" }
            val membershipRef = db.collection("memberships").document(membershipId)
            val inviteRef = db.collection("school_invites").document(invite.id)

            db.runBatch { batch ->
                batch.set(
                    membershipRef,
                    mapOf(
                        "userId" to user.uid,
                        "userEmail" to email,
                        "schoolId" to invite.schoolId,
                        "schoolName" to invite.schoolName,
                        "role" to invite.role,
                        "status" to "ACTIVE",
                        "inviteId" to invite.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    inviteRef,
                    mapOf(
                        "status" to "ACCEPTED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchMemberSchools(schoolIds: List<String>): Result<List<School>> {
        if (schoolIds.isEmpty()) return Result.success(emptyList())
        return try {
            val uid = requireUserId()
            check(uid.isNotBlank())
            val results = mutableListOf<School>()
            for (schoolId in schoolIds.distinct()) {
                val snap = db.collection("schools").document(schoolId).get().await()
                val school = snap.toObject(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (school != null) results.add(school)
            }
            Result.success(results.sortedBy { it.name.lowercase() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "schools")
            Result.failure(e)
        }
    }
}
