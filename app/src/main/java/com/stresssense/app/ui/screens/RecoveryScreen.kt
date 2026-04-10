package com.stresssense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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
        
        HabitRow("Good Sleep (>7h)", state.vitals.sleepHours >= 7f, "+10 pts")
        HabitRow("Low Screen Time (<4h)", state.vitals.screenTime <= 4f, "+5 pts")
        HabitRow("Breaks Taken (${state.breaksTaken})", state.breaksTaken > 0, "+8 pts/break")
        HabitRow("Low Stress State", state.vitals.stressLevel.name == "LOW", "+21 pts")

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
            Text(
                if (completed) "✅" else "⭕",
                fontSize = 18.sp
            )
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary))
        }
        Text(points, style = MaterialTheme.typography.labelMedium.copy(color = TealPrimary))
    }
}
