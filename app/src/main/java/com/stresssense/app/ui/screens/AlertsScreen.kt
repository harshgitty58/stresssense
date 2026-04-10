package com.stresssense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.data.model.StressAlert
import com.stresssense.app.ui.components.*
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.AlertsUiState

@Composable
fun AlertsScreen(state: AlertsUiState) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Alerts", style = MaterialTheme.typography.headlineMedium)

        // Unread count banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(StressHigh.copy(alpha = 0.08f))
                .border(0.5.dp, StressHigh.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("⚠", style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp))
                Column {
                    Text(
                        text  = "${state.alerts.size} alerts today",
                        style = MaterialTheme.typography.titleMedium.copy(color = StressHigh),
                    )
                    Text(
                        text  = "Tap each alert for recommendations",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                    )
                }
            }
        }

        SectionHeader("Recent alerts")

        state.alerts.forEach { alert ->
            AlertCard(alert)
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AlertCard(alert: StressAlert) {
    val accent = alert.level.color()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = alert.title,
                    style = MaterialTheme.typography.titleMedium.copy(color = accent),
                )
                Text(
                    text  = alert.time,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                )
            }
            SeverityBadge(level = alert.level)
        }

        // Body
        Text(
            text  = alert.body,
            style = MaterialTheme.typography.bodyMedium.copy(
                color      = TextSecondary,
                lineHeight = 20.sp,
            ),
        )

        // Separator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(BorderColor),
        )

        // Suggestions
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text  = "SUGGESTIONS",
                style = MaterialTheme.typography.labelSmall.copy(
                    color        = TextMuted,
                    letterSpacing = 1.sp,
                    fontSize     = 10.sp,
                ),
            )
            alert.suggestions.forEach { suggestion ->
                SuggestionRow(text = suggestion, accent = accent)
            }
        }
    }
}

@Composable
private fun SuggestionRow(text: String, accent: androidx.compose.ui.graphics.Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accent.copy(alpha = 0.7f)),
        )
        Text(
            text  = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                color      = TextPrimary,
                fontWeight = FontWeight.W400,
            ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0D0D)
@Composable
fun AlertsScreenPreview() {
    StressSenseTheme {
        AlertsScreen(state = AlertsUiState())
    }
}
