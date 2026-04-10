package com.stresssense.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Air
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.data.model.AiInsight
import com.stresssense.app.data.model.StressLevel
import com.stresssense.app.ui.components.*
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.*

@Composable
fun AnalyticsScreen(
    state           : AnalyticsUiState,
    insightsState   : InsightsUiState,
    onFilterSelect  : (AnalyticsFilter) -> Unit,
) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Header
        var isExporting by remember { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text  = "Analytics",
                style = MaterialTheme.typography.headlineMedium,
            )
            
            if (isExporting) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = TealPrimary, strokeWidth = 2.dp)
            } else {
                IconButton(onClick = {
                    isExporting = true
                    // Simulate generation
                }) {
                    Icon(Icons.Default.Description, contentDescription = "Export PDF", tint = TealPrimary)
                }
            }
        }
        
        LaunchedEffect(isExporting) {
            if (isExporting) {
                kotlinx.coroutines.delay(2000)
                isExporting = false
                snackbarHostState.showSnackbar("PDF Report saved to Downloads")
            }
        }
        
        Box {
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.TopCenter))
        }

        // Filter pills
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            analyticsFilters.forEach { filter ->
                FilterChipItem(
                    label    = filter.label,
                    selected = filter == state.selectedFilter,
                    onClick  = { onFilterSelect(filter) },
                )
            }
        }

        // ── ECG Waveform
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader("ECG Waveform")
                Text(
                    text  = "Live",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color      = TealPrimary,
                        fontWeight = FontWeight.W600,
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            EcgWaveform(
                points   = state.ecgWaveform,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(Surface3, RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text  = "Normal sinus rhythm — 98 bpm",
                style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
            )
        }

        // ── Heart Rate Trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Heart Rate Trend")
            Spacer(Modifier.height(6.dp))
            // Peak label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Peak", "104 bpm", StressHigh)
                MetricPill("Avg",  "86 bpm",  StressMod)
                MetricPill("Min",  "68 bpm",  StressLow)
            }
            Spacer(Modifier.height(10.dp))
            SparkLine(
                points   = state.heartRateTrend,
                color    = StressHigh,
                filled   = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
            )
        }

        // ── HRV Trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Heart Rate Variability (HRV)")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Current",  "28 ms", StressHigh)
                MetricPill("Baseline", "45 ms", TealPrimary)
            }
            Spacer(Modifier.height(10.dp))
            SparkLine(
                points   = state.hrvTrend.map { it.value },
                color    = BluePrimary,
                filled   = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
            )
        }

        // ── Stress History
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Stress History")
            Spacer(Modifier.height(8.dp))
            SparkLine(
                points   = state.stressTrend.map { it.score },
                color    = StressHigh,
                filled   = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                state.stressTrend.forEach {
                    Text(
                        text  = it.hourLabel,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        // ── AI Insights Integration
        Spacer(Modifier.height(16.dp))
        Text(
            text  = "AI Insights",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text  = "Based on your last 24 hours of biometric and device data",
            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
        )

        InsightSummaryBanner(
            high = insightsState.insights.count { it.severity == StressLevel.HIGH },
            mod  = insightsState.insights.count { it.severity == StressLevel.MODERATE },
            low  = insightsState.insights.count { it.severity == StressLevel.LOW },
        )

        Spacer(Modifier.height(4.dp))
        SectionHeader("Detected patterns")

        insightsState.insights.forEach { insight ->
            InsightItem(insight)
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg     = if (selected) TealPrimary else Surface2
    val border = if (selected) TealPrimary else BorderColor
    val text   = if (selected) Background  else TextSecondary

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(0.5.dp, border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Text(
            text  = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color      = text,
                fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
            ),
        )
    }
}

@Composable
private fun MetricPill(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text  = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text  = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                color      = color,
                fontWeight = FontWeight.W600,
                fontSize   = 13.sp,
            ),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D0D0D)
@Composable
fun AnalyticsScreenPreview() {
    StressSenseTheme {
        AnalyticsScreen(
            state          = AnalyticsUiState(),
            insightsState  = InsightsUiState(),
            onFilterSelect = {},
        )
    }
}

@Composable
private fun InsightSummaryBanner(high: Int, mod: Int, low: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SummaryCount(count = high, label = "High",     color = StressHigh)
        VerticalDividerInsight()
        SummaryCount(count = mod,  label = "Moderate", color = StressMod)
        VerticalDividerInsight()
        SummaryCount(count = low,  label = "Low",      color = StressLow)
    }
}

@Composable
private fun SummaryCount(count: Int, label: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text  = "$count",
            style = MaterialTheme.typography.headlineMedium.copy(
                color      = color,
                fontWeight = FontWeight.W600,
            ),
        )
        Text(
            text  = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
        )
    }
}

@Composable
private fun VerticalDividerInsight() {
    Box(
        modifier = Modifier
            .width(0.5.dp)
            .height(40.dp)
            .background(BorderColor),
    )
}

@Composable
private fun InsightItem(insight: AiInsight) {
    val accentColor = insight.severity.color()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface2)
            .border(0.5.dp, BorderColor, RoundedCornerShape(16.dp))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Icon box
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                imageVector = when(insight.icon) {
                    "smartphone" -> androidx.compose.material.icons.Icons.Default.Smartphone
                    "bedtime" -> androidx.compose.material.icons.Icons.Default.Bedtime
                    "favorite" -> androidx.compose.material.icons.Icons.Default.Favorite
                    "trending_down" -> androidx.compose.material.icons.Icons.Default.TrendingDown
                    else -> androidx.compose.material.icons.Icons.Default.Air
                },
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        // Content
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text     = insight.title,
                    style    = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                SeverityBadge(level = insight.severity)
            }
            Text(
                text  = insight.description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color      = TextSecondary,
                    lineHeight = 20.sp,
                ),
            )
        }
    }
}
