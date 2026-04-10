package com.stresssense.app.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stresssense.app.data.api.StressApiService
import com.stresssense.app.data.model.*
import com.stresssense.app.data.supabase.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ── UI state containers ───────────────────────────────────────────────────────
data class DashboardUiState(
    val vitals       : VitalsSnapshot      = MockRepository.vitals,
    val stressTrend  : List<StressTrendPoint> = MockRepository.stressTrend,
    val aiInsight    : String              = "Stress is high due to low sleep and late-night phone usage.",
    val isLoading    : Boolean             = false,
    val recoveryScore: Int                 = 72, 
    val exercises    : List<StressExercise> = mockExercises,
    val breaksTaken  : Int                 = 0
)

data class StressExercise(
    val title: String,
    val duration: String,
    val icon: String,
    val category: String
)

val mockExercises = listOf(
    StressExercise("4-7-8 Breathing", "5 min", "🫁", "Breathing"),
    StressExercise("Body Scan", "10 min", "🧘", "Meditation"),
    StressExercise("Quick Walk", "15 min", "🚶", "Physical"),
    StressExercise("Power Nap", "20 min", "😴", "Rest")
)

data class AnalyticsFilter(val label: String)
val analyticsFilters = listOf(
    AnalyticsFilter("Today"),
    AnalyticsFilter("Week"),
    AnalyticsFilter("Month"),
)

data class AnalyticsUiState(
    val ecgWaveform     : List<Float>          = MockRepository.ecgWaveform,
    val heartRateTrend  : List<Float>          = MockRepository.heartRateTrend,
    val hrvTrend        : List<HrvTrendPoint>  = MockRepository.hrvTrend,
    val stressTrend     : List<StressTrendPoint> = MockRepository.stressTrend,
    val selectedFilter  : AnalyticsFilter      = analyticsFilters[0],
)

data class InsightsUiState(
    val insights : List<AiInsight> = MockRepository.insights,
)

data class AlertsUiState(
    val alerts : List<StressAlert> = MockRepository.alerts,
)

data class ProfileUiState(
    val userName   : String            = "Harsh",
    val sensors    : List<SensorStatus> = MockRepository.sensors,
    val lastSynced : String            = "Just now",
)


// ── AI Analysis state (from backend) ─────────────────────────────────────────
data class AiAnalysisUiState(
    val isLoading       : Boolean = false,
    val stressLevel     : String  = "",
    val stressScore     : Double  = 0.0,
    val smartTip        : String  = "",        // behavioral_insight
    val riskTomorrow    : String  = "",        // prediction
    val isPersonalized  : Boolean = false,
    val showEcgPrompt   : Boolean = false,
    val lastAnalysisInputs: Map<String, String> = emptyMap(), // for feedback
)

// ── ViewModel ─────────────────────────────────────────────────────────────────
class StressSenseViewModel : ViewModel() {

    private val _dashboard  = MutableStateFlow(DashboardUiState())
    val dashboard: StateFlow<DashboardUiState> = _dashboard.asStateFlow()

    private val _analytics  = MutableStateFlow(AnalyticsUiState())
    val analytics: StateFlow<AnalyticsUiState> = _analytics.asStateFlow()

    private val _insights   = MutableStateFlow(InsightsUiState())
    val insights: StateFlow<InsightsUiState>   = _insights.asStateFlow()

    private val _alerts     = MutableStateFlow(AlertsUiState())
    val alerts: StateFlow<AlertsUiState>       = _alerts.asStateFlow()

    private val _profile    = MutableStateFlow(ProfileUiState())
    val profile: StateFlow<ProfileUiState>     = _profile.asStateFlow()


    private val _aiAnalysis = MutableStateFlow(AiAnalysisUiState())
    val aiAnalysis: StateFlow<AiAnalysisUiState> = _aiAnalysis.asStateFlow()

    init {
        startLivePolling()
        startPeriodicAnalysis()
        refreshRecoveryScore()
    }

    // ── Poll Supabase every 1 second for the latest sensor reading ─────────────
    private fun startLivePolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    val reading = supabase
                        .from("sensor_readings")
                        .select {
                            order("timestamp", Order.DESCENDING)
                            limit(1)
                        }
                        .decodeSingle<SensorReading>()
                    updateVitals(reading)
                } catch (e: Exception) {
                    Log.e("SensorPoll", "Failed to fetch latest reading", e)
                }
                delay(1_000L) // poll every 1 second
            }
        }
    }

    private fun updateVitals(reading: SensorReading) {
        _dashboard.update { state ->
            val newStressLevel = when {
                reading.heartRate > 100 -> StressLevel.HIGH
                reading.heartRate > 80  -> StressLevel.MODERATE
                else                   -> StressLevel.LOW
            }
            val newStressScore = (reading.heartRate - 40).coerceIn(0, 100)
            val newHrv = when (newStressLevel) {
                StressLevel.HIGH     -> "Low"
                StressLevel.MODERATE -> "Moderate"
                StressLevel.LOW      -> "High"
            }

            val updatedVitals = state.vitals.copy(
                heartRate   = reading.heartRate,
                spo2        = reading.spo2,
                temperature = reading.temperature,
                stressLevel = newStressLevel,
                stressScore = newStressScore,
                hrv         = newHrv,
            )

            // Rolling trend: keep last 8 points
            val hourLabel = try {
                val instant = if (reading.timestamp != null)
                    Instant.parse(reading.timestamp)
                else
                    Instant.now()
                DateTimeFormatter.ofPattern("h:mma")
                    .withZone(ZoneId.systemDefault())
                    .format(instant)
            } catch (e: Exception) { "Now" }

            val updatedTrend = (state.stressTrend + StressTrendPoint(hourLabel, newStressScore.toFloat()))
                .takeLast(8)

            state.copy(
                vitals        = updatedVitals,
                stressTrend   = updatedTrend,
                recoveryScore = calculateRecoveryScore(updatedVitals, state.breaksTaken)
            )
        }
    }

    private fun calculateRecoveryScore(vitals: VitalsSnapshot, breaks: Int): Int {
        var score = 40 // Base level
        
        // Gamification Logic:
        // 1. Good sleep -> +10 (threshold > 7h)
        if (vitals.sleepHours >= 7f) score += 10
        
        // 2. Less screen time -> +5 (threshold < 4h)
        if (vitals.screenTime <= 4f) score += 5
        
        // 3. Break taken -> +8 per break (max 3 breaks counted for score)
        score += (breaks * 8).coerceAtMost(24)
        
        // 4. Low Stress bonus -> +20
        if (vitals.stressLevel == StressLevel.LOW) score += 21
        
        return score.coerceIn(0, 100)
    }

    fun takeBreak() {
        _dashboard.update { state ->
            val newBreaks = state.breaksTaken + 1
            state.copy(
                breaksTaken = newBreaks,
                recoveryScore = calculateRecoveryScore(state.vitals, newBreaks)
            )
        }
    }

    fun refreshRecoveryScore() {
        _dashboard.update { it.copy(recoveryScore = calculateRecoveryScore(it.vitals, it.breaksTaken)) }
    }

    fun generateHealthReport(): String {
        val d = _dashboard.value
        val a = _analytics.value
        val i = _insights.value
        
        return """
            StressSense Health Report
            -------------------------
            Status: ${d.vitals.stressLevel} (Score: ${d.vitals.stressScore})
            Vitals: HR ${d.vitals.heartRate} bpm, SpO2 ${d.vitals.spo2}%
            Recovery Score: ${d.recoveryScore}/100
            
            Habits:
            - Sleep: ${d.vitals.sleepHours}h
            - Screen Time: ${d.vitals.screenTime}h
            - Breaks Taken: ${d.breaksTaken}
            
            Top AI Insights:
            ${i.insights.take(2).joinToString("\n") { "• ${it.title}: ${it.description}" }}
            
            Generated for Harsh.
        """.trimIndent()
    }


    fun selectAnalyticsFilter(filter: AnalyticsFilter) {
        _analytics.update { it.copy(selectedFilter = filter) }
    }

    // \u2500\u2500 AI Backend: periodic analysis every 15 minutes \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    private fun startPeriodicAnalysis() {
        viewModelScope.launch {
            while (true) {
                runAnalysis()
                delay(15 * 60 * 1_000L) // every 15 minutes
            }
        }
    }

    // \u2500\u2500 Run /analyze on-demand (called on dashboard open or from periodic task) \u2500\u2500
    fun runAnalysis() {
        val vitals = _dashboard.value.vitals
        val request = StressRequest(
            heart_rate         = vitals.heartRate.toDouble(),
            spo2               = vitals.spo2.toDouble(),
            screen_time        = vitals.screenTime.toDouble(),
            sleep_hours        = vitals.sleepHours.toDouble(),
            late_night_usage   = false, // TODO: wire UsageStatsManager
            app_switches       = 0,     // TODO: wire UsageStatsManager
            social_media_ratio = 0.0,   // TODO: calculate from UsageStats
        )
        val inputsMap = mapOf(
            "heart_rate"          to request.heart_rate.toString(),
            "spo2"                to request.spo2.toString(),
            "screen_time"         to request.screen_time.toString(),
            "sleep_hours"         to request.sleep_hours.toString(),
            "late_night_usage"    to request.late_night_usage.toString(),
            "app_switches"        to request.app_switches.toString(),
            "social_media_ratio"  to request.social_media_ratio.toString(),
        )

        _aiAnalysis.update { it.copy(isLoading = true, lastAnalysisInputs = inputsMap) }

        viewModelScope.launch {
            val response = StressApiService.analyze(request)
            if (response != null) {
                _aiAnalysis.update { it.copy(
                    isLoading      = false,
                    stressLevel    = response.stress_level,
                    stressScore    = response.stress_score,
                    smartTip       = response.behavioral_insight,
                    riskTomorrow   = response.prediction,
                    isPersonalized = response.is_personalized,
                    showEcgPrompt  = response.trigger_ecg,
                ) }
                // Also push the AI stress level into the dashboard insight
                _dashboard.update { it.copy(aiInsight = response.behavioral_insight) }
            } else {
                _aiAnalysis.update { it.copy(isLoading = false) }
            }
        }
    }

    // \u2500\u2500 /feedback: user says "this alert was wrong" \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    fun sendFeedback(wasCorrect: Boolean, actualLevel: String? = null) {
        val inputs = _aiAnalysis.value.lastAnalysisInputs
        viewModelScope.launch {
            StressApiService.sendFeedback(
                FeedbackRequest(
                    correct              = wasCorrect,
                    actual_stress_level  = actualLevel,
                    features_at_time     = inputs,
                )
            )
        }
    }

    // \u2500\u2500 Dismiss ECG prompt dialog \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    fun dismissEcgPrompt() {
        _aiAnalysis.update { it.copy(showEcgPrompt = false) }
    }

}
