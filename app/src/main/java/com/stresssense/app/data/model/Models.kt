package com.stresssense.app.data.model

// ── Stress Level ──────────────────────────────────────────────────────────────
enum class StressLevel { LOW, MODERATE, HIGH }

// ── Vital snapshot (real-time) ────────────────────────────────────────────────
data class VitalsSnapshot(
    val heartRate   : Int,          // bpm
    val hrv         : String,       // "Low" | "Normal" | "High"
    val sleepHours  : Float,        // hours last night
    val screenTime  : Float,        // hours today
    val spo2        : Int,          // %
    val stressScore : Int,          // 0-100
    val stressLevel : StressLevel,
    val temperature : Double? = null, // °C
)

// ── Stress trend point ────────────────────────────────────────────────────────
data class StressTrendPoint(
    val hourLabel   : String,       // e.g. "12AM", "6AM"
    val score       : Float,        // 0-100
)

// ── HRV trend point ───────────────────────────────────────────────────────────
data class HrvTrendPoint(
    val hourLabel   : String,
    val value       : Float,        // ms
)

// ── Alert ─────────────────────────────────────────────────────────────────────
data class StressAlert(
    val id          : Int,
    val time        : String,
    val title       : String,
    val body        : String,
    val suggestions : List<String>,
    val level       : StressLevel,
)

// ── AI Insight ────────────────────────────────────────────────────────────────
data class AiInsight(
    val id          : Int,
    val icon        : String,       // emoji stand-in; replace with ImageVector in real app
    val title       : String,
    val description : String,
    val severity    : StressLevel,
)

// ── Sensor status ─────────────────────────────────────────────────────────────
data class SensorStatus(
    val name        : String,
    val connected   : Boolean,
    val batteryPct  : Int?,         // null if N/A
    val lastSync    : String,
)

// ── Supabase stress_logs table ────────────────────────────────────────────────
@kotlinx.serialization.Serializable
data class StressLog(
    val id: String? = null,
    val created_at: String? = null,
    val heart_rate: Double? = null,
    val spo2: Double? = null,
    val screen_time: Double? = null,
    val sleep_hours: Double? = null,
    val stress_level: String? = null,
    val stress_score: Double? = null,
    val confidence: Double? = null,
    val hidden_stress: Boolean? = null,
    val prediction: String? = null,
    val app_switches: Int? = null,
    val social_media_ratio: Double? = null,
)
