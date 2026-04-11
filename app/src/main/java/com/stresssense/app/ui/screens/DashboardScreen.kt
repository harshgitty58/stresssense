package com.stresssense.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.ui.components.*
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.AiAnalysisUiState
import com.stresssense.app.viewmodel.DashboardUiState
import com.stresssense.app.viewmodel.StressExercise

@Composable
fun DashboardScreen(
    state          : DashboardUiState,
    aiAnalysis     : AiAnalysisUiState,
    onDownloadClick: () -> Unit,
    onExerciseClick: (StressExercise) -> Unit,
    onDismissEcg   : () -> Unit,
    onFeedback     : (Boolean) -> Unit,
    onRefreshUsage: () -> Unit,
) {
    val scroll = rememberScrollState()

    // ── ECG Prompt Dialog ───────────────────────────────────────────────────
    if (aiAnalysis.showEcgPrompt) {
        AlertDialog(
            onDismissRequest = onDismissEcg,
            containerColor = Surface2,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(androidx.compose.material.icons.Icons.Default.Warning, contentDescription = null, tint = StressHigh, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Elevated Stress Detected",
                        style = MaterialTheme.typography.titleLarge.copy(color = StressHigh)
                    )
                }
            },
            text = {
                Text(
                    "Your AI model has detected a high-stress pattern. " +
                    "An ECG scan can help pinpoint the cause. Would you like to scan now?",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissEcg,
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) { Text("Scan ECG Now", color = BackgroundDark) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onFeedback(false) // user said alert was wrong → send feedback
                    onDismissEcg()
                }) {
                    Text("Not Now", color = TextMuted)
                }
            }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        onRefreshUsage()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
            // ── Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text(
                            text  = "Good morning, Harsh",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text  = "Real-time stress analysis",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveDot()
                    IconButton(
                        onClick = onDownloadClick,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Surface2)
                            .size(40.dp)
                            .border(0.5.dp, BorderColor, CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Download Report",
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

        // ── Stress ring
        StressRing(
            score = state.vitals.stressScore,
            level = state.vitals.stressLevel,
        )

        // ── 6 stat cards in a 3x2 grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                label    = "Heart Rate",
                value    = "${state.vitals.heartRate}",
                unit     = "bpm",
                accent   = StressHigh,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label    = "HRV",
                value    = state.vitals.hrv,
                accent   = StressMod,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                label    = "SpO₂",
                value    = "${state.vitals.spo2}",
                unit     = "%",
                accent   = TealPrimary,
                modifier = Modifier.weight(1f),
            )
            
            val tempValue = if (state.vitals.temperature != null) String.format("%.1f", state.vitals.temperature) else "--"
            StatCard(
                label    = "Temperature",
                value    = tempValue,
                unit     = "°C",
                accent   = BluePrimary,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val sleepH = state.vitals.sleepHours.toInt()
            val sleepM = ((state.vitals.sleepHours - sleepH) * 60).toInt()
            StatCard(
                label    = "Sleep",
                value    = "${sleepH}h ${sleepM}m",
                accent   = BluePrimary,
                modifier = Modifier.weight(1f),
            )
            val scH = state.vitals.screenTime.toInt()
            val scM = ((state.vitals.screenTime - scH) * 60).toInt()
            StatCard(
                label    = "System S. Time",
                value    = "${scH}h ${scM}m",
                accent   = TealPrimary,
                modifier = Modifier.weight(1f),
            )
        }

        // ── 24h stress trend
        AppCard(modifier = Modifier.fillMaxWidth()) {
            SectionHeader("24h Stress Trend")
            Spacer(Modifier.height(10.dp))
            SparkLine(
                points   = state.stressTrend.map { it.score },
                color    = state.vitals.stressLevel.color(),
                filled   = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
            )
            Spacer(Modifier.height(6.dp))
            // Hour labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (state.stressTrend.isNotEmpty()) {
                    Text(text = state.stressTrend.first().hourLabel, style = MaterialTheme.typography.labelSmall)
                    if (state.stressTrend.size > 2) {
                        Text(text = state.stressTrend[state.stressTrend.size / 2].hourLabel, style = MaterialTheme.typography.labelSmall)
                    }
                    if (state.stressTrend.size > 1) {
                         Text(text = state.stressTrend.last().hourLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // ── AI insight card (Smart Tip from backend, fallback to local)
        val tipText = if (aiAnalysis.smartTip.isNotBlank()) aiAnalysis.smartTip else state.aiInsight
        AiInsightCard(
            insight       = tipText,
            suggestion    = aiAnalysis.suggestions.firstOrNull(),
            isPersonalized = aiAnalysis.isPersonalized,
        )

        // ── Risk Tomorrow card (backend prediction)
        if (aiAnalysis.riskTomorrow.isNotBlank()) {
            RiskTomorrowCard(prediction = aiAnalysis.riskTomorrow)
        }

        // ── Exercises for Stress Relief
        StressExercisesSection(
            exercises = state.exercises,
            onExerciseClick = onExerciseClick
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun StressExercisesSection(
    exercises: List<StressExercise>,
    onExerciseClick: (StressExercise) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Relieve Stress")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 20.dp)
        ) {
            items(exercises) { ex ->
                ExerciseCard(ex, onClick = { onExerciseClick(ex) })
            }
        }
    }
}

@Composable
fun ExerciseCard(ex: StressExercise, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        color = Surface2,
        border = BorderStroke(0.5.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.material3.Icon(
                imageVector = when(ex.icon) {
                    "self_improvement" -> androidx.compose.material.icons.Icons.Default.SelfImprovement
                    "directions_walk" -> androidx.compose.material.icons.Icons.Default.DirectionsWalk
                    "bedtime" -> androidx.compose.material.icons.Icons.Default.Bedtime
                    else -> androidx.compose.material.icons.Icons.Default.Air
                },
                contentDescription = null,
                tint = TealPrimary,
                modifier = Modifier.size(24.dp)
            )
            Text(ex.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            Text(ex.duration, style = MaterialTheme.typography.labelSmall.copy(color = TealPrimary))
        }
    }
}

// ── Live pulsing dot ──────────────────────────────────────────────────────────
@Composable
private fun LiveDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue   = 0.3f,
        targetValue    = 1f,
        animationSpec  = infiniteRepeatable(
            animation  = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "liveAlpha",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(TealPrimary.copy(alpha = 0.10f))
            .border(0.5.dp, TealPrimary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(TealPrimary.copy(alpha = alpha)),
        )
        Text(
            text  = "LIVE",
            style = MaterialTheme.typography.labelSmall.copy(
                color      = TealPrimary,
                fontWeight = FontWeight.W600,
                fontSize   = 10.sp,
            ),
        )
    }
}

// ── AI Insight card ───────────────────────────────────────────────────────────
@Composable
private fun AiInsightCard(insight: String, suggestion: String? = null, isPersonalized: Boolean = false) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BluePrimary.copy(alpha = 0.08f))
            .border(0.5.dp, BluePrimary.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    androidx.compose.material.icons.Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text  = "SMART TIP",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color        = BluePrimary,
                        fontWeight   = FontWeight.W600,
                        letterSpacing = 1.5.sp,
                        fontSize     = 11.sp,
                    ),
                )
            }
            if (isPersonalized) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(TealPrimary.copy(alpha = 0.15f))
                        .border(0.5.dp, TealPrimary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text  = "✦ Personalized",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color      = TealPrimary,
                            fontWeight = FontWeight.W600,
                            fontSize   = 9.sp,
                        ),
                    )
                }
            }
        }
        Text(
            text  = insight,
            style = MaterialTheme.typography.bodyLarge.copy(
                color      = TextPrimary,
                fontWeight = FontWeight.W400,
            ),
        )
        if (!suggestion.isNullOrBlank()) {
            Text(
                text = "Suggestion: $suggestion",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextSecondary,
                    fontWeight = FontWeight.W500,
                ),
            )
        }
    }
}

// ── Risk Tomorrow card ────────────────────────────────────────────────────────
@Composable
private fun RiskTomorrowCard(prediction: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StressMod.copy(alpha = 0.07f))
            .border(0.5.dp, StressMod.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                androidx.compose.material.icons.Icons.Default.Timeline,
                contentDescription = null,
                tint = StressMod,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text  = "RISK FOR TOMORROW",
                style = MaterialTheme.typography.labelLarge.copy(
                    color        = StressMod,
                    fontWeight   = FontWeight.W600,
                    letterSpacing = 1.5.sp,
                    fontSize     = 11.sp,
                ),
            )
        }
        Text(
            text  = prediction,
            style = MaterialTheme.typography.bodyLarge.copy(
                color      = TextPrimary,
                fontWeight = FontWeight.W400,
            ),
        )
    }
}
