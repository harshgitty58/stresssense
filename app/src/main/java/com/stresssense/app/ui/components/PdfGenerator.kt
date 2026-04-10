package com.stresssense.app.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.stresssense.app.viewmodel.DashboardUiState
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object PdfGenerator {

    fun generateHealthReportPdf(context: Context, state: DashboardUiState): Uri? {
        val document = PdfDocument()
        
        // A4 size: 595 x 842 points
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        
        val canvas: Canvas = page.canvas
        
        // --- Design Tokens (Light Theme) ---
        val colorPrimary = Color.parseColor("#098675")    // Teal
        val colorBackground = Color.parseColor("#F7F9FC") // Soft Off-white
        val colorCardBg = Color.WHITE
        val colorTextMain = Color.parseColor("#2D3436")
        val colorTextMuted = Color.parseColor("#636E72")
        val colorDivider = Color.parseColor("#DFE6E9")
        
        // Background Fill
        canvas.drawColor(colorBackground)

        // Header Background Block
        val headerPaint = Paint().apply { color = colorPrimary; style = Paint.Style.FILL }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 140f, headerPaint)
        
        // Paints
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.argb(200, 255, 255, 255)
            textSize = 14f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            isAntiAlias = true
        }
        val cardPaint = Paint().apply { color = colorCardBg; style = Paint.Style.FILL; isAntiAlias = true }
        
        val sectionTitlePaint = Paint().apply {
            color = colorTextMain
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            isAntiAlias = true
        }
        val labelPaint = Paint().apply { color = colorTextMuted; textSize = 11f; isAntiAlias = true }
        val valuePaint = Paint().apply { color = colorPrimary; textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val bodyPaint = Paint().apply { color = colorTextMain; textSize = 13f; isAntiAlias = true }

        var currentY = 65f
        val margin = 40f
        
        // --- Header Content ---
        canvas.drawText("Health Metrics Report", margin, currentY, titlePaint)
        currentY += 30f
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy • HH:mm a"))
        canvas.drawText("Patient: Harsh  |  $timestamp", margin, currentY, subtitlePaint)
        
        // --- Helper for drawing a "Card" ---
        fun drawCard(y: Float, height: Float, title: String): Float {
            val rect = android.graphics.RectF(margin, y, pageWidth - margin, y + height)
            canvas.drawRoundRect(rect, 16f, 16f, cardPaint)
            canvas.drawText(title, margin + 20f, y + 35f, sectionTitlePaint)
            canvas.drawLine(margin + 20f, y + 50f, pageWidth - margin - 20f, y + 50f, Paint().apply { color = colorDivider })
            return y + 80f // Return content start head
        }

        // --- SECTION 1: Biometric Vitals ---
        currentY = 170f
        var contentY = drawCard(currentY, 130f, "Biometric Vitals")
        val vitals = state.vitals
        
        // Column mapping
        val colWidth = (pageWidth - (margin * 2)) / 3
        
        // Stress Level
        canvas.drawText("Stress Level", margin + 25f, contentY, labelPaint)
        valuePaint.color = vitals.stressLevel.color().toArgb()
        canvas.drawText(vitals.stressLevel.name, margin + 25f, contentY + 25f, valuePaint)
        
        // Heart Rate
        valuePaint.color = colorPrimary
        canvas.drawText("Heart Rate", margin + 25f + colWidth, contentY, labelPaint)
        canvas.drawText("${vitals.heartRate} BPM", margin + 25f + colWidth, contentY + 25f, valuePaint)
        
        // SpO2
        canvas.drawText("Blood Oxygen", margin + 25f + (colWidth * 2), contentY, labelPaint)
        canvas.drawText("${vitals.spo2}%", margin + 25f + (colWidth * 2), contentY + 25f, valuePaint)
        
        // --- SECTION 2: Daily Activity ---
        currentY += 150f
        contentY = drawCard(currentY, 130f, "Daily Activity & Habits")
        
        // Sleep
        canvas.drawText("Total Sleep", margin + 25f, contentY, labelPaint)
        canvas.drawText("${String.format("%.1f", vitals.sleepHours)} hrs", margin + 25f, contentY + 25f, valuePaint)
        
        // Screen Time
        canvas.drawText("Screen Usage", margin + 25f + colWidth, contentY, labelPaint)
        canvas.drawText("${String.format("%.1f", vitals.screenTime)} hrs", margin + 25f + colWidth, contentY + 25f, valuePaint)
        
        // Recovery
        canvas.drawText("Recovery Score", margin + 25f + (colWidth * 2), contentY, labelPaint)
        canvas.drawText("${state.recoveryScore}/100", margin + 25f + (colWidth * 2), contentY + 25f, valuePaint)

        // --- SECTION 3: AI Behavioral Insights ---
        currentY += 150f
        contentY = drawCard(currentY, 160f, "AI Behavioral Insights")
        
        val insightText = state.aiInsight
        val words = insightText.split(" ")
        var line = ""
        var textY = contentY
        for (word in words) {
            if (bodyPaint.measureText("$line $word") < (pageWidth - margin * 2 - 50f)) {
                line = if (line.isEmpty()) word else "$line $word"
            } else {
                canvas.drawText(line, margin + 25f, textY, bodyPaint)
                textY += 22f
                line = word
            }
        }
        canvas.drawText(line, margin + 25f, textY, bodyPaint)
        
        // Footer info
        val footerPaint = Paint().apply {
            color = colorTextMuted
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("StressSense Report • Artificial Intelligence Powered Biometrics", pageWidth / 2f, pageHeight - 40f, footerPaint)

        document.finishPage(page)
        
        try {
            val file = File(context.cacheDir, "Health_Report.pdf")
            val outputStream = FileOutputStream(file)
            document.writeTo(outputStream)
            document.close()
            outputStream.close()
            return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
