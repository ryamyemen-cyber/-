package com.example.ui.viewmodel

import com.example.config.FeatureFlags
import com.example.data.local.CustomDoorEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.ReferenceEntryEntity
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.AiTutorUiState
import com.example.data.remote.ChatMessage
import com.example.domain.OfflineSearchEngine
import com.example.domain.PatientDataRedactor
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditAgent
import com.example.domain.ScientificAuditReport
import com.example.domain.UniversalSearchHit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class HybridChatAndAuditCoordinator(
    private val aiTutor: AiTutorRepository,
    private val prefsManager: PreferencesManager,
    private val currentUserId: String,
    private val scope: CoroutineScope
) {
    private val _aiTutorState = MutableStateFlow<AiTutorUiState>(AiTutorUiState.Idle)
    val aiTutorState: StateFlow<AiTutorUiState> = _aiTutorState.asStateFlow()

    private val _aiTutorContext = MutableStateFlow(AiTutorSessionContext())
    val aiTutorContext: StateFlow<AiTutorSessionContext> = _aiTutorContext.asStateFlow()

    private val _activeQuestionItem = MutableStateFlow<QuestionItem?>(null)

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiSheetOpen = MutableStateFlow(false)
    val isAiSheetOpen: StateFlow<Boolean> = _isAiSheetOpen.asStateFlow()

    private val _auditReport = MutableStateFlow<ScientificAuditReport?>(null)
    val auditReport: StateFlow<ScientificAuditReport?> = _auditReport.asStateFlow()

    private val _searchResults = MutableStateFlow<List<UniversalSearchHit>>(emptyList())
    val searchResults: StateFlow<List<UniversalSearchHit>> = _searchResults.asStateFlow()

    private var aiJob: Job? = null

    fun openForQuestion(question: QuestionItem, isArabic: Boolean) {
        val optsText = question.resolvedOptions().joinToString("\n") { "${it.key}) ${it.en}" }
        val ctx = buildString {
            appendLine("Question ID: ${question.id}")
            appendLine("Subject: ${question.subject.labelEn} | FIP: ${question.fipDomain}")
            appendLine("Stem: ${question.stemEn}")
            appendLine(optsText)
            appendLine("Correct Answer: ${question.correctKey}")
            appendLine("Verified Rationale (EN): ${question.rationaleCorrectEn}")
            appendLine("Verified Rationale (AR): ${question.rationaleCorrectAr}")
            if (question.typoAlert.isNotBlank()) appendLine("Typo Alert: ${question.typoAlert}")
            appendLine("Reference: ${question.referenceCitation}")
        }
        val fallback = if (isArabic) {
            "الإجابة الصحيحة (${question.correctKey}):\n${question.rationaleCorrectAr}\n\nالمرجع: ${question.referenceCitation}"
        } else {
            "Correct Answer (${question.correctKey}):\n${question.rationaleCorrectEn}\n\nReference: ${question.referenceCitation}"
        }
        _activeQuestionItem.value = question
        _aiTutorContext.value = AiTutorSessionContext(
            questionId = question.id,
            titleEn = "${question.id} · ${question.subject.labelEn}",
            titleAr = "${question.id} · ${question.subject.shortAr}",
            contextText = ctx,
            offlineFallbackRationale = fallback
        )
        _chatMessages.value = emptyList()
        _aiTutorState.value = AiTutorUiState.Idle
        _isAiSheetOpen.value = true
    }

    fun openGeneral(isArabic: Boolean) {
        _activeQuestionItem.value = null
        _aiTutorContext.value = AiTutorSessionContext(
            titleEn = "Al-Adham Study Companion (Hybrid Chat)",
            titleAr = "الرفيق الصيدلاني الذكي — الأدهم فارما"
        )
        if (_chatMessages.value.isEmpty()) {
            _chatMessages.value = listOf(
                ChatMessage(
                    id = "welcome_${System.currentTimeMillis()}",
                    isUser = false,
                    text = if (isArabic) {
                        "مرحباً دكتور! يمكنك سؤالي أوفلاين من المراجع والأطلس (أو أونلاين عبر Gemini) عن أي دواء، SAR، فحص مخبري، وصفة، أو قانون صيدلاني."
                    } else {
                        "Welcome Doctor! Ask me offline (atlas synthesis) or online (Gemini) about any drug family, SAR, lab normal value, Rx error, or licensure topic."
                    },
                    modelLabel = if (isArabic) "محرك الأدهم المرجعي" else "Al-Adham Study Engine",
                    isOfflineSynthesis = true
                )
            )
        }
        _aiTutorState.value = AiTutorUiState.Idle
        _isAiSheetOpen.value = true
    }

    fun clearChatHistory() {
        _chatMessages.value = emptyList()
        _aiTutorState.value = AiTutorUiState.Idle
    }

    fun close() {
        aiJob?.cancel()
        _isAiSheetOpen.value = false
    }

    fun askChat(
        userQuestion: String,
        deepMode: Boolean,
        preferOffline: Boolean,
        currentPrefs: UserPrefsState,
        isOnline: Boolean,
        isAdmin: Boolean = false,
        allQuestions: List<QuestionItem>,
        references: List<ReferenceEntryEntity>,
        customDoors: List<CustomDoorEntity>
    ) {
        val trimmed = userQuestion.trim()
        if (trimmed.isBlank()) return

        val ctx = _aiTutorContext.value
        val activeQ = _activeQuestionItem.value
        val piiUser = PatientDataRedactor.inspect(trimmed)
        val piiPayload = PatientDataRedactor.inspectOutboundPayload(
            userPrompt = trimmed,
            questionContextText = ctx.contextText,
            questionItem = activeQ,
            historyTexts = _chatMessages.value.map { it.text }
        )

        if (piiPayload.hasPhi && !preferOffline && isOnline) {
            val cats = piiPayload.matchedCategories.joinToString(", ")
            val msg = if (currentPrefs.isArabic) {
                "تم حظر الإرسال السحابي حفاظاً على الخصوصية ($cats): رُصدت معرّفات شخصية أو مريضية في الاستفسار أو سياق السؤال/المحادثة. أزل المعرّفات أو اعتمد الصيدلي الأوفلاين."
            } else {
                "Cloud send blocked by Privacy Guard ($cats): Potential personal/patient identifiers detected in prompt, history, or context. Anonymize or switch to Offline Pharmacist."
            }
            _aiTutorState.value = AiTutorUiState.Error(
                message = msg,
                offlineFallbackText = "$msg\n\n${piiUser.redactedPreview}"
            )
            return
        }

        val isPro = currentPrefs.isProActive || FeatureFlags.ENABLE_PAID_GEMINI_TIER
        val limit = if (isPro) {
            FeatureFlags.PRO_DAILY_AI_LIMIT
        } else {
            FeatureFlags.FREE_DAILY_AI_LIMIT
        }

        if (!preferOffline && isOnline && currentPrefs.dailyAiCount >= limit) {
            _aiTutorState.value = AiTutorUiState.Error(
                message = if (currentPrefs.isArabic) {
                    "وصلت للحد اليومي عبر الإنترنت ($limit استفسارات). يمكنك تفعيل وضع الصيدلي الأوفلاين المجاني غير المحدود أو الترقية لـ Pro."
                } else {
                    "Online Gemini limit reached ($limit/day). Switch to unlimited Offline Pharmacist Synthesis or activate Pro."
                },
                offlineFallbackText = ctx.offlineFallbackRationale
            )
            return
        }

        val userMsg = ChatMessage(
            id = "u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = if (piiUser.hasPhi) piiUser.redactedPreview else trimmed
        )
        val historySnapshot = _chatMessages.value + userMsg
        _chatMessages.value = historySnapshot

        aiJob?.cancel()
        aiJob = scope.launch {
            val lang = if (currentPrefs.isArabic) "ar" else "en"
            aiTutor.askChatStream(
                ownerUid = currentUserId,
                questionId = ctx.questionId,
                questionItem = activeQ,
                questionContext = ctx.contextText,
                userQuestion = trimmed,
                chatHistory = historySnapshot,
                allQuestions = allQuestions,
                references = references,
                customDoors = customDoors,
                language = lang,
                deepMode = deepMode,
                isOnline = isOnline,
                preferOffline = preferOffline,
                isPro = isPro,
                isAdmin = isAdmin
            ).collect { state ->
                _aiTutorState.value = state
                when (state) {
                    is AiTutorUiState.Success -> {
                        _chatMessages.value = historySnapshot + ChatMessage(
                            id = "a_${UUID.randomUUID().toString().take(8)}",
                            isUser = false,
                            text = state.text,
                            modelLabel = state.modelLabel,
                            fromCache = state.fromCache,
                            isOfflineSynthesis = state.isOfflineSynthesis
                        )
                        if (!state.fromCache && !state.isOfflineSynthesis) {
                            prefsManager.incrementDailyAiCount(currentUserId)
                        }
                    }
                    is AiTutorUiState.Error -> {
                        val fallbackText = state.offlineFallbackText?.takeIf { it.isNotBlank() } ?: state.message
                        _chatMessages.value = historySnapshot + ChatMessage(
                            id = "err_${UUID.randomUUID().toString().take(8)}",
                            isUser = false,
                            text = fallbackText,
                            modelLabel = "Offline Fallback",
                            isOfflineSynthesis = true
                        )
                    }
                    else -> Unit
                }
            }
        }
    }

    suspend fun refreshScientificAudit(
        questions: List<QuestionItem>,
        packs: List<QBankPackEntity>,
        drafts: List<QBankPackDraftEntity>,
        references: List<ReferenceEntryEntity>
    ) {
        val report = withContext(Dispatchers.Default) {
            ScientificAuditAgent.runFullAudit(
                questions = questions,
                packs = packs,
                drafts = drafts,
                references = references
            )
        }
        _auditReport.value = report
    }

    fun runUniversalSearch(
        query: String,
        questions: List<QuestionItem>,
        references: List<ReferenceEntryEntity>,
        customDoors: List<CustomDoorEntity>
    ) {
        _searchResults.value = OfflineSearchEngine.searchAll(
            rawQuery = query,
            questions = questions,
            references = references,
            customDoors = customDoors
        )
    }
}
