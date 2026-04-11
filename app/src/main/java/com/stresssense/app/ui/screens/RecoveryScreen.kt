package com.stresssense.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stresssense.app.ui.components.AppCard
import com.stresssense.app.ui.components.SectionHeader
import com.stresssense.app.ui.theme.*
import com.stresssense.app.viewmodel.DashboardUiState
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import java.time.LocalDate
import kotlin.math.max

@Composable
fun RecoveryScreen(state: DashboardUiState, onTakeBreak: () -> Unit) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val questionnaire = remember { stressQuestionnaire }
    val maxStressScore = questionnaire.size * 3

    var quizStarted by rememberSaveable { mutableStateOf(false) }
    var currentQuestionIndex by rememberSaveable { mutableStateOf(0) }
    var totalStressPoints by rememberSaveable { mutableStateOf(0) }
    var xpPoints by rememberSaveable { mutableStateOf(0) }
    var coins by rememberSaveable { mutableStateOf(0) }
    var latestResultTitle by rememberSaveable { mutableStateOf("") }
    var latestResultMessage by rememberSaveable { mutableStateOf("") }
    var latestResultAdvice by rememberSaveable { mutableStateOf("") }
    var latestResultColorHex by rememberSaveable { mutableStateOf("#8FD0C8") }
    var showResult by rememberSaveable { mutableStateOf(false) }

    var moodHistoryScores by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var moodHistoryLabels by rememberSaveable { mutableStateOf(listOf<String>()) }
    var moodHistoryDates by rememberSaveable { mutableStateOf(listOf<String>()) }

    val videoCategories = listOf(
        RecoveryVideoCategory(
            name = "Music",
            videos = listOf(
                RecoveryVideo("Calm Piano Music", "https://www.youtube.com/watch?v=6Kj-ye-aYBA"),
                RecoveryVideo("Relaxing Ambient Session", "https://www.youtube.com/watch?v=Iyp4HkADvrw&list=RDIyp4HkADvrw&start_radio=1"),
                RecoveryVideo("Deep Relax Instrumental", "https://www.youtube.com/watch?v=vPvIxwh9N2w"),
                RecoveryVideo("Stress Relief Music", "https://www.youtube.com/watch?v=b1iq8y9Tvd4"),
            )
        ),
        RecoveryVideoCategory(
            name = "Meditation",
            videos = listOf(
                RecoveryVideo("10 Minute Guided Meditation", "https://www.youtube.com/watch?v=q-QITSveufg"),
                RecoveryVideo("Mindfulness Reset", "https://www.youtube.com/watch?v=8ln4XfRi6uw"),
                RecoveryVideo("Body Scan Meditation", "https://www.youtube.com/watch?v=sfSDQRdIvTc&list=PLe1px9-uNQTqk7Ks-dMlHpd0HuRjUs52n"),
            )
        ),
        RecoveryVideoCategory(
            name = "Breathing",
            videos = listOf(
                RecoveryVideo("Box Breathing Exercise", "https://www.youtube.com/watch?v=8TTABLdGCKI"),
                RecoveryVideo("4-7-8 Breathing", "https://www.youtube.com/watch?v=blbv5UTBCGg"),
            )
        ),
        RecoveryVideoCategory(
            name = "Yoga",
            videos = listOf(
                RecoveryVideo("Morning Stress Relief Yoga", "https://www.youtube.com/watch?v=IGQgt3eHoRc"),
                RecoveryVideo("Quick Office Yoga", "https://www.youtube.com/watch?v=yqeirBfn2j4"),
                RecoveryVideo("Gentle Evening Yoga", "https://www.youtube.com/watch?v=f1LvJUt9fIg"),
            )
        ),
        RecoveryVideoCategory(
            name = "Motivation",
            videos = listOf(
                RecoveryVideo("Powerful Motivation Talk", "https://www.youtube.com/watch?v=TYWI929nZKg"),
                RecoveryVideo("Keep Going Speech", "https://www.youtube.com/watch?v=lDEkOzvysm0"),
                RecoveryVideo("Mindset Upgrade", "https://www.youtube.com/watch?v=8LQ2wZZicUA"),
            )
        ),
    )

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

        SectionHeader("Stress Quest & Mood Tracking")

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!quizStarted && !showResult) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Wanna answer a few quick questions to know your stress?",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.W700,
                            )
                        )
                    }

                    Text(
                        text = "Play a 2-minute stress quest, earn XP, and get an instant stress prediction.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                    )

                    Button(
                        onClick = {
                            quizStarted = true
                            currentQuestionIndex = 0
                            totalStressPoints = 0
                            xpPoints = 0
                            coins = 0
                            showResult = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start Quick Stress Quest", color = BackgroundDark)
                    }

                    if (moodHistoryScores.isNotEmpty()) {
                        Text(
                            text = "Mood Trend (recent check-ins)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.W600,
                            )
                        )

                        val startIndex = max(0, moodHistoryScores.size - 6)
                        (startIndex until moodHistoryScores.size).forEach { i ->
                            val scorePercent = (moodHistoryScores[i] / maxStressScore.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${moodHistoryDates[i]} - ${moodHistoryLabels[i]}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary),
                                    )
                                    Text(
                                        text = "${moodHistoryScores[i]}/$maxStressScore",
                                        style = MaterialTheme.typography.labelMedium.copy(color = TextMuted),
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { scorePercent },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = TealPrimary,
                                    trackColor = BorderColor,
                                )
                            }
                        }
                    }
                }

                if (quizStarted) {
                    val question = questionnaire[currentQuestionIndex]
                    val progress = (currentQuestionIndex + 1) / questionnaire.size.toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${currentQuestionIndex + 1}/${questionnaire.size}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.W600,
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = TealPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "XP $xpPoints | Coins $coins",
                                style = MaterialTheme.typography.labelMedium.copy(color = TealPrimary),
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = TealPrimary,
                        trackColor = BorderColor,
                    )

                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.W700,
                        )
                    )

                    question.options.forEach { option ->
                        OutlinedButton(
                            onClick = {
                                totalStressPoints += option.score
                                xpPoints += 12
                                coins += (4 - option.score)

                                if (currentQuestionIndex == questionnaire.lastIndex) {
                                    val result = evaluateStressRisk(totalStressPoints, maxStressScore)
                                    latestResultTitle = result.title
                                    latestResultMessage = result.message
                                    latestResultAdvice = result.advice
                                    latestResultColorHex = result.colorHex

                                    moodHistoryScores = (moodHistoryScores + totalStressPoints).takeLast(10)
                                    moodHistoryLabels = (moodHistoryLabels + result.title).takeLast(10)
                                    moodHistoryDates = (moodHistoryDates + LocalDate.now().toString()).takeLast(10)

                                    quizStarted = false
                                    showResult = true
                                } else {
                                    currentQuestionIndex += 1
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Text(
                                text = option.label,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                            )
                        }
                    }
                }

                if (showResult) {
                    val resultColor = androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(latestResultColorHex))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface3)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Your Stress Quest Result",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.W700,
                            )
                        )
                        Text(
                            text = latestResultTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                color = resultColor,
                                fontWeight = FontWeight.W800,
                            )
                        )
                        Text(
                            text = latestResultMessage,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        )
                        Text(
                            text = "Suggestion: $latestResultAdvice",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                        )
                        Text(
                            text = "Final XP: $xpPoints   •   Coins earned: $coins",
                            style = MaterialTheme.typography.labelLarge.copy(color = TealPrimary),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                quizStarted = true
                                currentQuestionIndex = 0
                                totalStressPoints = 0
                                xpPoints = 0
                                coins = 0
                                showResult = false
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Play Again", color = BackgroundDark)
                        }

                        OutlinedButton(
                            onClick = { showResult = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Text("Done", color = TextPrimary)
                        }
                    }
                }
            }
        }

        SectionHeader("Recovery Videos")

        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Tap any video to open in YouTube",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                )

                videoCategories.forEach { category ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.W600,
                            )
                        )

                        category.videos.forEach { video ->
                            VideoListItem(
                                video = video,
                                onClick = { openYouTubeApp(context, video.url) },
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

private data class RecoveryVideoCategory(
    val name: String,
    val videos: List<RecoveryVideo>,
)

private data class RecoveryVideo(
    val title: String,
    val url: String,
)

private data class StressQuestion(
    val prompt: String,
    val options: List<StressAnswerOption>,
)

private data class StressAnswerOption(
    val label: String,
    val score: Int,
)

private data class StressResult(
    val title: String,
    val message: String,
    val advice: String,
    val colorHex: String,
)

private val standardStressOptions = listOf(
    StressAnswerOption("Not at all", 0),
    StressAnswerOption("Sometimes", 1),
    StressAnswerOption("Often", 2),
    StressAnswerOption("Almost always", 3),
)

private val stressQuestionnaire = listOf(
    StressQuestion("How often did you feel overwhelmed today?", standardStressOptions),
    StressQuestion("Did you find it hard to focus on simple tasks?", standardStressOptions),
    StressQuestion("Did your body feel tense (neck, shoulders, jaw)?", standardStressOptions),
    StressQuestion("How irritable or emotionally reactive were you today?", standardStressOptions),
    StressQuestion("How often did your thoughts race without a break?", standardStressOptions),
    StressQuestion("Did you feel tired even after resting?", standardStressOptions),
    StressQuestion("Did your screen/notification load increase your anxiety?", standardStressOptions),
    StressQuestion("How difficult was it to relax before sleep?", standardStressOptions),
)

private fun evaluateStressRisk(score: Int, maxScore: Int): StressResult {
    val ratio = score / maxScore.toFloat()
    return when {
        ratio < 0.34f -> StressResult(
            title = "Low Stress",
            message = "You are currently managing stress well. Keep your habits consistent.",
            advice = "Maintain sleep routine, keep short breaks, and continue light activity.",
            colorHex = "#6BCB77",
        )
        ratio < 0.67f -> StressResult(
            title = "Moderate Stress",
            message = "Some stress signals are present. Early intervention can prevent escalation.",
            advice = "Try breathing exercises, limit overstimulation, and schedule decompression blocks.",
            colorHex = "#F2C94C",
        )
        else -> StressResult(
            title = "High Stress Risk",
            message = "Multiple indicators suggest high stress load right now.",
            advice = "Take a guided break, reduce inputs, and consider talking to someone you trust.",
            colorHex = "#EB5757",
        )
    }
}

private fun extractYouTubeVideoId(url: String): String? {
    val uri = Uri.parse(url)
    return uri.getQueryParameter("v")
        ?: if (uri.host?.contains("youtu.be") == true) uri.lastPathSegment else null
}

private fun openYouTubeApp(context: android.content.Context, url: String) {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        `package` = "com.google.android.youtube"
    }
    val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))

    runCatching { context.startActivity(appIntent) }
        .onFailure { context.startActivity(fallbackIntent) }
}

@Composable
private fun VideoListItem(video: RecoveryVideo, onClick: () -> Unit) {
    val context = LocalContext.current
    val videoId = extractYouTubeVideoId(video.url)
    val thumbnailUrl = videoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
    val imageRequest = remember(thumbnailUrl) {
        thumbnailUrl?.let {
            ImageRequest.Builder(context)
                .data(it)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface3)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (thumbnailUrl != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = video.title,
                modifier = Modifier
                    .size(width = 120.dp, height = 68.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(width = 120.dp, height = 68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Surface2),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "YouTube",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.W600,
                ),
                maxLines = 2,
            )
            Text(
                text = "Open in YouTube",
                style = MaterialTheme.typography.labelMedium.copy(color = TealPrimary),
            )
        }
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
