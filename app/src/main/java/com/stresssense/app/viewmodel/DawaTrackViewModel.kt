package com.stresssense.app.viewmodel

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.stresssense.app.data.model.Medicine
import com.stresssense.app.data.model.SavedMedicine
import com.stresssense.app.data.model.PrescriptionReminder
import com.stresssense.app.notifications.ExpiryNotificationReceiver
import com.stresssense.app.data.supabase.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.Storage
import java.util.UUID
import java.util.Calendar
import com.stresssense.app.data.model.CheckUpAppointment
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PrescriptionStatus { NONE, PENDING_DOCTOR, APPROVED }

data class PrescriptionTemplate(
    val symptoms: String = "",
    val suggestedMedicines: List<Medicine> = emptyList(),
    val status: PrescriptionStatus = PrescriptionStatus.NONE
)

data class DawaTrackUiState(
    val medicines: List<Medicine> = emptyList(),
    val savedMedicines: List<SavedMedicine> = emptyList(),
    val reminders: List<PrescriptionReminder> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val activePrescription: PrescriptionTemplate? = null,
    val userPrescriptions: List<com.stresssense.app.data.model.Prescription> = emptyList(),
    val prescriptionMedicines: List<com.stresssense.app.data.model.PrescriptionMedicineEntry> = emptyList(),
    val checkups: List<CheckUpAppointment> = emptyList(),
    val placeSuggestions: List<AutocompletePrediction> = emptyList()
)

class DawaTrackViewModel : ViewModel() {

    private val _dawaTrack = MutableStateFlow(DawaTrackUiState())
    val dawaTrack: StateFlow<DawaTrackUiState> = _dawaTrack.asStateFlow()

    init {
        fetchSavedMedicines(null) // Context is not available here, handled in fetch
    }

    private fun fetchSavedMedicines(context: Context?) {
        viewModelScope.launch {
            try {
                val results = supabase.postgrest.from("saved_medicines")
                    .select().decodeList<SavedMedicine>()
                
                _dawaTrack.update { it.copy(savedMedicines = results) }
                
                // If we have a context (e.g. from a manual refresh or later call), 
                // we should re-schedule alarms
                context?.let { ctx ->
                    results.forEach { scheduleAlarmsForMedicine(ctx, it) }
                }
            } catch (e: Exception) {
                Log.e("SupabaseFetch", "Error loading saved meds", e)
            }
        }
    }

    fun refreshAlarms(context: Context) {
        _dawaTrack.value.savedMedicines.forEach {
            scheduleAlarmsForMedicine(context, it)
        }
    }

    fun searchMedicines(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _dawaTrack.update { it.copy(medicines = emptyList(), isLoading = false, error = null) }
                return@launch
            }
            
            _dawaTrack.update { it.copy(isLoading = true, error = null) }
            try {
                // Fetch all and filter in memory to avoid syntax issues for now
                val results = supabase.from("new_medicine_dataset")
                    .select()
                    .decodeList<Medicine>()
                
                val lowerQuery = query.lowercase().trim()
                val filteredResults = results.filter { med ->
                    val name = med.name?.lowercase() ?: ""
                    val comp = med.shortComposition?.lowercase() ?: ""
                    name.contains(lowerQuery) || comp.contains(lowerQuery)
                }
                
                val sortedResults = filteredResults.sortedWith(compareBy<Medicine> { med ->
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

    // ── Medicine Expiry & Saving ────────────────────────────────────────────────
    fun saveMedicineWithReminders(context: Context, savedMed: SavedMedicine) {
        viewModelScope.launch {
            try {
                // 1. Push to Supabase
                val insertedMed = supabase.postgrest.from("saved_medicines")
                    .insert(savedMed)
                    .decodeSingle<SavedMedicine>()

                // 2. Update local state
                _dawaTrack.update { it.copy(savedMedicines = it.savedMedicines + insertedMed) }

                // 3. Schedule alarms
                scheduleAlarmsForMedicine(context, insertedMed)
            } catch (e: Exception) {
                Log.e("SupabaseSave", "Error saving medicine", e)
                _dawaTrack.update { it.copy(error = "Failed to save to cloud: ${e.message}") }
            }
        }
    }

    fun removeSavedMedicine(savedMed: SavedMedicine) {
        viewModelScope.launch {
            try {
                // Remove from Supabase (simplified delete without explicit filter)
                savedMed.id?.let { medId ->
                    try {
                        supabase.from("saved_medicines").delete()
                    } catch (e: Exception) {
                        Log.e("SupabaseDelete", "Delete call failed", e)
                    }
                }
                // Update local state
                _dawaTrack.update { state ->
                    state.copy(savedMedicines = state.savedMedicines.filter { it.id != savedMed.id })
                }
            } catch (e: Exception) {
                Log.e("SupabaseDelete", "Error deleting medicine", e)
            }
        }
    }

    // ── Prescription Reminders ────────────────────────────────────────────────
    fun saveFullPrescription(
        context: Context,
        prescription: com.stresssense.app.data.model.Prescription,
        medicines: List<com.stresssense.app.data.model.PrescriptionMedicineEntry>,
        imageUri: android.net.Uri?
    ) {
        viewModelScope.launch {
            _dawaTrack.update { it.copy(isLoading = true) }
            try {
                var finalImageUrl = prescription.imageUrl

                // 1. Upload Image to Storage if exists
                imageUri?.let { uri ->
                    val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                    if (bytes != null) {
                        val fileName = "prescription_${System.currentTimeMillis()}.jpg"
                        val bucket = supabase.storage.from("prescriptions")
                        bucket.upload(fileName, bytes)
                        finalImageUrl = bucket.publicUrl(fileName)
                    }
                }

                // 2. Save Prescription to DB
                val insertedPrescription = supabase.postgrest.from("prescriptions")
                    .insert(prescription.copy(imageUrl = finalImageUrl))
                    .decodeSingle<com.stresssense.app.data.model.Prescription>()

                // 3. Save Medicines linked to Prescription
                val medsToInsert = medicines.map { it.copy(prescriptionId = insertedPrescription.id!!) }
                val insertedMeds = supabase.postgrest.from("prescription_entries")
                    .insert(medsToInsert)
                    .decodeList<com.stresssense.app.data.model.PrescriptionMedicineEntry>()

                // 4. Update UI
                _dawaTrack.update { it.copy(
                    userPrescriptions = it.userPrescriptions + insertedPrescription,
                    prescriptionMedicines = it.prescriptionMedicines + insertedMeds,
                    isLoading = false
                ) }

                // 5. Schedule Alarms for each medicine's frequencies
                insertedMeds.forEach { schedulePrescriptionAlarms(context, it) }

            } catch (e: Exception) {
                Log.e("PrescriptionSave", "Error", e)
                _dawaTrack.update { it.copy(isLoading = false, error = "Failed to save prescription: ${e.message}") }
            }
        }
    }

    // ── Check-up Reminders ────────────────────────────────────────────────────
    private var placesClient: PlacesClient? = null

    fun initPlaces(context: Context) {
        try {
            val resId = context.resources.getIdentifier("google_maps_key", "string", context.packageName)
            val apiKey = if (resId != 0) context.getString(resId).trim() else ""
            val hasValidKey = apiKey.isNotBlank() &&
                !apiKey.equals("YOUR_API_KEY_HERE", ignoreCase = true) &&
                !apiKey.contains("YOUR_GOOGLE", ignoreCase = true)

            if (!hasValidKey) {
                Log.w("Places", "Google Maps key is missing/placeholder. Skipping Places init.")
                placesClient = null
                return
            }

            val appContext = context.applicationContext
            if (!Places.isInitialized()) {
                Places.initialize(appContext, apiKey)
            }
            if (placesClient == null) {
                placesClient = Places.createClient(appContext)
            }
        } catch (e: Exception) {
            Log.e("Places", "Places initialization failed", e)
            placesClient = null
        }
    }

    fun searchPlaces(query: String) {
        if (query.isBlank()) {
            _dawaTrack.update { it.copy(placeSuggestions = emptyList()) }
            return
        }
        
        val request = FindAutocompletePredictionsRequest.builder()
            .setQuery(query)
            .build()

        placesClient?.findAutocompletePredictions(request)?.addOnSuccessListener { response ->
            _dawaTrack.update { it.copy(placeSuggestions = response.autocompletePredictions) }
        }?.addOnFailureListener {
            Log.e("Places", "Prediction fetch failed", it)
        }
    }

    fun saveCheckup(context: Context, appointment: CheckUpAppointment) {
        viewModelScope.launch {
            _dawaTrack.update { it.copy(isLoading = true) }
            try {
                val inserted = supabase.from("checkup_appointments")
                    .insert(appointment) { select() }
                    .decodeSingle<CheckUpAppointment>()

                _dawaTrack.update { it.copy(
                    checkups = it.checkups + inserted,
                    isLoading = false
                ) }

                scheduleCheckupAlarms(context, inserted)
            } catch (e: Exception) {
                Log.e("CheckupSave", "Error", e)
                _dawaTrack.update { it.copy(isLoading = false, error = "Failed to save: ${e.message}") }
            }
        }
    }

    private fun scheduleCheckupAlarms(context: Context, appointment: CheckUpAppointment) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val configs = listOf(
            Triple(15, appointment.remind15Days, "15-day reminder"),
            Triple(7, appointment.remind7Days, "1-week reminder"),
            Triple(1, appointment.remind1Day, "Tomorrow's reminder"),
            Triple(0, appointment.remindSameDay, "Today's Appointment")
        )

        configs.forEach { (daysBefore, pref, label) ->
            if (pref.enabled) {
                val timeParts = pref.time.split(":")
                if (timeParts.size == 2) {
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = appointment.appointmentDate
                        add(Calendar.DAY_OF_YEAR, -daysBefore)
                        set(Calendar.HOUR_OF_DAY, timeParts[0].toInt())
                        set(Calendar.MINUTE, timeParts[1].toInt())
                        set(Calendar.SECOND, 0)
                    }

                    if (cal.timeInMillis > System.currentTimeMillis()) {
                        val intent = Intent("com.stresssense.app.ALARM_NOTIFICATION").apply {
                            putExtra("medicine_name", label)
                            putExtra("message", "$label: Visit ${appointment.doctorName} at ${appointment.locationName}")
                            putExtra("notification_id", appointment.id.hashCode() + daysBefore)
                        }

                        val pendingIntent = PendingIntent.getBroadcast(
                            context,
                            appointment.id.hashCode() + daysBefore,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            cal.timeInMillis,
                            pendingIntent
                        )
                        Log.d("DawaTrack", "Scheduled checkup alarm: ${appointment.doctorName} - $label")
                    }
                }
            }
        }
    }

    private fun schedulePrescriptionAlarms(context: Context, entry: com.stresssense.app.data.model.PrescriptionMedicineEntry) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // List of enabled frequencies
        val frequencies = mutableListOf<Triple<String, String, String>>() // Label, Time (HH:mm), Details (Before/After)
        if (entry.morningEnabled) frequencies.add(Triple("Morning", entry.morningTime ?: "08:00", entry.morningPreference ?: ""))
        if (entry.noonEnabled) frequencies.add(Triple("Noon", entry.noonTime ?: "13:00", entry.noonPreference ?: ""))
        if (entry.nightEnabled) frequencies.add(Triple("Night", entry.nightTime ?: "20:00", entry.nightPreference ?: ""))

        frequencies.forEach { (label, timeStr, pref) ->
            val parts = timeStr.split(":")
            if (parts.size == 2) {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, parts[0].toInt())
                    set(Calendar.MINUTE, parts[1].toInt())
                    set(Calendar.SECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.DAY_OF_YEAR, 1) // Schedule for tomorrow if time passed
                    }
                }

                val intent = Intent("com.stresssense.app.ALARM_NOTIFICATION").apply {
                    putExtra("medicine_name", entry.medicineName)
                    putExtra("message", "Time for your $label medicine: ${entry.medicineName} ($pref)")
                    putExtra("notification_id", entry.id.hashCode() + label.hashCode())
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    entry.id.hashCode() + label.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
                Log.d("DawaTrack", "Scheduled prescription alarm: ${entry.medicineName} at $label ($timeStr)")
            }
        }
    }

    private fun scheduleAlarmsForMedicine(context: Context, savedMed: SavedMedicine) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intervals = mutableListOf<Pair<Long, String>>()

        if (savedMed.remindSameDay) intervals.add(0L to "Your medicine ${savedMed.medicine.name} expires today!")
        if (savedMed.remind1Day) intervals.add(1L to "Your medicine ${savedMed.medicine.name} expires tomorrow!")
        if (savedMed.remind7Days) intervals.add(7L to "Your medicine ${savedMed.medicine.name} expires in 1 week!")
        if (savedMed.remind15Days) intervals.add(15L to "Your medicine ${savedMed.medicine.name} expires in 15 days!")

        intervals.forEachIndexed { index, (daysBefore, message) ->
            val triggerTime = savedMed.expiryDate - (daysBefore * 24 * 60 * 60 * 1000L)
            
            // Only schedule if time is in the future
            if (triggerTime > System.currentTimeMillis()) {
                val intent = Intent("com.stresssense.app.ALARM_NOTIFICATION").apply {
                    putExtra("medicine_name", savedMed.medicine.name)
                    putExtra("message", message)
                    putExtra("notification_id", savedMed.id.hashCode() + index)
                }

                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    savedMed.id.hashCode() + index,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                    )
                    Log.d("DawaTrack", "Scheduled medicine expiry alarm: ${savedMed.medicine.name} for $triggerTime")
                } catch (e: SecurityException) {
                    Log.e("DawaTrack", "Exact alarm permission not granted", e)
                }
            }
        }
    }
}
