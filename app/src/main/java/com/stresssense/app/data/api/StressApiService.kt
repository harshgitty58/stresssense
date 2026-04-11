package com.stresssense.app.data.api

import android.util.Log
import com.stresssense.app.data.model.AnalysisResponse
import com.stresssense.app.data.model.DigitalSnapshotRequest
import com.stresssense.app.data.model.ChatRequest
import com.stresssense.app.data.model.ChatResponse
import com.stresssense.app.data.model.FeedbackRequest
import com.stresssense.app.data.model.FeedbackResponse
import com.stresssense.app.data.model.PhoneSnapshotResponse
import com.stresssense.app.data.model.StressRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object StressApiService {

    // ── IMPORTANT: Replace with your machine's local IP when running the backend
    // Example: "http://192.168.1.5:8000/api/v1"
    // On Windows: run `ipconfig` in cmd and look for IPv4 Address
    private const val BASE_URL = "http://10.0.2.2:8000/api/v1"


    private val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    /**
     * POST /analyze — Run AI stress analysis.
     * Returns null on failure so the UI can gracefully fall back to local logic.
     */
    suspend fun analyze(request: StressRequest): AnalysisResponse? {
        return try {
            client.post("$BASE_URL/analyze") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<AnalysisResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "analyze() failed: ${e.message}")
            null
        }
    }

    /**
     * POST /phone-snapshot — Persist latest phone-derived inputs to Supabase.
     */
    suspend fun uploadPhoneSnapshot(request: StressRequest): PhoneSnapshotResponse? {
        return try {
            client.post("$BASE_URL/phone-snapshot") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<PhoneSnapshotResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "uploadPhoneSnapshot() failed: ${e.message}")
            null
        }
    }

    /**
     * POST /digital-snapshot — Persist phone digital behavior data separately.
     */
    suspend fun uploadDigitalSnapshot(request: DigitalSnapshotRequest): PhoneSnapshotResponse? {
        return try {
            client.post("$BASE_URL/digital-snapshot") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<PhoneSnapshotResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "uploadDigitalSnapshot() failed: ${e.message}")
            null
        }
    }

    /**
     * POST /analyze-from-supabase — Analyze using latest saved snapshot in Supabase.
     */
    suspend fun analyzeFromSupabase(): AnalysisResponse? {
        return try {
            client.post("$BASE_URL/analyze-from-supabase") {
                contentType(ContentType.Application.Json)
            }.body<AnalysisResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "analyzeFromSupabase() failed: ${e.message}")
            null
        }
    }

    /**
     * POST /feedback — Send feedback to personalise the model.
     */
    suspend fun sendFeedback(request: FeedbackRequest): FeedbackResponse? {
        return try {
            client.post("$BASE_URL/feedback") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<FeedbackResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "sendFeedback() failed: ${e.message}")
            null
        }
    }

    /**
     * POST /chat — DawaDost conversational endpoint.
     */
    suspend fun chat(request: ChatRequest): ChatResponse? {
        return try {
            client.post("$BASE_URL/chat") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body<ChatResponse>()
        } catch (e: Exception) {
            Log.e("StressApi", "chat() failed: ${e.message}")
            null
        }
    }
}
