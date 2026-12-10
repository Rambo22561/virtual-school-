package com.example.ui.superadmin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.Membership
import com.example.data.model.PlatformActivity
import com.example.data.model.School
import com.example.data.model.SchoolInvite
import com.example.data.model.SchoolStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportRequest
import com.example.data.model.SupportStatus
import com.example.data.repository.SuperAdminRepository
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PlanRevenueMetric(
    val plan: SubscriptionPlan,
    val schoolCount: Int,
    val activeSubCount: Int,
    val monthlyRevenuePkr: Long,
)

data class SuperAdminDashboardData(
    val schools: List<School>,
    val activities: List<PlatformActivity>,
    val supportRequests: List<SupportRequest>,
    val totalSchools: Int,
    val activeSchools: Int,
    val inactiveSchools: Int,
    val activeSubscriptions: Int,
    val trialSubscriptions: Int,
    val expiredSubscriptions: Int,
    val pendingSubscriptions: Int,
    val totalStudents: Long,
    val totalTeachers: Long,
    val monthlyRecurringRevenuePkr: Long,
    val annualProjectedRevenuePkr: Long,
    val averageRevenuePerSchoolPkr: Long,
    val openSupportCount: Int,
    val planMetrics: List<PlanRevenueMetric>,
    val adminMembershipsBySchool: Map<String, List<Membership>>,
    val pendingAdminInvitesBySchool: Map<String, List<SchoolInvite>>,
)

class SuperAdminViewModel(
    private val repository: SuperAdminRepository,
    @Suppress("unused") private val currentUserId: String,
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val dashboardState: StateFlow<UiState<SuperAdminDashboardData>> = combine(
        repository.observeSchools(),
        repository.observePlatformActivity(),
        repository.observeSupportRequests(),
        repository.observeSchoolAdmins(),
        repository.observeSchoolAdminInvites(),
    ) { schools, activities, tickets, adminMemberships, adminInvites ->
        val activeSchools = schools.count { it.status == SchoolStatus.ACTIVE.name }
        val inactiveSchools = schools.count { it.status != SchoolStatus.ACTIVE.name }
        val activeSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.ACTIVE.name }
        val trialSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.TRIAL.name }
        val expiredSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.EXPIRED.name }
        val pendingSubs = schools.count { it.subscriptionStatus == SubscriptionStatus.PENDING_VERIFICATION.name }
        val totalStudents = schools.sumOf { it.studentCount }
        val totalTeachers = schools.sumOf { it.teacherCount }

        val revenueGeneratingSchools = schools.filter {
            it.status == SchoolStatus.ACTIVE.name &&
                it.subscriptionStatus == SubscriptionStatus.ACTIVE.name
        }
        val mrr = revenueGeneratingSchools.sumOf { it.monthlyFeePkr }
        val arr = mrr * 12L
        val arpu = if (revenueGeneratingSchools.isNotEmpty()) {
            mrr / revenueGeneratingSchools.size
        } else {
            0L
        }

        val planMetrics = SubscriptionPlan.entries.map { plan ->
            val inPlan = schools.filter { it.planEnum == plan }
            val activeInPlan = inPlan.filter {
                it.status == SchoolStatus.ACTIVE.name &&
                    it.subscriptionStatus == SubscriptionStatus.ACTIVE.name
            }
            PlanRevenueMetric(
                plan = plan,
                schoolCount = inPlan.size,
                activeSubCount = activeInPlan.size,
                monthlyRevenuePkr = activeInPlan.sumOf { it.monthlyFeePkr },
            )
        }

        val openSupportCount = tickets.count { it.status == SupportStatus.OPEN.name }

        UiState.Success(
            SuperAdminDashboardData(
                schools = schools,
                activities = activities,
                supportRequests = tickets,
                totalSchools = schools.size,
                activeSchools = activeSchools,
                inactiveSchools = inactiveSchools,
                activeSubscriptions = activeSubs,
                trialSubscriptions = trialSubs,
                expiredSubscriptions = expiredSubs,
                pendingSubscriptions = pendingSubs,
                totalStudents = totalStudents,
                totalTeachers = totalTeachers,
                monthlyRecurringRevenuePkr = mrr,
                annualProjectedRevenuePkr = arr,
                averageRevenuePerSchoolPkr = arpu,
                openSupportCount = openSupportCount,
                planMetrics = planMetrics,
                adminMembershipsBySchool = adminMemberships.groupBy { it.schoolId },
                pendingAdminInvitesBySchool = adminInvites.groupBy { it.schoolId },
            )
        ) as UiState<SuperAdminDashboardData>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error(unwrapFirestoreMessage(error, "Failed to load Super Admin dashboard.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    fun createSchool(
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
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createSchool(
                name = name,
                code = code,
                primaryColorHex = primaryColorHex,
                secondaryColorHex = secondaryColorHex,
                address = address,
                phone = phone,
                email = email,
                logoBase64 = logoBase64,
                plan = plan,
                subscriptionStatus = subscriptionStatus,
            ).onSuccess { schoolId ->
                _isSubmitting.value = false
                _feedbackMessage.value = "$name added to CampusGrid."
                onCreated(schoolId)
            }.onFailure { error ->
                _isSubmitting.value = false
                _feedbackMessage.value = unwrapFirestoreMessage(error, "Failed to create school.")
            }
        }
    }

    fun updateSchoolBranding(
        school: School,
        name: String,
        code: String,
        primaryColorHex: String,
        secondaryColorHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        removeLogo: Boolean,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateSchoolBrandingAndDetails(
                school = school,
                name = name,
                code = code,
                primaryColorHex = primaryColorHex,
                secondaryColorHex = secondaryColorHex,
                address = address,
                phone = phone,
                email = email,
                logoBase64 = logoBase64,
                removeLogo = removeLogo,
            ).onSuccess {
                _isSubmitting.value = false
                _feedbackMessage.value = "Updated branding for $name."
                onSaved()
            }.onFailure { error ->
                _isSubmitting.value = false
                _feedbackMessage.value = unwrapFirestoreMessage(error, "Failed to update branding.")
            }
        }
    }

    fun toggleSchoolStatus(school: School) {
        viewModelScope.launch {
            repository.toggleSchoolStatus(school)
                .onSuccess {
                    val verb = if (school.status == SchoolStatus.ACTIVE.name) "deactivated" else "activated"
                    _feedbackMessage.value = "${school.name} $verb."
                }
                .onFailure {
                    _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to update school status.")
                }
        }
    }

    fun updateSubscription(
        school: School,
        plan: SubscriptionPlan,
        status: SubscriptionStatus,
        studentLimit: Int,
        monthlyFeePkr: Int,
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.updateSubscription(school, plan, status, studentLimit, monthlyFeePkr)
                .onSuccess {
                    _isSubmitting.value = false
                    _feedbackMessage.value = "Subscription updated for ${school.name}."
                }
                .onFailure {
                    _isSubmitting.value = false
                    _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to update subscription.")
                }
        }
    }

    fun inviteSchoolAdmin(school: School, email: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.inviteSchoolAdmin(school, email)
                .onSuccess {
                    _isSubmitting.value = false
                    _feedbackMessage.value = "School Admin invitation sent to $email."
                }
                .onFailure {
                    _isSubmitting.value = false
                    _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to send invite.")
                }
        }
    }

    fun revokeAdminInvite(invite: SchoolInvite) {
        viewModelScope.launch {
            repository.revokeAdminInvite(invite)
                .onSuccess { _feedbackMessage.value = "Revoked invite for ${invite.email}." }
                .onFailure { _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to revoke invite.") }
        }
    }

    fun toggleAdminMembership(membership: Membership) {
        viewModelScope.launch {
            repository.toggleSchoolAdminMembership(membership)
                .onSuccess {
                    val verb = if (membership.status == "ACTIVE") "suspended" else "restored"
                    _feedbackMessage.value = "Admin ${membership.userEmail} $verb."
                }
                .onFailure {
                    _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to update admin access.")
                }
        }
    }

    fun updateSupportTicket(requestId: String, status: SupportStatus, adminNotes: String) {
        viewModelScope.launch {
            repository.updateSupportRequest(requestId, status, adminNotes)
                .onSuccess { _feedbackMessage.value = "Support ticket updated to ${status.label}." }
                .onFailure { _feedbackMessage.value = unwrapFirestoreMessage(it, "Failed to update ticket.") }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }
}
