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
 * Abstraction for cloud quota / shared cache / generative streaming so unit tests can
 * deterministically verify fail-closed quota enforcement, full-payload PHI blocking,
 * and shared /aiCache anti-poisoning validation without needing a live network.
 */
interface CloudAiTutorGateway {
    suspend fun consumeDailyAiQuota(isPro: Boolean): Result<Int>
    suspend fun getSharedAiCache(cacheKey: String): AiCacheDoc?
    suspend fun saveSharedAiCache(
        cacheKey: String,
        questionId: String,
        intent: String,
        language: String,
        contextHash: String,
        responseText: String,
        modelUsed: String
    )
}

interface AiTextStreamProvider {
    fun generateContentStream(deepMode: Boolean, prompt: String): Flow<String>
}

private class FirebaseAiTextStreamProvider(private val systemPromptText: String) : AiTextStreamProvider {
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

    override fun generateContentStream(deepMode: Boolean, prompt: String): Flow<String> = flow {
        val model = if (deepMode) deepModel else fastModel
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) emit(delta)
        }
    }
}

/**
 * Hybrid Online/Offline Pharmacy Study Companion ("الرفيق الصيدلاني الذكي"):
 * - Offline mode: deterministic synthesis from local QBank + Drug Families + Labs + Rx/LASA + Formulas + References.
 * - Online mode:
 *   1. Full-payload PHI Guard before cache/quota/cloud.
 *   2. Fail-closed server quota (/users/{uid}/quotas/{UTC-day}).
 *   3. SHA-256 keyed 2-tier Semantic Cache (per-UID Room -> Admin-curated Firestore /aiCache -> Firebase AI Logic).
 * - Split-timeout failover between gemini-4-hydrogen (LOW) and gemini-3.5-flash-lite (MINIMAL).
 */
class AiTutorRepository internal constructor(
    private val dao: PharmaDao,
    private val cloudGateway: CloudAiTutorGateway,
    private val streamProvider: AiTextStreamProvider? = null
) {
    constructor(dao: PharmaDao, cloudSync: CloudSyncRepository) : this(
        dao = dao,
        cloudGateway = cloudSync,
        streamProvider = null
    )

    private val systemPromptText = """
        You are "Al-Adham Pharma Study Companion" (الرفيق الصيدلاني الذكي - الأدهم فارما), a strictly educational pharmacy study tutor.
        MANDATORY SAFETY & REGULATORY GUARDRAILS (FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50):
        1. Act STRICTLY as an academic/educational pharmacy study tutor for students, interns, and licensure candidates.
        2. NEVER diagnose, prescribe, or issue patient-specific treatment directives for real individuals.
        3. If the user provides real personal patient identifiers (PHI: full names, national IDs, phone numbers, medical record numbers), refuse to process the PHI and warn them not to enter real patient data.
        4. Explain clinical reasoning, SAR, mechanisms of action, lab interpretations, Rx safety, formulas, and why distractors are wrong, citing verified pharmacology references transparently.
        5. Reply clearly in the student's requested language (Modern Standard Arabic preserving exact English drug/medical terms, or clean clinical English).
    """.trimIndent()

    private val activeStreamProvider: AiTextStreamProvider by lazy {
        streamProvider ?: FirebaseAiTextStreamProvider(systemPromptText)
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

    fun buildContextHash(questionContext: String, userPrompt: String): String {
        val normPrompt = userPrompt.trim().lowercase().replace(Regex("\\s+"), " ")
        return QBankPackEngine.sha256Hex("ctx|$questionContext|$normPrompt").take(24)
    }

    /**
     * Collision-free SHA-256 semantic cache key matching firestore.rules v3 formula:
     * sha256("v3|<questionId>|<intent>|<language>|<contextHash24>")
     */
    fun buildCacheKey(
        questionId: String,
        questionContext: String,
        userPrompt: String,
        language: String,
        deepMode: Boolean
    ): String {
        val intent = if (deepMode) "mcq_explain_deep" else "mcq_explain_fast"
        val contextHash = buildContextHash(questionContext, userPrompt)
        return QBankPackEngine.sha256Hex("v3|$questionId|$intent|$language|$contextHash")
    }

    fun askChatStream(
        ownerUid: String = "",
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
        isPro: Boolean = false,
        isAdmin: Boolean = false
    ): Flow<AiTutorUiState> = flow {
        val fullPiiCheck = PatientDataRedactor.inspectOutboundPayload(
            userPrompt = userQuestion,
            questionContextText = questionContext,
            questionItem = questionItem,
            historyTexts = chatHistory.map { it.text }
        )

        val safeOfflineQuestion = if (fullPiiCheck.hasPhi) fullPiiCheck.redactedPreview else userQuestion
        val offlineAnswer = OfflinePharmacistChatEngine.answerOffline(
            userPrompt = safeOfflineQuestion,
            questionContext = questionItem,
            allQuestions = allQuestions,
            references = references,
            customDoors = customDoors,
            language = language
        )

        // Block ALL cloud calls AND cloud/local AI caching whenever ANY outbound field contains PHI/PII
        if (fullPiiCheck.hasPhi) {
            val cats = fullPiiCheck.matchedCategories.joinToString(", ").ifBlank { "PII/PHI" }
            val warning = if (language == "ar") {
                "تنبيه حماية الخصوصية ($cats): تم رصد بيانات قد تُعرّف شخصاً أو مريضاً حقيقياً في النص أو السياق أو سجل المحادثة. مُنع الإرسال إلى السحابة لحماية الخصوصية."
            } else {
                "Privacy Guard ($cats): Potential real-patient or personal identifier detected in prompt, question context, or history. Cloud transmission and caching were blocked."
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
        val contextHash = buildContextHash(questionContext, userQuestion)
        val cacheKey = buildCacheKey(questionId, questionContext, userQuestion, language, deepMode)

        if (isSingleTurnForCache) {
            val localHit = dao.getCachedAiResponse(ownerUid, cacheKey)
            if (localHit != null && !PatientDataRedactor.inspect(localHit.responseText).hasPhi) {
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
            val cloudHit = cloudGateway.getSharedAiCache(cacheKey)
            val isValidHit = cloudHit != null &&
                cloudHit.responseText.isNotBlank() &&
                cloudHit.questionId == questionId &&
                cloudHit.intent == categoricalIntent &&
                cloudHit.language == language &&
                cloudHit.contextHash == contextHash &&
                !PatientDataRedactor.inspect(cloudHit.responseText).hasPhi
            if (isValidHit && cloudHit != null) {
                dao.insertCachedAiResponse(
                    LocalAiCacheEntity(
                        ownerUid = ownerUid,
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

        // Strict Fail-Closed Daily Quota Check: ANY failure (cap exceeded OR network/permission/server error)
        // MUST abort before invoking Gemini.
        val quotaRes = cloudGateway.consumeDailyAiQuota(isPro)
        if (quotaRes.isFailure) {
            val errMsg = quotaRes.exceptionOrNull()?.message.orEmpty()
            val isCapReached = "DAILY_AI_QUOTA_EXCEEDED" in errMsg || "PERMISSION_DENIED" in errMsg
            val limitMsg = if (language == "ar") {
                if (isCapReached) {
                    "وصلت للحد اليومي السحابي المسموح لحسابك اليوم. استخدم الصيدلي الأوفلاين غير المحدود أدناه أو فعّل باقة Pro."
                } else {
                    "تعذر التحقق من الحصة اليومية عبر الخادم (${errMsg.ifBlank { "خطأ اتصال" }}). تم إيقاف الاتصال السحابي لحماية الحصة — استخدم الصيدلي الأوفلاين أدناه."
                }
            } else {
                if (isCapReached) {
                    "Server daily AI quota reached for your account today. Use unlimited Offline Pharmacist Synthesis below or upgrade to Pro."
                } else {
                    "Server daily quota check failed (${errMsg.ifBlank { "network error" }}). Cloud call blocked (fail-closed) — use Offline Pharmacist Synthesis below."
                }
            }
            emit(AiTutorUiState.Error(message = limitMsg, offlineFallbackText = offlineAnswer))
            return@flow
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

        val primaryName = if (deepMode) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
        val fallbackName = "gemini-3.5-flash-lite"

        try {
            var usedModel = primaryName
            val finalText: String = try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val sb = StringBuilder()
                    activeStreamProvider.generateContentStream(deepMode = deepMode, prompt = fullPrompt).collect { delta ->
                        sb.append(delta)
                        emit(AiTutorUiState.Streaming(sb.toString(), primaryName))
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
                    activeStreamProvider.generateContentStream(deepMode = false, prompt = fullPrompt).collect { delta ->
                        sb.append(delta)
                        emit(AiTutorUiState.Streaming(sb.toString(), fallbackName))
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
                    activeStreamProvider.generateContentStream(deepMode = false, prompt = fullPrompt).collect { delta ->
                        sb.append(delta)
                        emit(AiTutorUiState.Streaming(sb.toString(), fallbackName))
                    }
                    sb.toString()
                }
            }

            if (finalText.isBlank()) {
                emit(AiTutorUiState.Success(offlineAnswer, "Offline Fallback", fromCache = true, isOfflineSynthesis = true))
            } else {
                val outputClean = !PatientDataRedactor.inspect(finalText).hasPhi
                if (isSingleTurnForCache && outputClean) {
                    dao.insertCachedAiResponse(
                        LocalAiCacheEntity(
                            ownerUid = ownerUid,
                            cacheKey = cacheKey,
                            questionId = questionId,
                            intent = categoricalIntent,
                            language = language,
                            responseText = finalText,
                            modelUsed = usedModel
                        )
                    )
                    if (isCanonicalQuestionCacheable && isAdmin) {
                        cloudGateway.saveSharedAiCache(
                            cacheKey = cacheKey,
                            questionId = questionId,
                            intent = categoricalIntent,
                            language = language,
                            contextHash = contextHash,
                            responseText = finalText,
                            modelUsed = usedModel
                        )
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
        ownerUid: String = "",
        questionId: String,
        questionContext: String,
        userQuestion: String,
        language: String,
        deepMode: Boolean,
        isOnline: Boolean,
        localFallbackRationale: String?
    ): Flow<AiTutorUiState> = askChatStream(
        ownerUid = ownerUid,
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
