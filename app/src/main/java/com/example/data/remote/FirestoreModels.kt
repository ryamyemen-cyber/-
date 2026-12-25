package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "CANDIDATE",
    val selectedTrack: String = "YEMEN_SANAA",
    val preferredLang: String = "ar",
    val targetExamDateEpoch: Long = 0L,
    val answeredCount: Long = 0L,
    val correctCount: Long = 0L,
    val fsrsDueCount: Long = 0L,
    val streakDays: Long = 1L,
    val proPlan: String = "FREE",
    val proExpiresAtEpoch: Long = 0L,
    val redeemedVoucherCode: String = "",
    val mistakeIds: List<String> = emptyList(),
    val bookmarkedIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErrorReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val reportType: String = "SCIENTIFIC_ERROR",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoucherDoc(
    @DocumentId val id: String = "",
    val planType: String = "EXAM_PASS_3M",
    val durationDays: Long = 90L,
    val ambassadorCode: String = "",
    val status: String = "ACTIVE",
    val createdBy: String = "",
    val redeemedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val redeemedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCacheDoc(
    @DocumentId val id: String = "",
    val questionId: String = "",
    val intent: String = "",
    val language: String = "ar",
    val contextHash: String = "",
    val responseText: String = "",
    val modelUsed: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QBankPackDoc(
    @DocumentId val id: String = "",
    val packId: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val country: String = "",
    val examTrack: String = "",
    val specialty: String = "",
    val topic: String = "",
    val packVersion: Long = 1L,
    val schemaVersion: Long = 1L,
    val language: String = "bilingual",
    val questionCount: Long = 0L,
    val chunkCount: Long = 1L,
    val status: String = "PENDING_HUMAN_REVIEW",
    val statusRevision: Long = 1L,
    val sourceLicenseSummary: String = "",
    val contentSha256: String = "",
    val createdBy: String = "",
    val reviewedBy: String = "",
    val reviewNotes: String = "",
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QBankPackStatusDoc(
    @DocumentId val id: String = "",
    val packId: String = "",
    val activeVersion: Long = 1L,
    val status: String = "APPROVED",
    val statusRevision: Long = 1L,
    val reviewedBy: String = "",
    val reviewNotes: String = "",
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QBankPackChunkDoc(
    @DocumentId val id: String = "",
    val packId: String = "",
    val packVersion: Long = 1L,
    val schemaVersion: Long = 1L,
    val chunkIndex: Long = 0L,
    val questionCount: Long = 0L,
    val chunkSha256: String = "",
    val questionsJson: String = "",
    val packStatus: String = "APPROVED",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySyncSnapshotDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val schemaVersion: Long = 1L,
    val cardsJson: String = "[]",
    val calcJson: String = "[]",
    val attemptsJson: String = "[]",
    val cardCount: Long = 0L,
    val totalCardCount: Long = 0L,
    val pageCount: Long = 1L,
    val revision: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
