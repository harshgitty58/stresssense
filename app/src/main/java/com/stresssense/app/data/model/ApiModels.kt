package com.stresssense.app.data.model

import kotlinx.serialization.Serializable

// ── /analyze request ──────────────────────────────────────────────────────────
@Serializable
data class StressRequest(
    val heart_rate          : Double,
    val spo2                : Double,
    val screen_time         : Double,
    val sleep_hours         : Double,
    val late_night_usage    : Boolean,
    val app_switches        : Int,
    val social_media_ratio  : Double,
    val top_apps            : List<Map<String, String>> = emptyList(),
)

// ── /analyze response ─────────────────────────────────────────────────────────
@Serializable
data class AnalysisResponse(
    val stress_level        : String,   // "LOW" | "MODERATE" | "HIGH"
    val stress_score        : Double,   // 0–100
    val behavioral_insight  : String,   // shown as "Smart Tip"
    val trigger_ecg         : Boolean,  // if true → show ECG dialog
    val is_personalized     : Boolean,  // if true → show Personalized badge
    val prediction          : String,   // shown as "Risk for Tomorrow"
)

// ── /feedback request ─────────────────────────────────────────────────────────
@Serializable
data class FeedbackRequest(
    val correct             : Boolean,
    val actual_stress_level : String?,
    val features_at_time    : Map<String, String>, // simplified to String values for serialization
)
