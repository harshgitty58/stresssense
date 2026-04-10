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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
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
    onClearPrescription: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showChatbot by remember { mutableStateOf(false) }
    var showPrescriptionDialog by remember { mutableStateOf(false) }
    var showExpiryDialog by remember { mutableStateOf(false) }
    var showCheckupDialog by remember { mutableStateOf(false) }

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
                        ExpandableMedicineCard(med)
                    }
                }
            }

            // 📅 Quick Reminders
            item { SectionHeader("Reminders & Actions") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionCard("Expiry Tracker", "⌛", BluePrimary, Modifier.weight(1f)) {
                        showExpiryDialog = true
                    }
                    ActionCard("Prescription", "📝", TealPrimary, Modifier.weight(1f)) {
                        showPrescriptionDialog = true
                    }
                    ActionCard("Check-up", "🏥", StressLow, Modifier.weight(1f)) {
                        showCheckupDialog = true
                    }
                }
            }

            // 🛡️ Medicine Safety Guidelines
            item { SectionHeader("Medicine Safety Tips") }
            items(safetyGuidelines) { tip ->
                TipCard(tip.title, tip.desc, tip.icon, TealPrimary)
            }

            // 🥗 Nutrition & Diet
            item { SectionHeader("Diet & Nutrition Tips") }
            items(dietaryGuidelines) { tip ->
                TipCard(tip.title, tip.desc, tip.icon, StressLow)
            }

            // 📰 Health Insights
            item { SectionHeader("Medical News Updates") }
            items(mockUpdates) { update ->
                MedicalUpdateCard(update)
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
        if (showPrescriptionDialog) {
            PrescriptionDialog(
                template = state.activePrescription,
                onDismiss = {
                    showPrescriptionDialog = false
                    onClearPrescription()
                },
                onGenerate = onGeneratePrescription
            )
        }
        
        // ── Expiry / Checkup Dialogs (Stubs) ──
        if (showExpiryDialog) {
            AlertDialog(
                onDismissRequest = { showExpiryDialog = false },
                title = { Text("Expiry Tracker", style = MaterialTheme.typography.titleLarge) },
                text = { Text("Scanner coming soon. Your camera will read the strips directly.") },
                confirmButton = { TextButton(onClick = { showExpiryDialog = false }) { Text("OK", color = TealPrimary) } }
            )
        }
        if (showCheckupDialog) {
            AlertDialog(
                onDismissRequest = { showCheckupDialog = false },
                title = { Text("Health Check-up", style = MaterialTheme.typography.titleLarge) },
                text = { Text("Book a check-up with partnered labs through the next app update.") },
                confirmButton = { TextButton(onClick = { showCheckupDialog = false }) { Text("OK", color = TealPrimary) } }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpandableMedicineCard(med: Medicine) {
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
