package com.example.ui.school

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicCatalog
import com.example.data.model.EmploymentStatus
import com.example.data.model.GenderOption
import com.example.data.model.UserRole

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStudentDialog(
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit,
) {
    var admissionNumber by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(GenderOption.MALE) }
    var gradeLevel by remember { mutableStateOf("Grade 1") }
    var section by remember { mutableStateOf("A") }
    var parentPhone by remember { mutableStateOf("") }
    var parentEmail by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var admissionDate by remember { mutableStateOf("2026-04-01") }
    var previousRecord by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admit Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = admissionNumber,
                    onValueChange = { admissionNumber = it },
                    label = { Text("Admission No. *") },
                    placeholder = { Text("e.g. AN-2026-001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Father / Guardian Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Gender", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GenderOption.entries.forEach { opt ->
                        FilterChip(
                            selected = gender == opt,
                            onClick = { gender = opt },
                            label = { Text(opt.label) },
                        )
                    }
                }
                Text("Class (Playgroup – Grade 12)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicCatalog.gradeLevels.forEach { lvl ->
                        FilterChip(
                            selected = gradeLevel == lvl,
                            onClick = { gradeLevel = lvl },
                            label = { Text(lvl) },
                        )
                    }
                }
                Text("Section", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicCatalog.sections.forEach { sec ->
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text(sec) },
                        )
                    }
                }
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("Parent Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = parentEmail,
                    onValueChange = { parentEmail = it },
                    label = { Text("Parent Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Home Address") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = admissionDate,
                    onValueChange = { admissionDate = it },
                    label = { Text("Admission Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = previousRecord,
                    onValueChange = { previousRecord = it },
                    label = { Text("Previous Academic Record") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        admissionNumber,
                        fullName,
                        guardianName,
                        dob,
                        gender,
                        gradeLevel,
                        section,
                        parentPhone,
                        parentEmail,
                        address,
                        admissionDate,
                        previousRecord,
                    )
                },
                enabled = admissionNumber.isNotBlank() && fullName.trim().length >= 2 && guardianName.trim().length >= 2,
            ) {
                Text("Save Student")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddClassDialog(
    onDismiss: () -> Unit,
    onSave: (
        gradeLevel: String,
        section: String,
        academicYear: String,
        classTeacherName: String,
        subjectsSummary: String,
    ) -> Unit,
) {
    var gradeLevel by remember { mutableStateOf("Playgroup") }
    var section by remember { mutableStateOf("A") }
    var academicYear by remember { mutableStateOf("2026-2027") }
    var teacherName by remember { mutableStateOf("") }
    var subjects by remember { mutableStateOf("English, Urdu, Mathematics, Islamiyat") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Class & Section") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Grade Level", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicCatalog.gradeLevels.forEach { lvl ->
                        FilterChip(
                            selected = gradeLevel == lvl,
                            onClick = { gradeLevel = lvl },
                            label = { Text(lvl) },
                        )
                    }
                }
                Text("Section", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicCatalog.sections.forEach { sec ->
                        FilterChip(
                            selected = section == sec,
                            onClick = { section = sec },
                            label = { Text(sec) },
                        )
                    }
                }
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Academic Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = teacherName,
                    onValueChange = { teacherName = it },
                    label = { Text("Class Teacher") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subjects,
                    onValueChange = { subjects = it },
                    label = { Text("Subjects") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(gradeLevel, section, academicYear, teacherName, subjects) }) {
                Text("Create Class")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTeacherDialog(
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        email: String,
        qualification: String,
        assignedSubjects: String,
        assignedClasses: String,
        joiningDate: String,
        employmentStatus: EmploymentStatus,
    ) -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf("") }
    var subjects by remember { mutableStateOf("") }
    var classes by remember { mutableStateOf("") }
    var joiningDate by remember { mutableStateOf("2026-04-01") }
    var status by remember { mutableStateOf(EmploymentStatus.ACTIVE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Teacher") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = qualification,
                    onValueChange = { qualification = it },
                    label = { Text("Qualification") },
                    placeholder = { Text("e.g. M.Sc. Mathematics, B.Ed.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = subjects,
                    onValueChange = { subjects = it },
                    label = { Text("Assigned Subjects") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = classes,
                    onValueChange = { classes = it },
                    label = { Text("Assigned Classes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    label = { Text("Joining Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmploymentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName, phone, email, qualification, subjects, classes, joiningDate, status) },
                enabled = fullName.trim().length >= 2,
            ) {
                Text("Save Teacher")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostAnnouncementDialog(
    onDismiss: () -> Unit,
    onPublish: (title: String, body: String, targetRole: String, targetClass: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var targetRole by remember { mutableStateOf("ALL") }
    var targetClass by remember { mutableStateOf("All Classes") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Audience", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "TEACHERS", "PARENTS", "STUDENTS").forEach { role ->
                        FilterChip(
                            selected = targetRole == role,
                            onClick = { targetRole = role },
                            label = { Text(role) },
                        )
                    }
                }
                OutlinedTextField(
                    value = targetClass,
                    onValueChange = { targetClass = it },
                    label = { Text("Target Class (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title, body, targetRole, targetClass) },
                enabled = title.trim().length >= 2 && body.trim().length >= 2,
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InviteSchoolMemberDialog(
    schoolName: String,
    onDismiss: () -> Unit,
    onInvite: (email: String, role: UserRole) -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.TEACHER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invite Member to $schoolName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Role", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(UserRole.SCHOOL_ADMIN, UserRole.TEACHER, UserRole.PARENT, UserRole.STUDENT).forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onInvite(email, role) },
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

@Composable
fun SupportTicketDialog(
    schoolName: String,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, message: String) -> Unit,
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contact Platform Support") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("School: $schoolName", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe your request *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(subject, message) },
                enabled = subject.trim().length >= 2 && message.trim().length >= 2,
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
