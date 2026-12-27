package com.example.data.repository

import android.util.Log
import com.example.core.AiProviderType
import com.example.core.SecureKeyVault
import com.example.core.UserPreferences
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AiTaskAction {
    WRITE,
    EXPAND,
    SUMMARIZE,
    PROOFREAD,
    REPHRASE,
    TRANSLATE
}

enum class AiTone(val promptEn: String) {
    FORMAL("formal and professional"),
    SIMPLE("clear, concise, and easy to read"),
    ACADEMIC("academic and objective"),
    CREATIVE("engaging and creative")
}

sealed class AiStreamState {
    data object Loading : AiStreamState()
    data class Streaming(val text: String) : AiStreamState()
    data class Success(val text: String) : AiStreamState()
    data class Error(val message: String) : AiStreamState()
}

/**
 * Dual-provider AI Assistant repository:
 * 1. Default: Built-in Gemini via Firebase AI Logic (App Check attested, no API key required).
 * 2. Optional: User-configured OpenAI-compatible endpoint with API key encrypted via Android Keystore.
 *
 * Always fails transparently with real errors; never returns mock responses or claims offline AI.
 */
class AiRepository(
    private val keyVault: SecureKeyVault
) {
    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun buildPrompt(
        action: AiTaskAction,
        inputText: String,
        tone: AiTone,
        targetLanguage: String,
        preferArabic: Boolean
    ): String {
        val outputRule = "Return ONLY the resulting text with no markdown preamble or meta commentary."
        return when (action) {
            AiTaskAction.WRITE ->
                "Write a well-structured, polished document section about the following topic. " +
                    "Use ${tone.promptEn} tone. " +
                    (if (preferArabic) "Respond in Arabic unless the topic clearly requests another language. " else "") +
                    "$outputRule\n\nTopic:\n$inputText"
            AiTaskAction.EXPAND ->
                "Expand the following text with relevant detail, clarity, and smooth transitions while preserving its original language and intent. " +
                    "Use ${tone.promptEn} tone. $outputRule\n\nText:\n$inputText"
            AiTaskAction.SUMMARIZE ->
                "Summarize the following text into crisp key points in the same language as the source text. $outputRule\n\nText:\n$inputText"
            AiTaskAction.PROOFREAD ->
                "Proofread and correct spelling, grammar, punctuation, and clarity issues in the following text while keeping the original language and meaning unchanged. $outputRule\n\nText:\n$inputText"
            AiTaskAction.REPHRASE ->
                "Rephrase the following text in a ${tone.promptEn} tone while keeping the original language and full meaning. $outputRule\n\nText:\n$inputText"
            AiTaskAction.TRANSLATE ->
                "Translate the following text accurately and naturally into $targetLanguage. Preserve formatting and line breaks. $outputRule\n\nText:\n$inputText"
        }
    }

    fun runTaskStream(
        prompt: String,
        preferences: UserPreferences,
        isOnline: Boolean
    ): Flow<AiStreamState> = flow {
        if (!isOnline) {
            emit(AiStreamState.Error("No internet connection. AI features require an active network."))
            return@flow
        }
        emit(AiStreamState.Loading)

        when (preferences.aiProvider) {
            AiProviderType.FIREBASE_GEMINI -> {
                try {
                    var emittedAny = false
                    val finalText = runWithFallback { model ->
                        val accumulated = StringBuilder()
                        model.generateContentStream(prompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                accumulated.append(delta)
                                emittedAny = true
                                emit(AiStreamState.Streaming(accumulated.toString()))
                            }
                        }
                        accumulated.toString()
                    }
                    if (finalText.isNotBlank()) {
                        emit(AiStreamState.Success(finalText))
                    } else if (!emittedAny) {
                        emit(AiStreamState.Error("Model returned an empty response."))
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Gemini stream timed out after fallback", e)
                    emit(AiStreamState.Error("Generation timed out. Please try again."))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Firebase AI generation failed", e)
                    emit(AiStreamState.Error(e.localizedMessage ?: "AI generation failed."))
                }
            }
            AiProviderType.CUSTOM_OPENAI_COMPATIBLE -> {
                val apiKey = keyVault.getApiKey()
                if (apiKey.isNullOrBlank()) {
                    emit(AiStreamState.Error("Missing custom API key. Configure it in Settings."))
                    return@flow
                }
                val result = callCustomOpenAiCompatible(
                    endpointUrl = preferences.customEndpointUrl,
                    modelName = preferences.customModelName,
                    apiKey = apiKey,
                    prompt = prompt
                )
                result.fold(
                    onSuccess = { text -> emit(AiStreamState.Success(text)) },
                    onFailure = { err -> emit(AiStreamState.Error(err.localizedMessage ?: "Custom AI request failed.")) }
                )
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun testConnection(preferences: UserPreferences): Result<String> = withContext(Dispatchers.IO) {
        val testPrompt = "Reply with OK only."
        when (preferences.aiProvider) {
            AiProviderType.FIREBASE_GEMINI -> {
                try {
                    val reply = runWithFallback { model ->
                        val response = model.generateContent(testPrompt)
                        response.text.orEmpty()
                    }
                    if (reply.isNotBlank()) Result.success(reply.trim())
                    else Result.failure(IllegalStateException("Empty response from Gemini."))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini test connection failed", e)
                    Result.failure(e)
                }
            }
            AiProviderType.CUSTOM_OPENAI_COMPATIBLE -> {
                val apiKey = keyVault.getApiKey()
                    ?: return@withContext Result.failure(IllegalStateException("No API key saved."))
                callCustomOpenAiCompatible(
                    endpointUrl = preferences.customEndpointUrl,
                    modelName = preferences.customModelName,
                    apiKey = apiKey,
                    prompt = testPrompt
                )
            }
        }
    }

    /**
     * Cloud speech-to-text transcription using Gemini multimodal audio via Firebase AI Logic.
     * Independent of the editor's local on-device SpeechRecognizer engine.
     */
    suspend fun transcribeAudioWithGemini(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        isOnline: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isOnline) {
            return@withContext Result.failure(
                IllegalStateException("No internet connection. Cloud voice input requires an active network.")
            )
        }
        if (audioBytes.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Recorded audio is empty.")
            )
        }
        if (audioBytes.size > 18 * 1024 * 1024) {
            return@withContext Result.failure(
                IllegalArgumentException("Audio clip is too large (max 18 MB).")
            )
        }

        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe this spoken audio verbatim into text. " +
                    "Automatically preserve the spoken language (Arabic, English, or mixed Arabic and English) " +
                    "with natural punctuation. Do NOT answer, translate, summarize, or add any commentary " +
                    "or markdown fences. If no intelligible speech is heard, return an empty string."
            )
        }

        try {
            val transcript = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }.trim()
            Result.success(transcript)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud audio transcription timed out", e)
            Result.failure(IllegalStateException("Transcription timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud audio transcription failed", e)
            Result.failure(e)
        }
    }

    private suspend fun callCustomOpenAiCompatible(
        endpointUrl: String,
        modelName: String,
        apiKey: String,
        prompt: String
    ): Result<String> {
        val cleanUrl = endpointUrl.trim()
        if (!cleanUrl.startsWith("https://", true) && !cleanUrl.startsWith("http://", true)) {
            return Result.failure(IllegalArgumentException("Endpoint URL must start with https:// or http://"))
        }
        return try {
            val payload = JSONObject().apply {
                put("model", modelName.trim().ifBlank { "gpt-4o-mini" })
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                )
            }
            val request = Request.Builder()
                .url(cleanUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("HTTP ${response.code}: ${rawBody.take(240)}")
                    )
                }
                val json = JSONObject(rawBody)
                val text = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                if (text.isBlank()) Result.failure(IllegalStateException("Empty completion response."))
                else Result.success(text.trim())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Custom AI endpoint error", e)
            Result.failure(e)
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }
}
