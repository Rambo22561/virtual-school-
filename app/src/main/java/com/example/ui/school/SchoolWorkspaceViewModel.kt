package com.example.ui.school

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.Announcement
import com.example.data.model.EmploymentStatus
import com.example.data.model.GenderOption
import com.example.data.model.School
import com.example.data.model.SchoolAuditLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.data.repository.SchoolWorkspaceRepository
import com.example.ui.superadmin.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SchoolWorkspaceData(
    val school: School,
    val classes: List<SchoolClass>,
    val students: List<Student>,
    val teachers: List<Teacher>,
    val announcements: List<Announcement>,
    val auditLogs: List<SchoolAuditLog>,
)

class SchoolWorkspaceViewModel(
    private val repository: SchoolWorkspaceRepository,
    private val schoolId: String,
    private val isSuperAdmin: Boolean,
    private val userRole: UserRole,
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    val workspaceState: StateFlow<UiState<SchoolWorkspaceData>> = combine(
        repository.observeSchool(schoolId),
        repository.observeClasses(schoolId, isSuperAdmin),
        repository.observeStudents(schoolId, isSuperAdmin, userRole),
        repository.observeTeachers(schoolId, isSuperAdmin),
        repository.observeAnnouncements(schoolId, isSuperAdmin),
        repository.observeAuditLogs(schoolId, isSuperAdmin),
    ) { values ->
        val school = values[0] as School?
        @Suppress("UNCHECKED_CAST")
        val classes = values[1] as List<SchoolClass>
        @Suppress("UNCHECKED_CAST")
        val students = values[2] as List<Student>
        @Suppress("UNCHECKED_CAST")
        val teachers = values[3] as List<Teacher>
        @Suppress("UNCHECKED_CAST")
        val announcements = values[4] as List<Announcement>
        @Suppress("UNCHECKED_CAST")
        val auditLogs = values[5] as List<SchoolAuditLog>

        if (school == null) {
            UiState.Error("School record not found or access revoked.")
        } else {
            UiState.Success(
                SchoolWorkspaceData(
                    school = school,
                    classes = classes.sortedWith(compareBy({ it.gradeLevel }, { it.section })),
                    students = students.sortedBy { it.fullName.lowercase() },
                    teachers = teachers.sortedBy { it.fullName.lowercase() },
                    announcements = announcements.sortedByDescending { it.createdAt?.seconds ?: 0L },
                    auditLogs = auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L },
                )
            )
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Failed to load school workspace.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    fun addClass(
        school: School,
        gradeLevel: String,
        section: String,
        academicYear: String,
        classTeacherName: String,
        subjectsSummary: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addClass(school, gradeLevel, section, academicYear, classTeacherName, subjectsSummary)
                .onSuccess { _feedback.value = "Added $gradeLevel - $section." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to add class.") }
            _isBusy.value = false
        }
    }

    fun addStudent(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addStudent(
                school = school,
                admissionNumber = admissionNumber,
                fullName = fullName,
                guardianName = guardianName,
                dateOfBirth = dateOfBirth,
                gender = gender,
                gradeLevel = gradeLevel,
                section = section,
                parentPhone = parentPhone,
                parentEmail = parentEmail,
                address = address,
                admissionDate = admissionDate,
                previousRecord = previousRecord,
            )
                .onSuccess { _feedback.value = "Admitted $fullName to ${school.name}." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to admit student.") }
            _isBusy.value = false
        }
    }

    fun toggleStudentStatus(school: School, student: Student) {
        viewModelScope.launch {
            repository.toggleStudentStatus(school, student)
                .onSuccess { _feedback.value = "Updated status for ${student.fullName}." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to update student.") }
        }
    }

    fun addTeacher(
        school: School,
        fullName: String,
        phone: String,
        email: String,
        qualification: String,
        assignedSubjects: String,
        assignedClasses: String,
        joiningDate: String,
        employmentStatus: EmploymentStatus,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addTeacher(
                school = school,
                fullName = fullName,
                phone = phone,
                email = email,
                qualification = qualification,
                assignedSubjects = assignedSubjects,
                assignedClasses = assignedClasses,
                joiningDate = joiningDate,
                employmentStatus = employmentStatus,
            )
                .onSuccess { _feedback.value = "Added teacher $fullName." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to add teacher.") }
            _isBusy.value = false
        }
    }

    fun postAnnouncement(
        school: School,
        title: String,
        body: String,
        targetRole: String,
        targetClass: String,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.postAnnouncement(school, title, body, targetRole, targetClass, userRole)
                .onSuccess { _feedback.value = "Announcement published." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to publish announcement.") }
            _isBusy.value = false
        }
    }

    fun updateBranding(
        school: School,
        name: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        removeLogo: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateSchoolBranding(
                school = school,
                name = name,
                primaryColorHex = primaryColorHex,
                secondaryColorHex = secondaryColorHex,
                address = address,
                phone = phone,
                email = email,
                logoBase64 = logoBase64,
                removeLogo = removeLogo,
            )
                .onSuccess { _feedback.value = "School branding saved." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to save branding.") }
            _isBusy.value = false
        }
    }

    fun inviteMember(school: School, email: String, role: UserRole) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.inviteMember(school, email, role)
                .onSuccess { _feedback.value = "Invitation sent to $email (${role.label})." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to invite member.") }
            _isBusy.value = false
        }
    }

    fun submitSupportRequest(school: School, subject: String, message: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitSupportRequest(school, subject, message)
                .onSuccess { _feedback.value = "Support request sent to CampusGrid team." }
                .onFailure { _feedback.value = unwrapFirestoreMessage(it, "Failed to submit ticket.") }
            _isBusy.value = false
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
