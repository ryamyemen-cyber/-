package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.FeatureFlags
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExpiryStockEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.PharmaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.QBankPackEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.AiTutorUiState
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.ErrorReportDoc
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.VoucherDoc
import com.example.domain.BatchValidationReport
import com.example.domain.ContentReviewStatus
import com.example.domain.Fsrs6Engine
import com.example.domain.QBankPackChunk
import com.example.domain.QBankPackEngine
import com.example.domain.QBankPackMetadata
import com.example.domain.QuestionItem
import com.example.domain.SyncConflictResolution
import com.example.domain.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class DiagnosticsSnapshot(
    val questionCount: Int = 0,
    val approvedPackCount: Int = 0,
    val pendingPackCount: Int = 0,
    val fsrsCardCount: Int = 0,
    val aiCacheCount: Int = 0,
    val pendingOutboxCount: Int = 0,
    val isOnline: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncSummary: String = ""
)

data class AiTutorSessionContext(
    val questionId: String = "GENERAL",
    val titleEn: String = "General Pharmacy Study Question",
    val titleAr: String = "سؤال صيدلاني عام",
    val contextText: String = "",
    val offlineFallbackRationale: String? = null
)

class PharmaPathViewModel(
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    private val db: PharmaDatabase,
    private val prefsManager: PreferencesManager,
    private val cloudSync: CloudSyncRepository,
    private val aiTutor: AiTutorRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val dao = db.dao()

    val isAdmin: Boolean = userEmail.equals(FeatureFlags.ADMIN_EMAIL, ignoreCase = true)

    val prefs: StateFlow<UserPrefsState> = prefsManager.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPrefsState()
    )

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = networkMonitor.isCurrentlyOnline()
    )

    val questions: StateFlow<List<QuestionItem>> = dao.observeQuestions()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val qbankPacks: StateFlow<List<QBankPackEntity>> = dao.observeAllPacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fsrsCards: StateFlow<List<FsrsCardEntity>> = dao.observeFsrsCards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val examAttempts: StateFlow<List<ExamAttemptEntity>> = dao.observeExamAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val calcAccuracies: StateFlow<List<CalcAccuracyEntity>> = dao.observeCalcAccuracy()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expiryStock: StateFlow<List<ExpiryStockEntity>> = dao.observeExpiryStock()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val outboxItems: StateFlow<List<SyncOutboxEntity>> = dao.observeOutbox()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _aiTutorState = MutableStateFlow<AiTutorUiState>(AiTutorUiState.Idle)
    val aiTutorState: StateFlow<AiTutorUiState> = _aiTutorState.asStateFlow()

    private val _aiTutorContext = MutableStateFlow(AiTutorSessionContext())
    val aiTutorContext: StateFlow<AiTutorSessionContext> = _aiTutorContext.asStateFlow()

    private val _isAiSheetOpen = MutableStateFlow(false)
    val isAiSheetOpen: StateFlow<Boolean> = _isAiSheetOpen.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Admin & Content Review states
    private val _adminVouchers = MutableStateFlow<List<VoucherDoc>>(emptyList())
    val adminVouchers: StateFlow<List<VoucherDoc>> = _adminVouchers.asStateFlow()

    private val _adminErrorReports = MutableStateFlow<List<ErrorReportDoc>>(emptyList())
    val adminErrorReports: StateFlow<List<ErrorReportDoc>> = _adminErrorReports.asStateFlow()

    private val _lastGeneratedVouchers = MutableStateFlow<List<String>>(emptyList())
    val lastGeneratedVouchers: StateFlow<List<String>> = _lastGeneratedVouchers.asStateFlow()

    private val _lastValidationReport = MutableStateFlow<BatchValidationReport?>(null)
    val lastValidationReport: StateFlow<BatchValidationReport?> = _lastValidationReport.asStateFlow()

    private val _lastSyncSummary = MutableStateFlow("")
    val lastSyncSummary: StateFlow<String> = _lastSyncSummary.asStateFlow()

    private val _diagnostics = MutableStateFlow(DiagnosticsSnapshot())
    val diagnostics: StateFlow<DiagnosticsSnapshot> = _diagnostics.asStateFlow()

    private var aiJob: Job? = null

    init {
        viewModelScope.launch {
            PharmaDatabase.ensureSeeded(db)
            pullCloudOnStart()
            syncCloudQBankPacks(silent = true)
            flushOutboxIfOnline()
            refreshDiagnostics()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    private fun postStatus(ar: String, en: String) {
        _statusBanner.value = if (prefs.value.isArabic) ar else en
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            prefsManager.setArabic(!prefs.value.isArabic)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            prefsManager.setDarkTheme(!prefs.value.darkTheme)
        }
    }

    fun setRole(role: UserRole) {
        viewModelScope.launch {
            prefsManager.setRole(role)
        }
    }

    fun setSelectedTrack(trackCode: String) {
        viewModelScope.launch {
            prefsManager.setSelectedTrack(trackCode)
        }
    }

    fun setTargetExamDate(epochMs: Long) {
        viewModelScope.launch {
            prefsManager.setTargetExamDate(epochMs)
        }
    }

    fun recordPracticeAnswer(questionId: String, isCorrect: Boolean) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = dao.getFsrsCard(questionId)
            val cardState = if (existing != null) {
                Fsrs6Engine.CardState(
                    stability = existing.stability,
                    difficulty = existing.difficulty,
                    reps = existing.reps,
                    lapses = existing.lapses,
                    state = existing.state,
                    lastReviewEpochMs = existing.lastReviewEpochMs,
                    dueEpochMs = existing.dueEpochMs
                )
            } else {
                Fsrs6Engine.CardState()
            }
            val targetDate = prefs.value.targetExamDateEpoch.takeIf { it > now }
            val rating = if (isCorrect) Fsrs6Engine.Rating.GOOD else Fsrs6Engine.Rating.AGAIN
            val scheduled = Fsrs6Engine.schedule(cardState, rating, now, targetDate)

            dao.upsertFsrsCard(
                FsrsCardEntity(
                    questionId = questionId,
                    stability = scheduled.nextState.stability,
                    difficulty = scheduled.nextState.difficulty,
                    reps = scheduled.nextState.reps,
                    lapses = scheduled.nextState.lapses,
                    state = scheduled.nextState.state,
                    lastReviewEpochMs = scheduled.nextState.lastReviewEpochMs,
                    dueEpochMs = scheduled.nextState.dueEpochMs,
                    isMistake = !isCorrect,
                    isBookmarked = existing?.isBookmarked ?: false,
                    lastCorrect = isCorrect,
                    totalAttempts = (existing?.totalAttempts ?: 0) + 1,
                    correctAttempts = (existing?.correctAttempts ?: 0) + if (isCorrect) 1 else 0
                )
            )
        }
    }

    fun rateFsrsCard(questionId: String, rating: Fsrs6Engine.Rating) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = dao.getFsrsCard(questionId)
            val cardState = if (existing != null) {
                Fsrs6Engine.CardState(
                    stability = existing.stability,
                    difficulty = existing.difficulty,
                    reps = existing.reps,
                    lapses = existing.lapses,
                    state = existing.state,
                    lastReviewEpochMs = existing.lastReviewEpochMs,
                    dueEpochMs = existing.dueEpochMs
                )
            } else {
                Fsrs6Engine.CardState()
            }
            val targetDate = prefs.value.targetExamDateEpoch.takeIf { it > now }
            val scheduled = Fsrs6Engine.schedule(cardState, rating, now, targetDate)
            val passed = rating != Fsrs6Engine.Rating.AGAIN
            dao.upsertFsrsCard(
                FsrsCardEntity(
                    questionId = questionId,
                    stability = scheduled.nextState.stability,
                    difficulty = scheduled.nextState.difficulty,
                    reps = scheduled.nextState.reps,
                    lapses = scheduled.nextState.lapses,
                    state = scheduled.nextState.state,
                    lastReviewEpochMs = scheduled.nextState.lastReviewEpochMs,
                    dueEpochMs = scheduled.nextState.dueEpochMs,
                    isMistake = !passed,
                    isBookmarked = existing?.isBookmarked ?: false,
                    lastCorrect = passed,
                    totalAttempts = (existing?.totalAttempts ?: 0) + 1,
                    correctAttempts = (existing?.correctAttempts ?: 0) + if (passed) 1 else 0
                )
            )
        }
    }

    fun toggleBookmark(questionId: String) {
        viewModelScope.launch {
            val existing = dao.getFsrsCard(questionId)
            if (existing != null) {
                dao.upsertFsrsCard(existing.copy(isBookmarked = !existing.isBookmarked))
            } else {
                dao.upsertFsrsCard(
                    FsrsCardEntity(
                        questionId = questionId,
                        isBookmarked = true
                    )
                )
            }
        }
    }

    fun saveExamAttempt(
        trackCode: String,
        score: Int,
        total: Int,
        durationSeconds: Int,
        answersByQuestionId: Map<String, Boolean>,
        summaryNote: String
    ) {
        viewModelScope.launch {
            dao.insertExamAttempt(
                ExamAttemptEntity(
                    trackCode = trackCode,
                    score = score,
                    total = total,
                    durationSeconds = durationSeconds,
                    summaryNote = summaryNote
                )
            )
            answersByQuestionId.forEach { (qId, correct) ->
                val now = System.currentTimeMillis()
                val existing = dao.getFsrsCard(qId)
                val baseState = existing?.let {
                    Fsrs6Engine.CardState(it.stability, it.difficulty, it.reps, it.lapses, it.state, it.lastReviewEpochMs, it.dueEpochMs)
                } ?: Fsrs6Engine.CardState()
                val rating = if (correct) Fsrs6Engine.Rating.GOOD else Fsrs6Engine.Rating.AGAIN
                val targetDate = prefs.value.targetExamDateEpoch.takeIf { it > now }
                val res = Fsrs6Engine.schedule(baseState, rating, now, targetDate)
                dao.upsertFsrsCard(
                    FsrsCardEntity(
                        questionId = qId,
                        stability = res.nextState.stability,
                        difficulty = res.nextState.difficulty,
                        reps = res.nextState.reps,
                        lapses = res.nextState.lapses,
                        state = res.nextState.state,
                        lastReviewEpochMs = res.nextState.lastReviewEpochMs,
                        dueEpochMs = res.nextState.dueEpochMs,
                        isMistake = !correct,
                        isBookmarked = existing?.isBookmarked ?: false,
                        lastCorrect = correct,
                        totalAttempts = (existing?.totalAttempts ?: 0) + 1,
                        correctAttempts = (existing?.correctAttempts ?: 0) + if (correct) 1 else 0
                    )
                )
            }
            if (isOnline.value) {
                syncNow(silent = true)
            }
        }
    }

    fun recordCalcAttempt(topicId: String, isCorrect: Boolean) {
        viewModelScope.launch {
            val current = dao.getCalcAccuracy(topicId)
            dao.upsertCalcAccuracy(
                CalcAccuracyEntity(
                    topicId = topicId,
                    attempts = (current?.attempts ?: 0) + 1,
                    correctCount = (current?.correctCount ?: 0) + if (isCorrect) 1 else 0
                )
            )
        }
    }

    fun addExpiryBatch(drugName: String, batchNumber: String, quantity: Int, expiryEpochMs: Long, notes: String) {
        viewModelScope.launch {
            dao.insertExpiryStock(
                ExpiryStockEntity(
                    drugName = drugName.trim(),
                    batchNumber = batchNumber.trim().ifBlank { "BATCH-01" },
                    quantity = quantity.coerceAtLeast(1),
                    expiryEpochMs = expiryEpochMs,
                    notes = notes.trim()
                )
            )
            postStatus("تمت إضافة التشغيلة إلى سجل الصلاحية (FEFO)", "Batch added to offline FEFO Expiry Tracker")
        }
    }

    fun deleteExpiryBatch(id: Long) {
        viewModelScope.launch {
            dao.deleteExpiryStock(id)
        }
    }

    // --- AI Study Companion (Online Gemini only; offline serves cached/static rationale) ---
    fun openAiTutorForQuestion(question: QuestionItem) {
        val ctx = buildString {
            appendLine("Question ID: ${question.id}")
            appendLine("Subject: ${question.subject.labelEn} | FIP: ${question.fipDomain}")
            appendLine("Stem: ${question.stemEn}")
            appendLine("A) ${question.optionA}")
            appendLine("B) ${question.optionB}")
            appendLine("C) ${question.optionC}")
            appendLine("D) ${question.optionD}")
            appendLine("Correct Answer: ${question.correctKey}")
            appendLine("Verified Rationale (EN): ${question.rationaleCorrectEn}")
            appendLine("Verified Rationale (AR): ${question.rationaleCorrectAr}")
            appendLine("Reference: ${question.referenceCitation}")
        }
        val fallback = if (prefs.value.isArabic) {
            "الإجابة الصحيحة (${question.correctKey}):\n${question.rationaleCorrectAr}\n\nالمرجع: ${question.referenceCitation}"
        } else {
            "Correct Answer (${question.correctKey}):\n${question.rationaleCorrectEn}\n\nReference: ${question.referenceCitation}"
        }
        _aiTutorContext.value = AiTutorSessionContext(
            questionId = question.id,
            titleEn = "${question.id} · ${question.subject.labelEn}",
            titleAr = "${question.id} · ${question.subject.labelAr}",
            contextText = ctx,
            offlineFallbackRationale = fallback
        )
        _aiTutorState.value = AiTutorUiState.Idle
        _isAiSheetOpen.value = true
    }

    fun openGeneralAiTutor() {
        _aiTutorContext.value = AiTutorSessionContext()
        _aiTutorState.value = AiTutorUiState.Idle
        _isAiSheetOpen.value = true
    }

    fun closeAiTutor() {
        aiJob?.cancel()
        _isAiSheetOpen.value = false
    }

    fun askAiTutor(userQuestion: String, deepMode: Boolean) {
        val trimmed = userQuestion.trim()
        if (trimmed.isBlank()) return
        val currentPrefs = prefs.value
        val limit = if (currentPrefs.isProActive || FeatureFlags.ENABLE_PAID_GEMINI_TIER) {
            FeatureFlags.PRO_DAILY_AI_LIMIT
        } else {
            FeatureFlags.FREE_DAILY_AI_LIMIT
        }
        if (currentPrefs.dailyAiCount >= limit) {
            _aiTutorState.value = AiTutorUiState.Error(
                message = if (currentPrefs.isArabic) {
                    "وصلت للحد اليومي ($limit استفسارات). يمكنك تفعيل باقة Pro لرفع الحد إلى 50 استفساراً يومياً، أو مراجعة الشرح المرجعي المحفوظ أوفلاين."
                } else {
                    "Daily AI Tutor limit reached ($limit/day). Activate Pro for 50 queries/day, or review the offline verified rationale."
                },
                offlineFallbackText = _aiTutorContext.value.offlineFallbackRationale
            )
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            val ctx = _aiTutorContext.value
            val lang = if (currentPrefs.isArabic) "ar" else "en"
            aiTutor.askTutorStream(
                questionId = ctx.questionId,
                questionContext = ctx.contextText,
                userQuestion = trimmed,
                language = lang,
                deepMode = deepMode,
                isOnline = isOnline.value,
                localFallbackRationale = ctx.offlineFallbackRationale
            ).collect { state ->
                _aiTutorState.value = state
                if (state is AiTutorUiState.Success && !state.fromCache) {
                    prefsManager.incrementDailyAiCount()
                }
            }
        }
    }

    // --- Idempotent Error Reporting & Offline Sync Outbox ---
    fun submitErrorReport(questionId: String, reportType: String, details: String) {
        viewModelScope.launch {
            val clean = details.trim()
            if (clean.length < 3) {
                postStatus("يرجى كتابة وصف مختصر (3 أحرف على الأقل)", "Please enter a brief description (at least 3 chars)")
                return@launch
            }
            val mutationId = UUID.randomUUID().toString().replace("-", "").take(20)
            val existingSame = dao.findOutboxByMutationId(mutationId)
            val localId = existingSame?.id ?: dao.insertOutboxItem(
                SyncOutboxEntity(
                    reportType = reportType,
                    questionId = questionId,
                    details = clean,
                    synced = false,
                    clientMutationId = mutationId
                )
            )
            val existingReportsForQ = outboxItems.value.count { it.questionId == questionId && it.reportType == "SCIENTIFIC_ERROR" }
            if (reportType == "SCIENTIFIC_ERROR" && existingReportsForQ >= 1 && questionId != "GENERAL") {
                dao.updateQuestionStatus(questionId, ContentReviewStatus.QUARANTINED)
            }

            if (isOnline.value) {
                val res = cloudSync.submitErrorReport(questionId, reportType, clean, mutationId)
                if (res.isSuccess) {
                    dao.markOutboxSynced(localId)
                    postStatus("تم إرسال البلاغ بنجاح للمراجعة العلمية. شكراً لمساهمتك!", "Report submitted for scientific review. Thank you!")
                } else {
                    dao.recordOutboxFailure(localId, res.exceptionOrNull()?.localizedMessage.orEmpty().take(200))
                    postStatus("تم حفظ البلاغ محلياً وسيتم إرساله تلقائياً عند توفر الاتصال.", "Report saved offline and queued for sync.")
                }
            } else {
                postStatus("تم حفظ البلاغ أوفلاين وسيُرفع تلقائياً عند الاتصال بالإنترنت.", "Saved offline — will auto-sync when online.")
            }
            refreshDiagnostics()
        }
    }

    private suspend fun flushOutboxIfOnline() {
        if (!isOnline.value) return
        val unsynced = dao.getUnsyncedOutbox()
        for (item in unsynced) {
            val mutId = item.clientMutationId.ifBlank { "legacy_${item.id}" }
            val res = cloudSync.submitErrorReport(item.questionId, item.reportType, item.details, mutId)
            if (res.isSuccess) {
                dao.markOutboxSynced(item.id)
            } else {
                dao.recordOutboxFailure(item.id, res.exceptionOrNull()?.localizedMessage.orEmpty().take(200))
            }
        }
    }

    // --- Conflict-Safe Progress Pull & Cloud QBank Pack Sync ---
    private suspend fun pullCloudOnStart() {
        if (!isOnline.value) return
        val res = cloudSync.pullUserProgress()
        val doc = res.getOrNull() ?: return
        // Pro entitlement is server-authoritative via atomic voucher redemption
        if (doc.proPlan != "FREE") {
            prefsManager.setProEntitlement(doc.proPlan, doc.proExpiresAtEpoch)
        }

        val localCards = dao.observeFsrsCards().first()
        val localAnswered = localCards.sumOf { it.totalAttempts }.toLong()
        val localLastReview = localCards.maxOfOrNull { it.lastReviewEpochMs } ?: prefs.value.lastSyncEpochMs
        val cloudUpdated = doc.updatedAt?.toDate()?.time ?: 0L

        val resolution = QBankPackEngine.resolveProgressConflict(
            localUpdatedEpochMs = localLastReview,
            cloudUpdatedEpochMs = cloudUpdated,
            localAnsweredCount = localAnswered,
            cloudAnsweredCount = doc.answeredCount
        )

        if (resolution == SyncConflictResolution.APPLY_CLOUD) {
            if (doc.selectedTrack.isNotBlank()) {
                prefsManager.setSelectedTrack(doc.selectedTrack)
            }
            if (doc.targetExamDateEpoch > 0L) {
                prefsManager.setTargetExamDate(doc.targetExamDateEpoch)
            }
            if (doc.streakDays > prefs.value.streakDays) {
                prefsManager.setStreakDays(doc.streakDays.toInt())
            }
        }
    }

    /**
     * Pulls APPROVED cloud QBank packs with SHA-256 verification and atomic Room upgrades.
     * Spark Tier optimized: fetches pack metadata list once, downloads chunks ONLY for new/updated versions.
     */
    fun syncCloudQBankPacks(silent: Boolean = false) {
        viewModelScope.launch {
            if (!isOnline.value) {
                if (!silent) {
                    postStatus("لا يوجد اتصال بالإنترنت لمزامنة حزم الأسئلة.", "Offline: cannot check for cloud QBank packs.")
                }
                return@launch
            }
            val packsRes = cloudSync.fetchApprovedCloudPacks()
            val (cloudPacks, listReads) = packsRes.getOrElse { err ->
                if (!silent) {
                    postStatus("تعذر جلب حزم الأسئلة: ${err.localizedMessage}", "Failed to fetch cloud packs: ${err.localizedMessage}")
                }
                return@launch
            }

            var totalReads = listReads
            var updatedCount = 0
            var failedCount = 0

            for (doc in cloudPacks) {
                val localPack = dao.getPackById(doc.packId)
                val decision = QBankPackEngine.resolvePackUpgrade(
                    localVersion = localPack?.packVersion,
                    localSha256 = localPack?.contentSha256,
                    cloudVersion = doc.packVersion.toInt(),
                    cloudSha256 = doc.contentSha256
                )
                if (decision != SyncConflictResolution.APPLY_CLOUD) continue

                val chunksRes = cloudSync.fetchPackChunks(doc.packId)
                val (chunkDocs, chunkReads) = chunksRes.getOrElse {
                    failedCount++
                    continue
                }
                totalReads += chunkReads

                val metadata = QBankPackMetadata(
                    packId = doc.packId,
                    titleEn = doc.titleEn,
                    titleAr = doc.titleAr,
                    country = doc.country,
                    examTrack = doc.examTrack,
                    specialty = doc.specialty,
                    topic = doc.topic,
                    packVersion = doc.packVersion.toInt(),
                    schemaVersion = doc.schemaVersion.toInt(),
                    language = doc.language,
                    questionCount = doc.questionCount.toInt(),
                    chunkCount = doc.chunkCount.toInt(),
                    status = doc.status,
                    sourceLicenseSummary = doc.sourceLicenseSummary,
                    contentSha256 = doc.contentSha256,
                    reviewedBy = doc.reviewedBy,
                    reviewedAtEpochMs = doc.reviewedAt?.toDate()?.time ?: 0L,
                    reviewNotes = doc.reviewNotes,
                    updatedAtEpochMs = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                )
                val chunks = chunkDocs
                    .filter { it.packVersion.toInt() == metadata.packVersion }
                    .map {
                        QBankPackChunk(
                            chunkIndex = it.chunkIndex.toInt(),
                            packId = it.packId,
                            packVersion = it.packVersion.toInt(),
                            schemaVersion = it.schemaVersion.toInt(),
                            questionCount = it.questionCount.toInt(),
                            chunkSha256 = it.chunkSha256,
                            questionsJson = it.questionsJson
                        )
                    }

                val verified = QBankPackEngine.verifyAndReassembleChunks(metadata, chunks)
                verified.onSuccess { approvedItems ->
                    val packEntity = QBankPackEntity(
                        packId = metadata.packId,
                        titleEn = metadata.titleEn,
                        titleAr = metadata.titleAr,
                        country = metadata.country,
                        examTrack = metadata.examTrack,
                        specialty = metadata.specialty,
                        topic = metadata.topic,
                        packVersion = metadata.packVersion,
                        schemaVersion = metadata.schemaVersion,
                        language = metadata.language,
                        questionCount = approvedItems.size,
                        chunkCount = metadata.chunkCount,
                        status = ContentReviewStatus.APPROVED,
                        sourceLicenseSummary = metadata.sourceLicenseSummary,
                        contentSha256 = metadata.contentSha256,
                        reviewedBy = metadata.reviewedBy,
                        reviewedAtEpochMs = metadata.reviewedAtEpochMs,
                        reviewNotes = metadata.reviewNotes,
                        lastSyncedEpochMs = System.currentTimeMillis(),
                        stagedQuestionsJson = ""
                    )
                    val entities = approvedItems.map { q ->
                        QuestionEntity.fromDomain(
                            q = q.copy(verificationStatus = ContentReviewStatus.APPROVED),
                            packId = metadata.packId,
                            packVersion = metadata.packVersion,
                            reviewedBy = metadata.reviewedBy,
                            reviewNotes = metadata.reviewNotes
                        )
                    }
                    // Atomic upgrade: previous version untouched unless verification succeeded
                    dao.commitVerifiedPackAtomic(packEntity, entities)
                    updatedCount++
                }.onFailure {
                    failedCount++
                }
            }

            _lastSyncSummary.value = "Packs checked: ${cloudPacks.size} | Updated: $updatedCount | Failed: $failedCount | Firestore Reads: $totalReads"
            refreshDiagnostics()
            if (!silent) {
                if (failedCount > 0) {
                    postStatus(
                        "تم تحديث $updatedCount حزمة وفشل تحقق SHA-256 في $failedCount حزمة (تم الإبقاء على النسخة السابقة سليمة).",
                        "Updated $updatedCount pack(s); $failedCount failed integrity check (previous version kept)."
                    )
                } else {
                    postStatus(
                        "تمت مزامنة حزم الأسئلة بنجاح (حزم محدثة: $updatedCount · قراءات: $totalReads).",
                        "Cloud QBank sync complete (Updated: $updatedCount · Reads: $totalReads)."
                    )
                }
            }
        }
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            if (!isOnline.value) {
                if (!silent) {
                    postStatus("لا يوجد اتصال بالإنترنت. جميع بياناتك محفوظة بأمان محلياً.", "You are offline. All progress is safely stored locally.")
                }
                return@launch
            }
            _isSyncing.value = true
            try {
                flushOutboxIfOnline()
                syncCloudQBankPacks(silent = true)
                val cards = dao.observeFsrsCards().first()
                val now = System.currentTimeMillis()
                val answered = cards.sumOf { it.totalAttempts }.toLong()
                val correct = cards.sumOf { it.correctAttempts }.toLong()
                val due = cards.count { it.dueEpochMs in 1L..now || it.isMistake }.toLong()
                val mistakes = cards.filter { it.isMistake }.map { it.questionId }
                val bookmarks = cards.filter { it.isBookmarked }.map { it.questionId }
                val p = prefs.value

                val pushRes = cloudSync.pushUserProgress(
                    displayName = userDisplayName,
                    role = p.role.code,
                    selectedTrack = p.selectedTrack,
                    preferredLang = if (p.isArabic) "ar" else "en",
                    targetExamDateEpoch = p.targetExamDateEpoch,
                    answeredCount = answered,
                    correctCount = correct,
                    fsrsDueCount = due,
                    streakDays = p.streakDays.toLong(),
                    mistakeIds = mistakes,
                    bookmarkedIds = bookmarks
                )
                if (pushRes.isSuccess) {
                    prefsManager.setLastSync(System.currentTimeMillis())
                    if (!silent) {
                        postStatus("تمت المزامنة السحابية بنجاح (مستند تقدم واحد + حزم الأسئلة المعتمدة)", "Cloud sync completed (1 progress doc + approved QBank packs)")
                    }
                } else if (!silent) {
                    postStatus("تعذرت المزامنة: ${pushRes.exceptionOrNull()?.localizedMessage}", "Sync failed: ${pushRes.exceptionOrNull()?.localizedMessage}")
                }
            } finally {
                _isSyncing.value = false
                refreshDiagnostics()
            }
        }
    }

    fun redeemVoucher(code: String) {
        viewModelScope.launch {
            if (!isOnline.value) {
                postStatus("تفعيل كود الاشتراك يتطلب اتصالاً مؤقتاً بالإنترنت.", "Internet connection is required to redeem an activation code.")
                return@launch
            }
            val res = cloudSync.redeemVoucherAtomic(code)
            res.onSuccess { (plan, expiresAt) ->
                prefsManager.setProEntitlement(plan, expiresAt)
                postStatus("تم تفعيل اشتراك Pro بنجاح ($plan)! يعمل أوفلاين أيضاً.", "Pro activated successfully ($plan)! Works offline too.")
            }.onFailure { err ->
                postStatus("تعذر تفعيل الكود: ${err.localizedMessage}", "Redemption failed: ${err.localizedMessage}")
            }
        }
    }

    // --- Admin Panel Actions + Mandatory Human Clinical Review Workflow ---
    fun loadAdminData() {
        if (!isAdmin) return
        viewModelScope.launch {
            refreshDiagnostics()
            if (!isOnline.value) return@launch
            cloudSync.fetchAdminVouchers().onSuccess { _adminVouchers.value = it }
            cloudSync.fetchAdminErrorReports().onSuccess { _adminErrorReports.value = it }
        }
    }

    fun generateVoucherBatch(count: Int, planType: String, durationDays: Long, ambassadorCode: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = cloudSync.generateVoucherBatch(count, planType, durationDays, ambassadorCode)
            res.onSuccess { codes ->
                _lastGeneratedVouchers.value = codes
                postStatus("تم توليد ${codes.size} كود تفعيل بنجاح!", "Generated ${codes.size} single-use voucher codes!")
                loadAdminData()
            }.onFailure { err ->
                postStatus("خطأ في توليد الأكواد: ${err.localizedMessage}", "Error generating vouchers: ${err.localizedMessage}")
            }
        }
    }

    fun updateAdminReportStatus(report: ErrorReportDoc, newStatus: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val res = cloudSync.updateErrorReportStatus(report.id, newStatus)
            res.onSuccess {
                if (newStatus == "QUARANTINED" && report.questionId != "GENERAL") {
                    dao.updateQuestionStatus(report.questionId, ContentReviewStatus.QUARANTINED)
                } else if (newStatus == "RESOLVED" && report.questionId != "GENERAL") {
                    dao.updateQuestionStatus(report.questionId, ContentReviewStatus.APPROVED)
                }
                postStatus("تم تحديث حالة البلاغ إلى $newStatus", "Report updated to $newStatus")
                loadAdminData()
            }.onFailure { err ->
                postStatus("فشل تحديث البلاغ: ${err.localizedMessage}", "Failed to update report: ${err.localizedMessage}")
            }
        }
    }

    /**
     * Step 1 of Human Clinical Review Workflow:
     * Strictly validates JSON, checks duplicate IDs against existing DB, displays full error report,
     * and stages valid batches ONLY as PENDING_HUMAN_REVIEW (NEVER auto-approved for learners).
     */
    fun stageJsonBatchForHumanReview(
        rawPackId: String,
        titleAr: String,
        titleEn: String,
        country: String,
        examTrack: String,
        specialty: String,
        topic: String,
        sourceLicense: String,
        rawJson: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            val cleanPackId = rawPackId.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
            if (cleanPackId.length < 3 || cleanPackId.length > 64) {
                postStatus("معرّف الحزمة يجب أن يكون بين 3 و64 حرفاً بالإنجليزية.", "Pack ID must be 3–64 alphanumeric/underscore characters.")
                return@launch
            }
            val existingIds = dao.getAllQuestionIds().toSet()
            val report = PharmaDatabase.validateJsonBatchForHumanReview(rawJson, existingIds)
            _lastValidationReport.value = report

            if (!report.isValid) {
                postStatus(
                    "فشل التحقق: ${report.errors.size} خطأ، ${report.duplicateIds.size} مكرر. راجع تقرير الأخطاء أدناه.",
                    "Validation failed: ${report.errors.size} error(s), ${report.duplicateIds.size} duplicate(s). Check report below."
                )
                return@launch
            }

            val existingPack = dao.getPackById(cleanPackId)
            val nextVersion = (existingPack?.packVersion ?: 0) + 1
            val canonicalJson = QBankPackEngine.serializeQuestionsCanonical(report.validQuestions)
            val chunks = QBankPackEngine.splitIntoChunks(cleanPackId, nextVersion, report.validQuestions)

            dao.upsertPack(
                QBankPackEntity(
                    packId = cleanPackId,
                    titleEn = titleEn.trim().ifBlank { cleanPackId }.take(140),
                    titleAr = titleAr.trim().ifBlank { titleEn.trim().ifBlank { cleanPackId } }.take(140),
                    country = country.trim().ifBlank { "YEMEN" }.take(40),
                    examTrack = examTrack.trim().ifBlank { "YEMEN_SANAA" }.take(40),
                    specialty = specialty.trim().ifBlank { "Pharmacology" }.take(80),
                    topic = topic.trim().ifBlank { "Clinical Review Batch" }.take(100),
                    packVersion = nextVersion,
                    schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                    language = "bilingual",
                    questionCount = report.validQuestions.size,
                    chunkCount = chunks.size,
                    status = ContentReviewStatus.PENDING_HUMAN_REVIEW,
                    sourceLicenseSummary = sourceLicense.trim().ifBlank { "OpenFDA / WHO EML / Original Clinical Authoring" }.take(500),
                    contentSha256 = report.contentSha256,
                    reviewedBy = "",
                    reviewedAtEpochMs = 0L,
                    reviewNotes = "",
                    lastSyncedEpochMs = System.currentTimeMillis(),
                    stagedQuestionsJson = canonicalJson
                )
            )
            refreshDiagnostics()
            postStatus(
                "تم تجهيز ${report.validQuestions.size} سؤالاً بحالة PENDING_HUMAN_REVIEW (لا تظهر للطلاب حتى اعتمادك البشري).",
                "Staged ${report.validQuestions.size} questions as PENDING_HUMAN_REVIEW (hidden from learners until human approval)."
            )
        }
    }

    /**
     * Step 2 of Human Clinical Review Workflow:
     * Requires verified Admin + mandatory reviewNotes (>= 5 chars) + online connection so
     * firestore.rules server-side enforces reviewedBy == request.auth.uid & reviewedAt <= request.time.
     */
    fun approveAndPublishPack(packId: String, reviewNotes: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val cleanNotes = reviewNotes.trim()
            if (cleanNotes.length < 5) {
                postStatus("ملاحظات المراجعة البشرية إلزامية (5 أحرف على الأقل).", "Human review notes (>= 5 chars) are mandatory before approval.")
                return@launch
            }
            if (!isOnline.value) {
                postStatus("اعتماد ونشر الحزمة للسحابة يتطلب اتصالاً بالإنترنت للتحقق من الصلاحيات عبر Firestore Rules.", "Internet connection required to publish approved pack under Firestore Rules.")
                return@launch
            }
            val pack = dao.getPackById(packId)
            if (pack == null || pack.stagedQuestionsJson.isBlank()) {
                postStatus("لم يتم العثور على حزمة مجهزة للاعتماد.", "Staged pack payload not found.")
                return@launch
            }

            val parsed = QBankPackEngine.parseAndValidateBatch(pack.stagedQuestionsJson)
            if (!parsed.isValid) {
                postStatus("تعذر التحقق من الحزمة قبل النشر: ${parsed.errors.firstOrNull()}", "Pre-publish validation failed.")
                return@launch
            }

            val chunks = QBankPackEngine.splitIntoChunks(pack.packId, pack.packVersion, parsed.validQuestions)
            val now = System.currentTimeMillis()
            val metadata = QBankPackMetadata(
                packId = pack.packId,
                titleEn = pack.titleEn,
                titleAr = pack.titleAr,
                country = pack.country,
                examTrack = pack.examTrack,
                specialty = pack.specialty,
                topic = pack.topic,
                packVersion = pack.packVersion,
                schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                language = pack.language,
                questionCount = parsed.validQuestions.size,
                chunkCount = chunks.size,
                status = ContentReviewStatus.APPROVED,
                sourceLicenseSummary = pack.sourceLicenseSummary,
                contentSha256 = parsed.contentSha256,
                reviewedBy = currentUserId,
                reviewedAtEpochMs = now,
                reviewNotes = cleanNotes,
                updatedAtEpochMs = now
            )

            val pubRes = cloudSync.publishApprovedPackToCloud(metadata, chunks)
            pubRes.onSuccess { writesUsed ->
                val approvedPack = pack.copy(
                    status = ContentReviewStatus.APPROVED,
                    questionCount = parsed.validQuestions.size,
                    chunkCount = chunks.size,
                    contentSha256 = parsed.contentSha256,
                    reviewedBy = currentUserId,
                    reviewedAtEpochMs = now,
                    reviewNotes = cleanNotes,
                    lastSyncedEpochMs = now,
                    stagedQuestionsJson = ""
                )
                val approvedEntities = parsed.validQuestions.map { q ->
                    QuestionEntity.fromDomain(
                        q = q.copy(verificationStatus = ContentReviewStatus.APPROVED),
                        packId = pack.packId,
                        packVersion = pack.packVersion,
                        reviewedBy = currentUserId,
                        reviewNotes = cleanNotes
                    )
                }
                dao.commitVerifiedPackAtomic(approvedPack, approvedEntities)
                _lastSyncSummary.value = "Published ${pack.packId} v${pack.packVersion} (${chunks.size} chunk(s), $writesUsed Firestore writes)"
                refreshDiagnostics()
                postStatus(
                    "تم الاعتماد البشري ونشر الحزمة (${parsed.validQuestions.size} سؤالاً · $writesUsed عمليات كتابة Firestore)!",
                    "Approved & published pack (${parsed.validQuestions.size} Qs · $writesUsed Firestore writes)!"
                )
            }.onFailure { err ->
                postStatus("فشل النشر السحابي: ${err.localizedMessage}", "Cloud publish failed: ${err.localizedMessage}")
            }
        }
    }

    fun rejectOrQuarantinePack(packId: String, newStatus: String, reviewNotes: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val cleanNotes = reviewNotes.trim().ifBlank { "Status updated to $newStatus by clinical admin" }
            if (cleanNotes.length < 5) {
                postStatus("يرجى إدخال سبب الرفض أو العزل (5 أحرف على الأقل).", "Please enter rejection/quarantine reason (>= 5 chars).")
                return@launch
            }
            if (isOnline.value) {
                val res = cloudSync.updateCloudPackStatus(packId, newStatus, cleanNotes)
                if (res.isFailure) {
                    postStatus("تعذر تحديث حالة الحزمة في السحابة: ${res.exceptionOrNull()?.localizedMessage}", "Cloud status update failed.")
                    return@launch
                }
            }
            dao.updatePackReviewState(packId, newStatus, currentUserId, System.currentTimeMillis(), cleanNotes)
            if (packId != "starter_core_v1") {
                dao.deleteQuestionsByPackId(packId)
            }
            refreshDiagnostics()
            postStatus("تم تحديث حالة الحزمة إلى $newStatus وإخفاؤها عن المتعلمين.", "Pack marked $newStatus and hidden from learners.")
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val packs = dao.observeAllPacks().first()
            _diagnostics.value = DiagnosticsSnapshot(
                questionCount = dao.getQuestionCount(),
                approvedPackCount = packs.count { it.status == ContentReviewStatus.APPROVED },
                pendingPackCount = packs.count { it.status == ContentReviewStatus.PENDING_HUMAN_REVIEW },
                fsrsCardCount = dao.observeFsrsCards().first().size,
                aiCacheCount = dao.getAiCacheCount(),
                pendingOutboxCount = dao.getUnsyncedOutbox().size,
                isOnline = isOnline.value,
                lastSyncEpochMs = prefs.value.lastSyncEpochMs,
                lastSyncSummary = _lastSyncSummary.value
            )
        }
    }
}
