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

@Serializable
data class MedicalUpdate(
    val title: String,
    val description: String,
    val date: String,
    val category: String
)

@Serializable
data class MedicineExpiry(
    val name: String,
    val expiryDate: String
)

@Serializable
data class PrescriptionReminder(
    val id: Int = (0..1000).random(),
    val medicineName: String,
    val timing: String, // e.g., "Before Breakfast"
    val expiry: String,
    val doctorName: String? = null
)

@Serializable
data class CheckUpReminder(
    val location: String,
    val dateTime: String,
    val doctorName: String,
    val reason: String
)

@Serializable
data class SavedMedicine(
    @SerialName("id")
    val id: String? = null, // UUID from Supabase
    @SerialName("medicine_name")
    val medicineName: String,
    @SerialName("medicine_data")
    val medicine: Medicine,
    @SerialName("expiry_date")
    val expiryDate: Long,
    @SerialName("remind_15_days")
    val remind15Days: Boolean = true,
    @SerialName("remind_7_days")
    val remind7Days: Boolean = true,
    @SerialName("remind_1_day")
    val remind1Day: Boolean = true,
    @SerialName("remind_same_day")
    val remindSameDay: Boolean = true,
    @SerialName("date_added")
    val dateAdded: Long? = null,
    @SerialName("user_id")
    val userId: String? = null
)

@Serializable
data class Prescription(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name")
    val name: String,
    @SerialName("doctor_name")
    val doctorName: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("created_at")
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class PrescriptionMedicineEntry(
    @SerialName("id")
    val id: String? = null,
    @SerialName("prescription_id")
    val prescriptionId: String,
    @SerialName("medicine_name")
    val medicineName: String,
    @SerialName("medicine_type")
    val medicineType: String? = null,
    @SerialName("expiry_date")
    val expiryDate: Long? = null,
    
    @SerialName("morning_enabled")
    val morningEnabled: Boolean = false,
    @SerialName("morning_time")
    val morningTime: String? = null, // "HH:mm"
    @SerialName("morning_preference")
    val morningPreference: String? = null, // "Before Breakfast", "After Breakfast"
    
    @SerialName("noon_enabled")
    val noonEnabled: Boolean = false,
    @SerialName("noon_time")
    val noonTime: String? = null,
    @SerialName("noon_preference")
    val noonPreference: String? = null,
    
    @SerialName("night_enabled")
    val nightEnabled: Boolean = false,
    @SerialName("night_time")
    val nightTime: String? = null,
    @SerialName("night_preference")
    val nightPreference: String? = null
)

@Serializable
data class ReminderPref(
    val enabled: Boolean = false,
    val time: String = "10:00" // "HH:mm"
)

@Serializable
data class CheckUpAppointment(
    @SerialName("id")
    val id: String? = null,
    @SerialName("location_name")
    val locationName: String,
    @SerialName("latitude")
    val latitude: Double? = null,
    @SerialName("longitude")
    val longitude: Double? = null,
    @SerialName("doctor_name")
    val doctorName: String? = null,
    @SerialName("reason")
    val reason: String? = null,
    @SerialName("appointment_date")
    val appointmentDate: Long,
    
    @SerialName("remind_15_days")
    val remind15Days: ReminderPref = ReminderPref(),
    @SerialName("remind_7_days")
    val remind7Days: ReminderPref = ReminderPref(),
    @SerialName("remind_1_day")
    val remind1Day: ReminderPref = ReminderPref(),
    @SerialName("remind_same_day")
    val remindSameDay: ReminderPref = ReminderPref(enabled = true, time = "09:00"),
    
    @SerialName("created_at")
    val createdAt: Long = System.currentTimeMillis()
)
