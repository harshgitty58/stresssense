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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
    aiAnalysis      : AiAnalysisUiState,
    onFilterSelect  : (AnalyticsFilter) -> Unit,
    onExportPdf     : () -> Unit = {}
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text  = "Analytics",
                style = MaterialTheme.typography.headlineMedium,
            )
            
            if (state.isExporting) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = TealPrimary, strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onExportPdf) {
                    Icon(Icons.Default.Description, contentDescription = "Export PDF", tint = TealPrimary)
                }
            }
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
            if (state.ecgWaveform.isNotEmpty()) {
                EcgWaveform(
                    points   = state.ecgWaveform,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Surface3, RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Surface3, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Fetching ECG Data...", color = TextMuted)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text  = state.currentEcgStatus,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
            )
        }

        // ── Heart Rate Trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Heart Rate Trend (Real-time)")
            Spacer(Modifier.height(6.dp))
            val currentHr = state.heartRateTrend.lastOrNull()?.toInt() ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Current", "$currentHr bpm", if(currentHr > 100) StressHigh else TealPrimary)
                MetricPill("Avg",  "${state.heartRateTrend.average().takeIf { !it.isNaN() }?.toInt() ?: 0} bpm",  StressMod)
                MetricPill("Min",  "${state.heartRateTrend.minOrNull()?.toInt() ?: 0} bpm",  StressLow)
            }
            Spacer(Modifier.height(10.dp))
            if (state.heartRateTrend.size > 1) {
                SparkLine(
                    points   = state.heartRateTrend,
                    color    = StressHigh,
                    filled   = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                )
            }
        }

        // ── SpO2 Trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Blood Oxygen (SpO2)")
            Spacer(Modifier.height(6.dp))
            val currentSpo2 = state.spo2Trend.lastOrNull()?.toInt() ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Current", "$currentSpo2 %", if(currentSpo2 < 94) StressHigh else TealPrimary)
                MetricPill("Avg",  "${state.spo2Trend.average().takeIf { !it.isNaN() }?.toInt() ?: 0} %",  TealPrimary)
                MetricPill("Min",  "${state.spo2Trend.minOrNull()?.toInt() ?: 0} %",  StressLow)
            }
            Spacer(Modifier.height(10.dp))
            if (state.spo2Trend.size > 1) {
                SparkLine(
                    points   = state.spo2Trend,
                    color    = BluePrimary,
                    filled   = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                )
            }
        }

        // ── HRV Trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Heart Rate Variability (HRV)")
            Spacer(Modifier.height(6.dp))
            val currentHrv = state.hrvTrend.lastOrNull()?.value?.toInt() ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Current",  "$currentHrv ms", if(currentHrv < 40) StressHigh else TealPrimary)
                MetricPill("Baseline", "45 ms", TealPrimary)
            }
            Spacer(Modifier.height(10.dp))
            if (state.hrvTrend.size > 1) {
                SparkLine(
                    points   = state.hrvTrend.map { it.value },
                    color    = TealPrimary,
                    filled   = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                )
            }
        }

        // ── Stress History
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("Stress History (Real-time)")
            Spacer(Modifier.height(8.dp))
            if (state.stressTrend.size > 1) {
                SparkLine(
                    points   = state.stressTrend.map { it.score },
                    color    = StressHigh,
                    filled   = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                state.stressTrend.takeLast(5).forEach {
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
            text  = "Based on your latest biometric and device data",
            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
        )

        val renderedInsights = if (aiAnalysis.generatedInsights.isNotEmpty()) {
            aiAnalysis.generatedInsights.map { generated ->
                val severity = when (generated.severity.lowercase()) {
                    "high" -> StressLevel.HIGH
                    "moderate" -> StressLevel.MODERATE
                    else -> StressLevel.LOW
                }
                AiInsight(
                    id = generated.hashCode(),
                    icon = when (severity) {
                        StressLevel.HIGH -> "error"
                        StressLevel.MODERATE -> "warning"
                        StressLevel.LOW -> "insight"
                    },
                    title = generated.title,
                    description = generated.description,
                    severity = severity,
                )
            }
        } else {
            insightsState.insights
        }

        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("AI Analysis")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MetricPill("Stress Score", String.format("%.1f", aiAnalysis.stressScore), StressMod)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MetricPill("Stress Level", aiAnalysis.stressLevel.ifBlank { "N/A" }, when (aiAnalysis.stressLevel.uppercase()) {
                        "HIGH" -> StressHigh
                        "MODERATE" -> StressMod
                        "LOW" -> StressLow
                        else -> TextMuted
                    })
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MetricPill("Body Risk", String.format("%.1f", aiAnalysis.hardwareRisk), StressHigh)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MetricPill("Digital Risk", String.format("%.1f", aiAnalysis.digitalRisk), BluePrimary)
                }
            }
        }

        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("App Usage Categories (Today)")
            Spacer(Modifier.height(8.dp))
            if (state.usageCategoryShares.isEmpty()) {
                Text(
                    text = "No category usage data available yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                )
            } else {
                state.usageCategoryShares.forEach { share ->
                    UsageCategoryItem(
                        category = share.category,
                        percentage = share.percentage,
                        minutes = share.minutes,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        InsightSummaryBanner(
            high = renderedInsights.count { it.severity == StressLevel.HIGH },
            mod  = renderedInsights.count { it.severity == StressLevel.MODERATE },
            low  = renderedInsights.count { it.severity == StressLevel.LOW },
        )

        Spacer(Modifier.height(4.dp))
        SectionHeader("Detected patterns")

        renderedInsights.forEach { insight ->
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
                fontSize = 13.sp,
            ),
        )
    }
}

@Composable
private fun UsageCategoryItem(category: String, percentage: Double, minutes: Long) {
    val pctText = String.format("%.1f", percentage)
    val progressValue = (percentage / 100.0).toFloat().coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.W600,
                ),
            )
            Text(
                text = "$pctText% (${minutes}m)",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
            )
        }

        LinearProgressIndicator(
            progress = progressValue,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = TealPrimary,
            trackColor = Surface3,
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
            aiAnalysis     = AiAnalysisUiState(),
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
                    "error" -> androidx.compose.material.icons.Icons.Outlined.ErrorOutline
                    "warning" -> androidx.compose.material.icons.Icons.Outlined.WarningAmber
                    "insight" -> androidx.compose.material.icons.Icons.Outlined.Lightbulb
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
