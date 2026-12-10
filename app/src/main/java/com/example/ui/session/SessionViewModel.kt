package com.example.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.Membership
import com.example.data.model.School
import com.example.data.model.SchoolInvite
import com.example.data.model.UserRole
import com.example.data.repository.SessionRepository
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

sealed interface SessionResolutionState {
    data object Loading : SessionResolutionState
    data class Ready(
        val isSuperAdmin: Boolean,
        val memberships: List<Membership>,
        val memberSchools: List<School>,
        val pendingInvites: List<SchoolInvite>,
    ) : SessionResolutionState
    data class Error(val message: String) : SessionResolutionState
}

class SessionViewModel(
    private val repository: SessionRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
) : ViewModel() {

    private val isSuperAdminFlow = MutableStateFlow<Boolean?>(null)
    private val memberSchoolsFlow = MutableStateFlow<List<School>>(emptyList())
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val sessionState: StateFlow<SessionResolutionState> = combine(
        isSuperAdminFlow,
        repository.observeMemberships(currentUserId),
        repository.observePendingInvites(currentUserEmail),
        memberSchoolsFlow,
    ) { isSuperAdmin, memberships, invites, schools ->
        if (isSuperAdmin == null) {
            SessionResolutionState.Loading
        } else {
            SessionResolutionState.Ready(
                isSuperAdmin = isSuperAdmin,
                memberships = memberships,
                memberSchools = schools,
                pendingInvites = invites,
            )
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(SessionResolutionState.Error(unwrapFirestoreMessage(error, "Failed to resolve account roles.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SessionResolutionState.Loading,
        )

    init {
        initializeSession()
    }

    private fun initializeSession() {
        viewModelScope.launch {
            repository.syncSignedInUserProfile()
            val superAdmin = repository.checkIsSuperAdmin()
            isSuperAdminFlow.value = superAdmin
        }
        viewModelScope.launch {
            repository.observeMemberships(currentUserId)
                .catch { /* handled in combined flow */ }
                .collect { memberships ->
                    val schoolIds = memberships.map { it.schoolId }
                    repository.fetchMemberSchools(schoolIds)
                        .onSuccess { memberSchoolsFlow.value = it }
                }
        }
    }

    fun acceptInvite(invite: SchoolInvite) {
        viewModelScope.launch {
            repository.acceptInvite(invite)
                .onSuccess {
                    _actionMessage.value = "Joined ${invite.schoolName} as ${UserRole.fromRaw(invite.role).label}"
                }
                .onFailure {
                    _actionMessage.value = unwrapFirestoreMessage(it, "Could not accept invitation.")
                }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
