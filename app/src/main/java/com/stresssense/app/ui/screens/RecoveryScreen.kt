package com.stresssense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.ui.components.AppCard
import com.stresssense.app.ui.components.SectionHeader
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.DashboardUiState

@Composable
fun RecoveryScreen(state: DashboardUiState, onTakeBreak: () -> Unit) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            text = "Recovery Journey",
            style = MaterialTheme.typography.headlineMedium.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        )

        // ── Main Score Circle
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(Surface2)
                .border(2.dp, TealPrimary.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${state.recoveryScore}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = TealPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 64.sp
                    )
                )
                Text(
                    text = "RECOVERY",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = TextMuted,
                        letterSpacing = 2.sp
                    )
                )
            }
            CircularProgressIndicator(
                progress = state.recoveryScore / 100f,
                modifier = Modifier.fillMaxSize(),
                color = TealPrimary,
                strokeWidth = 8.dp,
                trackColor = BorderColor
            )
        }

        // ── Habits Checklist
        SectionHeader("Recovery Habits")
        
        val maxSleep = 30
        val sleepScore = ((state.vitals.sleepHours / 8f) * 20f + (if (state.vitals.sleepHours >= 7f) 10f else 0f)).coerceAtMost(30f).toInt()
        HabitRow("Sleep Quality (${String.format("%.1f", state.vitals.sleepHours)}h)", state.vitals.sleepHours >= 7f, "+$sleepScore/$maxSleep pts")
        
        val maxScreen = 20
        val screenPenalty = (state.vitals.screenTime / 6f) * 15f
        val screenScore = (20f - screenPenalty).coerceIn(0f, 20f).toInt()
        HabitRow("Screen Time (${String.format("%.1f", state.vitals.screenTime)}h)", state.vitals.screenTime <= 4f, "+$screenScore/$maxScreen pts")
        
        HabitRow("Breaks Taken (${state.breaksTaken})", state.breaksTaken > 0, "+${(state.breaksTaken * 8).coerceAtMost(24)}/24 pts")
        HabitRow("Low Stress State", state.vitals.stressLevel.name == "LOW", if (state.vitals.stressLevel.name == "LOW") "+20/20 pts" else "+0/20 pts")

        // ── Action Section
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Feeling stressed?",
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                )
                Button(
                    onClick = onTakeBreak,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Take a Quick Break (+8 pts)", color = BackgroundDark)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun HabitRow(label: String, completed: Boolean, points: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (completed) androidx.compose.material.icons.Icons.Default.CheckCircle else androidx.compose.material.icons.Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (completed) TealPrimary else TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
        }
        Text(points, style = MaterialTheme.typography.labelMedium.copy(color = TealPrimary))
    }
}
