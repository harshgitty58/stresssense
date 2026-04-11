package com.stresssense.app.viewmodel

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stresssense.app.data.api.StressApiService
import com.stresssense.app.data.model.*
import com.stresssense.app.data.supabase.supabase
import com.stresssense.app.utils.AppUsageStat
import com.stresssense.app.utils.UsageCategoryShare
import com.stresssense.app.utils.UsageStatsHelper
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// ── UI state containers ───────────────────────────────────────────────────────
data class DashboardUiState(
    val vitals       : VitalsSnapshot      = MockRepository.vitals,
    val stressTrend  : List<StressTrendPoint> = MockRepository.stressTrend,
    val aiInsight    : String              = "Stress is high due to low sleep and late-night phone usage.",
    val isLoading    : Boolean             = false,
    val recoveryScore: Int                 = 72, 
    val exercises    : List<StressExercise> = mockExercises,
    val breaksTaken  : Int                 = 0,
    val usageAccessGranted: Boolean        = false,
    val topAppUsage  : List<AppUsageStat>  = emptyList(),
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
    val ecgWaveform     : List<Float>          = emptyList(),
    val heartRateTrend  : List<Float>          = emptyList(),
    val spo2Trend       : List<Float>          = emptyList(),
    val hrvTrend        : List<HrvTrendPoint>  = emptyList(),
    val stressTrend     : List<StressTrendPoint> = emptyList(),
    val usageCategoryShares: List<UsageCategoryShare> = emptyList(),
    val selectedFilter  : AnalyticsFilter      = analyticsFilters[0],
    val currentEcgStatus: String               = "Calculating...",
    val isExporting     : Boolean              = false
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
    val connectedSensors: Int          = MockRepository.sensors.count { it.connected },
    val totalSensors: Int              = MockRepository.sensors.size,
    val avgStressScore: Int            = MockRepository.vitals.stressScore,
    val insightsCount: Int             = MockRepository.insights.size,
)


// ── AI Analysis state (from backend) ─────────────────────────────────────────
data class AiAnalysisUiState(
    val isLoading       : Boolean = false,
    val stressLevel     : String  = "",
    val stressScore     : Double  = 0.0,
    val smartTip        : String  = "",        // behavioral_insight
    val riskTomorrow    : String  = "",        // prediction
    val suggestions     : List<String> = emptyList(),
    val generatedInsights: List<GeneratedInsight> = emptyList(),
    val hardwareRisk    : Double = 0.0,
    val digitalRisk     : Double = 0.0,
    val isPersonalized  : Boolean = false,
    val showEcgPrompt   : Boolean = false,
    val lastAnalysisInputs: Map<String, String> = emptyMap(), // for feedback
)

// ── ViewModel ─────────────────────────────────────────────────────────────────
class StressSenseViewModel : ViewModel() {
    private var appContext: Context? = null
    private var usagePollingStarted = false
    private val digitalSnapshotTable = "digital_behavior_snapshots"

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
    private var lastSensorMarker: String? = null
    private var latestSensorStressScore: Int = MockRepository.vitals.stressScore
    private var latestSensorStressLevel: StressLevel = MockRepository.vitals.stressLevel
    private var latestAiStressScore: Double? = null
    private var latestAiStressLevel: String? = null



    init {
        observeDynamicProfile()
        startSensorPolling()
        startPeriodicAnalysis()
        refreshRecoveryScore()
        fetchEcgData()
        fetchHistoricalData(analyticsFilters[0]) // Initial fetch for "Today"
    }

    private fun observeDynamicProfile() {
        viewModelScope.launch {
            combine(_dashboard, _insights, _aiAnalysis) { dashboard, insights, ai ->
                Triple(dashboard, insights, ai)
            }.collect { (dashboard, insights, ai) ->
                val trendAvg = dashboard.stressTrend.map { it.score.toDouble() }.takeLast(20).average()
                val avgStress = if (trendAvg.isNaN()) {
                    dashboard.vitals.stressScore
                } else {
                    trendAvg.roundToInt().coerceIn(0, 100)
                }

                val liveInsightCount = (insights.insights.size + ai.generatedInsights.size).coerceAtLeast(0)
                _profile.update { state ->
                    state.copy(
                        avgStressScore = avgStress,
                        insightsCount = liveInsightCount,
                        connectedSensors = state.sensors.count { it.connected },
                        totalSensors = state.sensors.size,
                        lastSynced = formatSyncTime(),
                    )
                }
            }
        }
    }

    private fun formatSyncTime(): String {
        return DateTimeFormatter.ofPattern("h:mm a")
            .withZone(ZoneId.systemDefault())
            .format(Instant.now())
    }

    fun attachContext(context: Context) {
        appContext = context.applicationContext
        if (!usagePollingStarted) {
            startUsagePolling()
        }
    }

    private fun startUsagePolling() {
        usagePollingStarted = true
        viewModelScope.launch {
            refreshUsageDerivedVitals()
            while (true) {
                delay(5 * 60 * 1_000L)
                refreshUsageDerivedVitals()
            }
        }
    }

    fun refreshUsageDerivedVitals() {
        val context = appContext ?: return
        val hasPermission = UsageStatsHelper.hasUsageStatsPermission(context)

        if (!hasPermission) {
            _dashboard.update { it.copy(usageAccessGranted = false, topAppUsage = emptyList()) }
            return
        }

        val report = UsageStatsHelper.getDailyUsageAndSleepReport(context)
        val usageFeatures = UsageStatsHelper.getDailyUsageFeatures(context)
        _dashboard.update { state ->
            val updatedVitals = state.vitals.copy(
                screenTime = report.totalScreenTimeHours.toFloat(),
                sleepHours = report.estimatedSleepHours.toFloat(),
            )
            state.copy(
                vitals = updatedVitals,
                usageAccessGranted = true,
                topAppUsage = report.appUsageStats,
                recoveryScore = calculateRecoveryScore(updatedVitals, state.breaksTaken),
            )
        }
        _analytics.update { it.copy(usageCategoryShares = usageFeatures.categoryShares) }

        viewModelScope.launch {
            val persisted = persistDigitalSnapshot(
                DigitalSnapshotRequest(
                    screen_time = report.totalScreenTimeHours,
                    sleep_hours = report.estimatedSleepHours,
                    late_night_usage = usageFeatures.lateNightUsage,
                    app_switches = usageFeatures.appSwitches,
                    social_media_ratio = usageFeatures.socialMediaRatio,
                    top_apps = usageFeatures.topApps,
                )
            )
            if (!persisted) {
                Log.w(
                    "StressApi",
                    "Live digital usage push failed after endpoint retries and direct Supabase fallback"
                )
            }
        }
    }

    private suspend fun persistDigitalSnapshot(request: DigitalSnapshotRequest): Boolean {
        repeat(3) { attempt ->
            val response = StressApiService.uploadDigitalSnapshot(request)
            if (response?.stored == true) {
                return true
            }
            Log.w(
                "StressApi",
                "Digital snapshot endpoint attempt ${attempt + 1} failed. table=${response?.table} msg=${response?.message}"
            )
            delay((attempt + 1) * 1_000L)
        }

        repeat(3) { attempt ->
            try {
                supabase
                    .from(digitalSnapshotTable)
                    .insert(
                        mapOf(
                            "screen_time" to request.screen_time,
                            "sleep_hours" to request.sleep_hours,
                            "late_night_usage" to request.late_night_usage,
                            "app_switches" to request.app_switches,
                            "social_media_ratio" to request.social_media_ratio,
                            "top_apps" to request.top_apps,
                            "created_at" to Instant.now().toString(),
                        )
                    )
                Log.d("StressApi", "Direct Supabase digital snapshot insert succeeded")
                return true
            } catch (e: Exception) {
                Log.e("StressApi", "Direct digital snapshot insert attempt ${attempt + 1} failed", e)
                delay((attempt + 1) * 1_000L)
            }
        }

        return false
    }

    private fun startSensorPolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    val reading = fetchLatestSensorReading()
                    if (reading != null) {
                        val marker = "${reading.id ?: -1}:${reading.timestamp ?: ""}"
                        if (marker != lastSensorMarker) {
                            lastSensorMarker = marker
                            updateVitals(reading)
                            updateDashboardFromSensor(reading)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("SensorPoll", "Failed to fetch latest sensor reading", e)
                }
                delay(3_000L)
            }
        }
    }

    private suspend fun fetchLatestSensorReading(): SensorReading? {
        return try {
            supabase
                .from("sensor_readings")
                .select {
                    order("timestamp", Order.DESCENDING)
                    limit(1)
                }
                .decodeSingle<SensorReading>()
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchEcgData() {
        viewModelScope.launch {
            while (true) {
                try {
                    val ecgReadings = supabase
                        .from("ecg_data")
                        .select {
                            order("created_at", Order.DESCENDING)
                            limit(50)
                        }
                        .decodeList<EcgData>()
                    
                    if (ecgReadings.isNotEmpty()) {
                        _analytics.update { it.copy(
                            ecgWaveform = ecgReadings.map { reading -> reading.ecgValue.toFloat() }.reversed(),
                            currentEcgStatus = ecgReadings.first().condition ?: "Normal sinus rhythm"
                        )}
                    }
                } catch (e: Exception) {
                    Log.e("EcgFetch", "Failed to fetch ECG data", e)
                }
                delay(2_000L)
            }
        }
    }

    private fun fetchHistoricalData(filter: AnalyticsFilter) {
        viewModelScope.launch {
            try {
                val now = Instant.now()
                val startTime = when (filter.label) {
                    "Today" -> now.minus(24, ChronoUnit.HOURS)
                    "Week"  -> now.minus(7, ChronoUnit.DAYS)
                    "Month" -> now.minus(30, ChronoUnit.DAYS)
                    else    -> now.minus(24, ChronoUnit.HOURS)
                }.toString()

                val readings = supabase
                    .from("sensor_readings")
                    .select {
                        filter {
                            gte("timestamp", startTime)
                        }
                        order("timestamp", Order.ASCENDING)
                    }
                    .decodeList<SensorReading>()

                if (readings.isNotEmpty()) {
                    _analytics.update { state ->
                        state.copy(
                            heartRateTrend = readings.map { it.heartRate.toFloat() },
                            spo2Trend = readings.map { it.spo2.toFloat() },
                            stressTrend = readings.map { r ->
                                val label = try {
                                    DateTimeFormatter.ofPattern("h:mma")
                                        .withZone(ZoneId.systemDefault())
                                        .format(Instant.parse(r.timestamp))
                                } catch (e: Exception) { "Now" }
                                StressTrendPoint(label, (r.heartRate - 40).toFloat())
                            },
                            hrvTrend = readings.map { r ->
                                HrvTrendPoint("Now", (100 - r.heartRate + 20f).coerceIn(20f, 100f))
                            }
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("HistoryFetch", "Failed to fetch historical data", e)
            }
        }
    }

    private fun updateVitals(reading: SensorReading) {
        _analytics.update { state ->
            val limit = when (state.selectedFilter.label) {
                "Today" -> 100
                "Week"  -> 300
                "Month" -> 500
                else    -> 100
            }
            
            val hrTrend = (state.heartRateTrend + reading.heartRate.toFloat()).takeLast(limit)
            val spo2Trend = (state.spo2Trend + reading.spo2.toFloat()).takeLast(limit)
            
            val hourLabel = try {
                DateTimeFormatter.ofPattern("h:mma")
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.parse(reading.timestamp ?: Instant.now().toString()))
            } catch (e: Exception) { "Now" }
            
            val stTrend = (state.stressTrend + StressTrendPoint(hourLabel, (reading.heartRate - 40).toFloat())).takeLast(limit)
            val hrvValue = (100 - reading.heartRate + (10..20).random()).toFloat().coerceIn(20f, 100f)
            val hrvTrend = (state.hrvTrend + HrvTrendPoint(hourLabel, hrvValue)).takeLast(limit)

            state.copy(
                heartRateTrend = hrTrend,
                spo2Trend = spo2Trend,
                stressTrend = stTrend,
                hrvTrend = hrvTrend
            )
        }
    }

    private fun updateDashboardFromSensor(reading: SensorReading) {
        _dashboard.update { state ->
            val newStressLevel = when {
                reading.heartRate > 100 -> StressLevel.HIGH
                reading.heartRate > 80  -> StressLevel.MODERATE
                else                    -> StressLevel.LOW
            }
            val newStressScore = (reading.heartRate - 40).coerceIn(0, 100)
            latestSensorStressScore = newStressScore
            latestSensorStressLevel = newStressLevel
            val blendedScore = getBlendedStressScore()
            val blendedLevel = stressLevelFromScore(blendedScore)

            val newHrv = when (blendedLevel) {
                StressLevel.HIGH     -> "Low"
                StressLevel.MODERATE -> "Moderate"
                StressLevel.LOW      -> "High"
            }

            val updatedVitals = state.vitals.copy(
                heartRate = reading.heartRate,
                spo2 = reading.spo2,
                temperature = reading.temperature ?: state.vitals.temperature,
                stressLevel = blendedLevel,
                stressScore = blendedScore,
                hrv = newHrv
            )

            val hourLabel = try {
                DateTimeFormatter.ofPattern("HH:mm:ss")
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.parse(reading.timestamp ?: Instant.now().toString()))
            } catch (e: Exception) { "Now" }

            val updatedTrend = (state.stressTrend + StressTrendPoint(hourLabel, blendedScore.toFloat()))
                .takeLast(8)

            state.copy(
                vitals = updatedVitals,
                stressTrend = updatedTrend,
                recoveryScore = calculateRecoveryScore(updatedVitals, state.breaksTaken)
            )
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
            latestSensorStressScore = newStressScore
            latestSensorStressLevel = newStressLevel
            val blendedScore = getBlendedStressScore()
            val blendedLevel = stressLevelFromScore(blendedScore)

            val newHrv = when (blendedLevel) {
                StressLevel.HIGH     -> "Low"
                StressLevel.MODERATE -> "Moderate"
                StressLevel.LOW      -> "High"
            }

            val updatedVitals = state.vitals.copy(
                heartRate   = heartRate,
                spo2        = reading.spo2?.toInt() ?: 98,
                temperature = 36.5,
                stressLevel = blendedLevel,
                stressScore = blendedScore,
                hrv         = newHrv,
                screenTime  = if (state.usageAccessGranted) state.vitals.screenTime else (reading.screen_time?.toFloat() ?: state.vitals.screenTime),
                sleepHours  = if (state.usageAccessGranted) state.vitals.sleepHours else (reading.sleep_hours?.toFloat() ?: state.vitals.sleepHours),
            )

            val hourLabel = try {
                val instant = if (reading.created_at != null)
                    Instant.parse(reading.created_at)
                else
                    Instant.now()
                DateTimeFormatter.ofPattern("HH:mm:ss")
                    .withZone(ZoneId.systemDefault())
                    .format(instant)
            } catch (e: Exception) { "Now" }

            val updatedTrend = (state.stressTrend + StressTrendPoint(hourLabel, blendedScore.toFloat()))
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

    private fun getBlendedStressScore(): Int {
        val aiScore = latestAiStressScore ?: return latestSensorStressScore
        val blended = (latestSensorStressScore * 0.65) + (aiScore * 0.35)
        return blended.roundToInt().coerceIn(0, 100)
    }

    private fun stressLevelFromScore(score: Int): StressLevel {
        return when {
            score > 70 -> StressLevel.HIGH
            score > 40 -> StressLevel.MODERATE
            else -> StressLevel.LOW
        }
    }

    private fun calculateRecoveryScore(vitals: VitalsSnapshot, breaks: Int): Int {
        var score: Float = 40f 
        val sleepBonus = (vitals.sleepHours / 8f) * 20f
        val sleepThresholdBonus = if (vitals.sleepHours >= 7f) 10f else 0f
        score += (sleepBonus + sleepThresholdBonus).coerceAtMost(30f)
        
        val screenPenalty = (vitals.screenTime / 6f) * 15f
        val screenBonus = (20f - screenPenalty).coerceIn(0f, 20f)
        score += screenBonus
        
        score += (breaks * 8f).coerceAtMost(24f)
        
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

    fun exportAnalyticsPdf(context: Context) {
        _analytics.update { it.copy(isExporting = true) }
        
        viewModelScope.launch {
            try {
                val pdfDocument = PdfDocument()
                val pageWidth = 595
                val pageHeight = 842
                
                // Common Styles
                val colorTeal = Color.parseColor("#00BFA5")
                val colorBackground = Color.parseColor("#F7F9FC")
                val colorSurface = Color.WHITE
                val colorTextPrimary = Color.parseColor("#1F2937")
                val colorTextSecondary = Color.parseColor("#6B7280")
                val colorHigh = Color.parseColor("#FF5252")
                val colorMod = Color.parseColor("#FFAB40")
                val colorLow = Color.parseColor("#69F0AE")

                // ──────────────────────────────────────── PAGE 1: BIOMETRIC OVERVIEW ────────────────────────────────────────
                var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas
                var paint = Paint()

                paint.color = colorBackground
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), paint)

                paint.color = Color.parseColor("#EAF7F5")
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, paint)
                paint.color = colorTeal
                paint.textSize = 28f
                paint.isFakeBoldText = true
                canvas.drawText("StressSense", 40f, 55f, paint)
                paint.color = colorTextSecondary
                paint.textSize = 13f
                paint.isFakeBoldText = false
                canvas.drawText("Biometric Health Analysis Report", 40f, 80f, paint)
                val dateStr = DateTimeFormatter.ofPattern("MMMM dd, yyyy HH:mm").withZone(ZoneId.systemDefault()).format(Instant.now())
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(dateStr, pageWidth - 40f, 55f, paint)
                paint.textAlign = Paint.Align.LEFT

                var currentY = 150f
                drawSectionTitle(canvas, paint, "Current Health Snapshot", 40f, currentY, colorTeal)
                currentY += 35f
                val vitals = _dashboard.value.vitals
                drawVitalCard(canvas, paint, "Current Stress", vitals.stressLevel.toString(), 40f, currentY, 160f, 85f, colorSurface, when(vitals.stressLevel) {
                    StressLevel.HIGH -> colorHigh
                    StressLevel.MODERATE -> colorMod
                    else -> colorLow
                })
                drawVitalCard(canvas, paint, "Heart Rate", "${vitals.heartRate} bpm", 215f, currentY, 160f, 85f, colorSurface, colorTeal)
                drawVitalCard(canvas, paint, "Oxygen (SpO2)", "${vitals.spo2}%", 390f, currentY, 160f, 85f, colorSurface, colorTeal)

                currentY += 130f
                drawSectionTitle(canvas, paint, "Cardiac & Oxygen Trends (Real-time)", 40f, currentY, colorTeal)
                currentY += 40f
                val analytics = _analytics.value
                drawGraphCard(canvas, paint, "Heart Rate (BPM)", analytics.heartRateTrend, 40f, currentY, pageWidth - 80f, 150f, colorSurface, colorHigh)
                currentY += 190f
                drawGraphCard(canvas, paint, "Oxygen Saturation (%)", analytics.spo2Trend, 40f, currentY, pageWidth - 80f, 150f, colorSurface, colorTeal)

                paint.color = colorTextSecondary
                paint.textSize = 9f
                canvas.drawText("Page 1 of 2 — Generated for Harsh", 40f, pageHeight - 30f, paint)
                
                pdfDocument.finishPage(page)

                // ──────────────────────────────────────── PAGE 2: AI PATTERNS & STRESS ────────────────────────────────────────
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas
                
                paint.color = colorBackground
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), paint)
                
                paint.color = Color.parseColor("#EAF7F5")
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 60f, paint)
                paint.color = colorTeal
                paint.textSize = 18f
                paint.isFakeBoldText = true
                canvas.drawText("StressSense Analysis", 40f, 38f, paint)

                currentY = 100f
                drawSectionTitle(canvas, paint, "Stress Score Analysis", 40f, currentY, colorTeal)
                currentY += 40f
                drawGraphCard(canvas, paint, "Psychological Stress Load (0-100)", analytics.stressTrend.map { it.score }, 40f, currentY, pageWidth - 80f, 150f, colorSurface, colorMod)

                currentY += 210f
                drawSectionTitle(canvas, paint, "AI-Detected Behavioral Patterns", 40f, currentY, colorTeal)
                currentY += 40f
                val insightsList = _insights.value.insights
                if (insightsList.isEmpty()) {
                    paint.color = colorTextSecondary
                    paint.textSize = 14f
                    canvas.drawText("No patterns detected in the current session.", 50f, currentY + 20f, paint)
                } else {
                    insightsList.take(6).forEach { insight ->
                        drawInsightCard(canvas, paint, insight, 40f, currentY, pageWidth - 80f, 65f, colorSurface, colorTeal)
                        currentY += 80f
                    }
                }

                paint.color = colorTextSecondary
                paint.textSize = 9f
                canvas.drawText("Page 2 of 2 — This report is for informational purposes only.", 40f, pageHeight - 30f, paint)
                
                pdfDocument.finishPage(page)

                // ──────────────────────────────────────── SAVE OPERATION ────────────────────────────────────────
                val fileName = "StressSense_Health_Analysis_${System.currentTimeMillis()}.pdf"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    uri?.let { resolver.openOutputStream(it)?.use { out -> pdfDocument.writeTo(out) } }
                } else {
                    val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
                    pdfDocument.writeTo(FileOutputStream(file))
                }
                
                pdfDocument.close()
                _analytics.update { it.copy(isExporting = false) }
                // Exactly the notification requested
                Toast.makeText(context, "pdf saved to downloads", Toast.LENGTH_LONG).show()
                
            } catch (e: Exception) {
                Log.e("PDFExport", "Export failed", e)
                _analytics.update { it.copy(isExporting = false) }
            }
        }
    }

    private fun drawSectionTitle(canvas: Canvas, paint: Paint, title: String, x: Float, y: Float, color: Int) {
        paint.color = color
        paint.textSize = 17f
        paint.isFakeBoldText = true
        canvas.drawText(title, x, y, paint)
        paint.strokeWidth = 2.5f
        canvas.drawLine(x, y + 8f, x + 40f, y + 8f, paint)
    }

    private fun drawVitalCard(canvas: Canvas, paint: Paint, label: String, value: String, x: Float, y: Float, w: Float, h: Float, bgColor: Int, accentColor: Int) {
        val rect = RectF(x, y, x + w, y + h)
        paint.color = bgColor
        canvas.drawRoundRect(rect, 12f, 12f, paint)
        paint.color = Color.parseColor("#909090")
        paint.textSize = 11f
        paint.isFakeBoldText = false
        canvas.drawText(label, x + 15f, y + 30f, paint)
        paint.color = accentColor
        paint.textSize = 17f
        paint.isFakeBoldText = true
        canvas.drawText(value, x + 15f, y + 60f, paint)
    }

    private fun drawGraphCard(canvas: Canvas, paint: Paint, title: String, points: List<Float>, x: Float, y: Float, w: Float, h: Float, bgColor: Int, graphColor: Int) {
        val rect = RectF(x, y, x + w, y + h)
        paint.color = bgColor
        canvas.drawRoundRect(rect, 12f, 12f, paint)
        paint.color = Color.parseColor("#1F2937")
        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas.drawText(title, x + 18f, y + 30f, paint)
        if (points.size < 2) return
        val min = points.minOrNull() ?: 0f
        val max = points.maxOrNull() ?: 100f
        val range = (max - min).coerceAtLeast(1f)
        val stepX = (w - 40f) / (points.size - 1)
        val path = Path()
        points.forEachIndexed { index, value ->
            val px = x + 20f + (index * stepX)
            val py = (y + h - 20f) - ((value - min) / range) * (h - 65f)
            if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        paint.color = graphColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawPath(path, paint)
        path.lineTo(x + 20f + ((points.size - 1) * stepX), y + h - 20f)
        path.lineTo(x + 20f, y + h - 20f)
        path.close()
        paint.style = Paint.Style.FILL
        paint.alpha = 45
        canvas.drawPath(path, paint)
        paint.alpha = 255
    }

    private fun drawInsightCard(canvas: Canvas, paint: Paint, insight: AiInsight, x: Float, y: Float, w: Float, h: Float, bgColor: Int, accentColor: Int) {
        val rect = RectF(x, y, x + w, y + h)
        paint.color = bgColor
        canvas.drawRoundRect(rect, 12f, 12f, paint)
        paint.color = accentColor
        canvas.drawRect(x, y + 10f, x + 6f, y + h - 10f, paint)
        paint.color = Color.parseColor("#1F2937")
        paint.textSize = 13f
        paint.isFakeBoldText = true
        canvas.drawText("${insight.icon} ${insight.title}", x + 20f, y + 28f, paint)
        paint.color = Color.parseColor("#6B7280")
        paint.textSize = 10f
        paint.isFakeBoldText = false
        val text = if (insight.description.length > 90) insight.description.take(87) + "..." else insight.description
        canvas.drawText(text, x + 20f, y + 48f, paint)
    }

    fun generateHealthReport(): String {
        val d = _dashboard.value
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
        fetchHistoricalData(filter)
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
        val usageFeatures = appContext?.let { UsageStatsHelper.getDailyUsageFeatures(it) }

        val screenTimeHours = usageFeatures?.screenTimeHours ?: vitals.screenTime.toDouble()
        val sleepHours = vitals.sleepHours.toDouble()
        val lateNightUsage = usageFeatures?.lateNightUsage ?: false
        val appSwitches = usageFeatures?.appSwitches ?: 0
        val socialMediaRatio = usageFeatures?.socialMediaRatio ?: 0.0
        val topApps = usageFeatures?.topApps ?: emptyList()

        val request = StressRequest(
            heart_rate         = vitals.heartRate.toDouble(),
            spo2               = vitals.spo2.toDouble(),
            screen_time        = screenTimeHours,
            sleep_hours        = sleepHours,
            late_night_usage   = lateNightUsage,
            app_switches       = appSwitches,
            social_media_ratio = socialMediaRatio,
            top_apps           = topApps,
        )
        val inputsMap = mapOf(
            "heart_rate"          to request.heart_rate.toString(),
            "spo2"                to request.spo2.toString(),
            "screen_time"         to request.screen_time.toString(),
            "sleep_hours"         to request.sleep_hours.toString(),
            "late_night_usage"    to request.late_night_usage.toString(),
            "app_switches"        to request.app_switches.toString(),
            "social_media_ratio"  to request.social_media_ratio.toString(),
            "top_apps"            to request.top_apps.joinToString("|") { app -> "${app["package"]}:${app["minutes"]}" },
            "input_source"        to "phone_hardware_and_usage",
            "analysis_requested_at_ms" to System.currentTimeMillis().toString(),
        )

        _aiAnalysis.update { it.copy(isLoading = true, lastAnalysisInputs = inputsMap) }

        viewModelScope.launch {
            val digitalPersisted = persistDigitalSnapshot(
                DigitalSnapshotRequest(
                    screen_time = screenTimeHours,
                    sleep_hours = sleepHours,
                    late_night_usage = lateNightUsage,
                    app_switches = appSwitches,
                    social_media_ratio = socialMediaRatio,
                    top_apps = topApps,
                )
            )
            if (!digitalPersisted) {
                Log.e("StressApi", "Failed to persist digital snapshot before analyze-from-supabase")
                _aiAnalysis.update { it.copy(isLoading = false) }
                return@launch
            }

            val response = StressApiService.analyzeFromSupabase()
            if (response != null) {
                latestAiStressScore = response.stress_score
                latestAiStressLevel = response.stress_level
                val blendedScore = getBlendedStressScore()
                val blendedLevel = stressLevelFromScore(blendedScore)

                val enrichedInputs = inputsMap + mapOf(
                    "predicted_stress_level" to response.stress_level,
                    "predicted_stress_score" to response.stress_score.toString(),
                    "blended_stress_level" to blendedLevel.name,
                    "blended_stress_score" to blendedScore.toString(),
                    "behavioral_insight" to response.behavioral_insight,
                    "trigger_ecg" to response.trigger_ecg.toString(),
                    "is_personalized" to response.is_personalized.toString(),
                    "prediction" to response.prediction,
                    "analysis_response_at_ms" to System.currentTimeMillis().toString(),
                )
                _aiAnalysis.update { it.copy(
                    isLoading      = false,
                    stressLevel    = blendedLevel.name,
                    stressScore    = blendedScore.toDouble(),
                    smartTip       = response.behavioral_insight,
                    riskTomorrow   = response.prediction,
                    suggestions    = response.suggestions,
                    generatedInsights = response.insights,
                    hardwareRisk   = response.channels?.hardware_risk ?: 0.0,
                    digitalRisk    = response.channels?.digital_risk ?: 0.0,
                    isPersonalized = response.is_personalized,
                    showEcgPrompt  = response.trigger_ecg,
                    lastAnalysisInputs = enrichedInputs,
                ) }
                // Also push the AI stress level into the dashboard insight
                _dashboard.update { state ->
                    val updatedVitals = state.vitals.copy(
                        stressScore = blendedScore,
                        stressLevel = blendedLevel,
                    )
                    state.copy(
                        aiInsight = response.behavioral_insight,
                        vitals = updatedVitals,
                        recoveryScore = calculateRecoveryScore(updatedVitals, state.breaksTaken),
                    )
                }
                
                // Update insights list if needed
                val newInsight = AiInsight(
                    id = (0..1000).random(),
                    icon = "🤖",
                    title = "AI Analysis",
                    description = response.behavioral_insight,
                    severity = when (response.stress_level.lowercase()) {
                        "high" -> StressLevel.HIGH
                        "moderate" -> StressLevel.MODERATE
                        else -> StressLevel.LOW
                    }
                )
                _insights.update { it.copy(insights = (listOf(newInsight) + it.insights).distinctBy { i -> i.description }.take(5)) }
            } else {
                _aiAnalysis.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun persistSnapshotToSupabase(request: StressRequest): Boolean {
        repeat(3) { attempt ->
            val snapshotSave = StressApiService.uploadPhoneSnapshot(request)
            if (snapshotSave?.stored == true) {
                return true
            }
            Log.w(
                "StressApi",
                "Backend snapshot write attempt ${attempt + 1} failed. table=${snapshotSave?.table} msg=${snapshotSave?.message}"
            )
            delay((attempt + 1) * 1_000L)
        }

        repeat(3) { attempt ->
            try {
                val vitals = _dashboard.value.vitals
                val logRow = StressLog(
                    heart_rate = request.heart_rate,
                    spo2 = request.spo2,
                    screen_time = request.screen_time,
                    sleep_hours = request.sleep_hours,
                    stress_level = vitals.stressLevel.name,
                    stress_score = vitals.stressScore.toDouble(),
                    confidence = 0.0,
                    hidden_stress = false,
                    prediction = "pending_from_backend",
                    app_switches = request.app_switches,
                    social_media_ratio = request.social_media_ratio,
                )
                supabase
                    .from("stress_logs")
                    .insert(logRow)
                Log.d("StressApi", "Direct Supabase insert to stress_logs succeeded")
                return true
            } catch (e: Exception) {
                Log.e("StressApi", "Direct Supabase insert attempt ${attempt + 1} failed", e)
                delay((attempt + 1) * 1_000L)
            }
        }

        return false
    }

    // ──────────────────────── /feedback: user says "this alert was wrong" ────────────────────────────────────────────────────────
    fun sendFeedback(wasCorrect: Boolean, actualLevel: String? = null) {
        val vitals = _dashboard.value.vitals
        val analysisState = _aiAnalysis.value
        val inputs = analysisState.lastAnalysisInputs + mapOf(
            "feedback_sent_at_ms" to System.currentTimeMillis().toString(),
            "feedback_from_phone" to "true",
            "current_heart_rate" to vitals.heartRate.toString(),
            "current_spo2" to vitals.spo2.toString(),
            "current_sleep_hours" to vitals.sleepHours.toString(),
            "current_screen_time" to vitals.screenTime.toString(),
            "current_predicted_level" to analysisState.stressLevel,
            "current_predicted_score" to analysisState.stressScore.toString(),
        )
        viewModelScope.launch {
            val feedbackResult = StressApiService.sendFeedback(
                FeedbackRequest(
                    correct              = wasCorrect,
                    actual_stress_level  = actualLevel,
                    features_at_time     = inputs,
                )
            )
            if (feedbackResult == null) {
                Log.e("StressFeedback", "Feedback request failed")
            } else {
                Log.d(
                    "StressFeedback",
                    "status=${feedbackResult.status}, stored=${feedbackResult.stored}, table=${feedbackResult.table}, message=${feedbackResult.message}"
                )
            }
        }
    }

    // ──────────────────────── Dismiss ECG prompt dialog ──────────────────────────────────────────────────────────────────────────
    fun dismissEcgPrompt() {
        _aiAnalysis.update { it.copy(showEcgPrompt = false) }
    }

}
