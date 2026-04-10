package com.stresssense.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SensorReading(
    val id: Int? = null,
    @SerialName("heart_rate")
    val heartRate: Int,
    @SerialName("spo2")
    val spo2: Int,
    val temperature: Double? = null,
    val timestamp: String? = null
)
