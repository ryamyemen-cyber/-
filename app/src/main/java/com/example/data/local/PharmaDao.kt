package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmaDao {
    // Questions — shared curriculum packs (ownerUid = '') plus the signed-in user's own authored questions
    @Query("SELECT * FROM questions WHERE verificationStatus = 'APPROVED' AND (ownerUid = '' OR ownerUid = :uid) ORDER BY id ASC")
    fun observeQuestions(uid: String = ""): Flow<List<QuestionEntity>>

    @Query("SELECT id FROM questions WHERE ownerUid = '' OR ownerUid = :uid")
    suspend fun getAllQuestionIds(uid: String = ""): List<String>

    @Query("SELECT * FROM questions WHERE packId = :packId")
    suspend fun getQuestionsByPackId(packId: String): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE verificationStatus = 'APPROVED' AND (ownerUid = '' OR ownerUid = :uid)")
    suspend fun getQuestionCount(uid: String = ""): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(items: List<QuestionEntity>)

    @Query("UPDATE questions SET verificationStatus = :status WHERE id = :questionId")
    suspend fun updateQuestionStatus(questionId: String, status: String)

    @Query("DELETE FROM questions WHERE packId = :packId")
    suspend fun deleteQuestionsByPackId(packId: String)

    // Approved / Quarantined QBank Packs
    @Query("SELECT * FROM qbank_packs ORDER BY lastSyncedEpochMs DESC, packId ASC")
    fun observeAllPacks(): Flow<List<QBankPackEntity>>

    @Query("SELECT * FROM qbank_packs WHERE packId = :packId LIMIT 1")
    suspend fun getPackById(packId: String): QBankPackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: QBankPackEntity)

    @Query("UPDATE qbank_packs SET status = :status, reviewedBy = :reviewedBy, reviewedAtEpochMs = :reviewedAt, reviewNotes = :notes, statusRevision = statusRevision + 1 WHERE packId = :packId")
    suspend fun updatePackReviewState(
        packId: String,
        status: String,
        reviewedBy: String,
        reviewedAt: Long,
        notes: String
    )

    // Draft / Pending Human Review Packs (isolated from active learner QBank)
    @Query("SELECT * FROM qbank_pack_drafts ORDER BY updatedAtEpochMs DESC")
    fun observeAllDrafts(): Flow<List<QBankPackDraftEntity>>

    @Query("SELECT * FROM qbank_pack_drafts WHERE draftId = :draftId LIMIT 1")
    suspend fun getDraftById(draftId: String): QBankPackDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: QBankPackDraftEntity)

    @Query("DELETE FROM qbank_pack_drafts WHERE draftId = :draftId")
    suspend fun deleteDraft(draftId: String)

    /**
     * Atomic safe pack upgrade: replaces questions for packId ONLY AFTER all chunks
     * have already been downloaded, parsed, and SHA-256 verified in memory.
     * NEVER touches or resets fsrs_cards; preserves historical user FSRS & flags
     * "updatedScientificBadge" if a question's correctKey changed!
     */
    @Transaction
    suspend fun commitVerifiedPackAtomic(
        pack: QBankPackEntity,
        approvedQuestions: List<QuestionEntity>
    ) {
        val existingById = getQuestionsByPackId(pack.packId).associateBy { it.id }
        val flaggedQuestions = approvedQuestions.map { incoming ->
            val old = existingById[incoming.id]
            if (old != null && !old.correctKey.equals(incoming.correctKey, ignoreCase = true)) {
                incoming.copy(updatedScientificBadge = "تم تحديث الإجابة / تنبيه علمي")
            } else {
                incoming
            }
        }
        deleteQuestionsByPackId(pack.packId)
        flaggedQuestions.chunked(400).forEach { batch ->
            insertQuestions(batch)
        }
        upsertPack(pack)
    }

    // Custom Extensible Doors (strictly per-UID)
    @Query("SELECT * FROM custom_doors WHERE ownerUid = :uid ORDER BY createdAtEpochMs ASC")
    fun observeCustomDoors(uid: String): Flow<List<CustomDoorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomDoor(door: CustomDoorEntity)

    @Query("DELETE FROM custom_doors WHERE ownerUid = :uid AND doorId = :doorId")
    suspend fun deleteCustomDoor(uid: String, doorId: String)

    // Offline Medical & Scientific References
    @Query("SELECT * FROM medical_references ORDER BY subjectAr ASC, title ASC")
    fun observeReferences(): Flow<List<ReferenceEntryEntity>>

    @Query("SELECT COUNT(*) FROM medical_references")
    suspend fun getReferenceCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReferences(items: List<ReferenceEntryEntity>)

    // FSRS Cards & Progress (strictly per-UID)
    @Query("SELECT * FROM fsrs_cards WHERE ownerUid = :uid")
    fun observeFsrsCards(uid: String): Flow<List<FsrsCardEntity>>

    @Query("SELECT * FROM fsrs_cards WHERE ownerUid = :uid AND questionId = :questionId LIMIT 1")
    suspend fun getFsrsCard(uid: String, questionId: String): FsrsCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsCard(card: FsrsCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsCards(cards: List<FsrsCardEntity>)

    // Exam Attempts (strictly per-UID)
    @Query("SELECT * FROM exam_attempts WHERE ownerUid = :uid ORDER BY completedAtEpochMs DESC LIMIT 30")
    fun observeExamAttempts(uid: String): Flow<List<ExamAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempts(attempts: List<ExamAttemptEntity>)

    // Calculations Accuracy (strictly per-UID)
    @Query("SELECT * FROM calc_accuracy WHERE ownerUid = :uid")
    fun observeCalcAccuracy(uid: String): Flow<List<CalcAccuracyEntity>>

    @Query("SELECT * FROM calc_accuracy WHERE ownerUid = :uid AND topicId = :topicId LIMIT 1")
    suspend fun getCalcAccuracy(uid: String, topicId: String): CalcAccuracyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalcAccuracy(entry: CalcAccuracyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalcAccuracies(entries: List<CalcAccuracyEntity>)

    // FEFO Pharmacy Expiry & Stock Tracker (strictly per-UID)
    @Query("SELECT * FROM expiry_stock WHERE ownerUid = :uid ORDER BY expiryEpochMs ASC")
    fun observeExpiryStock(uid: String): Flow<List<ExpiryStockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpiryStock(entry: ExpiryStockEntity)

    @Query("DELETE FROM expiry_stock WHERE ownerUid = :uid AND id = :id")
    suspend fun deleteExpiryStock(uid: String, id: Long)

    // Local Semantic AI Cache (strictly per-UID)
    @Query("SELECT * FROM local_ai_cache WHERE ownerUid = :uid AND cacheKey = :key LIMIT 1")
    suspend fun getCachedAiResponse(uid: String, key: String): LocalAiCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedAiResponse(entry: LocalAiCacheEntity)

    @Query("SELECT COUNT(*) FROM local_ai_cache WHERE ownerUid = :uid")
    suspend fun getAiCacheCount(uid: String): Int

    // Offline Sync Outbox (strictly per-UID)
    @Query("SELECT * FROM sync_outbox WHERE ownerUid = :uid ORDER BY createdAtEpochMs DESC")
    fun observeOutbox(uid: String): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox WHERE ownerUid = :uid AND synced = 0")
    suspend fun getUnsyncedOutbox(uid: String): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE ownerUid = :uid AND synced = 0")
    suspend fun getUnsyncedOutboxCount(uid: String): Int

    @Query("SELECT * FROM sync_outbox WHERE ownerUid = :uid AND clientMutationId = :mutationId LIMIT 1")
    suspend fun findOutboxByMutationId(uid: String, mutationId: String): SyncOutboxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutboxItem(item: SyncOutboxEntity): Long

    @Query("UPDATE sync_outbox SET synced = 1, lastError = '' WHERE ownerUid = :uid AND id = :id")
    suspend fun markOutboxSynced(uid: String, id: Long)

    @Query("UPDATE sync_outbox SET attemptCount = attemptCount + 1, lastError = :error WHERE ownerUid = :uid AND id = :id")
    suspend fun recordOutboxFailure(uid: String, id: Long, error: String)

    // One-time non-destructive migration helper claiming legacy pre-v5 unowned rows for the upgrading user ONLY
    @Query("UPDATE fsrs_cards SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyFsrsCards(uid: String)

    @Query("UPDATE exam_attempts SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyExamAttempts(uid: String)

    @Query("UPDATE calc_accuracy SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyCalcAccuracy(uid: String)

    @Query("UPDATE expiry_stock SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyExpiryStock(uid: String)

    @Query("UPDATE custom_doors SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyCustomDoors(uid: String)

    @Query("UPDATE sync_outbox SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacySyncOutbox(uid: String)

    @Query("UPDATE local_ai_cache SET ownerUid = :uid WHERE ownerUid = ''")
    suspend fun claimLegacyLocalAiCache(uid: String)

    @Query("UPDATE questions SET ownerUid = :uid WHERE ownerUid = '' AND provenanceTier = 'USER_AUTHORED'")
    suspend fun claimLegacyUserAuthoredQuestions(uid: String)

    @Transaction
    suspend fun claimLegacyPersonalDataForUser(uid: String) {
        if (uid.isBlank()) return
        claimLegacyFsrsCards(uid)
        claimLegacyExamAttempts(uid)
        claimLegacyCalcAccuracy(uid)
        claimLegacyExpiryStock(uid)
        claimLegacyCustomDoors(uid)
        claimLegacySyncOutbox(uid)
        claimLegacyLocalAiCache(uid)
        claimLegacyUserAuthoredQuestions(uid)
    }
}
