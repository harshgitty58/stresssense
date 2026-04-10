package com.stresssense.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EcgData(
    val id: Long? = null,
    @SerialName("ecg_value")
    val ecgValue: Int,
    @SerialName("created_at")
    val createdAt: String? = null,
    val condition: String? = null
)
