package com.example.ui.superadmin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Membership
import com.example.data.model.School
import com.example.data.model.SchoolInvite
import com.example.data.model.SchoolStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportRequest
import com.example.data.model.SupportStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.util.ColorUtils

private data class SuperAdminTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
)

private val superAdminTabs = listOf(
    SuperAdminTab("Schools", Icons.Default.Business, "nav_schools"),
    SuperAdminTab("Revenue", Icons.Default.Payments, "nav_revenue"),
    SuperAdminTab("Activity", Icons.Default.History, "nav_activity"),
    SuperAdminTab("Support", Icons.Default.SupportAgent, "nav_support"),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperAdminDashboardScreen(
    userEmail: String,
    dashboardState: UiState<SuperAdminDashboardData>,
    feedbackMessage: String?,
    onDismissFeedback: () -> Unit,
    onAddSchool: () -> Unit,
    onEditBranding: (School) -> Unit,
    onOpenSchool: (School) -> Unit,
    onToggleSchoolStatus: (School) -> Unit,
    onUpdateSubscription: (School, SubscriptionPlan, SubscriptionStatus, Int, Int) -> Unit,
    onInviteAdmin: (School, String) -> Unit,
    onRevokeAdminInvite: (SchoolInvite) -> Unit,
    onToggleAdminMembership: (Membership) -> Unit,
    onUpdateSupportTicket: (String, SupportStatus, String) -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    var adminTargetSchoolId by remember { mutableStateOf<String?>(null) }
    var subscriptionTargetSchool by remember { mutableStateOf<School?>(null) }
    var statusToggleSchool by remember { mutableStateOf<School?>(null) }
    var supportTargetTicket by remember { mutableStateOf<SupportRequest?>(null) }

    val openSupportCount = (dashboardState as? UiState.Success)?.data?.openSupportCount ?: 0

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onDismissFeedback()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "CampusGrid Super Admin",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                            )
                        }
                    },
                )
            },
            floatingActionButton = {
                if (selectedTab == 0) {
                    ExtendedFloatingActionButton(
                        onClick = onAddSchool,
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Add School") },
                        modifier = Modifier.testTag("add_school_fab"),
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        superAdminTabs.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    SuperAdminTabIcon(
                                        icon = tab.icon,
                                        label = tab.label,
                                        badgeCount = if (index == 3) openSupportCount else 0,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        superAdminTabs.forEachIndexed { index, tab ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    SuperAdminTabIcon(
                                        icon = tab.icon,
                                        label = tab.label,
                                        badgeCount = if (index == 3) openSupportCount else 0,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (dashboardState) {
                        UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier.widthIn(max = 600.dp).padding(20.dp),
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Default.WarningAmber,
                                    title = "Could not load platform data",
                                    description = dashboardState.message,
                                )
                            }
                        }
                        is UiState.Success -> {
                            val data = dashboardState.data
                            val filteredSchools = remember(data.schools, searchQuery, statusFilter) {
                                data.schools.filter { school ->
                                    val matchesSearch = searchQuery.isBlank() ||
                                        school.name.contains(searchQuery, ignoreCase = true) ||
                                        school.code.contains(searchQuery, ignoreCase = true) ||
                                        school.address.contains(searchQuery, ignoreCase = true)
                                    val matchesStatus = when (statusFilter) {
                                        "ACTIVE" -> school.status == SchoolStatus.ACTIVE.name
                                        "INACTIVE" -> school.status != SchoolStatus.ACTIVE.name
                                        "ACTIVE_SUBS" -> school.subscriptionStatus == SubscriptionStatus.ACTIVE.name
                                        "EXPIRED" -> school.subscriptionStatus == SubscriptionStatus.EXPIRED.name
                                        else -> true
                                    }
                                    matchesSearch && matchesStatus
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                when (selectedTab) {
                                    0 -> {
                                        item {
                                            Text(
                                                text = "Platform Overview",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        item {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    MetricStatCard(
                                                        title = "Total Schools",
                                                        value = data.totalSchools.toString(),
                                                        subtitle = "${data.activeSchools} active • ${data.inactiveSchools} inactive",
                                                        icon = Icons.Default.Domain,
                                                        accentColor = RoyalBlue,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    MetricStatCard(
                                                        title = "Active Subscriptions",
                                                        value = data.activeSubscriptions.toString(),
                                                        subtitle = "${data.trialSubscriptions} trial • ${data.expiredSubscriptions} expired",
                                                        icon = Icons.Default.Verified,
                                                        accentColor = TealAccent,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    MetricStatCard(
                                                        title = "Monthly MRR",
                                                        value = ColorUtils.formatPkr(data.monthlyRecurringRevenuePkr),
                                                        subtitle = "ARR ${ColorUtils.formatPkr(data.annualProjectedRevenuePkr)}",
                                                        icon = Icons.Default.AttachMoney,
                                                        accentColor = SuccessGreen,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    MetricStatCard(
                                                        title = "Students & Teachers",
                                                        value = data.totalStudents.toString(),
                                                        subtitle = "${data.totalTeachers} teachers • ${data.openSupportCount} open tickets",
                                                        icon = Icons.Default.Groups,
                                                        accentColor = if (data.expiredSubscriptions > 0) WarningAmber else RoyalBlue,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                        }
                                        item {
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                label = { Text("Search schools by name, code, or city") },
                                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("search_schools_input"),
                                            )
                                        }
                                        item {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                listOf(
                                                    "ALL" to "All (${data.schools.size})",
                                                    "ACTIVE" to "Active (${data.activeSchools})",
                                                    "ACTIVE_SUBS" to "Paid Subs (${data.activeSubscriptions})",
                                                    "EXPIRED" to "Expired (${data.expiredSubscriptions})",
                                                    "INACTIVE" to "Inactive (${data.inactiveSchools})",
                                                ).forEach { (key, label) ->
                                                    FilterChip(
                                                        selected = statusFilter == key,
                                                        onClick = { statusFilter = key },
                                                        label = { Text(label) },
                                                    )
                                                }
                                            }
                                        }
                                        if (filteredSchools.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Default.Business,
                                                    title = if (data.schools.isEmpty()) {
                                                        "No schools onboarded yet"
                                                    } else {
                                                        "No matching schools"
                                                    },
                                                    description = if (data.schools.isEmpty()) {
                                                        "Tap Add School to onboard a private school with its custom logo, brand colours, and subscription plan."
                                                    } else {
                                                        "Clear your search or filter selection to view all schools."
                                                    },
                                                )
                                            }
                                        } else {
                                            items(filteredSchools, key = { it.id }) { school ->
                                                SchoolTenantCard(
                                                    school = school,
                                                    adminCount = data.adminMembershipsBySchool[school.id].orEmpty().size,
                                                    pendingInviteCount = data.pendingAdminInvitesBySchool[school.id].orEmpty().size,
                                                    onOpenSchool = { onOpenSchool(school) },
                                                    onEditBranding = { onEditBranding(school) },
                                                    onManageAdmins = { adminTargetSchoolId = school.id },
                                                    onManageSubscription = { subscriptionTargetSchool = school },
                                                    onToggleStatus = { statusToggleSchool = school },
                                                )
                                            }
                                        }
                                    }

                                    1 -> {
                                        item { SuperAdminRevenueHeroCard(data = data) }
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                MetricStatCard(
                                                    title = "Active Subs",
                                                    value = data.activeSubscriptions.toString(),
                                                    subtitle = "${data.trialSubscriptions} on trial",
                                                    icon = Icons.Default.Verified,
                                                    accentColor = SuccessGreen,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                MetricStatCard(
                                                    title = "Expired / Pending",
                                                    value = (data.expiredSubscriptions + data.pendingSubscriptions).toString(),
                                                    subtitle = "${data.expiredSubscriptions} expired",
                                                    icon = Icons.Default.Badge,
                                                    accentColor = ErrorCrimson,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                        item {
                                            RevenueByPlanCard(
                                                planMetrics = data.planMetrics,
                                                totalRevenuePkr = data.monthlyRecurringRevenuePkr,
                                            )
                                        }
                                        item {
                                            Text(
                                                text = "School Subscriptions (${data.schools.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (data.schools.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Default.Payments,
                                                    title = "No subscriptions yet",
                                                    description = "Add schools in the Schools tab to track recurring SaaS revenue and plan limits.",
                                                )
                                            }
                                        } else {
                                            items(data.schools, key = { "sub_${it.id}" }) { school ->
                                                SubscriptionBillingCard(
                                                    school = school,
                                                    onManageSubscription = { subscriptionTargetSchool = school },
                                                    onToggleStatus = { statusToggleSchool = school },
                                                )
                                            }
                                        }
                                    }

                                    2 -> {
                                        item {
                                            Text(
                                                text = "System Activity Audit Log",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (data.activities.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Default.History,
                                                    title = "No platform activity recorded",
                                                    description = "School onboarding, branding updates, admin invites, and subscription changes appear here automatically.",
                                                )
                                            }
                                        } else {
                                            items(data.activities, key = { it.id }) { act ->
                                                ActivityRowCard(act)
                                            }
                                        }
                                    }

                                    else -> {
                                        item {
                                            Text(
                                                text = "School Support Requests (${data.openSupportCount} open)",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (data.supportRequests.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Default.SupportAgent,
                                                    title = "No support tickets",
                                                    description = "Support requests raised by School Admins will show up here for triage.",
                                                )
                                            }
                                        } else {
                                            items(data.supportRequests, key = { it.id }) { ticket ->
                                                SupportTicketCard(
                                                    ticket = ticket,
                                                    onManage = { supportTargetTicket = ticket },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val successData = (dashboardState as? UiState.Success)?.data
    val adminTargetSchool = remember(adminTargetSchoolId, successData?.schools) {
        adminTargetSchoolId?.let { id -> successData?.schools?.firstOrNull { it.id == id } }
    }
    adminTargetSchool?.let { school ->
        ManageSchoolAdminsDialog(
            school = school,
            admins = successData?.adminMembershipsBySchool?.get(school.id).orEmpty(),
            pendingInvites = successData?.pendingAdminInvitesBySchool?.get(school.id).orEmpty(),
            onDismiss = { adminTargetSchoolId = null },
            onInviteAdmin = { email -> onInviteAdmin(school, email) },
            onRevokeInvite = onRevokeAdminInvite,
            onToggleAdminMembership = onToggleAdminMembership,
        )
    }

    subscriptionTargetSchool?.let { school ->
        ManageSubscriptionDialog(
            school = school,
            onDismiss = { subscriptionTargetSchool = null },
            onSave = { plan, status, limit, fee ->
                onUpdateSubscription(school, plan, status, limit, fee)
                subscriptionTargetSchool = null
            },
        )
    }

    statusToggleSchool?.let { school ->
        ToggleSchoolStatusDialog(
            school = school,
            onDismiss = { statusToggleSchool = null },
            onConfirm = {
                onToggleSchoolStatus(school)
                statusToggleSchool = null
            },
        )
    }

    supportTargetTicket?.let { ticket ->
        UpdateSupportDialog(
            ticket = ticket,
            onDismiss = { supportTargetTicket = null },
            onSave = { status, notes ->
                onUpdateSupportTicket(ticket.id, status, notes)
                supportTargetTicket = null
            },
        )
    }
}

@Composable
private fun SuperAdminTabIcon(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = { Badge { Text(badgeCount.toString()) } },
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
