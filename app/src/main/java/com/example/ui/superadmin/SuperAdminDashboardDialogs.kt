package com.example.ui.superadmin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun ManageSchoolAdminsDialog(
    school: School,
    admins: List<Membership>,
    pendingInvites: List<SchoolInvite>,
    onDismiss: () -> Unit,
    onInviteAdmin: (String) -> Unit,
    onRevokeInvite: (SchoolInvite) -> Unit,
    onToggleAdminMembership: (Membership) -> Unit,
) {
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admins • ${school.name}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Invite a Principal or School Administrator by Google email. They will only access ${school.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Admin Google Email") },
                    placeholder = { Text("principal@school.edu.pk") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_admin_email_input"),
                )
                Button(
                    onClick = {
                        onInviteAdmin(email)
                        email = ""
                    },
                    enabled = email.trim().contains("@"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_admin_invite_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send School Admin Invite")
                }

                if (admins.isNotEmpty() || pendingInvites.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                if (admins.isNotEmpty()) {
                    Text(
                        text = "Assigned School Admins (${admins.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    admins.forEach { admin ->
                        val isActive = admin.status == "ACTIVE"
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = admin.userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    StatusPill(
                                        text = if (isActive) "Active" else "Suspended",
                                        containerColor = (if (isActive) SuccessGreen else ErrorCrimson).copy(alpha = 0.12f),
                                        contentColor = if (isActive) SuccessGreen else ErrorCrimson,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleAdminMembership(admin) },
                                    modifier = Modifier.testTag("toggle_admin_${admin.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                                        contentDescription = if (isActive) "Suspend admin access" else "Restore admin access",
                                        tint = if (isActive) ErrorCrimson else SuccessGreen,
                                    )
                                }
                            }
                        }
                    }
                }

                if (pendingInvites.isNotEmpty()) {
                    Text(
                        text = "Pending Invites (${pendingInvites.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    pendingInvites.forEach { invite ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = WarningAmber.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = invite.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "Awaiting Google Sign-In",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningAmber,
                                    )
                                }
                                IconButton(
                                    onClick = { onRevokeInvite(invite) },
                                    modifier = Modifier.testTag("revoke_invite_${invite.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Revoke invite",
                                        tint = ErrorCrimson,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageSubscriptionDialog(
    school: School,
    onDismiss: () -> Unit,
    onSave: (SubscriptionPlan, SubscriptionStatus, Int, Int) -> Unit,
) {
    var selectedPlan by remember(school) { mutableStateOf(school.planEnum) }
    var selectedStatus by remember(school) { mutableStateOf(school.subscriptionStatusEnum) }
    var studentLimitText by remember(school) { mutableStateOf(school.studentLimit.toString()) }
    var monthlyFeeText by remember(school) { mutableStateOf(school.monthlyFeePkr.toString()) }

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
                Text("Subscription Status", style = MaterialTheme.typography.labelLarge)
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
                    modifier = Modifier.fillMaxWidth().testTag("subscription_limit_input"),
                )
                OutlinedTextField(
                    value = monthlyFeeText,
                    onValueChange = { monthlyFeeText = it.filter(Char::isDigit) },
                    label = { Text("Monthly Fee (PKR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subscription_fee_input"),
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
                },
                modifier = Modifier.testTag("save_subscription_button"),
            ) {
                Text("Save Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ToggleSchoolStatusDialog(
    school: School,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val willActivate = school.status != SchoolStatus.ACTIVE.name
    AlertDialog(
        onDismissRequest = onDismiss,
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
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_toggle_school_button"),
            ) {
                Text(if (willActivate) "Activate" else "Deactivate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateSupportDialog(
    ticket: SupportRequest,
    onDismiss: () -> Unit,
    onSave: (SupportStatus, String) -> Unit,
) {
    var status by remember(ticket) { mutableStateOf(SupportStatus.fromRaw(ticket.status)) }
    var notes by remember(ticket) { mutableStateOf(ticket.adminNotes) }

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
                    modifier = Modifier.fillMaxWidth().testTag("support_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, notes) },
                modifier = Modifier.testTag("save_support_ticket_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
