package com.stresssense.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.data.model.SensorStatus
import com.stresssense.app.ui.components.AppCard
import com.stresssense.app.ui.components.SectionHeader
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.ProfileUiState

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onApprovePrescriptions: () -> Unit
) {
    val scroll = rememberScrollState()
    var alertsEnabled by remember { mutableStateOf(true) }
    var sharingEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Profile & Devices", style = MaterialTheme.typography.headlineMedium)

        // ── Avatar + name card
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Avatar circle
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(TealPrimary.copy(alpha = 0.2f))
                        .border(1.dp, TealPrimary.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text  = state.userName.first().uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color      = TealPrimary,
                            fontWeight = FontWeight.W600,
                        ),
                    )
                }
                Column {
                    Text(
                        text  = state.userName,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text  = "Premium · StressSense Pro",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TealPrimary),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ProfileStat(label = "Days Active",    value = "34")
                VerticalDividerThin()
                ProfileStat(label = "Avg Stress",     value = "64")
                VerticalDividerThin()
                ProfileStat(label = "Insights",       value = "127")
            }
        }

        // ── Sync status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(TealPrimary.copy(alpha = 0.07f))
                .border(0.5.dp, TealPrimary.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(TealPrimary),
                )
                Text(
                    text  = "All systems synced",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TealPrimary),
                )
            }
            Text(
                text  = state.lastSynced,
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
        }

        // ── Connected sensors
        SectionHeader("Connected sensors")

        state.sensors.forEach { sensor ->
            SensorCard(sensor)
        }

        // ── App settings
        SectionHeader("Settings & Admin")
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SettingsRowToggle("High stress alerts", alertsEnabled) { alertsEnabled = it }
            HorizontalDividerThin()
            SettingsRowToggle("Data sharing", sharingEnabled) { sharingEnabled = it }
            HorizontalDividerThin()
            SettingsRow("Refresh rate", "Every 30 seconds")
            HorizontalDividerThin()
            SettingsRow("App version", "1.0.0-beta")
            
            Spacer(Modifier.height(16.dp))
            
            Button(
                onClick = onApprovePrescriptions,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary.copy(alpha = 0.1f)),
                border = BorderStroke(1.dp, TealPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Approve Pending Prescriptions", color = TealPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsRowToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked, 
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TealPrimary,
                checkedTrackColor = TealPrimary.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
private fun SensorCard(sensor: SensorStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (sensor.connected) TealPrimary else TextMuted),
            )
            Column {
                Text(
                    text  = sensor.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text  = if (sensor.connected) "Last sync: ${sensor.lastSync}"
                            else "Disconnected",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            if (sensor.batteryPct != null) {
                Text(
                    text  = "${sensor.batteryPct}%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color      = if (sensor.batteryPct > 20) TealPrimary else StressHigh,
                        fontWeight = FontWeight.W600,
                    ),
                )
                Text(
                    text  = "Battery",
                    style = MaterialTheme.typography.labelSmall,
                )
            } else {
                Text(
                    text  = "Offline",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                )
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text  = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                color      = TextPrimary,
                fontWeight = FontWeight.W600,
                fontSize   = 22.sp,
            ),
        )
        Text(
            text  = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
        )
    }
}

@Composable
private fun SettingsRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text  = value,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
        )
    }
}

@Composable
private fun VerticalDividerThin() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(36.dp)
            .background(BorderColor),
    )
}

@Composable
private fun HorizontalDividerThin() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(BorderColor),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0D0D)
@Composable
fun ProfileScreenPreview() {
    StressSenseTheme {
        ProfileScreen(state = ProfileUiState(), onApprovePrescriptions = {})
    }
}
