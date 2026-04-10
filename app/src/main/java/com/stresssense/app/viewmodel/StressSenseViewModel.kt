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
        StressExercise("4-7-8 Breathing", "5 min", "air", "Breathing"),
        StressExercise("Body Scan", "10 min", "self_improvement", "Meditation"),
        StressExercise("Quick Walk", "15 min", "directions_walk", "Physical"),
        StressExercise("Power Nap", "20 min", "bedtime", "Rest")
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

enum class PrescriptionStatus { NONE, PENDING_DOCTOR, APPROVED }

data class PrescriptionTemplate(
    val symptoms: String = "",
    val suggestedMedicines: List<Medicine> = emptyList(),
    val status: PrescriptionStatus = PrescriptionStatus.NONE
)

data class DawaTrackUiState(
    val medicines: List<Medicine> = emptyList(),
    val reminders: List<PrescriptionReminder> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val activePrescription: PrescriptionTemplate? = null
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

    private val _dawaTrack = MutableStateFlow(DawaTrackUiState())
    val dawaTrack: StateFlow<DawaTrackUiState> = _dawaTrack.asStateFlow()

    private val _aiAnalysis = MutableStateFlow(AiAnalysisUiState())
    val aiAnalysis: StateFlow<AiAnalysisUiState> = _aiAnalysis.asStateFlow()

    init {
        startLivePolling()
        startPeriodicAnalysis()
        refreshRecoveryScore()
    }

    // ── Poll Supabase every 3 seconds for the latest stress_log ─────────────
    private fun startLivePolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    val reading = supabase
                        .from("stress_logs")
                        .select {
                            order("created_at", Order.DESCENDING)
                            limit(1)
                        }
                        .decodeSingle<StressLog>()
                    updateVitals(reading)
                } catch (e: Exception) {
                    Log.e("SensorPoll", "Failed to fetch latest reading", e)
                }
                delay(3_000L) // poll every 3 seconds
            }
        }
    }

    private fun updateVitals(reading: StressLog) {
        _dashboard.update { state ->
            val heartRate = reading.heart_rate?.toInt() ?: 75
            val newStressLevel = when {
                heartRate > 100 -> StressLevel.HIGH
                heartRate > 80  -> StressLevel.MODERATE
                else            -> StressLevel.LOW
            }
            val newStressScore = (learningScore(reading)).coerceIn(0, 100)
            val newHrv = when (newStressLevel) {
                StressLevel.HIGH     -> "Low"
                StressLevel.MODERATE -> "Moderate"
                StressLevel.LOW      -> "High"
            }

            val updatedVitals = state.vitals.copy(
                heartRate   = heartRate,
                spo2        = reading.spo2?.toInt() ?: 98,
                temperature = 36.5, // Not in stressLog table, use default
                stressLevel = newStressLevel,
                stressScore = newStressScore,
                hrv         = newHrv,
                screenTime  = reading.screen_time?.toFloat() ?: 0f,
                sleepHours  = reading.sleep_hours?.toFloat() ?: 0f,
            )

            // Rolling trend: keep last 8 points
            val hourLabel = try {
                val instant = if (reading.created_at != null)
                    Instant.parse(reading.created_at)
                else
                    Instant.now()
                DateTimeFormatter.ofPattern("HH:mm:ss")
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

    private fun learningScore(reading: StressLog): Int {
        if (reading.stress_score != null) return reading.stress_score.toInt()
        val hr = reading.heart_rate?.toInt() ?: 75
        return (hr - 40).coerceIn(0, 100)
    }

    private fun calculateRecoveryScore(vitals: VitalsSnapshot, breaks: Int): Int {
        var score: Float = 40f // Base level
        
        // Gamification Logic Dynamic based on real factors:
        // 1. Sleep tracking (Max +30)
        // Optimal is 8h, cap at 9h
        val sleepBonus = (vitals.sleepHours / 8f) * 20f
        val sleepThresholdBonus = if (vitals.sleepHours >= 7f) 10f else 0f
        score += (sleepBonus + sleepThresholdBonus).coerceAtMost(30f)
        
        // 2. Screen time tracking (Max +20)
        // 0 hours is +20, penalize as it goes up (0 points if > 8 hours)
        val screenPenalty = (vitals.screenTime / 6f) * 15f
        val screenBonus = (20f - screenPenalty).coerceIn(0f, 20f)
        score += screenBonus
        
        // 3. Breaks taken (Max +24)
        score += (breaks * 8f).coerceAtMost(24f)
        
        // 4. Low Stress state bonus -> +20
        if (vitals.stressLevel == StressLevel.LOW) score += 20f
        
        return score.toInt().coerceIn(0, 100)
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

    fun searchMedicines(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _dawaTrack.update { it.copy(medicines = emptyList(), isLoading = false, error = null) }
                return@launch
            }
            
            _dawaTrack.update { it.copy(isLoading = true, error = null) }
            try {
                val results = supabase.from("new_medicine_dataset")
                    .select {
                        filter {
                            or {
                                ilike("name", "%$query%")
                                ilike("short_composition", "%$query%")
                            }
                        }
                    }.decodeList<Medicine>()
                
                val lowerQuery = query.lowercase().trim()
                val sortedResults = results.sortedWith(compareBy<Medicine> { med ->
                    val name = med.name?.lowercase() ?: ""
                    val comp = med.shortComposition?.lowercase() ?: ""
                    when {
                        name == lowerQuery -> 0
                        name.startsWith(lowerQuery) -> 1
                        comp.contains(lowerQuery) -> 2
                        else -> 3
                    }
                }.thenBy { it.name })

                _dawaTrack.update { it.copy(medicines = sortedResults, isLoading = false) }
            } catch (e: Exception) {
                Log.e("SupabaseSearch", "Error fetching medicines", e)
                _dawaTrack.update { it.copy(isLoading = false, medicines = emptyList(), error = e.message) }
            }
        }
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

    // ── Prescription Flow ────────────────────────────────────────────────────────
    fun generatePrescription(symptoms: String) {
        val allMeds = _dawaTrack.value.medicines
        // Mock matching logic: if symptom matched uses or therapeuticClass
        val suggested = allMeds.filter { med ->
            val query = symptoms.lowercase()
            val uses = med.uses?.lowercase() ?: ""
            val cat = med.therapeuticClass?.lowercase() ?: ""
            val words = query.split(" ")
            words.any { uses.contains(it) } || cat.contains("pain") || cat.contains("stress")
        }.take(3) // Suggest up to 3 meds

        val finalSuggested = if (suggested.isEmpty()) allMeds.take(2) else suggested // fallback

        val template = PrescriptionTemplate(
            symptoms = symptoms,
            suggestedMedicines = finalSuggested,
            status = PrescriptionStatus.PENDING_DOCTOR
        )
        _dawaTrack.value = _dawaTrack.value.copy(activePrescription = template)
    }

    fun approvePrescription() {
        val current = _dawaTrack.value.activePrescription
        if (current != null) {
            _dawaTrack.value = _dawaTrack.value.copy(
                activePrescription = current.copy(status = PrescriptionStatus.APPROVED)
            )
        }
    }

    fun clearPrescription() {
        _dawaTrack.value = _dawaTrack.value.copy(activePrescription = null)
    }
}
