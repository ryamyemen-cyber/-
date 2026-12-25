package com.example.data.remote

import android.util.Log
import com.example.data.local.CustomDoorEntity
import com.example.data.local.LocalAiCacheEntity
import com.example.data.local.PharmaDao
import com.example.data.local.ReferenceEntryEntity
import com.example.domain.OfflinePharmacistChatEngine
import com.example.domain.PatientDataRedactor
import com.example.domain.QBankPackEngine
import com.example.domain.QuestionItem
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

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val modelLabel: String = "",
    val fromCache: Boolean = false,
    val isOfflineSynthesis: Boolean = false,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

sealed interface AiTutorUiState {
    data object Idle : AiTutorUiState
    data object Loading : AiTutorUiState
    data class Streaming(val text: String, val modelLabel: String) : AiTutorUiState
    data class Success(
        val text: String,
        val modelLabel: String,
        val fromCache: Boolean,
        val isOfflineSynthesis: Boolean = false
    ) : AiTutorUiState
    data class Error(val message: String, val offlineFallbackText: String? = null) : AiTutorUiState
}

/**
 * Hybrid Online/Offline Pharmacy Study Companion ("الرفيق الصيدلاني الذكي"):
 * - Offline mode: deterministic synthesis from local QBank + Drug Families + Labs + Rx/LASA + Formulas + References.
 * - Online mode: SHA-256 keyed 2-tier Semantic Cache (Room -> Firestore /aiCache -> Firebase AI Logic).
 * - Split-timeout failover between gemini-4-hydrogen (LOW) and gemini-3.5-flash-lite (MINIMAL).
 */
class AiTutorRepository(
    private val dao: PharmaDao,
    private val cloudSync: CloudSyncRepository
) {
    private val systemPromptText = """
        You are "Al-Adham Pharma Study Companion" (الرفيق الصيدلاني الذكي - الأدهم فارما), a strictly educational pharmacy study tutor.
        MANDATORY SAFETY & REGULATORY GUARDRAILS (FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50):
        1. Act STRICTLY as an academic/educational pharmacy study tutor for students, interns, and licensure candidates.
        2. NEVER diagnose, prescribe, or issue patient-specific treatment directives for real individuals.
        3. If the user provides real personal patient identifiers (PHI: full names, national IDs, phone numbers, medical record numbers), refuse to process the PHI and warn them not to enter real patient data.
        4. Explain clinical reasoning, SAR, mechanisms of action, lab interpretations, Rx safety, formulas, and why distractors are wrong, citing verified pharmacology references transparently.
        5. Reply clearly in the student's requested language (Modern Standard Arabic preserving exact English drug/medical terms, or clean clinical English).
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

    private val fastModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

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

    /**
     * Collision-free SHA-256 semantic cache key scoped by question version/context hash, language, and reasoning tier.
     */
    fun buildCacheKey(
        questionId: String,
        questionContext: String,
        userPrompt: String,
        language: String,
        deepMode: Boolean
    ): String {
        val qHash12 = QBankPackEngine.sha256Hex(questionContext).take(12)
        val normPrompt = userPrompt.trim().lowercase().replace(Regex("\\s+"), " ")
        val tier = if (deepMode) "deep" else "fast"
        return QBankPackEngine.sha256Hex("v2|$questionId|$qHash12|$language|$tier|$normPrompt")
    }

    fun askChatStream(
        questionId: String,
        questionItem: QuestionItem?,
        questionContext: String,
        userQuestion: String,
        chatHistory: List<ChatMessage>,
        allQuestions: List<QuestionItem>,
        references: List<ReferenceEntryEntity>,
        customDoors: List<CustomDoorEntity>,
        language: String,
        deepMode: Boolean,
        isOnline: Boolean,
        preferOffline: Boolean = false,
        isPro: Boolean = false
    ): Flow<AiTutorUiState> = flow {
        val piiCheck = PatientDataRedactor.inspect(userQuestion)
        val historyHasPhi = chatHistory.any { PatientDataRedactor.inspect(it.text).hasPhi }

        val safeOfflineQuestion = if (piiCheck.hasPhi) piiCheck.redactedPreview else userQuestion
        val offlineAnswer = OfflinePharmacistChatEngine.answerOffline(
            userPrompt = safeOfflineQuestion,
            questionContext = questionItem,
            allQuestions = allQuestions,
            references = references,
            customDoors = customDoors,
            language = language
        )

        if (piiCheck.hasPhi || historyHasPhi) {
            val cats = piiCheck.matchedCategories.joinToString(", ").ifBlank { "PII/PHI" }
            val warning = if (language == "ar") {
                "تنبيه حماية الخصوصية ($cats): تم رصد بيانات قد تُعرّف شخصاً أو مريضاً حقيقياً (مثل رقم هاتف أو بريد أو رقم هوية/ملف). مُنع الإرسال إلى السحابة لحماية الخصوصية — أزل هذه المعرّفات أو اعتمد الصيدلي الأوفلاين أدناه."
            } else {
                "Privacy Guard ($cats): Potential real-patient or personal identifier detected. Cloud transmission to Gemini/Firestore was blocked — remove identifiers or use offline synthesis below."
            }
            emit(AiTutorUiState.Error(message = warning, offlineFallbackText = "$warning\n\n$offlineAnswer"))
            return@flow
        }

        val categoricalIntent = if (deepMode) "mcq_explain_deep" else "mcq_explain_fast"
        val isCanonicalQuestionCacheable = questionId != "GENERAL" &&
            questionId.matches(Regex("^[a-zA-Z0-9_\\-]{3,64}$"))

        if (preferOffline) {
            emit(
                AiTutorUiState.Success(
                    text = offlineAnswer,
                    modelLabel = "Al-Adham Offline Pharmacist Engine",
                    fromCache = true,
                    isOfflineSynthesis = true
                )
            )
            return@flow
        }

        val isSingleTurnForCache = chatHistory.size <= 1
        val cacheKey = buildCacheKey(questionId, questionContext, userQuestion, language, deepMode)

        if (isSingleTurnForCache) {
            val localHit = dao.getCachedAiResponse(cacheKey)
            if (localHit != null) {
                emit(AiTutorUiState.Success(localHit.responseText, "${localHit.modelUsed} (Offline Cache)", fromCache = true))
                return@flow
            }
        }

        if (!isOnline) {
            emit(
                AiTutorUiState.Success(
                    text = offlineAnswer,
                    modelLabel = "Offline Pharmacist Synthesis (No Internet)",
                    fromCache = true,
                    isOfflineSynthesis = true
                )
            )
            return@flow
        }

        emit(AiTutorUiState.Loading)

        if (isSingleTurnForCache && isCanonicalQuestionCacheable) {
            val cloudHit = cloudSync.getSharedAiCache(cacheKey)
            if (cloudHit != null && cloudHit.responseText.isNotBlank()) {
                dao.insertCachedAiResponse(
                    LocalAiCacheEntity(
                        cacheKey = cacheKey,
                        questionId = questionId,
                        intent = categoricalIntent,
                        language = language,
                        responseText = cloudHit.responseText,
                        modelUsed = cloudHit.modelUsed
                    )
                )
                emit(AiTutorUiState.Success(cloudHit.responseText, "${cloudHit.modelUsed} (Shared Cache)", fromCache = true))
                return@flow
            }
        }

        val quotaRes = cloudSync.consumeDailyAiQuota(isPro)
        if (quotaRes.isFailure) {
            val errMsg = quotaRes.exceptionOrNull()?.message.orEmpty()
            if ("DAILY_AI_QUOTA_EXCEEDED" in errMsg || "PERMISSION_DENIED" in errMsg) {
                val limitMsg = if (language == "ar") {
                    "وصلت للحد اليومي السحابي المسموح لحسابك اليوم. استخدم الصيدلي الأوفلاين غير المحدود أدناه أو فعّل باقة Pro."
                } else {
                    "Server daily AI quota reached for your account today. Use unlimited Offline Pharmacist Synthesis below or upgrade to Pro."
                }
                emit(AiTutorUiState.Error(message = limitMsg, offlineFallbackText = offlineAnswer))
                return@flow
            }
        }

        val langDirective = if (language == "ar") {
            "Answer in clear Modern Standard Arabic while preserving exact English drug and clinical terms."
        } else {
            "Answer in clear, high-yield clinical English."
        }
        val historyContext = chatHistory.takeLast(6).joinToString("\n") { msg ->
            val speaker = if (msg.isUser) "Student" else "Tutor"
            "$speaker: ${msg.text.take(500)}"
        }
        val fullPrompt = buildString {
            appendLine(langDirective)
            if (questionContext.isNotBlank()) {
                appendLine("\n--- VERIFIED STUDY CONTEXT ---")
                appendLine(questionContext)
            }
            if (historyContext.isNotBlank()) {
                appendLine("\n--- RECENT CONVERSATION ---")
                appendLine(historyContext)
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
                emit(AiTutorUiState.Success(offlineAnswer, "Offline Fallback", fromCache = true, isOfflineSynthesis = true))
            } else {
                if (isSingleTurnForCache) {
                    dao.insertCachedAiResponse(
                        LocalAiCacheEntity(
                            cacheKey = cacheKey,
                            questionId = questionId,
                            intent = categoricalIntent,
                            language = language,
                            responseText = finalText,
                            modelUsed = usedModel
                        )
                    )
                    if (isCanonicalQuestionCacheable) {
                        cloudSync.saveSharedAiCache(cacheKey, questionId, categoricalIntent, language, finalText, usedModel)
                    }
                }
                emit(AiTutorUiState.Success(finalText, usedModel, fromCache = false))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Tutor timed out", e)
            emit(
                AiTutorUiState.Error(
                    if (language == "ar") "انتهت مهلة الاتصال بالرفيق الذكي. تم عرض الملخص المرجعي المحلي أدناه."
                    else "AI Tutor timed out. Showing verified offline synthesis below.",
                    offlineAnswer
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Tutor call failed", e)
            emit(
                AiTutorUiState.Error(
                    e.localizedMessage ?: "AI Companion request failed.",
                    offlineAnswer
                )
            )
        }
    }

    fun askTutorStream(
        questionId: String,
        questionContext: String,
        userQuestion: String,
        language: String,
        deepMode: Boolean,
        isOnline: Boolean,
        localFallbackRationale: String?
    ): Flow<AiTutorUiState> = askChatStream(
        questionId = questionId,
        questionItem = null,
        questionContext = questionContext.ifBlank { localFallbackRationale.orEmpty() },
        userQuestion = userQuestion,
        chatHistory = emptyList(),
        allQuestions = emptyList(),
        references = emptyList(),
        customDoors = emptyList(),
        language = language,
        deepMode = deepMode,
        isOnline = isOnline,
        preferOffline = false
    )
}
