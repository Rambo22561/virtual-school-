package com.example.ui.superadmin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlatformActivity
import com.example.data.model.School
import com.example.data.model.SchoolStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportRequest
import com.example.data.model.SupportStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SchoolLogoAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.util.ColorUtils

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
    onUpdateSupportTicket: (String, SupportStatus, String) -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    var inviteTargetSchool by remember { mutableStateOf<School?>(null) }
    var subscriptionTargetSchool by remember { mutableStateOf<School?>(null) }
    var statusToggleSchool by remember { mutableStateOf<School?>(null) }
    var supportTargetTicket by remember { mutableStateOf<SupportRequest?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onDismissFeedback()
        }
    }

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
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Business, contentDescription = "Schools") },
                    label = { Text("Schools") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "Activity") },
                    label = { Text("Activity") },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.SupportAgent, contentDescription = "Support") },
                    label = { Text("Support") },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .padding(20.dp),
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
                                "INACTIVE" -> school.status == SchoolStatus.INACTIVE.name
                                "EXPIRED" -> school.subscriptionStatus == SubscriptionStatus.EXPIRED.name
                                else -> true
                            }
                            matchesSearch && matchesStatus
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (selectedTab == 0) {
                            item {
                                Text(
                                    text = "SaaS Overview",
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
                                            subtitle = "${data.activeSchools} active",
                                            icon = Icons.Default.Domain,
                                            accentColor = RoyalBlue,
                                            modifier = Modifier.weight(1f),
                                        )
                                        MetricStatCard(
                                            title = "Monthly MRR",
                                            value = ColorUtils.formatPkr(data.monthlyRecurringRevenuePkr),
                                            subtitle = "${data.expiredSubscriptions} expired",
                                            icon = Icons.Default.AttachMoney,
                                            accentColor = SuccessGreen,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        MetricStatCard(
                                            title = "Registered Students",
                                            value = data.totalStudents.toString(),
                                            subtitle = "Across all tenants",
                                            icon = Icons.Default.Groups,
                                            accentColor = TealAccent,
                                            modifier = Modifier.weight(1f),
                                        )
                                        MetricStatCard(
                                            title = "Total Teachers",
                                            value = data.totalTeachers.toString(),
                                            subtitle = "${data.supportRequests.count { it.status == SupportStatus.OPEN.name }} open tickets",
                                            icon = Icons.Default.Badge,
                                            accentColor = WarningAmber,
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
                                        "INACTIVE" to "Inactive",
                                        "EXPIRED" to "Expired (${data.expiredSubscriptions})",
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
                                        title = "No schools onboarded yet",
                                        description = "Tap Add School to create School A (e.g. Al-Noor Public School) and upload its custom logo and colours.",
                                    )
                                }
                            } else {
                                items(filteredSchools, key = { it.id }) { school ->
                                    SchoolTenantCard(
                                        school = school,
                                        onOpenSchool = { onOpenSchool(school) },
                                        onEditBranding = { onEditBranding(school) },
                                        onInviteAdmin = { inviteTargetSchool = school },
                                        onManageSubscription = { subscriptionTargetSchool = school },
                                        onToggleStatus = { statusToggleSchool = school },
                                    )
                                }
                            }
                        } else if (selectedTab == 1) {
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
                                        description = "School onboarding, branding updates, and subscription changes appear here automatically.",
                                    )
                                }
                            } else {
                                items(data.activities, key = { it.id }) { act ->
                                    ActivityRowCard(act)
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = "School Support Requests",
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

    inviteTargetSchool?.let { school ->
        InviteAdminDialog(
            school = school,
            onDismiss = { inviteTargetSchool = null },
            onConfirm = { email ->
                onInviteAdmin(school, email)
                inviteTargetSchool = null
            },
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
        val willActivate = school.status != SchoolStatus.ACTIVE.name
        AlertDialog(
            onDismissRequest = { statusToggleSchool = null },
            title = { Text(if (willActivate) "Activate School?" else "Deactivate School?") },
            text = {
                Text(
                    if (willActivate) {
                        "Restore active access for ${school.name}?"
                    } else {
                        "Deactivating ${school.name} prevents School Admins from modifying school branding while keeping all isolated data intact."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleSchoolStatus(school)
                        statusToggleSchool = null
                    }
                ) {
                    Text(if (willActivate) "Activate" else "Deactivate")
                }
            },
            dismissButton = {
                TextButton(onClick = { statusToggleSchool = null }) { Text("Cancel") }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchoolTenantCard(
    school: School,
    onOpenSchool: () -> Unit,
    onEditBranding: () -> Unit,
    onInviteAdmin: () -> Unit,
    onManageSubscription: () -> Unit,
    onToggleStatus: () -> Unit,
) {
    val primary = ColorUtils.parseColorOrDefault(school.primaryColorHex, RoyalBlue)
    val isActive = school.status == SchoolStatus.ACTIVE.name
    val isExpired = school.subscriptionStatus == SubscriptionStatus.EXPIRED.name

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SchoolLogoAvatar(
                    logoBase64 = school.logoBase64,
                    schoolName = school.name,
                    primaryColorHex = school.primaryColorHex,
                    size = 56.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = school.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(primary)
                        )
                    }
                    Text(
                        text = "${school.code} • ${school.address.ifBlank { "No address" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusPill(
                            text = if (isActive) "Active" else "Inactive",
                            containerColor = if (isActive) SuccessGreen.copy(alpha = 0.12f) else ErrorCrimson.copy(alpha = 0.12f),
                            contentColor = if (isActive) SuccessGreen else ErrorCrimson,
                        )
                        StatusPill(
                            text = "${school.planEnum.label} • ${school.subscriptionStatusEnum.label}",
                            containerColor = if (isExpired) WarningAmber.copy(alpha = 0.14f) else primary.copy(alpha = 0.12f),
                            contentColor = if (isExpired) WarningAmber else primary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Students: ${school.studentCount}/${school.studentLimit}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Teachers: ${school.teacherCount} • Classes: ${school.classCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenSchool,
                    modifier = Modifier.testTag("open_school_${school.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open School")
                }
                OutlinedButton(
                    onClick = onEditBranding,
                    modifier = Modifier.testTag("branding_school_${school.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Branding")
                }
                OutlinedButton(onClick = onInviteAdmin) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Admin")
                }
                OutlinedButton(onClick = onManageSubscription) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Plan")
                }
                IconButton(onClick = onToggleStatus) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = if (isActive) "Deactivate school" else "Activate school",
                        tint = if (isActive) ErrorCrimson else SuccessGreen,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityRowCard(activity: PlatformActivity) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = activity.schoolName.ifBlank { "Platform" },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = activity.action,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = activity.summary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "By ${activity.actorEmail.ifBlank { activity.actorUid }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SupportTicketCard(
    ticket: SupportRequest,
    onManage: () -> Unit,
) {
    val statusColor = when (ticket.status) {
        SupportStatus.RESOLVED.name -> SuccessGreen
        SupportStatus.IN_PROGRESS.name -> WarningAmber
        else -> ErrorCrimson
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ticket.schoolName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                StatusPill(
                    text = SupportStatus.fromRaw(ticket.status).label,
                    containerColor = statusColor.copy(alpha = 0.12f),
                    contentColor = statusColor,
                )
            }
            Text(text = ticket.subject, style = MaterialTheme.typography.titleMedium)
            Text(text = ticket.message, style = MaterialTheme.typography.bodyMedium)
            if (ticket.adminNotes.isNotBlank()) {
                Text(
                    text = "Notes: ${ticket.adminNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedButton(onClick = onManage) {
                Text("Update Ticket")
            }
        }
    }
}

@Composable
private fun InviteAdminDialog(
    school: School,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign School Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Invite a Principal or School Administrator for ${school.name}. When they sign in with Google, they can accept the invite and manage only this school.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Admin Google Email") },
                    placeholder = { Text("principal@school.edu.pk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(email) },
                enabled = email.trim().contains("@"),
            ) {
                Text("Send Invite")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageSubscriptionDialog(
    school: School,
    onDismiss: () -> Unit,
    onSave: (SubscriptionPlan, SubscriptionStatus, Int, Int) -> Unit,
) {
    var selectedPlan by remember { mutableStateOf(school.planEnum) }
    var selectedStatus by remember { mutableStateOf(school.subscriptionStatusEnum) }
    var studentLimitText by remember { mutableStateOf(school.studentLimit.toString()) }
    var monthlyFeeText by remember { mutableStateOf(school.monthlyFeePkr.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subscription • ${school.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Plan", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubscriptionPlan.entries.forEach { plan ->
                        FilterChip(
                            selected = selectedPlan == plan,
                            onClick = {
                                selectedPlan = plan
                                studentLimitText = plan.defaultStudentLimit.toString()
                                monthlyFeeText = plan.defaultMonthlyFeePkr.toString()
                            },
                            label = { Text(plan.label) },
                        )
                    }
                }
                Text("Manual Payment Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SubscriptionStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = studentLimitText,
                    onValueChange = { studentLimitText = it.filter(Char::isDigit) },
                    label = { Text("Student Limit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = monthlyFeeText,
                    onValueChange = { monthlyFeeText = it.filter(Char::isDigit) },
                    label = { Text("Monthly Fee (PKR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = studentLimitText.toIntOrNull()?.coerceIn(1, 100_000)
                        ?: selectedPlan.defaultStudentLimit
                    val fee = monthlyFeeText.toIntOrNull()?.coerceIn(0, 10_000_000)
                        ?: selectedPlan.defaultMonthlyFeePkr
                    onSave(selectedPlan, selectedStatus, limit, fee)
                }
            ) {
                Text("Save Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateSupportDialog(
    ticket: SupportRequest,
    onDismiss: () -> Unit,
    onSave: (SupportStatus, String) -> Unit,
) {
    var status by remember { mutableStateOf(SupportStatus.fromRaw(ticket.status)) }
    var notes by remember { mutableStateOf(ticket.adminNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Support Ticket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(ticket.subject, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SupportStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Resolution Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, notes) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
