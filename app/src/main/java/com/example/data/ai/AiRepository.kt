package com.example.data.ai

import android.graphics.Bitmap
import kotlinx.coroutines.delay

data class OcrResult(
    val extractedText: String,
    val confidenceNote: String,
    val isSamplePreview: Boolean
)

/**
 * Single AI abstraction interface.
 * Currently backed by [PlaceholderAiRepository] because Firebase setup was declined.
 * Enabling Firebase AI Logic allows swapping in a Gemini-backed implementation without touching UI.
 */
interface AiRepository {
    suspend fun recognizeHandwriting(bitmap: Bitmap?, sourceLabel: String): OcrResult
}

class PlaceholderAiRepository : AiRepository {
    override suspend fun recognizeHandwriting(bitmap: Bitmap?, sourceLabel: String): OcrResult {
        delay(550L)
        val dimensions = if (bitmap != null) "${bitmap.width}×${bitmap.height}px" else "canvas"
        val sampleText = when {
            sourceLabel.contains("Canvas", ignoreCase = true) ->
                "Sample OCR Output (Canvas):\nMeeting Notes\n• Review Pythagorean theorem: a² + b² = c²\n• Homework: Ch. 6 Photosynthesis diagram\n• Quiz timer: 10 minutes"
            sourceLabel.contains("Camera", ignoreCase = true) ->
                "Sample OCR Output (Camera Photo):\nLecture Notes — Quadratic Formula\nx = (-b ± √(b² - 4ac)) / 2a\nDiscriminant D = b² - 4ac"
            else ->
                "Sample OCR Output ($sourceLabel):\nProject Update\n1. Complete lab observations\n2. Label solar system orbits\n3. Ready to save to board"
        }
        return OcrResult(
            extractedText = sampleText,
            confidenceNote = "Sample preview ($dimensions) — Enable Firebase AI Logic for live Gemini OCR.",
            isSamplePreview = true
        )
    }
}
