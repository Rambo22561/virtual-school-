package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    SCHOOL_ADMIN("School Admin"),
    TEACHER("Teacher"),
    PARENT("Parent"),
    STUDENT("Student");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class SchoolStatus(val label: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive");

    companion object {
        fun fromRaw(raw: String?): SchoolStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class SubscriptionPlan(
    val label: String,
    val defaultStudentLimit: Int,
    val defaultMonthlyFeePkr: Int,
    val summary: String,
) {
    STARTER("Starter", 200, 8000, "Up to 200 students • Single campus"),
    STANDARD("Standard", 500, 15000, "Up to 500 students • Full academic suite"),
    PROFESSIONAL("Professional", 1000, 28000, "Up to 1,000 students • Priority support"),
    ENTERPRISE("Enterprise", 5000, 55000, "Custom student limits & multiple campuses");

    companion object {
        fun fromRaw(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.name == raw } ?: STARTER
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    TRIAL("Trial"),
    EXPIRED("Expired"),
    PENDING_VERIFICATION("Pending Verification");

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: TRIAL
    }
}

enum class GenderOption(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): GenderOption =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class EmploymentStatus(val label: String) {
    ACTIVE("Active"),
    ON_LEAVE("On Leave"),
    INACTIVE("Inactive");

    companion object {
        fun fromRaw(raw: String?): EmploymentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class SupportStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): SupportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

object AcademicCatalog {
    val gradeLevels = listOf(
        "Playgroup",
        "Nursery",
        "Kindergarten",
        "Grade 1",
        "Grade 2",
        "Grade 3",
        "Grade 4",
        "Grade 5",
        "Grade 6",
        "Grade 7",
        "Grade 8",
        "Grade 9",
        "Grade 10",
        "Grade 11",
        "Grade 12",
    )

    val sections = listOf("A", "B", "C", "D")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class School(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val primaryColorHex: String = "#1565C0",
    val secondaryColorHex: String = "#00897B",
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val logoBase64: String? = null,
    val status: String = SchoolStatus.ACTIVE.name,
    val subscriptionPlan: String = SubscriptionPlan.STANDARD.name,
    val subscriptionStatus: String = SubscriptionStatus.ACTIVE.name,
    val studentLimit: Long = 500L,
    val monthlyFeePkr: Long = 15000L,
    val subscriptionStartMillis: Long = 0L,
    val subscriptionExpiryMillis: Long = 0L,
    val studentCount: Long = 0L,
    val teacherCount: Long = 0L,
    val classCount: Long = 0L,
    val adminUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val schoolStatusEnum: SchoolStatus get() = SchoolStatus.fromRaw(status)
    val planEnum: SubscriptionPlan get() = SubscriptionPlan.fromRaw(subscriptionPlan)
    val subscriptionStatusEnum: SubscriptionStatus get() = SubscriptionStatus.fromRaw(subscriptionStatus)
}

@Keep
@IgnoreExtraProperties
data class Membership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val role: String = UserRole.STUDENT.name,
    val status: String = "ACTIVE",
    val inviteId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class SchoolInvite(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val email: String = "",
    val role: String = UserRole.SCHOOL_ADMIN.name,
    val status: String = "PENDING",
    val invitedByUid: String = "",
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val gradeLevel: String = "Playgroup",
    val section: String = "A",
    val academicYear: String = "2026-2027",
    val classTeacherName: String = "",
    val subjectsSummary: String = "",
    val adminUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val admissionNumber: String = "",
    val fullName: String = "",
    val guardianName: String = "",
    val dateOfBirth: String = "",
    val gender: String = GenderOption.MALE.name,
    val gradeLevel: String = "Playgroup",
    val section: String = "A",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val parentUid: String? = null,
    val studentUid: String? = null,
    val address: String = "",
    val admissionDate: String = "",
    val previousRecord: String = "",
    val status: String = "ACTIVE",
    val adminUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val qualification: String = "",
    val assignedSubjects: String = "",
    val assignedClasses: String = "",
    val joiningDate: String = "",
    val employmentStatus: String = EmploymentStatus.ACTIVE.name,
    val teacherUid: String? = null,
    val adminUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val title: String = "",
    val body: String = "",
    val targetRole: String = "ALL",
    val targetClass: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val adminUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolAuditLog(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val adminUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformActivity(
    @DocumentId val id: String = "",
    val action: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val summary: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportRequest(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val requesterUid: String = "",
    val requesterEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = SupportStatus.OPEN.name,
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
