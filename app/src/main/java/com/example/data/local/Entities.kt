package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.AcademicSubject
import com.example.domain.BilingualText
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QuestionItem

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
    val reviewedBy: String = "system_verified_seed",
    val reviewNotes: String = ""
) {
    fun toDomain(): QuestionItem {
        val distractors = buildMap<String, BilingualText> {
            if (distractorAEn.isNotBlank() || distractorAAr.isNotBlank()) put("A", BilingualText(distractorAEn, distractorAAr))
            if (distractorBEn.isNotBlank() || distractorBAr.isNotBlank()) put("B", BilingualText(distractorBEn, distractorBAr))
            if (distractorCEn.isNotBlank() || distractorCAr.isNotBlank()) put("C", BilingualText(distractorCEn, distractorCAr))
            if (distractorDEn.isNotBlank() || distractorDAr.isNotBlank()) put("D", BilingualText(distractorDEn, distractorDAr))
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
            verificationStatus = verificationStatus
        )
    }

    companion object {
        fun fromDomain(
            q: QuestionItem,
            packId: String = "starter_core_v1",
            packVersion: Int = 1,
            reviewedBy: String = "system_verified_seed",
            reviewNotes: String = ""
        ): QuestionEntity = QuestionEntity(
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
            optionA = q.optionA,
            optionB = q.optionB,
            optionC = q.optionC,
            optionD = q.optionD,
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
            reviewNotes = reviewNotes
        )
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
    val status: String, // DRAFT, PENDING_HUMAN_REVIEW, APPROVED, REJECTED, QUARANTINED
    val sourceLicenseSummary: String,
    val contentSha256: String,
    val reviewedBy: String = "",
    val reviewedAtEpochMs: Long = 0L,
    val reviewNotes: String = "",
    val lastSyncedEpochMs: Long = 0L,
    val stagedQuestionsJson: String = "" // Holds unapproved staged pack locally until human sign-off
)

@Entity(tableName = "fsrs_cards")
data class FsrsCardEntity(
    @PrimaryKey val questionId: String,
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
    val correctAttempts: Int = 0
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackCode: String,
    val score: Int,
    val total: Int,
    val durationSeconds: Int,
    val completedAtEpochMs: Long = System.currentTimeMillis(),
    val summaryNote: String = ""
)

@Entity(tableName = "calc_accuracy")
data class CalcAccuracyEntity(
    @PrimaryKey val topicId: String,
    val attempts: Int = 0,
    val correctCount: Int = 0
)

@Entity(tableName = "expiry_stock")
data class ExpiryStockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val drugName: String,
    val batchNumber: String,
    val quantity: Int,
    val expiryEpochMs: Long,
    val notes: String = ""
)

@Entity(tableName = "local_ai_cache")
data class LocalAiCacheEntity(
    @PrimaryKey val cacheKey: String,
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
    val reportType: String, // SCIENTIFIC_ERROR or AI_FLAG
    val questionId: String,
    val details: String,
    val synced: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val clientMutationId: String = "",
    val attemptCount: Int = 0,
    val lastError: String = ""
)
