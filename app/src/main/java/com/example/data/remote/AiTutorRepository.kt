package com.example.data.remote

import android.util.Log
import com.example.data.local.LocalAiCacheEntity
import com.example.data.local.PharmaDao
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface AiTutorUiState {
    data object Idle : AiTutorUiState
    data object Loading : AiTutorUiState
    data class Streaming(val text: String, val modelLabel: String) : AiTutorUiState
    data class Success(val text: String, val modelLabel: String, val fromCache: Boolean) : AiTutorUiState
    data class Error(val message: String, val offlineFallbackText: String? = null) : AiTutorUiState
}

/**
 * Bilingual AI Pharmacy Study Companion ("الرفيق الصيدلاني الذكي") powered by Firebase AI Logic.
 * - Strictly complies with FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50 guardrails.
 * - 2-tier cost-saving Semantic Cache (Room local -> Firestore shared /aiCache -> Gemini).
 * - Split-timeout failover between gemini-4-hydrogen (LOW) and gemini-3.5-flash-lite (MINIMAL).
 */
class AiTutorRepository(
    private val dao: PharmaDao,
    private val cloudSync: CloudSyncRepository
) {
    private val systemPromptText = """
        You are "PharmaPath Study Companion" (الرفيق الصيدلاني الذكي), a strictly educational pharmacy licensure exam tutor.
        MANDATORY SAFETY & REGULATORY GUARDRAILS (FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50):
        1. Act STRICTLY as an academic/educational pharmacy study tutor for students and licensure exam candidates.
        2. NEVER diagnose, prescribe, or issue patient-specific treatment directives for real people.
        3. If the user provides real personal patient identifiers (PHI: full names, national IDs, phone numbers, medical record numbers), immediately REFUSE to process the PHI and politely warn them never to enter real patient data.
        4. Clearly explain clinical reasoning, mechanisms of action, formulas, and why distractors are wrong, citing the provided verified reference context transparently.
        5. Reply clearly in the student's requested language (Modern Standard Arabic with clear English drug/medical terms preserved, or clean clinical English).
        6. Keep explanations structured, concise, high-yield, and accurate.
    """.trimIndent()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText) },
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    // Fast default model (lowest latency & optimal cost efficiency)
    private val fastModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    // Deep clinical reasoning model (paired with ThinkingLevel.LOW; never MINIMAL)
    private val deepModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun sanitizeCacheKey(questionId: String, intent: String, lang: String): String {
        val raw = "${questionId}_${intent.lowercase().take(40)}_$lang"
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(110)
    }

    fun askTutorStream(
        questionId: String,
        questionContext: String,
        userQuestion: String,
        language: String,
        deepMode: Boolean,
        isOnline: Boolean,
        localFallbackRationale: String?
    ): Flow<AiTutorUiState> = flow {
        val normalizedIntent = userQuestion.trim().lowercase().replace(Regex("\\s+"), "_").take(60)
        val cacheKey = sanitizeCacheKey(questionId, normalizedIntent, language)

        // Tier 1A: Local Room Semantic Cache ($0, instant, works in Airplane Mode)
        val localHit = dao.getCachedAiResponse(cacheKey)
        if (localHit != null) {
            emit(AiTutorUiState.Success(localHit.responseText, "${localHit.modelUsed} (Offline Cache)", fromCache = true))
            return@flow
        }

        // Offline graceful fallback when no internet & not locally cached
        if (!isOnline) {
            emit(
                AiTutorUiState.Error(
                    message = if (language == "ar") {
                        "لا يوجد اتصال بالإنترنت حالياً. تم عرض الشرح المرجعي المحفوظ أوفلاين أدناه."
                    } else {
                        "You are currently offline. Showing the verified offline pre-bundled rationale below."
                    },
                    offlineFallbackText = localFallbackRationale
                )
            )
            return@flow
        }

        emit(AiTutorUiState.Loading)

        // Tier 1B: Shared Firestore Semantic Cache ($0 AI cost)
        val cloudHit = cloudSync.getSharedAiCache(cacheKey)
        if (cloudHit != null && cloudHit.responseText.isNotBlank()) {
            dao.insertCachedAiResponse(
                LocalAiCacheEntity(
                    cacheKey = cacheKey,
                    questionId = questionId,
                    intent = normalizedIntent,
                    language = language,
                    responseText = cloudHit.responseText,
                    modelUsed = cloudHit.modelUsed
                )
            )
            emit(AiTutorUiState.Success(cloudHit.responseText, "${cloudHit.modelUsed} (Shared Cache)", fromCache = true))
            return@flow
        }

        // Tier 2: Live Firebase AI Logic streaming call with split-timeout failover
        val langDirective = if (language == "ar") {
            "Answer in clear Modern Standard Arabic while preserving exact English drug and clinical terms."
        } else {
            "Answer in clear, high-yield clinical English."
        }
        val fullPrompt = buildString {
            appendLine(langDirective)
            if (questionContext.isNotBlank()) {
                appendLine("\n--- VERIFIED STUDY CONTEXT ---")
                appendLine(questionContext)
            }
            appendLine("\n--- STUDENT QUESTION ---")
            appendLine(userQuestion.trim())
        }

        val primary = if (deepMode) deepModel else fastModel
        val primaryName = if (deepMode) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
        val fallbackName = "gemini-3.5-flash-lite"

        try {
            var usedModel = primaryName
            val finalText: String = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val sb = StringBuilder()
                    primary.generateContentStream(fullPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            emit(AiTutorUiState.Streaming(sb.toString(), primaryName))
                        }
                    }
                    sb.toString()
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (!deepMode) throw e
                Log.w(TAG, "Deep model timed out; failing over to $fallbackName", e)
                usedModel = fallbackName
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val sb = StringBuilder()
                    fastModel.generateContentStream(fullPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            emit(AiTutorUiState.Streaming(sb.toString(), fallbackName))
                        }
                    }
                    sb.toString()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!deepMode || !isTransientAiFailure(e)) throw e
                Log.w(TAG, "Deep model hit transient error; failing over to $fallbackName", e)
                usedModel = fallbackName
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val sb = StringBuilder()
                    fastModel.generateContentStream(fullPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            emit(AiTutorUiState.Streaming(sb.toString(), fallbackName))
                        }
                    }
                    sb.toString()
                }
            }

            if (finalText.isBlank()) {
                emit(AiTutorUiState.Error("Model returned an empty response.", localFallbackRationale))
            } else {
                // Persist into both Local Room cache & Shared Firestore cache
                dao.insertCachedAiResponse(
                    LocalAiCacheEntity(
                        cacheKey = cacheKey,
                        questionId = questionId,
                        intent = normalizedIntent,
                        language = language,
                        responseText = finalText,
                        modelUsed = usedModel
                    )
                )
                cloudSync.saveSharedAiCache(cacheKey, questionId, normalizedIntent, language, finalText, usedModel)
                emit(AiTutorUiState.Success(finalText, usedModel, fromCache = false))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Tutor timed out", e)
            emit(
                AiTutorUiState.Error(
                    if (language == "ar") "انتهت مهلة الاتصال بالرفيق الذكي. حاول مجدداً أو راجع الشرح المرجعي أدناه."
                    else "AI Tutor timed out. Please try again or review the local rationale below.",
                    localFallbackRationale
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Tutor call failed", e)
            emit(
                AiTutorUiState.Error(
                    e.localizedMessage ?: "AI Companion request failed.",
                    localFallbackRationale
                )
            )
        }
    }
}
