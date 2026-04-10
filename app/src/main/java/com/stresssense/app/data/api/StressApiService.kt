package com.stresssense.app.data.api

import android.util.Log
import com.stresssense.app.data.model.AnalysisResponse
import com.stresssense.app.data.model.FeedbackRequest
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
     * POST /feedback — Send feedback to personalise the model.
     */
    suspend fun sendFeedback(request: FeedbackRequest): Boolean {
        return try {
            client.post("$BASE_URL/feedback") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
            true
        } catch (e: Exception) {
            Log.e("StressApi", "sendFeedback() failed: ${e.message}")
            false
        }
    }
}
