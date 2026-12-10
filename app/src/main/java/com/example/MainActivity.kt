package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.signOut
import com.example.data.model.UserRole
import com.example.data.repository.SchoolWorkspaceRepository
import com.example.data.repository.SessionRepository
import com.example.data.repository.SuperAdminRepository
import com.example.ui.auth.AuthPortalMode
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PendingAccessScreen
import com.example.ui.auth.SchoolSelectorScreen
import com.example.ui.auth.SuperAdminDeniedScreen
import com.example.ui.school.SchoolWorkspaceScreen
import com.example.ui.school.SchoolWorkspaceViewModel
import com.example.ui.session.SessionResolutionState
import com.example.ui.session.SessionViewModel
import com.example.ui.superadmin.AddEditSchoolScreen
import com.example.ui.superadmin.SuperAdminDashboardScreen
import com.example.ui.superadmin.SuperAdminViewModel
import com.example.ui.superadmin.UiState
import com.example.ui.theme.CampusGridTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object AppRoutes {
    const val SUPER_ADMIN = "super_admin"
    const val ADD_SCHOOL = "add_school"
    const val SCHOOL_BRANDING = "school_branding/{schoolId}"
    const val SCHOOL_WORKSPACE = "school_workspace/{schoolId}?role={role}&superAdmin={superAdmin}"
    const val SCHOOL_SELECTOR = "school_selector"
    const val PENDING_ACCESS = "pending_access"

    fun schoolBranding(schoolId: String) = "school_branding/$schoolId"
    fun schoolWorkspace(schoolId: String, role: UserRole, superAdmin: Boolean) =
        "school_workspace/$schoolId?role=${role.name}&superAdmin=$superAdmin"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusGridTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var selectedPortal by remember { mutableStateOf(AuthPortalMode.SCHOOL_PORTAL) }
    var isCheckingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingAutoSignIn = false
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = {
                    isCheckingAutoSignIn = false
                },
                scope = scope,
            )
        } else {
            isCheckingAutoSignIn = false
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            selectedPortal = selectedPortal,
            isCheckingAutoSignIn = isCheckingAutoSignIn,
            onPortalSelected = { selectedPortal = it },
            onAuthSuccess = { portal ->
                selectedPortal = portal
                currentUser = Firebase.auth.currentUser
            },
        )
    } else {
        val uid = user.uid
        val email = user.email.orEmpty()
        key(uid) {
            AuthenticatedRoot(
                currentUserId = uid,
                currentUserEmail = email,
                requestedSuperAdminPortal = selectedPortal == AuthPortalMode.SUPER_ADMIN,
                onDismissSuperAdminPortal = { selectedPortal = AuthPortalMode.SCHOOL_PORTAL },
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    currentUserId: String,
    currentUserEmail: String,
    requestedSuperAdminPortal: Boolean,
    onDismissSuperAdminPortal: () -> Unit,
    onSignOut: () -> Unit,
) {
    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SessionViewModel(
                    repository = SessionRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                )
            }
        },
    )

    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val actionMessage by sessionViewModel.actionMessage.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        SessionResolutionState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is SessionResolutionState.Error -> {
            PendingAccessScreen(
                userEmail = currentUserEmail,
                userId = currentUserId,
                pendingInvites = emptyList(),
                actionMessage = state.message,
                onAcceptInvite = {},
                onDismissMessage = {},
                onSignOut = onSignOut,
            )
        }
        is SessionResolutionState.Ready -> {
            if (requestedSuperAdminPortal && !state.isSuperAdmin) {
                SuperAdminDeniedScreen(
                    userEmail = currentUserEmail,
                    hasSchoolMemberships = state.memberships.isNotEmpty() || state.pendingInvites.isNotEmpty(),
                    onContinueToSchoolPortal = onDismissSuperAdminPortal,
                    onSwitchAccount = onSignOut,
                )
                return
            }

            val navController = rememberNavController()
            val startDestination = remember(state.isSuperAdmin, state.memberships.size) {
                when {
                    state.isSuperAdmin -> AppRoutes.SUPER_ADMIN
                    state.memberships.size == 1 -> {
                        val m = state.memberships.first()
                        AppRoutes.schoolWorkspace(m.schoolId, m.roleEnum, superAdmin = false)
                    }
                    state.memberships.size > 1 -> AppRoutes.SCHOOL_SELECTOR
                    else -> AppRoutes.PENDING_ACCESS
                }
            }

            if (state.isSuperAdmin) {
                val superAdminVm: SuperAdminViewModel = viewModel(
                    key = "superadmin_$currentUserId",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            SuperAdminViewModel(SuperAdminRepository(db), currentUserId)
                        }
                    },
                )
                val dashState by superAdminVm.dashboardState.collectAsStateWithLifecycle()
                val isSubmitting by superAdminVm.isSubmitting.collectAsStateWithLifecycle()
                val feedback by superAdminVm.feedbackMessage.collectAsStateWithLifecycle()

                NavHost(navController = navController, startDestination = startDestination) {
                    composable(AppRoutes.SUPER_ADMIN) {
                        SuperAdminDashboardScreen(
                            userEmail = currentUserEmail,
                            dashboardState = dashState,
                            feedbackMessage = feedback,
                            onDismissFeedback = superAdminVm::clearFeedback,
                            onAddSchool = { navController.navigate(AppRoutes.ADD_SCHOOL) },
                            onEditBranding = { school ->
                                navController.navigate(AppRoutes.schoolBranding(school.id))
                            },
                            onOpenSchool = { school ->
                                navController.navigate(
                                    AppRoutes.schoolWorkspace(
                                        schoolId = school.id,
                                        role = UserRole.SUPER_ADMIN,
                                        superAdmin = true,
                                    )
                                )
                            },
                            onToggleSchoolStatus = superAdminVm::toggleSchoolStatus,
                            onUpdateSubscription = superAdminVm::updateSubscription,
                            onInviteAdmin = superAdminVm::inviteSchoolAdmin,
                            onRevokeAdminInvite = superAdminVm::revokeAdminInvite,
                            onToggleAdminMembership = superAdminVm::toggleAdminMembership,
                            onUpdateSupportTicket = superAdminVm::updateSupportTicket,
                            onSignOut = onSignOut,
                        )
                    }

                    composable(AppRoutes.ADD_SCHOOL) {
                        AddEditSchoolScreen(
                            existingSchool = null,
                            isSubmitting = isSubmitting,
                            onNavigateBack = { navController.popBackStack() },
                            onCreateSchool = { name, code, pHex, sHex, addr, phone, mail, logo, plan, subStatus ->
                                superAdminVm.createSchool(
                                    name = name,
                                    code = code,
                                    primaryColorHex = pHex,
                                    secondaryColorHex = sHex,
                                    address = addr,
                                    phone = phone,
                                    email = mail,
                                    logoBase64 = logo,
                                    plan = plan,
                                    subscriptionStatus = subStatus,
                                    onCreated = { navController.popBackStack() },
                                )
                            },
                            onUpdateBranding = { _, _, _, _, _, _, _, _, _, _ -> },
                        )
                    }

                    composable(
                        route = AppRoutes.SCHOOL_BRANDING,
                        arguments = listOf(navArgument("schoolId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val schoolId = backStackEntry.arguments?.getString("schoolId").orEmpty()
                        val existingSchool = (dashState as? UiState.Success)?.data?.schools?.firstOrNull { it.id == schoolId }
                        AddEditSchoolScreen(
                            existingSchool = existingSchool,
                            isSubmitting = isSubmitting,
                            onNavigateBack = { navController.popBackStack() },
                            onCreateSchool = { _, _, _, _, _, _, _, _, _, _ -> },
                            onUpdateBranding = { school, name, code, pHex, sHex, addr, phone, mail, logo, removeLogo ->
                                superAdminVm.updateSchoolBranding(
                                    school = school,
                                    name = name,
                                    code = code,
                                    primaryColorHex = pHex,
                                    secondaryColorHex = sHex,
                                    address = addr,
                                    phone = phone,
                                    email = mail,
                                    logoBase64 = logo,
                                    removeLogo = removeLogo,
                                    onSaved = { navController.popBackStack() },
                                )
                            },
                        )
                    }

                    composable(
                        route = AppRoutes.SCHOOL_WORKSPACE,
                        arguments = listOf(
                            navArgument("schoolId") { type = NavType.StringType },
                            navArgument("role") { type = NavType.StringType; defaultValue = UserRole.SUPER_ADMIN.name },
                            navArgument("superAdmin") { type = NavType.BoolType; defaultValue = true },
                        ),
                    ) { backStackEntry ->
                        val schoolId = backStackEntry.arguments?.getString("schoolId").orEmpty()
                        val role = UserRole.fromRaw(backStackEntry.arguments?.getString("role"))
                        val isSuperAdminView = backStackEntry.arguments?.getBoolean("superAdmin") ?: true
                        SchoolWorkspaceRoute(
                            currentUserId = currentUserId,
                            schoolId = schoolId,
                            userRole = role,
                            isSuperAdminViewing = isSuperAdminView,
                            onNavigateBack = { navController.popBackStack() },
                            onEditBranding = { school ->
                                navController.navigate(AppRoutes.schoolBranding(school.id))
                            },
                            onSignOut = onSignOut,
                        )
                    }
                }
            } else {
                NavHost(navController = navController, startDestination = startDestination) {
                    composable(AppRoutes.PENDING_ACCESS) {
                        PendingAccessScreen(
                            userEmail = currentUserEmail,
                            userId = currentUserId,
                            pendingInvites = state.pendingInvites,
                            actionMessage = actionMessage,
                            onAcceptInvite = sessionViewModel::acceptInvite,
                            onDismissMessage = sessionViewModel::clearMessage,
                            onSignOut = onSignOut,
                        )
                    }

                    composable(AppRoutes.SCHOOL_SELECTOR) {
                        SchoolSelectorScreen(
                            userEmail = currentUserEmail,
                            memberships = state.memberships,
                            schools = state.memberSchools,
                            onSelectSchool = { school, role ->
                                navController.navigate(
                                    AppRoutes.schoolWorkspace(
                                        schoolId = school.id,
                                        role = role,
                                        superAdmin = false,
                                    )
                                )
                            },
                            onSignOut = onSignOut,
                        )
                    }

                    composable(
                        route = AppRoutes.SCHOOL_WORKSPACE,
                        arguments = listOf(
                            navArgument("schoolId") { type = NavType.StringType },
                            navArgument("role") { type = NavType.StringType; defaultValue = UserRole.STUDENT.name },
                            navArgument("superAdmin") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { backStackEntry ->
                        val schoolId = backStackEntry.arguments?.getString("schoolId").orEmpty()
                        val role = UserRole.fromRaw(backStackEntry.arguments?.getString("role"))
                        SchoolWorkspaceRoute(
                            currentUserId = currentUserId,
                            schoolId = schoolId,
                            userRole = role,
                            isSuperAdminViewing = false,
                            onNavigateBack = if (state.memberships.size > 1) {
                                { navController.popBackStack() }
                            } else {
                                null
                            },
                            onEditBranding = { school ->
                                navController.navigate(AppRoutes.schoolBranding(school.id))
                            },
                            onSignOut = onSignOut,
                        )
                    }

                    composable(
                        route = AppRoutes.SCHOOL_BRANDING,
                        arguments = listOf(navArgument("schoolId") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val schoolId = backStackEntry.arguments?.getString("schoolId").orEmpty()
                        val workspaceVm: SchoolWorkspaceViewModel = viewModel(
                            key = "branding_${currentUserId}_$schoolId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    SchoolWorkspaceViewModel(
                                        repository = SchoolWorkspaceRepository(db),
                                        schoolId = schoolId,
                                        isSuperAdmin = false,
                                        userRole = UserRole.SCHOOL_ADMIN,
                                    )
                                }
                            },
                        )
                        val wsState by workspaceVm.workspaceState.collectAsStateWithLifecycle()
                        val isBusy by workspaceVm.isBusy.collectAsStateWithLifecycle()
                        val existingSchool = (wsState as? UiState.Success)?.data?.school

                        AddEditSchoolScreen(
                            existingSchool = existingSchool,
                            isSubmitting = isBusy,
                            onNavigateBack = { navController.popBackStack() },
                            onCreateSchool = { _, _, _, _, _, _, _, _, _, _ -> },
                            onUpdateBranding = { school, name, _, pHex, sHex, addr, phone, mail, logo, removeLogo ->
                                workspaceVm.updateBranding(
                                    school = school,
                                    name = name,
                                    primaryColorHex = pHex,
                                    secondaryColorHex = sHex,
                                    address = addr,
                                    phone = phone,
                                    email = mail,
                                    logoBase64 = logo,
                                    removeLogo = removeLogo,
                                )
                                navController.popBackStack()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolWorkspaceRoute(
    currentUserId: String,
    schoolId: String,
    userRole: UserRole,
    isSuperAdminViewing: Boolean,
    onNavigateBack: (() -> Unit)?,
    onEditBranding: (com.example.data.model.School) -> Unit,
    onSignOut: () -> Unit,
) {
    val workspaceViewModel: SchoolWorkspaceViewModel = viewModel(
        key = "ws_${currentUserId}_${schoolId}_${userRole.name}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SchoolWorkspaceViewModel(
                    repository = SchoolWorkspaceRepository(db),
                    schoolId = schoolId,
                    isSuperAdmin = isSuperAdminViewing,
                    userRole = userRole,
                )
            }
        },
    )
    val workspaceState by workspaceViewModel.workspaceState.collectAsStateWithLifecycle()
    val feedback by workspaceViewModel.feedback.collectAsStateWithLifecycle()

    SchoolWorkspaceScreen(
        workspaceState = workspaceState,
        isSuperAdminViewing = isSuperAdminViewing,
        userRole = userRole,
        feedback = feedback,
        onDismissFeedback = workspaceViewModel::clearFeedback,
        onNavigateBack = onNavigateBack,
        onEditBranding = onEditBranding,
        onAddClass = workspaceViewModel::addClass,
        onAddStudent = workspaceViewModel::addStudent,
        onToggleStudentStatus = workspaceViewModel::toggleStudentStatus,
        onAddTeacher = workspaceViewModel::addTeacher,
        onPostAnnouncement = workspaceViewModel::postAnnouncement,
        onInviteMember = workspaceViewModel::inviteMember,
        onSubmitSupportRequest = workspaceViewModel::submitSupportRequest,
        onSignOut = onSignOut,
    )
}
