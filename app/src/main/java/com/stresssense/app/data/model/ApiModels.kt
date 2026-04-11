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
    val suggestions         : List<String> = emptyList(),
    val insights            : List<GeneratedInsight> = emptyList(),
    val channels            : AnalysisChannels? = null,
)

@Serializable
data class GeneratedInsight(
    val title: String,
    val description: String,
    val severity: String,
    val channel: String,
)

@Serializable
data class AnalysisChannels(
    val hardware_risk: Double = 0.0,
    val digital_risk: Double = 0.0,
)

// ── /feedback request ─────────────────────────────────────────────────────────
@Serializable
data class FeedbackRequest(
    val correct             : Boolean,
    val actual_stress_level : String?,
    val features_at_time    : Map<String, String>,
)

@Serializable
data class FeedbackResponse(
    val status: String,
    val message: String,
    val stored: Boolean,
    val table: String? = null,
)

@Serializable
data class PhoneSnapshotResponse(
    val status: String,
    val message: String,
    val stored: Boolean,
    val table: String? = null,
)

@Serializable
data class DigitalSnapshotRequest(
    val screen_time: Double,
    val sleep_hours: Double,
    val late_night_usage: Boolean,
    val app_switches: Int,
    val social_media_ratio: Double,
    val top_apps: List<Map<String, String>> = emptyList(),
)

// ── /chat request/response ───────────────────────────────────────────────────
@Serializable
data class ChatTurn(
    val role: String,
    val content: String,
)

@Serializable
data class ChatRequest(
    val message: String,
    val history: List<ChatTurn> = emptyList(),
    val dawaContext: ChatTrackerContext? = null,
)

@Serializable
data class ChatSavedMedicine(
    val medicineName: String,
    val expiryDate: Long,
)

@Serializable
data class ChatPrescription(
    val id: String? = null,
    val name: String,
    val doctorName: String? = null,
    val createdAt: Long? = null,
)

@Serializable
data class ChatPrescriptionEntry(
    val prescriptionId: String? = null,
    val medicineName: String,
    val medicineType: String? = null,
    val expiryDate: Long? = null,
    val morningEnabled: Boolean = false,
    val morningTime: String? = null,
    val noonEnabled: Boolean = false,
    val noonTime: String? = null,
    val nightEnabled: Boolean = false,
    val nightTime: String? = null,
)

@Serializable
data class ChatCheckup(
    val locationName: String,
    val doctorName: String? = null,
    val reason: String? = null,
    val appointmentDate: Long,
)

@Serializable
data class ChatTrackerContext(
    val savedMedicines: List<ChatSavedMedicine> = emptyList(),
    val prescriptions: List<ChatPrescription> = emptyList(),
    val prescriptionEntries: List<ChatPrescriptionEntry> = emptyList(),
    val checkups: List<ChatCheckup> = emptyList(),
)

@Serializable
data class ChatSource(
    val name: String? = null,
    val manufacturer: String? = null,
    val short_composition: String? = null,
)

@Serializable
data class ChatResponse(
    val reply: String,
    val sources: List<ChatSource> = emptyList(),
)
