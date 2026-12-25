package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.FeatureFlags
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.CustomDoorEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExpiryStockEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.PharmaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.ReferenceEntryEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.AiTutorUiState
import com.example.data.remote.ChatMessage
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.ErrorReportDoc
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.VoucherDoc
import com.example.domain.AcademicSubject
import com.example.domain.BatchValidationReport
import com.example.domain.ContentReviewStatus
import com.example.domain.Fsrs6Engine
import com.example.domain.QBankPackEngine
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditReport
import com.example.domain.StudySyncCodec
import com.example.domain.SyncConflictResolution
import com.example.domain.UniversalSearchHit
import com.example.domain.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class DiagnosticsSnapshot(
    val questionCount: Int = 0,
    val approvedPackCount: Int = 0,
    val pendingDraftCount: Int = 0,
    val fsrsCardCount: Int = 0,
    val aiCacheCount: Int = 0,
    val pendingOutboxCount: Int = 0,
    val referenceCount: Int = 0,
    val customDoorCount: Int = 0,
    val isOnline: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncSummary: String = ""
)

data class AiTutorSessionContext(
    val questionId: String = "GENERAL",
    val titleEn: String = "Al-Adham Study Companion",
    val titleAr: String = "الرفيق الصيدلاني الذكي",
    val contextText: String = "",
    val offlineFallbackRationale: String? = null
)

class PharmaPathViewModel(
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    private val appContext: Context,
    private val db: PharmaDatabase,
    private val prefsManager: PreferencesManager,
    private val cloudSync: CloudSyncRepository,
    aiTutor: AiTutorRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val dao = db.dao()
    private val qbankSync = QBankSyncCoordinator(dao, cloudSync, currentUserId)
    private val chatAndAudit = HybridChatAndAuditCoordinator(aiTutor, prefsManager, currentUserId, viewModelScope)

    private val _isCloudAdmin = MutableStateFlow(FeatureFlags.isBootstrapAdminEmail(userEmail))
    val isAdminState: StateFlow<Boolean> = _isCloudAdmin.asStateFlow()
    val isAdmin: Boolean
        get() = _isCloudAdmin.value || FeatureFlags.isBootstrapAdminEmail(userEmail)

    val prefs: StateFlow<UserPrefsState> = prefsManager.prefsFlowForUser(currentUserId).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPrefsState()
    )
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), networkMonitor.isCurrentlyOnline()
    )
    val questions: StateFlow<List<QuestionItem>> = dao.observeQuestions(currentUserId)
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val qbankPacks: StateFlow<List<QBankPackEntity>> = dao.observeAllPacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val packDrafts: StateFlow<List<QBankPackDraftEntity>> = dao.observeAllDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val customDoors: StateFlow<List<CustomDoorEntity>> = dao.observeCustomDoors(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val references: StateFlow<List<ReferenceEntryEntity>> = dao.observeReferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val fsrsCards: StateFlow<List<FsrsCardEntity>> = dao.observeFsrsCards(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val examAttempts: StateFlow<List<ExamAttemptEntity>> = dao.observeExamAttempts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val calcAccuracies: StateFlow<List<CalcAccuracyEntity>> = dao.observeCalcAccuracy(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val expiryStock: StateFlow<List<ExpiryStockEntity>> = dao.observeExpiryStock(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Active FSRS cards intersected with currently APPROVED questions for clean KPIs
    val activeFsrsCards: StateFlow<List<FsrsCardEntity>> = combine(questions, fsrsCards) { qs, cards ->
        val activeIds = qs.mapTo(HashSet(qs.size)) { it.id }
        cards.filter { it.questionId in activeIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aiTutorState: StateFlow<AiTutorUiState> = chatAndAudit.aiTutorState
    val aiTutorContext: StateFlow<AiTutorSessionContext> = chatAndAudit.aiTutorContext
    val chatMessages: StateFlow<List<ChatMessage>> = chatAndAudit.chatMessages
    val isAiSheetOpen: StateFlow<Boolean> = chatAndAudit.isAiSheetOpen
    val auditReport: StateFlow<ScientificAuditReport?> = chatAndAudit.auditReport
    val searchResults: StateFlow<List<UniversalSearchHit>> = chatAndAudit.searchResults
    val lastValidationReport: StateFlow<BatchValidationReport?> = qbankSync.lastValidationReport

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _adminVouchers = MutableStateFlow<List<VoucherDoc>>(emptyList())
    val adminVouchers: StateFlow<List<VoucherDoc>> = _adminVouchers.asStateFlow()

    private val _adminErrorReports = MutableStateFlow<List<ErrorReportDoc>>(emptyList())
    val adminErrorReports: StateFlow<List<ErrorReportDoc>> = _adminErrorReports.asStateFlow()

    private val _lastGeneratedVouchers = MutableStateFlow<List<String>>(emptyList())
    val lastGeneratedVouchers: StateFlow<List<String>> = _lastGeneratedVouchers.asStateFlow()

    private val _diagnostics = MutableStateFlow(DiagnosticsSnapshot())
    val diagnostics: StateFlow<DiagnosticsSnapshot> = _diagnostics.asStateFlow()

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                PharmaDatabase.ensureSeeded(db, appContext)
                if (prefsManager.claimLegacyDataIfFirstUser(currentUserId)) {
                    dao.claimLegacyPersonalDataForUser(currentUserId)
                }
            }
            _isCloudAdmin.value = cloudSync.checkIsCloudAdmin() || FeatureFlags.isBootstrapAdminEmail(userEmail)
            pullCloudOnStart()
            qbankSync.syncCloudQBankPacks(silent = true, isOnline = isOnline.value, postStatus = ::postStatus)
            flushOutboxIfOnline()
            refreshAuditAndDiagnostics()
        }
        viewModelScope.launch {
            var wasOnline = networkMonitor.isCurrentlyOnline()
            networkMonitor.isOnlineFlow.collect { nowOnline ->
                if (!wasOnline && nowOnline) {
                    flushOutboxIfOnline()
                    qbankSync.syncCloudQBankPacks(silent = true, isOnline = true, postStatus = ::postStatus)
                    refreshAuditAndDiagnostics()
                }
                wasOnline = nowOnline
            }
        }
    }

    fun clearStatusBanner() { _statusBanner.value = null }
    private fun postStatus(ar: String, en: String) { _statusBanner.value = if (prefs.value.isArabic) ar else en }

    fun toggleLanguage() = viewModelScope.launch { prefsManager.setArabic(!prefs.value.isArabic) }
    fun toggleDarkTheme() = viewModelScope.launch { prefsManager.setDarkTheme(!prefs.value.darkTheme) }
    fun setRole(role: UserRole) = viewModelScope.launch { prefsManager.setRole(currentUserId, role) }
    fun setSelectedTrack(trackCode: String) = viewModelScope.launch { prefsManager.setSelectedTrack(currentUserId, trackCode) }
    fun setTargetExamDate(epochMs: Long) = viewModelScope.launch { prefsManager.setTargetExamDate(currentUserId, epochMs) }

    fun recordPracticeAnswer(questionId: String, isCorrect: Boolean) = viewModelScope.launch {
        val rating = if (isCorrect) Fsrs6Engine.Rating.GOOD else Fsrs6Engine.Rating.AGAIN
        upsertFsrsRating(questionId, rating, passed = isCorrect)
    }

    fun rateFsrsCard(questionId: String, rating: Fsrs6Engine.Rating) = viewModelScope.launch {
        upsertFsrsRating(questionId, rating, passed = rating != Fsrs6Engine.Rating.AGAIN)
    }

    private suspend fun upsertFsrsRating(questionId: String, rating: Fsrs6Engine.Rating, passed: Boolean) {
        val now = System.currentTimeMillis()
        val existing = dao.getFsrsCard(currentUserId, questionId)
        val baseState = existing?.let {
            Fsrs6Engine.CardState(it.stability, it.difficulty, it.reps, it.lapses, it.state, it.lastReviewEpochMs, it.dueEpochMs)
        } ?: Fsrs6Engine.CardState()
        val scheduled = Fsrs6Engine.schedule(baseState, rating, now, prefs.value.targetExamDateEpoch.takeIf { it > now })
        dao.upsertFsrsCard(
            FsrsCardEntity(
                ownerUid = currentUserId,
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
                correctAttempts = (existing?.correctAttempts ?: 0) + if (passed) 1 else 0,
                syncedAttempts = existing?.syncedAttempts ?: 0,
                syncedCorrect = existing?.syncedCorrect ?: 0,
                bookmarkUpdatedAtEpochMs = existing?.bookmarkUpdatedAtEpochMs ?: 0L
            )
        )
    }

    fun toggleBookmark(questionId: String) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        val existing = dao.getFsrsCard(currentUserId, questionId)
        dao.upsertFsrsCard(
            existing?.copy(
                ownerUid = currentUserId,
                isBookmarked = !existing.isBookmarked,
                bookmarkUpdatedAtEpochMs = now
            ) ?: FsrsCardEntity(
                ownerUid = currentUserId,
                questionId = questionId,
                isBookmarked = true,
                bookmarkUpdatedAtEpochMs = now
            )
        )
    }

    fun saveExamAttempt(
        trackCode: String,
        score: Int,
        total: Int,
        durationSeconds: Int,
        answersByQuestionId: Map<String, Boolean>,
        summaryNote: String
    ) = viewModelScope.launch {
        dao.insertExamAttempt(
            ExamAttemptEntity(
                ownerUid = currentUserId,
                trackCode = trackCode,
                score = score,
                total = total,
                durationSeconds = durationSeconds,
                summaryNote = summaryNote
            )
        )
        answersByQuestionId.forEach { (qId, ok) -> upsertFsrsRating(qId, if (ok) Fsrs6Engine.Rating.GOOD else Fsrs6Engine.Rating.AGAIN, ok) }
        if (isOnline.value) syncNow(silent = true)
    }

    fun recordCalcAttempt(topicId: String, isCorrect: Boolean) = viewModelScope.launch {
        val cur = dao.getCalcAccuracy(currentUserId, topicId)
        dao.upsertCalcAccuracy(
            CalcAccuracyEntity(
                ownerUid = currentUserId,
                topicId = topicId,
                attempts = (cur?.attempts ?: 0) + 1,
                correctCount = (cur?.correctCount ?: 0) + if (isCorrect) 1 else 0,
                syncedAttempts = cur?.syncedAttempts ?: 0,
                syncedCorrect = cur?.syncedCorrect ?: 0
            )
        )
    }

    fun addExpiryBatch(drugName: String, batchNumber: String, quantity: Int, expiryEpochMs: Long, notes: String) = viewModelScope.launch {
        dao.insertExpiryStock(
            ExpiryStockEntity(
                ownerUid = currentUserId,
                drugName = drugName.trim(),
                batchNumber = batchNumber.trim().ifBlank { "BATCH-01" },
                quantity = quantity.coerceAtLeast(1),
                expiryEpochMs = expiryEpochMs,
                notes = notes.trim()
            )
        )
        postStatus("تمت إضافة التشغيلة إلى سجل الصلاحية (FEFO)", "Batch added to offline FEFO Expiry Tracker")
    }

    fun deleteExpiryBatch(id: Long) = viewModelScope.launch { dao.deleteExpiryStock(currentUserId, id) }

    // --- Hybrid Chat, Universal Search & Scientific Audit ---
    fun openAiTutorForQuestion(question: QuestionItem) = chatAndAudit.openForQuestion(question, prefs.value.isArabic)
    fun openGeneralAiTutor() = chatAndAudit.openGeneral(prefs.value.isArabic)
    fun closeAiTutor() = chatAndAudit.close()
    fun clearAiChat() = chatAndAudit.clearChatHistory()

    fun askAiTutor(userQuestion: String, deepMode: Boolean, preferOffline: Boolean = false) {
        chatAndAudit.askChat(
            userQuestion = userQuestion,
            deepMode = deepMode,
            preferOffline = preferOffline,
            currentPrefs = prefs.value,
            isOnline = isOnline.value,
            isAdmin = isAdmin,
            allQuestions = questions.value,
            references = references.value,
            customDoors = customDoors.value
        )
    }

    fun universalSearch(query: String) {
        chatAndAudit.runUniversalSearch(query, questions.value, references.value, customDoors.value)
    }

    fun refreshAuditAndDiagnostics() = viewModelScope.launch {
        val (qs, packs, drafts, refs, doors, fsrsCount, aiCacheCount, outboxCount) = withContext(Dispatchers.IO) {
            val loadedQs = dao.observeQuestions(currentUserId).first().map { it.toDomain() }
            val loadedPacks = dao.observeAllPacks().first()
            val loadedDrafts = dao.observeAllDrafts().first()
            val loadedRefs = dao.observeReferences().first()
            val loadedDoors = dao.observeCustomDoors(currentUserId).first()
            val loadedFsrsCount = dao.observeFsrsCards(currentUserId).first().size
            val loadedAiCacheCount = dao.getAiCacheCount(currentUserId)
            val loadedOutboxCount = dao.getUnsyncedOutboxCount(currentUserId)
            DiagnosticsLoadBundle(
                loadedQs, loadedPacks, loadedDrafts, loadedRefs,
                loadedDoors, loadedFsrsCount, loadedAiCacheCount, loadedOutboxCount
            )
        }
        chatAndAudit.refreshScientificAudit(qs, packs, drafts, refs)
        _diagnostics.value = DiagnosticsSnapshot(
            questionCount = qs.size,
            approvedPackCount = packs.count { it.status == ContentReviewStatus.APPROVED },
            pendingDraftCount = drafts.count { it.status == ContentReviewStatus.PENDING_HUMAN_REVIEW || it.status == ContentReviewStatus.DRAFT },
            fsrsCardCount = fsrsCount,
            aiCacheCount = aiCacheCount,
            pendingOutboxCount = outboxCount,
            referenceCount = refs.size,
            customDoorCount = doors.size,
            isOnline = isOnline.value,
            lastSyncEpochMs = prefs.value.lastSyncEpochMs,
            lastSyncSummary = qbankSync.lastSyncSummary.value
        )
    }

    // --- Extensible Doors & User Questions ---
    fun createUserQuestion(
        subject: AcademicSubject,
        customDoorId: String,
        stem: String,
        options: List<String>,
        correctIndex: Int,
        rationale: String,
        citation: String,
        hintAr: String
    ) = viewModelScope.launch {
        qbankSync.createUserQuestion(subject, customDoorId, stem, options, correctIndex, rationale, citation, hintAr, ::postStatus)
        refreshAuditAndDiagnostics()
    }

    fun createCustomDoor(titleAr: String, titleEn: String, descAr: String, subject: AcademicSubject) = viewModelScope.launch {
        qbankSync.createCustomDoor(titleAr, titleEn, descAr, subject, ::postStatus)
        refreshAuditAndDiagnostics()
    }

    fun deleteCustomDoor(doorId: String) = viewModelScope.launch {
        qbankSync.deleteCustomDoor(doorId)
        refreshAuditAndDiagnostics()
    }

    // --- Error Reporting & Sync ---
    fun submitErrorReport(questionId: String, reportType: String, details: String) = viewModelScope.launch {
        val clean = details.trim()
        if (clean.length < 3) {
            postStatus("يرجى كتابة وصف مختصر (3 أحرف على الأقل)", "Please enter a brief description (at least 3 chars)")
            return@launch
        }
        val mutationId = UUID.randomUUID().toString().replace("-", "").take(20)
        val localId = dao.insertOutboxItem(
            SyncOutboxEntity(
                ownerUid = currentUserId,
                reportType = reportType,
                questionId = questionId,
                details = clean,
                synced = false,
                clientMutationId = mutationId
            )
        )
        if (isOnline.value) {
            val res = cloudSync.submitErrorReport(questionId, reportType, clean, mutationId)
            if (res.isSuccess) {
                dao.markOutboxSynced(currentUserId, localId)
                postStatus("تم إرسال البلاغ بنجاح للمراجعة العلمية.", "Report submitted for scientific review.")
            } else {
                dao.recordOutboxFailure(currentUserId, localId, res.exceptionOrNull()?.localizedMessage.orEmpty().take(200))
                postStatus("تم حفظ البلاغ محلياً وسيتم إرساله تلقائياً عند توفر الاتصال.", "Report saved offline and queued for sync.")
            }
        } else {
            postStatus("تم حفظ البلاغ أوفلاين وسيُرفع تلقائياً عند الاتصال.", "Saved offline — will auto-sync when online.")
        }
        refreshAuditAndDiagnostics()
    }

    private suspend fun flushOutboxIfOnline() {
        if (!isOnline.value) return
        for (item in dao.getUnsyncedOutbox(currentUserId)) {
            val mutId = item.clientMutationId.ifBlank { "legacy_${item.id}" }
            val res = cloudSync.submitErrorReport(item.questionId, item.reportType, item.details, mutId)
            if (res.isSuccess) dao.markOutboxSynced(currentUserId, item.id)
            else dao.recordOutboxFailure(currentUserId, item.id, res.exceptionOrNull()?.localizedMessage.orEmpty().take(200))
        }
    }

    private suspend fun pullCloudOnStart() {
        if (!isOnline.value) return
        cloudSync.fetchTodayAiQuotaCount()?.let { serverQuota ->
            prefsManager.syncDailyAiCountFromServer(currentUserId, serverQuota)
        }
        val doc = cloudSync.pullUserProgress().getOrNull()
        if (doc != null) {
            if (doc.proPlan != "FREE") prefsManager.setProEntitlement(currentUserId, doc.proPlan, doc.proExpiresAtEpoch)
            val localCards = dao.observeFsrsCards(currentUserId).first()
            val res = QBankPackEngine.resolveProgressConflict(
                localUpdatedEpochMs = localCards.maxOfOrNull { it.lastReviewEpochMs } ?: prefs.value.lastSyncEpochMs,
                cloudUpdatedEpochMs = doc.updatedAt?.toDate()?.time ?: 0L,
                localAnsweredCount = localCards.sumOf { it.totalAttempts }.toLong(),
                cloudAnsweredCount = doc.answeredCount
            )
            if (res == SyncConflictResolution.APPLY_CLOUD) {
                if (doc.selectedTrack.isNotBlank()) prefsManager.setSelectedTrack(currentUserId, doc.selectedTrack)
                if (doc.targetExamDateEpoch > 0L) prefsManager.setTargetExamDate(currentUserId, doc.targetExamDateEpoch)
                if (doc.streakDays > prefs.value.streakDays) prefsManager.setStreakDays(currentUserId, doc.streakDays.toInt())
            }
        }
        cloudSync.pullStudySyncPages().getOrNull()?.let { snapBundle ->
            if (snapBundle.cloudCards.isNotEmpty()) {
                val merged = StudySyncCodec.mergeFsrsCards(
                    local = dao.observeFsrsCards(currentUserId).first(),
                    cloud = snapBundle.cloudCards
                ).map { it.copy(ownerUid = currentUserId) }
                merged.chunked(400).forEach { batch -> dao.upsertFsrsCards(batch) }
            }
            if (snapBundle.cloudCalcs.isNotEmpty()) {
                val mergedCalcs = StudySyncCodec.mergeCalcAccuracy(
                    local = dao.observeCalcAccuracy(currentUserId).first(),
                    cloud = snapBundle.cloudCalcs
                ).map { it.copy(ownerUid = currentUserId) }
                dao.upsertCalcAccuracies(mergedCalcs)
            }
            if (snapBundle.cloudAttempts.isNotEmpty()) {
                val newAttempts = StudySyncCodec.filterNewCloudExamAttempts(
                    local = dao.observeExamAttempts(currentUserId).first(),
                    cloud = snapBundle.cloudAttempts
                ).map { it.copy(ownerUid = currentUserId) }
                if (newAttempts.isNotEmpty()) dao.insertExamAttempts(newAttempts)
            }
        }
    }

    fun syncCloudQBankPacks(silent: Boolean = false) = viewModelScope.launch {
        qbankSync.syncCloudQBankPacks(silent, isOnline.value, ::postStatus)
        refreshAuditAndDiagnostics()
    }

    fun syncNow(silent: Boolean = false) = viewModelScope.launch {
        if (!isOnline.value) {
            if (!silent) postStatus("لا يوجد اتصال بالإنترنت. جميع بياناتك محفوظة بأمان محلياً.", "You are offline. All progress is safely stored locally.")
            return@launch
        }
        _isSyncing.value = true
        try {
            flushOutboxIfOnline()
            qbankSync.syncCloudQBankPacks(silent = true, isOnline = true, postStatus = ::postStatus)
            val cards = activeFsrsCards.value
            val now = System.currentTimeMillis()
            val p = prefs.value
            val pushRes = cloudSync.pushUserProgress(
                displayName = userDisplayName,
                role = p.role.code,
                selectedTrack = p.selectedTrack,
                preferredLang = if (p.isArabic) "ar" else "en",
                targetExamDateEpoch = p.targetExamDateEpoch,
                answeredCount = cards.sumOf { it.totalAttempts }.toLong(),
                correctCount = cards.sumOf { it.correctAttempts }.toLong(),
                fsrsDueCount = cards.count { it.dueEpochMs in 1L..now || it.isMistake }.toLong(),
                streakDays = p.streakDays.toLong(),
                mistakeIds = cards.filter { it.isMistake }.map { it.questionId },
                bookmarkedIds = cards.filter { it.isBookmarked }.map { it.questionId }
            )
            val snapshotRes = cloudSync.pushStudySyncSnapshot(
                cards = dao.observeFsrsCards(currentUserId).first(),
                calcs = dao.observeCalcAccuracy(currentUserId).first(),
                attempts = dao.observeExamAttempts(currentUserId).first()
            )
            snapshotRes.onSuccess { syncedOutcome ->
                val mergedCards = syncedOutcome.mergedCards.map {
                    it.copy(
                        ownerUid = currentUserId,
                        syncedAttempts = it.totalAttempts,
                        syncedCorrect = it.correctAttempts
                    )
                }
                mergedCards.chunked(400).forEach { batch -> dao.upsertFsrsCards(batch) }
                val mergedCalcs = syncedOutcome.mergedCalcs.map {
                    it.copy(
                        ownerUid = currentUserId,
                        syncedAttempts = it.attempts,
                        syncedCorrect = it.correctCount
                    )
                }
                if (mergedCalcs.isNotEmpty()) dao.upsertCalcAccuracies(mergedCalcs)
                if (syncedOutcome.newAttempts.isNotEmpty()) {
                    dao.insertExamAttempts(syncedOutcome.newAttempts.map { it.copy(ownerUid = currentUserId) })
                }
            }
            if (pushRes.isSuccess && snapshotRes.isSuccess) {
                prefsManager.setLastSync(currentUserId, System.currentTimeMillis())
                if (!silent) postStatus("تمت مزامنة السجل الكامل و FSRS-6 سحابياً بنجاح!", "Full FSRS-6 & study snapshot synced!")
            } else if (!silent) {
                val err = pushRes.exceptionOrNull() ?: snapshotRes.exceptionOrNull()
                postStatus("تعذرت المزامنة: ${err?.localizedMessage}", "Sync failed: ${err?.localizedMessage}")
            }
        } finally {
            _isSyncing.value = false
            refreshAuditAndDiagnostics()
        }
    }

    fun redeemVoucher(code: String) = viewModelScope.launch {
        if (!isOnline.value) {
            postStatus("تفعيل كود الاشتراك يتطلب اتصالاً مؤقتاً بالإنترنت.", "Internet required to redeem activation voucher.")
            return@launch
        }
        cloudSync.redeemVoucherAtomic(code).onSuccess { (plan, exp) ->
            prefsManager.setProEntitlement(currentUserId, plan, exp)
            postStatus("تم تفعيل اشتراك Pro بنجاح ($plan)!", "Pro activated ($plan)!")
        }.onFailure { postStatus("تعذر تفعيل الكود: ${it.localizedMessage}", "Redemption failed: ${it.localizedMessage}") }
    }

    fun importBackupFiles(uris: List<Uri>) = viewModelScope.launch {
        qbankSync.importMultiFilesForHumanReview(appContext, uris, ::postStatus)
        refreshAuditAndDiagnostics()
    }

    fun exportBackup(uri: Uri, compressGzip: Boolean) = viewModelScope.launch {
        qbankSync.exportBackupToUri(appContext, uri, questions.value, compressGzip, ::postStatus)
    }

    // --- Admin Controls ---
    fun loadAdminData() = viewModelScope.launch {
        _isCloudAdmin.value = cloudSync.checkIsCloudAdmin() || FeatureFlags.isBootstrapAdminEmail(userEmail)
        refreshAuditAndDiagnostics()
        if (!isAdmin || !isOnline.value) return@launch
        cloudSync.fetchAdminVouchers().onSuccess { _adminVouchers.value = it }
        cloudSync.fetchAdminErrorReports().onSuccess { _adminErrorReports.value = it }
    }

    fun generateVoucherBatch(count: Int, planType: String, durationDays: Long, ambassadorCode: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            cloudSync.generateVoucherBatch(count, planType, durationDays, ambassadorCode).onSuccess { codes ->
                _lastGeneratedVouchers.value = codes
                postStatus("تم توليد ${codes.size} كود تفعيل!", "Generated ${codes.size} voucher codes!")
                loadAdminData()
            }.onFailure { postStatus("خطأ: ${it.localizedMessage}", "Error: ${it.localizedMessage}") }
        }
    }

    fun updateAdminReportStatus(report: ErrorReportDoc, newStatus: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            cloudSync.updateErrorReportStatus(report.id, newStatus).onSuccess {
                if (newStatus == "QUARANTINED" && report.questionId != "GENERAL") dao.updateQuestionStatus(report.questionId, ContentReviewStatus.QUARANTINED)
                else if (newStatus == "RESOLVED" && report.questionId != "GENERAL") dao.updateQuestionStatus(report.questionId, ContentReviewStatus.APPROVED)
                postStatus("تم تحديث حالة البلاغ إلى $newStatus", "Report updated to $newStatus")
                loadAdminData()
            }.onFailure { postStatus("فشل تحديث البلاغ: ${it.localizedMessage}", "Failed: ${it.localizedMessage}") }
        }
    }

    fun stageJsonBatchForHumanReview(
        rawPackId: String, titleAr: String, titleEn: String, country: String, examTrack: String,
        specialty: String, topic: String, sourceLicense: String, rawJson: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            qbankSync.stageJsonBatchForHumanReview(rawPackId, titleAr, titleEn, country, examTrack, specialty, topic, sourceLicense, rawJson, ::postStatus)
            refreshAuditAndDiagnostics()
        }
    }

    fun approveAndPublishDraft(draftId: String, reviewNotes: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            qbankSync.approveAndPublishDraft(draftId, reviewNotes, isOnline.value, ::postStatus)
            refreshAuditAndDiagnostics()
        }
    }

    fun rejectDraft(draftId: String, reviewNotes: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            qbankSync.rejectDraft(draftId, reviewNotes, ::postStatus)
            refreshAuditAndDiagnostics()
        }
    }

    fun quarantinePack(packId: String, reviewNotes: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            qbankSync.quarantinePack(packId, reviewNotes, isOnline.value, ::postStatus)
            refreshAuditAndDiagnostics()
        }
    }
}

private data class DiagnosticsLoadBundle(
    val qs: List<QuestionItem>,
    val packs: List<QBankPackEntity>,
    val drafts: List<QBankPackDraftEntity>,
    val refs: List<ReferenceEntryEntity>,
    val doors: List<CustomDoorEntity>,
    val fsrsCount: Int,
    val aiCacheCount: Int,
    val outboxCount: Int
)
