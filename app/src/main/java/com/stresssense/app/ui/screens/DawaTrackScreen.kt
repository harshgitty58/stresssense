package com.stresssense.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.*
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.stresssense.app.data.model.CheckUpAppointment
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.stresssense.app.data.model.MedicalUpdate
import com.stresssense.app.data.model.Medicine
import com.stresssense.app.ui.components.AppCard
import com.stresssense.app.ui.components.SectionHeader
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.DawaTrackUiState

import com.stresssense.app.viewmodel.PrescriptionStatus
import com.stresssense.app.viewmodel.PrescriptionTemplate

@Composable
fun DawaTrackScreen(
    state: DawaTrackUiState,
    onSearch: (String) -> Unit,
    onGeneratePrescription: (String) -> Unit,
    onClearPrescription: () -> Unit,
    onSaveMedicine: (Context, com.stresssense.app.data.model.SavedMedicine) -> Unit,
    onRemoveMedicine: (com.stresssense.app.data.model.SavedMedicine) -> Unit,
    onRefreshAlarms: (Context) -> Unit,
    onSavePrescription: (Context, com.stresssense.app.data.model.Prescription, List<com.stresssense.app.data.model.PrescriptionMedicineEntry>, Uri?) -> Unit,
    onInitPlaces: (Context) -> Unit,
    onSearchPlaces: (String) -> Unit,
    onSaveCheckup: (Context, CheckUpAppointment) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var medicinePickerQuery by remember { mutableStateOf("") }
    var showChatbot by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    var showCheckupDialog by remember { mutableStateOf(false) }
    var showAddPrescriptionModal by remember { mutableStateOf(false) }
    var showMedicinePickerDialog by remember { mutableStateOf(false) }

    var selectedMedicineForSaving by remember { mutableStateOf<Medicine?>(null) }

    // Re-sync local alarms when Supabase data is loaded
    LaunchedEffect(state.savedMedicines) {
        if (state.savedMedicines.isNotEmpty()) {
            onRefreshAlarms(context)
        }
    }

    // Init Places
    LaunchedEffect(Unit) {
        onInitPlaces(context)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 100.dp)
        ) {
            item {
                Text(
                    text = "DawaTrack",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Smart Medical Companion",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted)
                )
            }

            // 🔍 Live Search
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { 
                        searchQuery = it
                        onSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search your medicines...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TealPrimary) },
                    trailingIcon = {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                        } else if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { 
                                searchQuery = ""
                                onSearch("")
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = null, tint = TextMuted)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealPrimary,
                        unfocusedBorderColor = BorderColor,
                        focusedContainerColor = Surface2,
                        unfocusedContainerColor = Surface2
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }

            // ⚡ Detailed Search Results (Expandable)
            if (searchQuery.isNotEmpty()) {
                item { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader("Search Results")
                        Spacer(Modifier.width(8.dp))
                        if (!state.isLoading) {
                            Text("(${state.medicines.size} found)", style = MaterialTheme.typography.labelSmall.copy(color = TealPrimary))
                        }
                    }
                }
                
                if (state.medicines.isEmpty() && !state.isLoading) {
                    item { 
                        Text(
                            "No matching medicines found in library.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(state.medicines) { med ->
                        ExpandableMedicineCard(
                            med = med,
                            onSaveClick = { selectedMedicineForSaving = it }
                        )
                    }
                }
            }

            // 📅 Medicine Expiry Reminders
            item { 
                MedicineExpiryCard(
                    savedMedicines = state.savedMedicines,
                    onViewClick = { showExpiryDialog = true },
                    onAddClick = {
                        showMedicinePickerDialog = true
                    }
                )
            }

            // 📝 Prescription Reminders
            item {
                PrescriptionReminderCard(
                    hasActivePrescription = state.activePrescription != null,
                    onAddClick = { showAddPrescriptionModal = true }
                )
            }

            // 🏥 Checkup Reminders
            item {
                CheckupReminderCard(
                    upcomingCheckups = state.checkups,
                    onScheduleClick = { showCheckupDialog = true }
                )
            }
        }

        // 🤖 DawaDost AI Chatbot Icon
        FloatingActionButton(
            onClick = { showChatbot = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = TealPrimary,
            contentColor = Color.White,
            shape = CircleShape
        ) {
            Text("🤖", fontSize = 24.sp)
        }

        // Chatbot UI
        AnimatedVisibility(
            visible = showChatbot,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            DawaDostChat(onClose = { showChatbot = false })
        }

        // ── Prescription Dialog ──
        if (showAddPrescriptionModal) {
            RealPrescriptionModal(
                onDismiss = { showAddPrescriptionModal = false },
                onSave = { prescription, medicines, imageUri ->
                    onSavePrescription(context, prescription, medicines, imageUri)
                    showAddPrescriptionModal = false
                }
            )
        }
        if (showExpiryDialog) {
            MedicineInventoryDialog(
                savedMedicines = state.savedMedicines,
                onDismiss = { showExpiryDialog = false },
                onRemove = onRemoveMedicine,
                onAddClick = { 
                    showExpiryDialog = false
                    showMedicinePickerDialog = true
                }
            )
        }

        if (showMedicinePickerDialog) {
            MedicinePickerDialog(
                query = medicinePickerQuery,
                isLoading = state.isLoading,
                medicines = state.medicines,
                onQueryChange = {
                    medicinePickerQuery = it
                    onSearch(it)
                },
                onDismiss = { showMedicinePickerDialog = false },
                onSelectMedicine = { med ->
                    selectedMedicineForSaving = med
                    showMedicinePickerDialog = false
                }
            )
        }

        if (selectedMedicineForSaving != null) {
            AddMedicineModal(
                medicine = selectedMedicineForSaving!!,
                onDismiss = { selectedMedicineForSaving = null },
                onSave = { savedMed ->
                    onSaveMedicine(context, savedMed)
                    selectedMedicineForSaving = null
                }
            )
        }
        if (showCheckupDialog) {
            CheckupModal(
                state = state,
                onDismiss = { showCheckupDialog = false },
                onSearchPlaces = onSearchPlaces,
                onSave = { appt ->
                    onSaveCheckup(context, appt)
                    showCheckupDialog = false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableMedicineCard(
    med: Medicine,
    onSaveClick: (Medicine) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = !expanded }
            .animateContentSize()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header Row: Name and Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        med.name ?: "Unknown", 
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = TextPrimary, 
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    )
                    Text(
                        med.manufacturer ?: "Unknown Manufacturer", 
                        style = MaterialTheme.typography.labelMedium.copy(color = TextMuted)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val priceDisplay = if (!med.price.isNullOrEmpty()) "₹${med.price}" else ""
                    Text(
                        text = priceDisplay, 
                        style = MaterialTheme.typography.titleLarge.copy(color = TealPrimary, fontWeight = FontWeight.Bold)
                    )
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Primary Uses (Collapsed: 1 line, Expanded: full)
            val cleanedUses = remember(med.uses) { cleanSupabaseString(med.uses) }
            InfoLabelValue(
                label = "Primary Uses", 
                value = cleanedUses,
                maxLines = if (expanded) 10 else 1
            )

            if (!expanded) {
                // Mini badges for collapsed view
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!med.type.isNullOrEmpty()) Badge(med.type, Surface3, TextSecondary)
                    if (med.habitForming == "Yes") Badge("Habit Forming", StressHigh.copy(alpha = 0.15f), StressHigh)
                }
            }

            if (expanded) {
                HorizontalDivider(color = BorderColor, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                // Composition and Pack Size
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val cleanedComposition = remember(med.shortComposition) { cleanSupabaseString(med.shortComposition) }
                    InfoLabelValue("Composition", cleanedComposition, Modifier.weight(1f))
                    InfoLabelValue("Pack Size", med.packSize ?: "N/A", Modifier.weight(0.5f))
                }

                // Full Badges
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!med.type.isNullOrEmpty()) Badge(med.type, Surface3, TextSecondary)
                    if (!med.therapeuticClass.isNullOrEmpty()) Badge(med.therapeuticClass, BluePrimary.copy(alpha = 0.15f), BluePrimary)
                    if (med.habitForming == "Yes") Badge("Habit Forming", StressHigh.copy(alpha = 0.15f), StressHigh)
                    if (med.isDiscontinued == "Yes") Badge("Discontinued", Color.DarkGray, Color.LightGray)
                    if (!med.actionClass.isNullOrEmpty()) Badge(med.actionClass, TealPrimary.copy(alpha = 0.15f), TealPrimary)
                }

                // Detailed Sections
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!med.sideEffects.isNullOrEmpty()) {
                        val cleanedSideEffects = remember(med.sideEffects) { cleanSupabaseString(med.sideEffects) }
                        InfoLabelValue("Common Side Effects", cleanedSideEffects, textColor = StressHigh.copy(alpha = 0.9f))
                    }

                    if (!med.substitute.isNullOrEmpty()) {
                        val cleanedSubstitutes = remember(med.substitute) { cleanSupabaseString(med.substitute) }
                        InfoLabelValue("Substitutes", cleanedSubstitutes, textColor = BluePrimary)
                    }

                    if (!med.chemicalClass.isNullOrEmpty()) {
                        InfoLabelValue("Chemical Class", med.chemicalClass)
                    }
                }
                
                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = { onSaveClick(med) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TealPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add to My Medicines", color = TealPrimary, fontWeight = FontWeight.Bold)
                }
                
                Text(
                    text = "Tap to collapse",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)
                )
            }
        }
    }
}

/**
 * Cleans up Supabase strings that might contain JSON-like formatting
 * like ["Effect 1", "Effect 2"] and converts them to a readable list.
 */
fun cleanSupabaseString(input: String?): String {
    if (input == null || input == "[]" || input == "null") return "N/A"
    return input
        .replace("[", "")
        .replace("]", "")
        .replace("\"", "")
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n• ", prefix = "• ")
}

@Composable
fun InfoLabelValue(
    label: String, 
    value: String, 
    modifier: Modifier = Modifier, 
    textColor: Color = TextSecondary,
    maxLines: Int = Int.MAX_VALUE
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(), 
            style = MaterialTheme.typography.labelSmall.copy(
                color = TextMuted, 
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                fontSize = 9.sp
            )
        )
        Text(
            text = value, 
            style = MaterialTheme.typography.bodySmall.copy(color = textColor),
            lineHeight = 16.sp,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Badge(text: String, bgColor: Color, textColor: Color) {
    Surface(
        color = bgColor, 
        shape = RoundedCornerShape(6.dp),
        border = if (bgColor == Surface3) null else BorderStroke(0.5.dp, textColor.copy(alpha = 0.3f))
    ) {
        Text(
            text = text, 
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), 
            style = MaterialTheme.typography.labelSmall.copy(
                color = textColor, 
                fontSize = 10.sp, 
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
fun MedicineExpiryCard(
    savedMedicines: List<com.stresssense.app.data.model.SavedMedicine>,
    onViewClick: () -> Unit,
    onAddClick: () -> Unit = {}
) {
    val expiringCount = savedMedicines.count { 
        val daysLeft = ((it.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).toInt()
        daysLeft in 0..30
    }
    val expiredCount = savedMedicines.count {
        val daysLeft = ((it.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).toInt()
        daysLeft < 0
    }

    AppCard(modifier = Modifier
        .fillMaxWidth()
        .clickable { onViewClick() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Medicine Expiry",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        "Track medicine expiration dates",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
                Text("⌛", fontSize = 32.sp)
            }

            HorizontalDivider(color = BorderColor, thickness = 0.5.dp)

            // Status Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatusBadge(
                    label = "Total Medicines",
                    count = savedMedicines.size,
                    color = BluePrimary,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    label = "Expiring Soon",
                    count = expiringCount,
                    color = StressMod,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    label = "Expired",
                    count = expiredCount,
                    color = StressHigh,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TealPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Medicine", color = TealPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = onViewClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BluePrimary)
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = BluePrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View", color = BluePrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun PrescriptionReminderCard(
    hasActivePrescription: Boolean,
    onAddClick: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Prescription Reminders",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        "Manage and track prescriptions",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
                Text("📝", fontSize = 32.sp)
            }

            HorizontalDivider(color = BorderColor, thickness = 0.5.dp)

            // Status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (hasActivePrescription) StressLow.copy(alpha = 0.1f) 
                        else TealPrimary.copy(alpha = 0.1f)
                    )
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasActivePrescription) "✅ Prescription Pending Review" else "No active prescriptions",
                    color = if (hasActivePrescription) StressLow else TealPrimary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TealPrimary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Prescription", color = TealPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CheckupReminderCard(
    upcomingCheckups: List<CheckUpAppointment>,
    onScheduleClick: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Checkup Reminders",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        "Schedule and track appointments",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                    )
                }
                Text("🏥", fontSize = 32.sp)
            }

            HorizontalDivider(color = BorderColor, thickness = 0.5.dp)

            if (upcomingCheckups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Gold.copy(alpha = 0.1f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No upcoming checkups scheduled",
                        color = Gold,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    upcomingCheckups.take(2).forEach { checkup ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Surface2)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    checkup.doctorName ?: "Unknown",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    checkup.reason ?: "No reason provided",
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                                )
                            }
                            Badge(
                                "Scheduled",
                                TealPrimary.copy(alpha = 0.15f),
                                TealPrimary
                            )
                        }
                    }
                    if (upcomingCheckups.size > 2) {
                        Text(
                            "+${upcomingCheckups.size - 2} more",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }

            Button(
                onClick = onScheduleClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Gold.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Gold)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Gold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Schedule Checkup", color = Gold, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun ActionCard(label: String, icon: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, fontSize = 20.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium.copy(
                color = TextSecondary, 
                fontWeight = FontWeight.W600
            ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun TipCard(title: String, desc: String, icon: String, accent: Color) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 24.sp)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = accent, fontWeight = FontWeight.Bold))
                Text(desc, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
            }
        }
    }
}

@Composable
fun MedicalUpdateCard(update: MedicalUpdate) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(update.category, TealPrimary.copy(alpha = 0.1f), TealPrimary)
                Spacer(Modifier.width(8.dp))
                Text(update.date, style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
            }
            Text(update.title, style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary))
            Text(update.description, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary), maxLines = 2)
        }
    }
}

@Composable
fun PrescriptionDialog(
    template: PrescriptionTemplate?,
    onDismiss: () -> Unit,
    onGenerate: (String) -> Unit
) {
    var symptoms by remember { mutableStateOf("") }
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = {
            Text(
                text = if (template == null) "Generate Prescription" else "Your Prescription",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (template == null) {
                    Text(
                        "Describe your symptoms below. We'll find the best matching medicines from your library.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                    OutlinedTextField(
                        value = symptoms,
                        onValueChange = { symptoms = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. Headache, body pain, fever...", color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = BorderColor,
                            focusedContainerColor = Surface2,
                            unfocusedContainerColor = Surface2
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("SYMPTOMS: ", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
                            Text(template.symptoms, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        
                        HorizontalDivider(color = BorderColor)
                        
                        Text("MOCK PRESCRIPTION", style = MaterialTheme.typography.labelSmall.copy(color = TealPrimary, fontWeight = FontWeight.Bold))
                        
                        template.suggestedMedicines.forEach { med ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Surface2)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(med.name ?: "Med", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(med.therapeuticClass ?: "Medicine", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
                                }
                                Text("1-0-1", style = MaterialTheme.typography.bodySmall.copy(color = TealPrimary))
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        
                        // Status Badge
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (template.status == PrescriptionStatus.APPROVED) StressLow.copy(alpha = 0.1f)
                                    else StressMod.copy(alpha = 0.1f)
                                )
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (template.status == PrescriptionStatus.APPROVED) "✅ Approved by Dr. AI" else "⏳ Waiting for Doctor's Approval",
                                color = if (template.status == PrescriptionStatus.APPROVED) StressLow else StressMod,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (template == null) {
                Button(
                    onClick = { if (symptoms.isNotBlank()) onGenerate(symptoms) },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    enabled = symptoms.isNotBlank()
                ) {
                    Text("Generate", color = Background)
                }
            } else if (template.status == PrescriptionStatus.APPROVED) {
                Button(
                    onClick = {
                        // Mock download
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text("Download PDF", color = Background)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (template == null) "Cancel" else "Close", color = TextMuted)
            }
        }
    )
}

@Composable
fun DawaDostChat(onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickable { onClose() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Surface)
                .clickable(enabled = false) { }
                .padding(24.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🤖", fontSize = 28.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("DawaDost AI", style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary))
                        Text("Online Health Assistant", style = MaterialTheme.typography.labelSmall.copy(color = StressLow))
                    }
                }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = null, tint = TextMuted) }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = BorderColor)
            Box(modifier = Modifier.weight(1f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChatBubble("Hello! I'm DawaDost. I can help you with medicine interactions, schedules, or just some health tips. What's on your mind?", false)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = "", onValueChange = {}, modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask DawaDost...", color = TextMuted) },
                    colors = TextFieldDefaults.colors(focusedContainerColor = Surface2, unfocusedContainerColor = Surface2, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                    shape = RoundedCornerShape(24.dp)
                )
                FloatingActionButton(onClick = {}, containerColor = TealPrimary, modifier = Modifier.size(48.dp), shape = CircleShape) {
                    Icon(Icons.Default.Send, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(text: String, isUser: Boolean) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(color = if (isUser) TealPrimary else Surface2, shape = RoundedCornerShape(16.dp)) {
            Text(text = text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium.copy(color = if (isUser) Color.White else TextPrimary))
        }
    }
}

data class Tip(val title: String, val desc: String, val icon: String)

val safetyGuidelines = listOf(
    Tip("Temperature Control", "Store medicines between 15-25°C (59-77°F), away from heat and light.", "🌡️"),
    Tip("Proper Storage", "Keep original packaging with labels intact. Store in a dedicated cabinet.", "📦"),
    Tip("Organization", "Use pill organizers with alarms and check expiration dates monthly.", "📅"),
    Tip("Cross-contamination", "Never mix medications in the same container. Use clean, dry hands.", "👐"),
    Tip("Travel Safety", "Carry medicines in hand luggage and bring extra doses for emergencies.", "✈️"),
    Tip("Emergency Prep", "Keep emergency contacts updated, including pharmacy numbers.", "🆘")
)

val dietaryGuidelines = listOf(
    Tip("Medication Timing", "Some medications work best on an empty stomach, others with food.", "⏰"),
    Tip("Hydration Impact", "Drink 8 glasses of water daily to help absorption and reduce side effects.", "💧"),
    Tip("Food Interactions", "Avoid grapefruit and high-calcium foods with certain medications.", "🚫"),
    Tip("Nutrient Balance", "Maintain a balanced diet as some medications affect nutrient absorption.", "🍎"),
    Tip("Alcohol Awareness", "Many medications interact with alcohol. Always check labels.", "🍷")
)

val mockUpdates = listOf(
    MedicalUpdate("New Hypertension Guidelines", "Recent studies suggest more aggressive targets for BP management.", "Oct 25", "Research"),
    MedicalUpdate("AI in Personalized Medicine", "Genomic AI models are now predicting drug efficacy with 92% accuracy.", "Oct 23", "Technology"),
    MedicalUpdate("Winter Wellness Boost", "New data shows Vitamin D supplementation significantly reduces winter flu severity.", "Oct 21", "Wellness")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMedicineModal(
    medicine: Medicine,
    onDismiss: () -> Unit,
    onSave: (com.stresssense.app.data.model.SavedMedicine) -> Unit
) {
    var expiryDate by remember { mutableStateOf(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000) } // Default 30 days
    var remind15Days by remember { mutableStateOf(true) }
    var remind7Days by remember { mutableStateOf(true) }
    var remind1Day by remember { mutableStateOf(true) }
    var remindSameDay by remember { mutableStateOf(true) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = expiryDate)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("Save ${medicine.name}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Select Expiry Date", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
                DatePicker(
                    state = datePickerState,
                    modifier = Modifier.height(300.dp),
                    showModeToggle = false,
                    title = null,
                    headline = null
                )
                
                HorizontalDivider(color = BorderColor)
                
                Text("Reminder Preferences", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp))
                
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReminderToggle("15 Days Before", remind15Days) { remind15Days = it }
                    ReminderToggle("1 Week Before", remind7Days) { remind7Days = it }
                    ReminderToggle("1 Day Before", remind1Day) { remind1Day = it }
                    ReminderToggle("On Expiry Date", remindSameDay) { remindSameDay = it }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = com.stresssense.app.data.model.SavedMedicine(
                        medicineName = medicine.name ?: "Unknown",
                        medicine = medicine,
                        expiryDate = datePickerState.selectedDateMillis ?: expiryDate,
                        remind15Days = remind15Days,
                        remind7Days = remind7Days,
                        remind1Day = remind1Day,
                        remindSameDay = remindSameDay
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text("Save", color = Background)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@Composable
fun MedicinePickerDialog(
    query: String,
    isLoading: Boolean,
    medicines: List<Medicine>,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectMedicine: (Medicine) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = {
            Text(
                "Add Medicine",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search medicine") },
                    placeholder = { Text("Type medicine name") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TealPrimary) },
                    singleLine = true
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = TealPrimary)
                        }
                    }
                    query.isBlank() -> {
                        Text(
                            "Start typing to search medicines.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    medicines.isEmpty() -> {
                        Text(
                            "No medicines found.",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 320.dp)
                        ) {
                            items(medicines.take(30)) { med ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Surface2)
                                        .clickable { onSelectMedicine(med) }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            med.name ?: "Unknown",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        Text(
                                            med.manufacturer ?: "",
                                            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Default.AddCircle,
                                        contentDescription = null,
                                        tint = TealPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TealPrimary)
            }
        }
    )
}

@Composable
fun ReminderToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (checked) TealPrimary.copy(alpha = 0.1f) else Surface2
            )
            .border(
                width = 1.dp,
                color = if (checked) TealPrimary.copy(alpha = 0.3f) else BorderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (checked) TealPrimary else TextSecondary
            ),
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
        )
        Switch(
            checked = checked, 
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TealPrimary,
                checkedTrackColor = TealPrimary.copy(alpha = 0.3f),
                uncheckedTrackColor = BorderColor.copy(alpha = 0.5f)
            ),
            modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
        )
    }
}

@Composable
fun MedicineInventoryDialog(
    savedMedicines: List<com.stresssense.app.data.model.SavedMedicine>,
    onDismiss: () -> Unit,
    onRemove: (com.stresssense.app.data.model.SavedMedicine) -> Unit,
    onAddClick: () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("My Medicine Inventory", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            if (savedMedicines.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No medicines saved yet.", color = TextMuted, fontWeight = FontWeight.SemiBold)
                    Text("Add them from the search or using the button below.", color = TextMuted, fontSize = 12.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                    items(savedMedicines) { savedMed ->
                        InventoryItem(savedMed, onRemove)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TealPrimary) }
        },
        dismissButton = {
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Medicine", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealPrescriptionModal(
    onDismiss: () -> Unit,
    onSave: (com.stresssense.app.data.model.Prescription, List<com.stresssense.app.data.model.PrescriptionMedicineEntry>, Uri?) -> Unit
) {
    var prescriptionName by remember { mutableStateOf("") }
    var doctorName by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    
    val medicines = remember { mutableStateListOf(MedicineFormState()) }
    
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Background,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
                item {
                    Text("Add Prescription", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = TextPrimary))
                }
                
                item {
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = prescriptionName,
                                onValueChange = { prescriptionName = it },
                                label = { Text("Prescription Name") },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("e.g. Chronic Back Pain") }
                            )
                            OutlinedTextField(
                                value = doctorName,
                                onValueChange = { doctorName = it },
                                label = { Text("Doctor's Name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Spacer(Modifier.height(8.dp))
                            
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = { imagePicker.launch("image/*") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Surface2),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = TealPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add Photo", color = TextPrimary)
                                }
                                
                                selectedImageUri?.let {
                                    Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, BorderColor, RoundedCornerShape(8.dp))) {
                                        Text("🖼️", modifier = Modifier.align(Alignment.Center))
                                    }
                                }
                            }
                        }
                    }
                }
                
                item { SectionHeader("Medicines") }
                
                items(medicines) { med ->
                    MedicineFormEntry(
                        state = med,
                        onRemove = { if (medicines.size > 1) medicines.remove(med) }
                    )
                }
                
                item {
                    TextButton(
                        onClick = { medicines.add(MedicineFormState()) },
                        colors = ButtonDefaults.textButtonColors(contentColor = TealPrimary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Another Medicine")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = com.stresssense.app.data.model.Prescription(
                        name = prescriptionName,
                        doctorName = doctorName
                    )
                    val entries = medicines.map { it.toEntry("") }
                    onSave(p, entries, selectedImageUri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                enabled = prescriptionName.isNotBlank() && medicines.all { it.name.isNotBlank() }
            ) {
                Text("Save Prescription", color = Background)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineFormEntry(
    state: MedicineFormState,
    onRemove: () -> Unit
) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { state.name = it },
                    label = { Text("Medicine Name") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = StressHigh.copy(alpha = 0.6f))
                }
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FrequencyChip("Morning", state.morningEnabled) { state.morningEnabled = it }
                FrequencyChip("Noon", state.noonEnabled) { state.noonEnabled = it }
                FrequencyChip("Night", state.nightEnabled) { state.nightEnabled = it }
            }
            
            if (state.morningEnabled) {
                TimingRow("Morning", state.morningTime, state.morningPref, { state.morningTime = it }, { state.morningPref = it })
            }
            if (state.noonEnabled) {
                TimingRow("Noon", state.noonTime, state.noonPref, { state.noonTime = it }, { state.noonPref = it })
            }
            if (state.nightEnabled) {
                TimingRow("Night", state.nightTime, state.nightPref, { state.nightTime = it }, { state.nightPref = it })
            }
        }
    }
}

@Composable
fun FrequencyChip(label: String, selected: Boolean, onToggle: (Boolean) -> Unit) {
    FilterChip(
        selected = selected,
        onClick = { onToggle(!selected) },
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TealPrimary.copy(alpha = 0.2f),
            selectedLabelColor = TealPrimary
        )
    )
}

@Composable
fun TimingRow(
    label: String,
    time: String,
    pref: String,
    onTimeChange: (String) -> Unit,
    onPrefChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 8.dp).border(1.dp, BorderColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TealPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(time, modifier = Modifier.clickable { /* Time Picker in future */ }, style = MaterialTheme.typography.bodyMedium)
            
            var expanded by remember { mutableStateOf(false) }
            Box {
                Text(
                    text = if (pref.isBlank()) "Select Timing" else pref,
                    modifier = Modifier.clickable { expanded = true }.padding(4.dp),
                    color = if (pref.isBlank()) TextMuted else TextPrimary,
                    style = MaterialTheme.typography.bodySmall
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("Before Breakfast", "After Breakfast", "Before Lunch", "After Lunch", "Before Dinner", "After Dinner").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { onPrefChange(option); expanded = false })
                    }
                }
            }
        }
    }
}

class MedicineFormState {
    var name by mutableStateOf("")
    var type by mutableStateOf("Tablet")
    var morningEnabled by mutableStateOf(false)
    var morningTime by mutableStateOf("08:00")
    var morningPref by mutableStateOf("After Breakfast")
    
    var noonEnabled by mutableStateOf(false)
    var noonTime by mutableStateOf("13:00")
    var noonPref by mutableStateOf("After Lunch")
    
    var nightEnabled by mutableStateOf(false)
    var nightTime by mutableStateOf("20:00")
    var nightPref by mutableStateOf("After Dinner")
    
    fun toEntry(pId: String) = com.stresssense.app.data.model.PrescriptionMedicineEntry(
        prescriptionId = pId,
        medicineName = name,
        medicineType = type,
        morningEnabled = morningEnabled,
        morningTime = morningTime,
        morningPreference = morningPref,
        noonEnabled = noonEnabled,
        noonTime = noonTime,
        noonPreference = noonPref,
        nightEnabled = nightEnabled,
        nightTime = nightTime,
        nightPreference = nightPref
    )
}

@Composable
fun InventoryItem(
    savedMed: com.stresssense.app.data.model.SavedMedicine,
    onRemove: (com.stresssense.app.data.model.SavedMedicine) -> Unit
) {
    val daysLeft = ((savedMed.expiryDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).toInt()
    val statusColor = when {
        daysLeft < 0 -> StressHigh
        daysLeft < 30 -> StressMod
        else -> StressLow
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(savedMed.medicineName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = if (daysLeft < 0) "EXPIRED" else "$daysLeft days left",
                    color = statusColor,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            IconButton(onClick = { onRemove(savedMed) }) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = StressHigh.copy(alpha = 0.6f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckupModal(
    state: DawaTrackUiState,
    onDismiss: () -> Unit,
    onSearchPlaces: (String) -> Unit,
    onSave: (CheckUpAppointment) -> Unit
) {
    var doctorName by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var appointmentDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    
    var showPlacesDropdown by remember { mutableStateOf(false) }
    var selectedLatLng by remember { mutableStateOf<LatLng?>(null) }
    
    val r15 = remember { mutableStateOf(com.stresssense.app.data.model.ReminderPref()) }
    val r7 = remember { mutableStateOf(com.stresssense.app.data.model.ReminderPref()) }
    val r1 = remember { mutableStateOf(com.stresssense.app.data.model.ReminderPref()) }
    val r0 = remember { mutableStateOf(com.stresssense.app.data.model.ReminderPref(enabled = true, time = "09:00")) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(20.5937, 78.9629), 5f)
    }

    // Effect to update map when a place is selected (mocked for demo)
    LaunchedEffect(selectedLatLng) {
        selectedLatLng?.let {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(it, 15f))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.95f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = Background,
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    Text("Schedule Check-up", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = TextPrimary))
                }
                
                // 📍 Location Search & Map
                item {
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box {
                                OutlinedTextField(
                                    value = locationName,
                                    onValueChange = { 
                                        locationName = it
                                        onSearchPlaces(it)
                                        showPlacesDropdown = true
                                    },
                                    label = { Text("Clinic / Hospital Location") },
                                    modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = TealPrimary) }
                                )
                                
                                if (showPlacesDropdown && state.placeSuggestions.isNotEmpty()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(top = 64.dp).heightIn(max = 200.dp),
                                        elevation = CardDefaults.cardElevation(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = Surface2)
                                    ) {
                                        LazyColumn {
                                            items(state.placeSuggestions) { suggestion ->
                                                Text(
                                                    text = suggestion.getFullText(null).toString(),
                                                    modifier = Modifier.fillMaxWidth().clickable {
                                                        locationName = suggestion.getPrimaryText(null).toString()
                                                        showPlacesDropdown = false
                                                        // In a real app we would fetch details to get Lat/Lng
                                                        selectedLatLng = LatLng(19.0760 + (0.01 * suggestion.hashCode() % 10), 72.8777 + (0.01 * suggestion.hashCode() % 10)) 
                                                    }.padding(12.dp),
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            
                            // 🗺️ Mini Map
                            Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, BorderColor, RoundedCornerShape(12.dp))) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Surface2)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val selectedText = selectedLatLng?.let {
                                        "Selected location: ${it.latitude}, ${it.longitude}"
                                    } ?: "Select a clinic from suggestions to attach location"
                                    Text(
                                        selectedText,
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                                    )
                                }
                            }
                        }
                    }
                }
                
                // 👨‍⚕️ Details
                item {
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = doctorName,
                                onValueChange = { doctorName = it },
                                label = { Text("Doctor's Name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = reason,
                                onValueChange = { reason = it },
                                label = { Text("Reason for Visit") },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("e.g. Routine consultation") }
                            )
                        }
                    }
                }
                
                // 🔔 Intelligent Reminders
                item { SectionHeader("Dynamic Reminders") }
                item {
                    AppCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CheckupReminderRow("15 Days Before", r15)
                            CheckupReminderRow("1 Week Before", r7)
                            CheckupReminderRow("1 Day Before", r1)
                            CheckupReminderRow("Day of Appointment", r0)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(CheckUpAppointment(
                        locationName = locationName,
                        doctorName = doctorName,
                        reason = reason,
                        appointmentDate = appointmentDate,
                        latitude = selectedLatLng?.latitude,
                        longitude = selectedLatLng?.longitude,
                        remind15Days = r15.value,
                        remind7Days = r7.value,
                        remind1Day = r1.value,
                        remindSameDay = r0.value
                    ))
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                enabled = locationName.isNotEmpty() && doctorName.isNotEmpty()
            ) {
                Text("Save Reminder", color = Background)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}

@Composable
fun CheckupReminderRow(label: String, state: MutableState<com.stresssense.app.data.model.ReminderPref>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (state.value.enabled) TealPrimary.copy(alpha = 0.08f) else Surface2
            )
            .border(
                width = 1.dp,
                color = if (state.value.enabled) TealPrimary.copy(alpha = 0.3f) else BorderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (state.value.enabled) TealPrimary else TextSecondary
                ),
                fontWeight = if (state.value.enabled) FontWeight.SemiBold else FontWeight.Normal
            )
            Switch(
                checked = state.value.enabled,
                onCheckedChange = { state.value = state.value.copy(enabled = it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = TealPrimary,
                    checkedTrackColor = TealPrimary.copy(alpha = 0.3f),
                    uncheckedTrackColor = BorderColor.copy(alpha = 0.5f)
                ),
                modifier = Modifier.graphicsLayer { scaleX = 0.85f; scaleY = 0.85f }
            )
        }
        if (state.value.enabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Surface.copy(alpha = 0.7f))
                    .clickable { /* Time Picker in future */ }
                    .padding(8.dp)
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = TealPrimary
                )
                Text(
                    text = state.value.time,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TealPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = TealPrimary.copy(alpha = 0.6f)
                )
            }
        }
    }
}
