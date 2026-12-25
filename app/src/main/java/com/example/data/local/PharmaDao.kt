package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmaDao {
    // Questions — strictly APPROVED items are exposed to learners
    @Query("SELECT * FROM questions WHERE verificationStatus = 'APPROVED' ORDER BY id ASC")
    fun observeQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT id FROM questions")
    suspend fun getAllQuestionIds(): List<String>

    @Query("SELECT COUNT(*) FROM questions WHERE verificationStatus = 'APPROVED'")
    suspend fun getQuestionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(items: List<QuestionEntity>)

    @Query("UPDATE questions SET verificationStatus = :status WHERE id = :questionId")
    suspend fun updateQuestionStatus(questionId: String, status: String)

    @Query("DELETE FROM questions WHERE packId = :packId")
    suspend fun deleteQuestionsByPackId(packId: String)

    // QBank Packs (Cloud-synced + Local Human Review Staging)
    @Query("SELECT * FROM qbank_packs ORDER BY lastSyncedEpochMs DESC, packId ASC")
    fun observeAllPacks(): Flow<List<QBankPackEntity>>

    @Query("SELECT * FROM qbank_packs WHERE packId = :packId LIMIT 1")
    suspend fun getPackById(packId: String): QBankPackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: QBankPackEntity)

    @Query("UPDATE qbank_packs SET status = :status, reviewedBy = :reviewedBy, reviewedAtEpochMs = :reviewedAt, reviewNotes = :notes WHERE packId = :packId")
    suspend fun updatePackReviewState(
        packId: String,
        status: String,
        reviewedBy: String,
        reviewedAt: Long,
        notes: String
    )

    /**
     * Atomic safe pack upgrade: replaces questions for packId ONLY AFTER all chunks
     * have already been downloaded, parsed, and SHA-256 verified in memory.
     * If anything fails before this transaction, the previous local version stays intact.
     */
    @Transaction
    suspend fun commitVerifiedPackAtomic(
        pack: QBankPackEntity,
        approvedQuestions: List<QuestionEntity>
    ) {
        deleteQuestionsByPackId(pack.packId)
        insertQuestions(approvedQuestions)
        upsertPack(pack)
    }

    // FSRS Cards & Progress
    @Query("SELECT * FROM fsrs_cards")
    fun observeFsrsCards(): Flow<List<FsrsCardEntity>>

    @Query("SELECT * FROM fsrs_cards WHERE questionId = :questionId")
    suspend fun getFsrsCard(questionId: String): FsrsCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFsrsCard(card: FsrsCardEntity)

    // Exam Attempts
    @Query("SELECT * FROM exam_attempts ORDER BY completedAtEpochMs DESC LIMIT 30")
    fun observeExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity)

    // Calculations Accuracy
    @Query("SELECT * FROM calc_accuracy")
    fun observeCalcAccuracy(): Flow<List<CalcAccuracyEntity>>

    @Query("SELECT * FROM calc_accuracy WHERE topicId = :topicId")
    suspend fun getCalcAccuracy(topicId: String): CalcAccuracyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalcAccuracy(entry: CalcAccuracyEntity)

    // FEFO Pharmacy Expiry & Stock Tracker
    @Query("SELECT * FROM expiry_stock ORDER BY expiryEpochMs ASC")
    fun observeExpiryStock(): Flow<List<ExpiryStockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpiryStock(entry: ExpiryStockEntity)

    @Query("DELETE FROM expiry_stock WHERE id = :id")
    suspend fun deleteExpiryStock(id: Long)

    // Local Semantic AI Cache
    @Query("SELECT * FROM local_ai_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getCachedAiResponse(key: String): LocalAiCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedAiResponse(entry: LocalAiCacheEntity)

    @Query("SELECT COUNT(*) FROM local_ai_cache")
    suspend fun getAiCacheCount(): Int

    // Offline Sync Outbox (idempotent retry queue for error reports & offline writes)
    @Query("SELECT * FROM sync_outbox ORDER BY createdAtEpochMs DESC")
    fun observeOutbox(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox WHERE synced = 0")
    suspend fun getUnsyncedOutbox(): List<SyncOutboxEntity>

    @Query("SELECT * FROM sync_outbox WHERE clientMutationId = :mutationId LIMIT 1")
    suspend fun findOutboxByMutationId(mutationId: String): SyncOutboxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOutboxItem(item: SyncOutboxEntity): Long

    @Query("UPDATE sync_outbox SET synced = 1, lastError = '' WHERE id = :id")
    suspend fun markOutboxSynced(id: Long)

    @Query("UPDATE sync_outbox SET attemptCount = attemptCount + 1, lastError = :error WHERE id = :id")
    suspend fun recordOutboxFailure(id: Long, error: String)
}
