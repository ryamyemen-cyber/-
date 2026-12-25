package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.example.data.local.CustomDoorEntity
import com.example.data.local.PharmaDao
import com.example.data.local.PharmaDatabase
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.QuestionEntity
import com.example.data.remote.CloudSyncRepository
import com.example.domain.AcademicSubject
import com.example.domain.BatchValidationReport
import com.example.domain.BilingualText
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QBankPackChunk
import com.example.domain.QBankPackEngine
import com.example.domain.QBankPackMetadata
import com.example.domain.QuestionItem
import com.example.domain.QuestionOption
import com.example.domain.SyncConflictResolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

class QBankSyncCoordinator(
    private val dao: PharmaDao,
    private val cloudSync: CloudSyncRepository,
    private val currentUserId: String
) {
    private val _lastValidationReport = MutableStateFlow<BatchValidationReport?>(null)
    val lastValidationReport: StateFlow<BatchValidationReport?> = _lastValidationReport.asStateFlow()

    private val _lastSyncSummary = MutableStateFlow("")
    val lastSyncSummary: StateFlow<String> = _lastSyncSummary.asStateFlow()

    suspend fun syncCloudQBankPacks(
        silent: Boolean,
        isOnline: Boolean,
        postStatus: (ar: String, en: String) -> Unit
    ): Boolean {
        if (!isOnline) {
            if (!silent) {
                postStatus(
                    "لا يوجد اتصال بالإنترنت لمزامنة حزم الأسئلة.",
                    "Offline: cannot check for cloud QBank packs."
                )
            }
            return false
        }
        val packsRes = cloudSync.fetchApprovedCloudPacks()
        val (cloudPacks, listReads) = packsRes.getOrElse { err ->
            if (!silent) {
                postStatus(
                    "تعذر جلب حزم الأسئلة: ${err.localizedMessage}",
                    "Failed to fetch cloud packs: ${err.localizedMessage}"
                )
            }
            return false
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

            val chunksRes = cloudSync.fetchPackChunks(doc.packId, doc.packVersion)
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
                statusRevision = doc.statusRevision.toInt(),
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
                    statusRevision = metadata.statusRevision,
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
                        q = q.copy(
                            verificationStatus = ContentReviewStatus.APPROVED,
                            provenanceTier = ContentProvenanceTier.HUMAN_VERIFIED
                        ),
                        packId = metadata.packId,
                        packVersion = metadata.packVersion,
                        reviewedBy = metadata.reviewedBy,
                        reviewNotes = metadata.reviewNotes,
                        provenanceTier = ContentProvenanceTier.HUMAN_VERIFIED
                    )
                }
                dao.commitVerifiedPackAtomic(packEntity, entities)
                updatedCount++
            }.onFailure {
                failedCount++
            }
        }

        _lastSyncSummary.value =
            "Packs checked: ${cloudPacks.size} | Updated: $updatedCount | Failed: $failedCount | Firestore Reads: $totalReads"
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
        return true
    }

    suspend fun stageJsonBatchForHumanReview(
        rawPackId: String,
        titleAr: String,
        titleEn: String,
        country: String,
        examTrack: String,
        specialty: String,
        topic: String,
        sourceLicense: String,
        rawJson: String,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val cleanPackId = rawPackId.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
        if (cleanPackId.length < 3 || cleanPackId.length > 64) {
            postStatus(
                "معرّف الحزمة يجب أن يكون بين 3 و64 حرفاً بالإنجليزية.",
                "Pack ID must be 3–64 alphanumeric/underscore characters."
            )
            return
        }
        val existingPack = dao.getPackById(cleanPackId)
        val nextVersion = (existingPack?.packVersion ?: 0) + 1
        val draftId = "${cleanPackId}_v${nextVersion}"
        val existingIds = collectKnownAndPendingQuestionIds(excludingDraftId = draftId)
        val report = PharmaDatabase.validateJsonBatchForHumanReview(rawJson, existingIds)
        _lastValidationReport.value = report

        if (!report.isValid) {
            postStatus(
                "فشل التحقق: ${report.errors.size} خطأ، ${report.duplicateIds.size} مكرر. راجع تقرير الأخطاء أدناه.",
                "Validation failed: ${report.errors.size} error(s), ${report.duplicateIds.size} duplicate(s)."
            )
            return
        }

        val canonicalJson = QBankPackEngine.serializeQuestionsCanonical(report.validQuestions)
        val chunks = QBankPackEngine.splitIntoChunks(cleanPackId, nextVersion, report.validQuestions)

        dao.upsertDraft(
            QBankPackDraftEntity(
                draftId = draftId,
                targetPackId = cleanPackId,
                targetPackVersion = nextVersion,
                titleEn = titleEn.trim().ifBlank { cleanPackId }.take(140),
                titleAr = titleAr.trim().ifBlank { titleEn.trim().ifBlank { cleanPackId } }.take(140),
                country = country.trim().ifBlank { "YEMEN" }.take(40),
                examTrack = examTrack.trim().ifBlank { "YEMEN_SANAA" }.take(40),
                specialty = specialty.trim().ifBlank { "Pharmacology" }.take(80),
                topic = topic.trim().ifBlank { "Clinical Review Batch" }.take(100),
                schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                language = "bilingual",
                questionCount = report.validQuestions.size,
                chunkCount = chunks.size,
                status = ContentReviewStatus.PENDING_HUMAN_REVIEW,
                sourceLicenseSummary = sourceLicense.trim().ifBlank { "OpenFDA / WHO EML / Original Clinical Authoring" }.take(500),
                contentSha256 = report.contentSha256,
                stagedQuestionsJson = canonicalJson
            )
        )
        postStatus(
            "تم تجهيز ${report.validQuestions.size} سؤالاً في مسودة مستقلة (PENDING_HUMAN_REVIEW) دون المساس ببنك الطالب.",
            "Staged ${report.validQuestions.size} Qs in isolated draft table (PENDING_HUMAN_REVIEW)."
        )
    }

    private suspend fun collectKnownAndPendingQuestionIds(excludingDraftId: String? = null): Set<String> {
        val ids = dao.getAllQuestionIds(currentUserId).toMutableSet()
        val drafts = dao.observeAllDrafts().first()
        for (draft in drafts) {
            if (draft.draftId == excludingDraftId) continue
            if (draft.status == ContentReviewStatus.REJECTED) continue
            val parsed = QBankPackEngine.parseAndValidateBatch(draft.stagedQuestionsJson)
            parsed.validQuestions.forEach { ids.add(it.id) }
        }
        return ids
    }

    suspend fun importMultiFilesForHumanReview(
        context: Context,
        uris: List<Uri>,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        if (uris.isEmpty()) return
        var stagedFiles = 0
        var totalQs = 0
        val runningKnownIds = collectKnownAndPendingQuestionIds().toMutableSet()
        for ((index, uri) in uris.withIndex()) {
            val rawText = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bytes = stream.readBytes()
                        val isGzip = (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) ||
                            uri.toString().endsWith(".gz", ignoreCase = true)
                        if (isGzip) QBankPackEngine.gunzipDecompress(bytes) else bytes.toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (rawText.isNullOrBlank()) continue
            val report = PharmaDatabase.validateJsonBatchForHumanReview(rawText, runningKnownIds)
            _lastValidationReport.value = report
            if (report.isValid) {
                val packId = "saf_import_${System.currentTimeMillis() % 100000}_$index"
                val canonical = QBankPackEngine.serializeQuestionsCanonical(report.validQuestions)
                val chunks = QBankPackEngine.splitIntoChunks(packId, 1, report.validQuestions)
                dao.upsertDraft(
                    QBankPackDraftEntity(
                        draftId = "${packId}_v1",
                        targetPackId = packId,
                        targetPackVersion = 1,
                        titleEn = "Imported File Batch #${index + 1}",
                        titleAr = "دفعة ملف مستورد #${index + 1}",
                        country = "YEMEN_GCC",
                        examTrack = "YEMEN_SANAA",
                        specialty = "Multi-Subject",
                        topic = "SAF File Import",
                        schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                        language = "bilingual",
                        questionCount = report.validQuestions.size,
                        chunkCount = chunks.size,
                        status = ContentReviewStatus.PENDING_HUMAN_REVIEW,
                        sourceLicenseSummary = "Imported JSON/GZIP — Pending Human Review",
                        contentSha256 = report.contentSha256,
                        stagedQuestionsJson = canonical
                    )
                )
                report.validQuestions.forEach { runningKnownIds.add(it.id) }
                stagedFiles++
                totalQs += report.validQuestions.size
            }
        }
        if (stagedFiles > 0) {
            postStatus(
                "تم استيراد $stagedFiles ملف/ملفات ($totalQs سؤالاً) إلى قائمة المراجعة البشرية.",
                "Imported $stagedFiles file(s) ($totalQs Qs) to PENDING_HUMAN_REVIEW drafts."
            )
        } else {
            postStatus(
                "تعذر استيراد الملفات — راجع تقرير التحقق الهيكلي (Validation Report).",
                "Could not import selected file(s) — check schema validation report."
            )
        }
    }

    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        questions: List<QuestionItem>,
        compressGzip: Boolean,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val json = QBankPackEngine.exportQuestionsBackupJson("Al-Adham Pharma Backup", questions)
                val payload = if (compressGzip) QBankPackEngine.gzipCompress(json) else json.toByteArray(Charsets.UTF_8)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload)
                    out.flush()
                }
                true
            }.getOrDefault(false)
        }
        if (ok) {
            postStatus(
                "تم تصدير النسخة الاحتياطية (${questions.size} سؤالاً) بنجاح!",
                "Exported backup (${questions.size} Qs) successfully!"
            )
        } else {
            postStatus("فشل حفظ ملف النسخة الاحتياطية.", "Failed to write backup file.")
        }
    }

    suspend fun approveAndPublishDraft(
        draftId: String,
        reviewNotes: String,
        isOnline: Boolean,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val cleanNotes = reviewNotes.trim()
        if (cleanNotes.length < 5) {
            postStatus("ملاحظات المراجعة البشرية إلزامية (5 أحرف على الأقل).", "Human review notes (>= 5 chars) are mandatory.")
            return
        }
        if (!isOnline) {
            postStatus(
                "اعتماد ونشر الحزمة للسحابة يتطلب اتصالاً بالإنترنت للتحقق من الصلاحيات عبر Firestore Rules.",
                "Internet connection required to publish approved pack under Firestore Rules."
            )
            return
        }
        val draft = dao.getDraftById(draftId)
        if (draft == null || draft.stagedQuestionsJson.isBlank()) {
            postStatus("لم يتم العثور على مسودة صالحة للاعتماد.", "Draft payload not found.")
            return
        }

        val parsed = QBankPackEngine.parseAndValidateBatch(draft.stagedQuestionsJson)
        if (!parsed.isValid) {
            postStatus("تعذر التحقق من الحزمة قبل النشر: ${parsed.errors.firstOrNull()}", "Pre-publish validation failed.")
            return
        }

        val chunks = QBankPackEngine.splitIntoChunks(draft.targetPackId, draft.targetPackVersion, parsed.validQuestions)
        val now = System.currentTimeMillis()
        val metadata = QBankPackMetadata(
            packId = draft.targetPackId,
            titleEn = draft.titleEn,
            titleAr = draft.titleAr,
            country = draft.country,
            examTrack = draft.examTrack,
            specialty = draft.specialty,
            topic = draft.topic,
            packVersion = draft.targetPackVersion,
            schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
            language = draft.language,
            questionCount = parsed.validQuestions.size,
            chunkCount = chunks.size,
            status = ContentReviewStatus.APPROVED,
            sourceLicenseSummary = draft.sourceLicenseSummary,
            contentSha256 = parsed.contentSha256,
            reviewedBy = currentUserId,
            reviewedAtEpochMs = now,
            reviewNotes = cleanNotes,
            updatedAtEpochMs = now
        )

        val pubRes = cloudSync.publishApprovedPackToCloud(metadata, chunks)
        pubRes.onSuccess { writesUsed ->
            val existingPack = dao.getPackById(draft.targetPackId)
            val nextRev = (existingPack?.statusRevision ?: 0) + 1
            val approvedPack = QBankPackEntity(
                packId = draft.targetPackId,
                titleEn = draft.titleEn,
                titleAr = draft.titleAr,
                country = draft.country,
                examTrack = draft.examTrack,
                specialty = draft.specialty,
                topic = draft.topic,
                packVersion = draft.targetPackVersion,
                schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                language = draft.language,
                questionCount = parsed.validQuestions.size,
                chunkCount = chunks.size,
                status = ContentReviewStatus.APPROVED,
                statusRevision = nextRev,
                sourceLicenseSummary = draft.sourceLicenseSummary,
                contentSha256 = parsed.contentSha256,
                reviewedBy = currentUserId,
                reviewedAtEpochMs = now,
                reviewNotes = cleanNotes,
                lastSyncedEpochMs = now,
                stagedQuestionsJson = ""
            )
            val approvedEntities = parsed.validQuestions.map { q ->
                QuestionEntity.fromDomain(
                    q = q.copy(
                        verificationStatus = ContentReviewStatus.APPROVED,
                        provenanceTier = ContentProvenanceTier.HUMAN_VERIFIED
                    ),
                    packId = draft.targetPackId,
                    packVersion = draft.targetPackVersion,
                    reviewedBy = currentUserId,
                    reviewNotes = cleanNotes,
                    provenanceTier = ContentProvenanceTier.HUMAN_VERIFIED
                )
            }
            dao.commitVerifiedPackAtomic(approvedPack, approvedEntities)
            dao.deleteDraft(draftId)
            _lastSyncSummary.value =
                "Published ${draft.targetPackId} v${draft.targetPackVersion} (${chunks.size} chunk(s), $writesUsed Firestore writes)"
            postStatus(
                "تم الاعتماد البشري ونشر الحزمة (${parsed.validQuestions.size} سؤالاً · $writesUsed عمليات Firestore) مع حفظ تقدم FSRS!",
                "Approved & published (${parsed.validQuestions.size} Qs · $writesUsed writes) while preserving FSRS history!"
            )
        }.onFailure { err ->
            postStatus("فشل النشر السحابي: ${err.localizedMessage}", "Cloud publish failed: ${err.localizedMessage}")
        }
    }

    suspend fun rejectDraft(
        draftId: String,
        reviewNotes: String,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val draft = dao.getDraftById(draftId) ?: return
        val clean = reviewNotes.trim().ifBlank { "Rejected during scientific audit" }
        dao.upsertDraft(
            draft.copy(
                status = ContentReviewStatus.REJECTED,
                reviewNotes = clean,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
        postStatus("تم رفض المسودة دون التأثير على الحزم المعتمدة.", "Draft rejected safely; active QBank untouched.")
    }

    suspend fun quarantinePack(
        packId: String,
        reviewNotes: String,
        isOnline: Boolean,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val cleanNotes = reviewNotes.trim().ifBlank { "Quarantined for scientific review" }
        if (cleanNotes.length < 5) {
            postStatus("يرجى إدخال سبب العزل (5 أحرف على الأقل).", "Enter quarantine reason (>= 5 chars).")
            return
        }
        if (isOnline) {
            val res = cloudSync.updateCloudPackStatus(packId, ContentReviewStatus.QUARANTINED, cleanNotes)
            if (res.isFailure) {
                postStatus("تعذر تحديث حالة الحزمة في السحابة: ${res.exceptionOrNull()?.localizedMessage}", "Cloud status update failed.")
                return
            }
        }
        dao.updatePackReviewState(packId, ContentReviewStatus.QUARANTINED, currentUserId, System.currentTimeMillis(), cleanNotes)
        if (packId !in setOf("starter_core_v1", "adham_master_2363_v1", "adham_supplementary_v1")) {
            dao.deleteQuestionsByPackId(packId)
        }
        postStatus("تم عزل الحزمة وإخفاؤها عن المتعلمين.", "Pack quarantined and hidden from learners.")
    }

    suspend fun createUserQuestion(
        subject: AcademicSubject,
        customDoorId: String,
        stemArOrEn: String,
        optionsList: List<String>,
        correctIndex: Int,
        rationaleArOrEn: String,
        referenceCitation: String,
        hintAr: String,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        val validOpts = optionsList.map { it.trim() }.filter { it.isNotBlank() }
        if (stemArOrEn.trim().length < 5 || validOpts.size < 2 || correctIndex !in validOpts.indices) {
            postStatus("أدخل نص السؤال وخيارين على الأقل وحدد الإجابة الصحيحة.", "Enter question stem, at least 2 options, and mark correct answer.")
            return
        }
        val letters = listOf("A", "B", "C", "D", "E", "F")
        val qOptions = validOpts.mapIndexed { idx, txt ->
            QuestionOption(key = letters.getOrElse(idx) { "${idx + 1}" }, en = txt, ar = txt)
        }
        val correctKey = qOptions[correctIndex].key
        val newId = "USR-${UUID.randomUUID().toString().take(8).uppercase()}"
        val item = QuestionItem(
            id = newId,
            subject = subject,
            fipCluster = FipCluster.PHARMACEUTICAL_CARE,
            fipDomain = "User Authored Study Bank",
            examTracks = listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE"),
            bloomLevel = "application",
            difficulty = "medium",
            hasCalculation = subject == AcademicSubject.CALCULATIONS,
            stemEn = stemArOrEn.trim(),
            stemArSummary = stemArOrEn.trim(),
            optionA = qOptions.getOrNull(0)?.en.orEmpty(),
            optionB = qOptions.getOrNull(1)?.en.orEmpty(),
            optionC = qOptions.getOrNull(2)?.en.orEmpty(),
            optionD = qOptions.getOrNull(3)?.en.orEmpty(),
            correctKey = correctKey,
            rationaleCorrectEn = rationaleArOrEn.trim().ifBlank { "User-authored personal study explanation." },
            rationaleCorrectAr = rationaleArOrEn.trim().ifBlank { "شرح شخصي مضاف من الصيدلي." },
            distractorRationales = emptyMap<String, BilingualText>(),
            referenceCitation = referenceCitation.trim().ifBlank { "ملاحظات الصيدلي الشخصية" },
            verificationStatus = ContentReviewStatus.APPROVED,
            options = qOptions,
            displayNumber = newId,
            source = "إضافة شخصية — الأدهم فارما",
            hintAr = hintAr.trim(),
            customDoorId = customDoorId.trim(),
            provenanceTier = ContentProvenanceTier.USER_AUTHORED
        )
        val userPackId = "user_authored_${currentUserId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(24)}"
        val existingUserPack = dao.getPackById(userPackId)
        val existingQuestions = dao.getQuestionsByPackId(userPackId)
        val updatedEntities = existingQuestions + QuestionEntity.fromDomain(
            q = item,
            packId = userPackId,
            reviewedBy = currentUserId,
            provenanceTier = ContentProvenanceTier.USER_AUTHORED,
            ownerUid = currentUserId
        )
        val userPackSha = QBankPackEngine.computePackChecksum(updatedEntities.map { it.toDomain() })
        dao.commitVerifiedPackAtomic(
            pack = QBankPackEntity(
                packId = userPackId,
                titleEn = "My Custom Authored Questions",
                titleAr = "أسئلتي وإضافاتي الخاصة",
                country = "LOCAL",
                examTrack = "MULTI_TRACK",
                specialty = "User Authored",
                topic = "Personal Study Bank",
                packVersion = (existingUserPack?.packVersion ?: 0) + 1,
                schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                language = "bilingual",
                questionCount = updatedEntities.size,
                chunkCount = 1,
                status = ContentReviewStatus.APPROVED,
                sourceLicenseSummary = "Personal Study Notes",
                contentSha256 = userPackSha,
                reviewedBy = currentUserId,
                reviewedAtEpochMs = System.currentTimeMillis(),
                reviewNotes = "Local user-authored question bank",
                lastSyncedEpochMs = System.currentTimeMillis()
            ),
            approvedQuestions = updatedEntities
        )
        postStatus("تمت إضافة سؤالك بنجاح ($newId) ويظهر الآن في البنك والبحث الأوفلاين!", "Question added ($newId) and searchable offline!")
    }

    suspend fun createCustomDoor(
        titleAr: String,
        titleEn: String,
        descriptionAr: String,
        subject: AcademicSubject,
        postStatus: (ar: String, en: String) -> Unit
    ) {
        if (titleAr.trim().length < 2 && titleEn.trim().length < 2) {
            postStatus("أدخل اسم الباب أولاً.", "Enter door title first.")
            return
        }
        val doorId = "door_${UUID.randomUUID().toString().take(8)}"
        dao.upsertCustomDoor(
            CustomDoorEntity(
                ownerUid = currentUserId,
                doorId = doorId,
                titleAr = titleAr.trim().ifBlank { titleEn.trim() },
                titleEn = titleEn.trim().ifBlank { titleAr.trim() },
                descriptionAr = descriptionAr.trim().ifBlank { "باب علمي مخصص قابل لتجميع الأسئلة والمراجعات" },
                descriptionEn = descriptionAr.trim().ifBlank { "Custom extensible pharmacy study door" },
                subjectId = subject.id
            )
        )
        postStatus("تمت إضافة الباب الجديد بنجاح!", "New custom pharmacy door added!")
    }

    suspend fun deleteCustomDoor(doorId: String) {
        dao.deleteCustomDoor(currentUserId, doorId)
    }
}
