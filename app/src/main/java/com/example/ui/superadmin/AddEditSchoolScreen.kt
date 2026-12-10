package com.example.ui.superadmin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.School
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SubscriptionStatus
import com.example.ui.components.ColorSwatchPicker
import com.example.ui.components.SchoolBrandPreviewCard
import com.example.ui.components.SchoolLogoAvatar
import com.example.util.ColorUtils
import com.example.util.ImageEncodingUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditSchoolScreen(
    existingSchool: School?,
    isSubmitting: Boolean,
    onNavigateBack: () -> Unit,
    onCreateSchool: (
        name: String,
        code: String,
        primaryHex: String,
        secondaryHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        plan: SubscriptionPlan,
        subscriptionStatus: SubscriptionStatus,
    ) -> Unit,
    onUpdateBranding: (
        school: School,
        name: String,
        code: String,
        primaryHex: String,
        secondaryHex: String,
        address: String,
        phone: String,
        email: String,
        logoBase64: String?,
        removeLogo: Boolean,
    ) -> Unit,
) {
    val isEdit = existingSchool != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(existingSchool) { mutableStateOf(existingSchool?.name ?: "") }
    var code by remember(existingSchool) { mutableStateOf(existingSchool?.code ?: "") }
    var primaryHex by remember(existingSchool) { mutableStateOf(existingSchool?.primaryColorHex ?: "#1565C0") }
    var secondaryHex by remember(existingSchool) { mutableStateOf(existingSchool?.secondaryColorHex ?: "#00897B") }
    var address by remember(existingSchool) { mutableStateOf(existingSchool?.address ?: "") }
    var phone by remember(existingSchool) { mutableStateOf(existingSchool?.phone ?: "") }
    var email by remember(existingSchool) { mutableStateOf(existingSchool?.email ?: "") }
    var logoBase64 by remember(existingSchool) { mutableStateOf(existingSchool?.logoBase64) }
    var removeLogo by remember(existingSchool) { mutableStateOf(false) }
    var selectedPlan by remember(existingSchool) {
        mutableStateOf(existingSchool?.planEnum ?: SubscriptionPlan.STANDARD)
    }
    var selectedSubStatus by remember(existingSchool) {
        mutableStateOf(existingSchool?.subscriptionStatusEnum ?: SubscriptionStatus.ACTIVE)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            validationError = null
            scope.launch {
                ImageEncodingUtils.encodeLogoToBase64(context, uri)
                    .onSuccess { encoded ->
                        logoBase64 = encoded
                        removeLogo = false
                        isProcessingImage = false
                    }
                    .onFailure { err ->
                        validationError = err.localizedMessage ?: "Failed to process selected logo."
                        isProcessingImage = false
                    }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "School Branding & Details" else "Add New School",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Live Brand Preview
                SchoolBrandPreviewCard(
                    schoolName = name,
                    schoolCode = code,
                    primaryHex = primaryHex,
                    secondaryHex = secondaryHex,
                    logoBase64 = if (removeLogo) null else logoBase64,
                    subtitle = address.ifBlank { "Live Tenant Branding Preview" },
                )

                // Logo Upload Card
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "School Logo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            SchoolLogoAvatar(
                                logoBase64 = if (removeLogo) null else logoBase64,
                                schoolName = name.ifBlank { "School" },
                                primaryColorHex = primaryHex,
                                size = 68.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isProcessingImage && !isSubmitting,
                                    modifier = Modifier.testTag("upload_logo_button"),
                                ) {
                                    if (isProcessingImage) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = "Upload Logo",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Upload School Logo")
                                    }
                                }
                                if (!logoBase64.isNullOrBlank() && !removeLogo) {
                                    OutlinedButton(
                                        onClick = {
                                            logoBase64 = null
                                            removeLogo = true
                                        },
                                        modifier = Modifier.testTag("remove_logo_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove Logo",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Use Default Crest")
                                    }
                                }
                            }
                        }
                    }
                }

                // School Identity & Contact Details
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "School Identity & Contact",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("School Name *") },
                            placeholder = { Text("e.g., Al-Noor Public School") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("school_name_input"),
                        )
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().take(20) },
                            label = { Text("Short School Code *") },
                            placeholder = { Text("e.g., ANPS") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("school_code_input"),
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Campus Address") },
                            placeholder = { Text("e.g., Gulberg III, Lahore") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("school_address_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone") },
                                placeholder = { Text("+92-42-...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("school_phone_input"),
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Official Email") },
                                placeholder = { Text("info@school.edu.pk") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("school_email_input"),
                            )
                        }
                    }
                }

                // Brand Colors
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "School Brand Colours",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        ColorSwatchPicker(
                            selectedPrimaryHex = primaryHex,
                            selectedSecondaryHex = secondaryHex,
                            onSelectPreset = { preset ->
                                primaryHex = preset.primaryHex
                                secondaryHex = preset.secondaryHex
                            },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = primaryHex,
                                onValueChange = { primaryHex = it.take(7) },
                                label = { Text("Primary Hex") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("primary_hex_input"),
                            )
                            OutlinedTextField(
                                value = secondaryHex,
                                onValueChange = { secondaryHex = it.take(7) },
                                label = { Text("Secondary Hex") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("secondary_hex_input"),
                            )
                        }
                    }
                }

                // Subscription Plan (on Create)
                if (!isEdit) {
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
                                text = "Subscription Plan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubscriptionPlan.entries.forEach { plan ->
                                    FilterChip(
                                        selected = selectedPlan == plan,
                                        onClick = { selectedPlan = plan },
                                        label = {
                                            Text("${plan.label} (${ColorUtils.formatPkr(plan.defaultMonthlyFeePkr.toLong())}/mo)")
                                        },
                                    )
                                }
                            }
                            Text(
                                text = selectedPlan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SubscriptionStatus.entries.forEach { st ->
                                    FilterChip(
                                        selected = selectedSubStatus == st,
                                        onClick = { selectedSubStatus = st },
                                        label = { Text(st.label) },
                                    )
                                }
                            }
                        }
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        val trimmedCode = code.trim()
                        when {
                            trimmedName.length < 2 -> validationError = "Enter a school name (at least 2 characters)."
                            trimmedCode.length < 2 -> validationError = "Enter a short school code (at least 2 characters)."
                            !ColorUtils.isValidHex(primaryHex) -> validationError = "Primary color must be a #RRGGBB hex code."
                            !ColorUtils.isValidHex(secondaryHex) -> validationError = "Secondary color must be a #RRGGBB hex code."
                            else -> {
                                validationError = null
                                if (existingSchool == null) {
                                    onCreateSchool(
                                        trimmedName,
                                        trimmedCode,
                                        primaryHex,
                                        secondaryHex,
                                        address,
                                        phone,
                                        email,
                                        logoBase64,
                                        selectedPlan,
                                        selectedSubStatus,
                                    )
                                } else {
                                    onUpdateBranding(
                                        existingSchool,
                                        trimmedName,
                                        trimmedCode,
                                        primaryHex,
                                        secondaryHex,
                                        address,
                                        phone,
                                        email,
                                        logoBase64,
                                        removeLogo,
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isSubmitting && !isProcessingImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_school_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEdit) "Save School Branding" else "Create School Tenant")
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
