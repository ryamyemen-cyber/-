package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.AcademicSubject
import com.example.domain.BilingualText
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QBankPackEngine
import com.example.domain.QuestionItem
import com.example.domain.QuestionOption

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val fipClusterId: String,
    val fipDomain: String,
    val examTracksCsv: String,
    val bloomLevel: String,
    val difficulty: String,
    val hasCalculation: Boolean,
    val stemEn: String,
    val stemArSummary: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctKey: String,
    val rationaleCorrectEn: String,
    val rationaleCorrectAr: String,
    val distractorAEn: String,
    val distractorAAr: String,
    val distractorBEn: String,
    val distractorBAr: String,
    val distractorCEn: String,
    val distractorCAr: String,
    val distractorDEn: String,
    val distractorDAr: String,
    val evidenceQuote: String,
    val referenceCitation: String,
    val verificationStatus: String = ContentReviewStatus.APPROVED,
    val packId: String = "starter_core_v1",
    val packVersion: Int = 1,
    val reviewedBy: String = "curated_clinical_seed",
    val reviewNotes: String = "",
    // Room v3 columns supporting 2..N bilingual options, drug detail cards, source, hints, typoAlert & FSRS update badges
    val optionsJson: String = "",
    val displayNumber: String = "",
    val source: String = "",
    val hintAr: String = "",
    val typoAlert: String = "",
    val cardsJson: String = "",
    val contentSha256: String = "",
    val updatedScientificBadge: String = "",
    val customDoorId: String = "",
    // Room v4 column: explicit content provenance tier
    val provenanceTier: String = ContentProvenanceTier.CURATED_CLINICAL_SEED,
    // Room v5 column: '' for shared curriculum packs, non-blank UID for private user-authored questions
    val ownerUid: String = ""
) {
    fun toDomain(): QuestionItem {
        val distractors = buildMap<String, BilingualText> {
            if (distractorAEn.isNotBlank() || distractorAAr.isNotBlank()) put("A", BilingualText(distractorAEn, distractorAAr))
            if (distractorBEn.isNotBlank() || distractorBAr.isNotBlank()) put("B", BilingualText(distractorBEn, distractorBAr))
            if (distractorCEn.isNotBlank() || distractorCAr.isNotBlank()) put("C", BilingualText(distractorCEn, distractorCAr))
            if (distractorDEn.isNotBlank() || distractorDAr.isNotBlank()) put("D", BilingualText(distractorDEn, distractorDAr))
        }
        val parsedOptions = if (optionsJson.isNotBlank()) {
            QBankPackEngine.parseOptionsJson(optionsJson)
        } else {
            buildList {
                if (optionA.isNotBlank()) add(QuestionOption("A", optionA))
                if (optionB.isNotBlank()) add(QuestionOption("B", optionB))
                if (optionC.isNotBlank()) add(QuestionOption("C", optionC))
                if (optionD.isNotBlank()) add(QuestionOption("D", optionD))
            }
        }
        val parsedCards = if (cardsJson.isNotBlank()) {
            QBankPackEngine.parseCardsJson(cardsJson)
        } else {
            emptyList()
        }
        return QuestionItem(
            id = id,
            subject = AcademicSubject.fromId(subjectId),
            fipCluster = FipCluster.fromId(fipClusterId),
            fipDomain = fipDomain,
            examTracks = examTracksCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            bloomLevel = bloomLevel,
            difficulty = difficulty,
            hasCalculation = hasCalculation,
            stemEn = stemEn,
            stemArSummary = stemArSummary,
            optionA = optionA,
            optionB = optionB,
            optionC = optionC,
            optionD = optionD,
            correctKey = correctKey,
            rationaleCorrectEn = rationaleCorrectEn,
            rationaleCorrectAr = rationaleCorrectAr,
            distractorRationales = distractors,
            evidenceQuote = evidenceQuote,
            referenceCitation = referenceCitation,
            verificationStatus = verificationStatus,
            options = parsedOptions,
            displayNumber = displayNumber,
            source = source,
            hintAr = hintAr,
            typoAlert = typoAlert,
            cards = parsedCards,
            updatedScientificBadge = updatedScientificBadge,
            customDoorId = customDoorId,
            provenanceTier = provenanceTier
        )
    }

    companion object {
        fun fromDomain(
            q: QuestionItem,
            packId: String = "starter_core_v1",
            packVersion: Int = 1,
            reviewedBy: String = "curated_clinical_seed",
            reviewNotes: String = "",
            updatedScientificBadge: String = q.updatedScientificBadge,
            provenanceTier: String = q.provenanceTier,
            ownerUid: String = ""
        ): QuestionEntity {
            val opts = q.resolvedOptions()
            val optJson = QBankPackEngine.serializeOptionsJson(opts)
            val cardJson = QBankPackEngine.serializeCardsJson(q.cards)
            val qHash = QBankPackEngine.computePackChecksum(listOf(q))
            return QuestionEntity(
                id = q.id,
                subjectId = q.subject.id,
                fipClusterId = q.fipCluster.id,
                fipDomain = q.fipDomain,
                examTracksCsv = q.examTracks.joinToString(","),
                bloomLevel = q.bloomLevel,
                difficulty = q.difficulty,
                hasCalculation = q.hasCalculation,
                stemEn = q.stemEn,
                stemArSummary = q.stemArSummary,
                optionA = q.optionA.ifBlank { opts.getOrNull(0)?.en.orEmpty() },
                optionB = q.optionB.ifBlank { opts.getOrNull(1)?.en.orEmpty() },
                optionC = q.optionC.ifBlank { opts.getOrNull(2)?.en.orEmpty() },
                optionD = q.optionD.ifBlank { opts.getOrNull(3)?.en.orEmpty() },
                correctKey = q.correctKey,
                rationaleCorrectEn = q.rationaleCorrectEn,
                rationaleCorrectAr = q.rationaleCorrectAr,
                distractorAEn = q.distractorRationales["A"]?.en.orEmpty(),
                distractorAAr = q.distractorRationales["A"]?.ar.orEmpty(),
                distractorBEn = q.distractorRationales["B"]?.en.orEmpty(),
                distractorBAr = q.distractorRationales["B"]?.ar.orEmpty(),
                distractorCEn = q.distractorRationales["C"]?.en.orEmpty(),
                distractorCAr = q.distractorRationales["C"]?.ar.orEmpty(),
                distractorDEn = q.distractorRationales["D"]?.en.orEmpty(),
                distractorDAr = q.distractorRationales["D"]?.ar.orEmpty(),
                evidenceQuote = q.evidenceQuote,
                referenceCitation = q.referenceCitation,
                verificationStatus = q.verificationStatus,
                packId = packId,
                packVersion = packVersion,
                reviewedBy = reviewedBy,
                reviewNotes = reviewNotes,
                optionsJson = optJson,
                displayNumber = q.displayNumber,
                source = q.source,
                hintAr = q.hintAr,
                typoAlert = q.typoAlert,
                cardsJson = cardJson,
                contentSha256 = qHash,
                updatedScientificBadge = updatedScientificBadge,
                customDoorId = q.customDoorId,
                provenanceTier = provenanceTier,
                ownerUid = ownerUid
            )
        }
    }
}

@Entity(tableName = "qbank_packs")
data class QBankPackEntity(
    @PrimaryKey val packId: String,
    val titleEn: String,
    val titleAr: String,
    val country: String,
    val examTrack: String,
    val specialty: String,
    val topic: String,
    val packVersion: Int,
    val schemaVersion: Int,
    val language: String,
    val questionCount: Int,
    val chunkCount: Int,
    val status: String, // APPROVED, QUARANTINED
    val sourceLicenseSummary: String,
    val contentSha256: String,
    val reviewedBy: String = "",
    val reviewedAtEpochMs: Long = 0L,
    val reviewNotes: String = "",
    val lastSyncedEpochMs: Long = 0L,
    val stagedQuestionsJson: String = "",
    val statusRevision: Int = 1
)

/**
 * Isolated draft & human clinical review staging table (Hybrid Versioned Architecture).
 * Prevents drafts or rejections from ever overwriting active APPROVED packs.
 */
@Entity(tableName = "qbank_pack_drafts")
data class QBankPackDraftEntity(
    @PrimaryKey val draftId: String,
    val targetPackId: String,
    val targetPackVersion: Int,
    val titleEn: String,
    val titleAr: String,
    val country: String,
    val examTrack: String,
    val specialty: String,
    val topic: String,
    val schemaVersion: Int,
    val language: String,
    val questionCount: Int,
    val chunkCount: Int,
    val status: String, // DRAFT, PENDING_HUMAN_REVIEW, REJECTED
    val sourceLicenseSummary: String,
    val contentSha256: String,
    val stagedQuestionsJson: String,
    val auditWarningsJson: String = "",
    val reviewNotes: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Extensible user-created Doors / Pharmacy Sections scoped strictly per UID.
 */
@Entity(tableName = "custom_doors", primaryKeys = ["ownerUid", "doorId"])
data class CustomDoorEntity(
    val ownerUid: String = "",
    val doorId: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val subjectId: String,
    val iconKey: String = "menu_book",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Indexed offline Medical & Pharmacy References (المراجع العلمية المفهرسة أوفلاين).
 */
@Entity(tableName = "medical_references")
data class ReferenceEntryEntity(
    @PrimaryKey val refId: String,
    val subjectAr: String,
    val title: String,
    val descriptionAr: String,
    val tag: String,
    val isMissingAlert: Boolean = false
)

@Entity(tableName = "fsrs_cards", primaryKeys = ["ownerUid", "questionId"])
data class FsrsCardEntity(
    val ownerUid: String = "",
    val questionId: String,
    val stability: Double = 0.0,
    val difficulty: Double = 5.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val state: Int = 0,
    val lastReviewEpochMs: Long = 0L,
    val dueEpochMs: Long = 0L,
    val isMistake: Boolean = false,
    val isBookmarked: Boolean = false,
    val lastCorrect: Boolean = false,
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    val syncedAttempts: Int = 0,
    val syncedCorrect: Int = 0,
    val bookmarkUpdatedAtEpochMs: Long = 0L
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerUid: String = "",
    val trackCode: String,
    val score: Int,
    val total: Int,
    val durationSeconds: Int,
    val completedAtEpochMs: Long = System.currentTimeMillis(),
    val summaryNote: String = ""
)

@Entity(tableName = "calc_accuracy", primaryKeys = ["ownerUid", "topicId"])
data class CalcAccuracyEntity(
    val ownerUid: String = "",
    val topicId: String,
    val attempts: Int = 0,
    val correctCount: Int = 0,
    val syncedAttempts: Int = 0,
    val syncedCorrect: Int = 0
)

@Entity(tableName = "expiry_stock")
data class ExpiryStockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerUid: String = "",
    val drugName: String,
    val batchNumber: String,
    val quantity: Int,
    val expiryEpochMs: Long,
    val notes: String = ""
)

@Entity(tableName = "local_ai_cache", primaryKeys = ["ownerUid", "cacheKey"])
data class LocalAiCacheEntity(
    val ownerUid: String = "",
    val cacheKey: String,
    val questionId: String,
    val intent: String,
    val language: String,
    val responseText: String,
    val modelUsed: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerUid: String = "",
    val reportType: String,
    val questionId: String,
    val details: String,
    val synced: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val clientMutationId: String = "",
    val attemptCount: Int = 0,
    val lastError: String = ""
)
