package com.example.ui.superadmin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlatformActivity
import com.example.data.model.School
import com.example.data.model.SchoolStatus
import com.example.data.model.SubscriptionStatus
import com.example.data.model.SupportRequest
import com.example.data.model.SupportStatus
import com.example.ui.components.SchoolLogoAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.util.ColorUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminRevenueHeroCard(
    data: SuperAdminDashboardData,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyDeep, RoyalBlue)
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MONTHLY RECURRING REVENUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ColorUtils.formatPkr(data.monthlyRecurringRevenuePkr),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = "Platform Revenue Trend",
                                tint = Color.White,
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        text = "ARR ${ColorUtils.formatPkr(data.annualProjectedRevenuePkr)}",
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                    )
                    StatusPill(
                        text = "ARPU ${ColorUtils.formatPkr(data.averageRevenuePerSchoolPkr)}/mo",
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White,
                    )
                    StatusPill(
                        text = "${data.activeSubscriptions} Active Subs",
                        containerColor = TealAccent.copy(alpha = 0.85f),
                        contentColor = Color.White,
                    )
                    if (data.trialSubscriptions > 0) {
                        StatusPill(
                            text = "${data.trialSubscriptions} Trial",
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RevenueByPlanCard(
    planMetrics: List<PlanRevenueMetric>,
    totalRevenuePkr: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AttachMoney,
                    contentDescription = "Revenue breakdown by plan",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Revenue & Subscriptions by Plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            planMetrics.forEach { metric ->
                val share = if (totalRevenuePkr > 0) {
                    (metric.monthlyRevenuePkr.toFloat() / totalRevenuePkr.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${metric.plan.label} (${metric.activeSubCount}/${metric.schoolCount} active)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = ColorUtils.formatPkr(metric.monthlyRevenuePkr),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { share },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = RoyalBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolTenantCard(
    school: School,
    adminCount: Int,
    pendingInviteCount: Int,
    onOpenSchool: () -> Unit,
    onEditBranding: () -> Unit,
    onManageAdmins: () -> Unit,
    onManageSubscription: () -> Unit,
    onToggleStatus: () -> Unit,
) {
    val primary = ColorUtils.parseColorOrDefault(school.primaryColorHex, RoyalBlue)
    val isActive = school.status == SchoolStatus.ACTIVE.name
    val isExpired = school.subscriptionStatus == SubscriptionStatus.EXPIRED.name
    val usageRatio = if (school.studentLimit > 0L) {
        (school.studentCount.toFloat() / school.studentLimit.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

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
                        text = "${school.code} • ${school.address.ifBlank { "No campus address" }}",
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
                        StatusPill(
                            text = "${ColorUtils.formatPkr(school.monthlyFeePkr)}/mo",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Students: ${school.studentCount} / ${school.studentLimit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Teachers: ${school.teacherCount} • Classes: ${school.classCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { usageRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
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
                OutlinedButton(
                    onClick = onManageAdmins,
                    modifier = Modifier.testTag("admins_school_${school.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val adminBadge = adminCount + pendingInviteCount
                    Text(if (adminBadge > 0) "Admins ($adminBadge)" else "Admins")
                }
                OutlinedButton(
                    onClick = onManageSubscription,
                    modifier = Modifier.testTag("plan_school_${school.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Plan")
                }
                IconButton(
                    onClick = onToggleStatus,
                    modifier = Modifier.testTag("toggle_school_${school.id}"),
                ) {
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
fun SubscriptionBillingCard(
    school: School,
    onManageSubscription: () -> Unit,
    onToggleStatus: () -> Unit,
) {
    val subStatus = school.subscriptionStatusEnum
    val statusColor = when (subStatus) {
        SubscriptionStatus.ACTIVE -> SuccessGreen
        SubscriptionStatus.TRIAL -> RoyalBlue
        SubscriptionStatus.EXPIRED -> ErrorCrimson
        SubscriptionStatus.PENDING_VERIFICATION -> WarningAmber
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SchoolLogoAvatar(
                logoBase64 = school.logoBase64,
                schoolName = school.name,
                primaryColorHex = school.primaryColorHex,
                size = 48.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = school.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${school.planEnum.label} • ${ColorUtils.formatPkr(school.monthlyFeePkr)}/mo • Limit ${school.studentLimit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = subStatus.label,
                        containerColor = statusColor.copy(alpha = 0.12f),
                        contentColor = statusColor,
                    )
                    if (school.status != SchoolStatus.ACTIVE.name) {
                        StatusPill(
                            text = "Account Inactive",
                            containerColor = ErrorCrimson.copy(alpha = 0.12f),
                            contentColor = ErrorCrimson,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onManageSubscription,
                    modifier = Modifier.testTag("billing_manage_${school.id}"),
                ) {
                    Text("Update")
                }
                if (subStatus == SubscriptionStatus.EXPIRED && school.status == SchoolStatus.ACTIVE.name) {
                    OutlinedButton(onClick = onToggleStatus) {
                        Text("Suspend")
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityRowCard(activity: PlatformActivity) {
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
fun SupportTicketCard(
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
            OutlinedButton(
                onClick = onManage,
                modifier = Modifier.testTag("manage_ticket_${ticket.id}"),
            ) {
                Text("Update Ticket")
            }
        }
    }
}
