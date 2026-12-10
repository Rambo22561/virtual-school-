package com.example.ui.school

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Announcement
import com.example.data.model.School
import com.example.data.model.SchoolAuditLog
import com.example.data.model.SchoolClass
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.SchoolBrandPreviewCard
import com.example.ui.components.SchoolLogoAvatar
import com.example.ui.components.StatusPill
import com.example.ui.superadmin.UiState
import com.example.ui.theme.CampusGridTheme
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SchoolWorkspaceScreen(
    workspaceState: UiState<SchoolWorkspaceData>,
    isSuperAdminViewing: Boolean,
    userRole: UserRole,
    feedback: String?,
    onDismissFeedback: () -> Unit,
    onNavigateBack: (() -> Unit)?,
    onEditBranding: (School) -> Unit,
    onAddClass: (School, String, String, String, String, String) -> Unit,
    onAddStudent: (
        School, String, String, String, String,
        com.example.data.model.GenderOption, String, String, String, String, String, String, String,
    ) -> Unit,
    onToggleStudentStatus: (School, Student) -> Unit,
    onAddTeacher: (
        School, String, String, String, String, String, String, String,
        com.example.data.model.EmploymentStatus,
    ) -> Unit,
    onPostAnnouncement: (School, String, String, String, String) -> Unit,
    onInviteMember: (School, String, UserRole) -> Unit,
    onSubmitSupportRequest: (School, String, String) -> Unit,
    onSignOut: () -> Unit,
) {
    val schoolForTheme = (workspaceState as? UiState.Success)?.data?.school
    CampusGridTheme(
        brandPrimaryHex = schoolForTheme?.primaryColorHex,
        brandSecondaryHex = schoolForTheme?.secondaryColorHex,
    ) {
        var selectedTab by remember { mutableIntStateOf(0) }
        var studentSearch by remember { mutableStateOf("") }

        var showAddStudent by remember { mutableStateOf(false) }
        var showAddClass by remember { mutableStateOf(false) }
        var showAddTeacher by remember { mutableStateOf(false) }
        var showPostAnnouncement by remember { mutableStateOf(false) }
        var showInviteMember by remember { mutableStateOf(false) }
        var showSupportDialog by remember { mutableStateOf(false) }
        var confirmStudentToggle by remember { mutableStateOf<Student?>(null) }

        val canManageSchool = isSuperAdminViewing || userRole == UserRole.SCHOOL_ADMIN
        val canPostNotices = canManageSchool || userRole == UserRole.TEACHER

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(feedback) {
            if (!feedback.isNullOrBlank()) {
                snackbarHostState.showSnackbar(feedback)
                onDismissFeedback()
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier.testTag("workspace_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to schools",
                                )
                            }
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (schoolForTheme != null) {
                                SchoolLogoAvatar(
                                    logoBase64 = schoolForTheme.logoBase64,
                                    schoolName = schoolForTheme.name,
                                    primaryColorHex = schoolForTheme.primaryColorHex,
                                    size = 38.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    text = schoolForTheme?.name ?: "School Workspace",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isSuperAdminViewing) "Super Admin View • Isolated Tenant"
                                    else "${userRole.label} Portal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Overview") },
                        label = { Text("Overview") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Groups, contentDescription = "Students") },
                        label = { Text("Students") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Class, contentDescription = "Academics") },
                        label = { Text("Academics") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Campaign, contentDescription = "More") },
                        label = { Text("Settings") },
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
                when (workspaceState) {
                    UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.widthIn(max = 600.dp).padding(20.dp)) {
                            EmptyStateCard(
                                icon = Icons.Default.WarningAmber,
                                title = "Unable to open school workspace",
                                description = workspaceState.message,
                            )
                        }
                    }
                    is UiState.Success -> {
                        val data = workspaceState.data
                        val school = data.school
                        val filteredStudents = remember(data.students, studentSearch) {
                            if (studentSearch.isBlank()) data.students
                            else data.students.filter {
                                it.fullName.contains(studentSearch, ignoreCase = true) ||
                                    it.admissionNumber.contains(studentSearch, ignoreCase = true) ||
                                    it.gradeLevel.contains(studentSearch, ignoreCase = true)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            when (selectedTab) {
                                0 -> {
                                    item {
                                        SchoolBrandPreviewCard(
                                            schoolName = school.name,
                                            schoolCode = school.code,
                                            primaryHex = school.primaryColorHex,
                                            secondaryHex = school.secondaryColorHex,
                                            logoBase64 = school.logoBase64,
                                            subtitle = "${school.planEnum.label} Plan • ${school.subscriptionStatusEnum.label}",
                                        )
                                    }

                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            MetricStatCard(
                                                title = "Students",
                                                value = data.students.count { it.status == "ACTIVE" }.toString(),
                                                subtitle = "Limit ${school.studentLimit}",
                                                icon = Icons.Default.Groups,
                                                accentColor = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            MetricStatCard(
                                                title = "Teachers",
                                                value = data.teachers.size.toString(),
                                                subtitle = "${data.classes.size} classes",
                                                icon = Icons.Default.Badge,
                                                accentColor = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    item {
                                        SchoolContactCard(school)
                                    }

                                    if (canManageSchool) {
                                        item {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    onClick = { showAddStudent = true },
                                                    modifier = Modifier.testTag("add_student_button"),
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Admit Student")
                                                }
                                                OutlinedButton(
                                                    onClick = { showAddClass = true },
                                                    modifier = Modifier.testTag("add_class_button"),
                                                ) {
                                                    Text("Add Class")
                                                }
                                                OutlinedButton(
                                                    onClick = { showAddTeacher = true },
                                                    modifier = Modifier.testTag("add_teacher_button"),
                                                ) {
                                                    Text("Add Teacher")
                                                }
                                                OutlinedButton(onClick = { onEditBranding(school) }) {
                                                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Edit Branding")
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "School Announcements",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (canPostNotices) {
                                                TextButton(onClick = { showPostAnnouncement = true }) {
                                                    Text("+ Publish")
                                                }
                                            }
                                        }
                                    }

                                    if (data.announcements.isEmpty()) {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Default.Campaign,
                                                title = "No announcements for ${school.name}",
                                                description = "School-wide and class notices posted here stay strictly inside ${school.name}.",
                                            )
                                        }
                                    } else {
                                        items(data.announcements.take(5), key = { it.id }) { ann ->
                                            AnnouncementCard(ann)
                                        }
                                    }
                                }

                                1 -> {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Students (${filteredStudents.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (canManageSchool) {
                                                Button(
                                                    onClick = { showAddStudent = true },
                                                    modifier = Modifier.testTag("students_tab_add_button"),
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Admit")
                                                }
                                            }
                                        }
                                    }
                                    item {
                                        OutlinedTextField(
                                            value = studentSearch,
                                            onValueChange = { studentSearch = it },
                                            label = { Text("Search by student name, admission no., or grade") },
                                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (filteredStudents.isEmpty()) {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Default.Groups,
                                                title = "No student records in ${school.name}",
                                                description = "Admitted students belong exclusively to ${school.name} and never appear in other schools.",
                                            )
                                        }
                                    } else {
                                        items(filteredStudents, key = { it.id }) { student ->
                                            StudentCard(
                                                student = student,
                                                canManage = canManageSchool,
                                                onToggleStatus = { confirmStudentToggle = student },
                                            )
                                        }
                                    }
                                }

                                2 -> {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Classes & Sections (${data.classes.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (canManageSchool) {
                                                OutlinedButton(onClick = { showAddClass = true }) {
                                                    Text("+ Class")
                                                }
                                            }
                                        }
                                    }
                                    if (data.classes.isEmpty()) {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Default.Class,
                                                title = "No classes created yet",
                                                description = "Supports Playgroup, Nursery, Kindergarten, and Grades 1–12 with sections A–D.",
                                            )
                                        }
                                    } else {
                                        items(data.classes, key = { it.id }) { cls ->
                                            SchoolClassCard(cls)
                                        }
                                    }

                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "Teachers (${data.teachers.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (canManageSchool) {
                                                OutlinedButton(onClick = { showAddTeacher = true }) {
                                                    Text("+ Teacher")
                                                }
                                            }
                                        }
                                    }
                                    if (data.teachers.isEmpty()) {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Default.Badge,
                                                title = "No teachers added yet",
                                                description = "Add faculty members and assign their subjects and classes.",
                                            )
                                        }
                                    } else {
                                        items(data.teachers, key = { it.id }) { teacher ->
                                            TeacherCard(teacher)
                                        }
                                    }
                                }

                                3 -> {
                                    item {
                                        Card(
                                            shape = MaterialTheme.shapes.medium,
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Text(
                                                    text = "School Branding & Administration",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = "Tenant ID: ${school.id} • Primary: ${school.primaryColorHex} • Secondary: ${school.secondaryColorHex}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    if (canManageSchool) {
                                                        Button(onClick = { onEditBranding(school) }) {
                                                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Edit Logo & Colors")
                                                        }
                                                        OutlinedButton(onClick = { showInviteMember = true }) {
                                                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Invite Staff / Parent")
                                                        }
                                                    }
                                                    OutlinedButton(onClick = { showSupportDialog = true }) {
                                                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Contact Support")
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    item {
                                        Text(
                                            text = "Isolated Audit Trail (${data.auditLogs.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    if (data.auditLogs.isEmpty()) {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Default.History,
                                                title = "No audit logs yet",
                                                description = "All student admissions, teacher updates, and branding changes are recorded immutably.",
                                            )
                                        }
                                    } else {
                                        items(data.auditLogs.take(25), key = { it.id }) { log ->
                                            AuditLogCard(log)
                                        }
                                    }
                                }
                            }
                        }

                        if (showAddStudent) {
                            AddStudentDialog(
                                onDismiss = { showAddStudent = false },
                                onSave = { adm, full, guard, dob, gen, grade, sec, phone, email, addr, admDate, prev ->
                                    onAddStudent(
                                        school, adm, full, guard, dob, gen, grade, sec, phone, email, addr, admDate, prev
                                    )
                                    showAddStudent = false
                                },
                            )
                        }

                        if (showAddClass) {
                            AddClassDialog(
                                onDismiss = { showAddClass = false },
                                onSave = { grade, sec, year, teacher, subj ->
                                    onAddClass(school, grade, sec, year, teacher, subj)
                                    showAddClass = false
                                },
                            )
                        }

                        if (showAddTeacher) {
                            AddTeacherDialog(
                                onDismiss = { showAddTeacher = false },
                                onSave = { name, phone, email, qual, subj, cls, joinDate, status ->
                                    onAddTeacher(school, name, phone, email, qual, subj, cls, joinDate, status)
                                    showAddTeacher = false
                                },
                            )
                        }

                        if (showPostAnnouncement) {
                            PostAnnouncementDialog(
                                onDismiss = { showPostAnnouncement = false },
                                onPublish = { title, body, targetRole, targetClass ->
                                    onPostAnnouncement(school, title, body, targetRole, targetClass)
                                    showPostAnnouncement = false
                                },
                            )
                        }

                        if (showInviteMember) {
                            InviteSchoolMemberDialog(
                                schoolName = school.name,
                                onDismiss = { showInviteMember = false },
                                onInvite = { email, role ->
                                    onInviteMember(school, email, role)
                                    showInviteMember = false
                                },
                            )
                        }

                        if (showSupportDialog) {
                            SupportTicketDialog(
                                schoolName = school.name,
                                onDismiss = { showSupportDialog = false },
                                onSubmit = { subject, message ->
                                    onSubmitSupportRequest(school, subject, message)
                                    showSupportDialog = false
                                },
                            )
                        }

                        confirmStudentToggle?.let { student ->
                            val isActivating = student.status != "ACTIVE"
                            AlertDialog(
                                onDismissRequest = { confirmStudentToggle = null },
                                title = { Text(if (isActivating) "Reactivate Student?" else "Deactivate Student?") },
                                text = {
                                    Text("Confirm updating ${student.fullName} (${student.admissionNumber})? This action is recorded in the school's audit log.")
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            onToggleStudentStatus(school, student)
                                            confirmStudentToggle = null
                                        }
                                    ) {
                                        Text(if (isActivating) "Reactivate" else "Deactivate")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmStudentToggle = null }) { Text("Cancel") }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolContactCard(school: School) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("School Contact & Isolation Profile", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = "Address", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(school.address.ifBlank { "Address not set" }, style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Phone, contentDescription = "Phone", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(school.phone.ifBlank { "Phone not set" }, style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Email, contentDescription = "Email", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(school.email.ifBlank { "Email not set" }, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StudentCard(
    student: Student,
    canManage: Boolean,
    onToggleStatus: () -> Unit,
) {
    val active = student.status == "ACTIVE"
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "${student.admissionNumber} • ${student.gradeLevel} - ${student.section}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Guardian: ${student.guardianName} ${if (student.parentPhone.isNotBlank()) "• ${student.parentPhone}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    text = if (active) "Active" else "Inactive",
                    containerColor = if (active) SuccessGreen.copy(alpha = 0.12f) else ErrorCrimson.copy(alpha = 0.12f),
                    contentColor = if (active) SuccessGreen else ErrorCrimson,
                )
                if (canManage) {
                    TextButton(onClick = onToggleStatus) {
                        Text(if (active) "Deactivate" else "Reactivate")
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolClassCard(cls: SchoolClass) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${cls.gradeLevel} • Section ${cls.section}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    text = cls.academicYear,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (cls.classTeacherName.isNotBlank()) {
                Text("Class Teacher: ${cls.classTeacherName}", style = MaterialTheme.typography.bodySmall)
            }
            if (cls.subjectsSummary.isNotBlank()) {
                Text(
                    text = cls.subjectsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TeacherCard(teacher: Teacher) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(teacher.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill(
                    text = teacher.employmentStatus,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            if (teacher.qualification.isNotBlank()) {
                Text(teacher.qualification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (teacher.assignedSubjects.isNotBlank() || teacher.assignedClasses.isNotBlank()) {
                Text(
                    text = listOf(teacher.assignedSubjects, teacher.assignedClasses).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AnnouncementCard(announcement: Announcement) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(announcement.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill(
                    text = announcement.targetRole,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(announcement.body, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Posted by ${announcement.authorName} (${announcement.authorRole})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuditLogCard(log: SchoolAuditLog) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(log.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(log.entityType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(log.summary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Actor: ${log.actorEmail.ifBlank { log.actorUid }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
