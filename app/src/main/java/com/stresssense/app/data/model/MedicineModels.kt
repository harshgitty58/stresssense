package com.stresssense.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Medicine(
    val id: String? = null,
    val name: String? = null,
    val price: String? = null,
    @SerialName("is_discontinued")
    val isDiscontinued: String? = null,
    val manufacturer: String? = null,
    val type: String? = null,
    @SerialName("pack_size")
    val packSize: String? = null,
    @SerialName("chemical_class")
    val chemicalClass: String? = null,
    @SerialName("habit_forming")
    val habitForming: String? = null,
    @SerialName("therapeutic_class")
    val therapeuticClass: String? = null,
    @SerialName("action_class")
    val actionClass: String? = null,
    @SerialName("side_effects")
    val sideEffects: String? = null,
    val substitute: String? = null,
    val uses: String? = null,
    @SerialName("short_composition")
    val shortComposition: String? = null
)

data class MedicalUpdate(
    val title: String,
    val description: String,
    val date: String,
    val category: String
)

data class MedicineExpiry(
    val name: String,
    val expiryDate: String
)

data class PrescriptionReminder(
    val id: Int = (0..1000).random(),
    val medicineName: String,
    val timing: String, // e.g., "Before Breakfast"
    val expiry: String,
    val doctorName: String? = null
)

data class CheckUpReminder(
    val location: String,
    val dateTime: String,
    val doctorName: String,
    val reason: String
)
