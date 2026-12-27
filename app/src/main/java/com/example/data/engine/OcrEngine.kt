package com.example.data.engine

import android.graphics.Bitmap
import android.util.Log
import com.example.core.OcrLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "OcrEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

sealed class OcrOutcome {
    data class Success(val text: String, val engineLabel: String) : OcrOutcome()
    data class Error(val message: String) : OcrOutcome()
}

/**
 * Honest dual-engine OCR:
 * - English / Latin script runs completely offline on-device using ML Kit Text Recognition.
 * - Arabic & Bilingual script runs online via Gemini multimodal vision (Firebase AI Logic).
 */
class OcrEngine {

    private val latinRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private fun createVisionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVisionModel by lazy {
        createVisionModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackVisionModel by lazy {
        createVisionModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    suspend fun extractText(
        bitmap: Bitmap,
        language: OcrLanguage,
        isOnline: Boolean
    ): OcrOutcome {
        return when (language) {
            OcrLanguage.ENGLISH -> extractLatinOffline(bitmap)
            OcrLanguage.ARABIC, OcrLanguage.BILINGUAL -> {
                if (!isOnline) {
                    OcrOutcome.Error(
                        "Arabic OCR requires an internet connection (Cloud Vision). Switch language to English for offline scanning."
                    )
                } else {
                    extractWithGeminiVision(bitmap, language)
                }
            }
        }
    }

    private suspend fun extractLatinOffline(bitmap: Bitmap): OcrOutcome {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val resultText = suspendCancellableCoroutine<String> { cont ->
                latinRecognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        cont.resume(visionText.text.trim())
                    }
                    .addOnFailureListener { exc ->
                        cont.resumeWithException(exc)
                    }
            }
            if (resultText.isBlank()) {
                OcrOutcome.Success("", "ML Kit (Offline)")
            } else {
                OcrOutcome.Success(resultText, "ML Kit (Offline)")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Offline ML Kit OCR failed", e)
            OcrOutcome.Error(e.localizedMessage ?: "Offline OCR failed.")
        }
    }

    private suspend fun extractWithGeminiVision(
        bitmap: Bitmap,
        language: OcrLanguage
    ): OcrOutcome {
        val scaledBitmap = scaleDownIfNeeded(bitmap, maxSide = 1600)
        val langInstruction = when (language) {
            OcrLanguage.ARABIC ->
                "Extract all Arabic text verbatim from this image. Preserve paragraph breaks, headings, bullet points, and reading order. Do NOT add commentary, markdown fences, or explanations. Return ONLY the extracted text."
            OcrLanguage.BILINGUAL ->
                "Extract all Arabic and English text verbatim from this image. Preserve paragraph breaks, headings, lists, and RTL/LTR reading order. Do NOT add commentary or markdown fences. Return ONLY the extracted text."
            OcrLanguage.ENGLISH ->
                "Extract all English text verbatim from this image. Return ONLY the extracted text."
        }
        val prompt = content {
            image(scaledBitmap)
            text(langInstruction)
        }
        return try {
            val extracted = runVisionWithFallback(prompt)
            OcrOutcome.Success(extracted.trim(), "Gemini Vision (Online)")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision OCR timed out", e)
            OcrOutcome.Error("OCR timed out. Please try a clearer or smaller image.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision OCR failed", e)
            OcrOutcome.Error(e.localizedMessage ?: "Cloud OCR failed.")
        }
    }

    private suspend fun runVisionWithFallback(prompt: com.google.firebase.ai.type.Content): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                primaryVisionModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary OCR model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary OCR model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            fallbackVisionModel.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxSide: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxSide) return src
        val ratio = maxSide.toFloat() / largest.toFloat()
        val targetW = (src.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                msg.contains("unavailable") || msg.contains("overloaded") || msg.contains("quota")
        }
        return false
    }
}
