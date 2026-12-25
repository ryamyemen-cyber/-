package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.BatchValidationReport
import com.example.domain.ContentReviewStatus
import com.example.domain.QBankPackEngine
import com.example.domain.SeedQBank

@Database(
    entities = [
        QuestionEntity::class,
        QBankPackEntity::class,
        FsrsCardEntity::class,
        ExamAttemptEntity::class,
        CalcAccuracyEntity::class,
        ExpiryStockEntity::class,
        LocalAiCacheEntity::class,
        SyncOutboxEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PharmaDatabase : RoomDatabase() {
    abstract fun dao(): PharmaDao

    companion object {
        @Volatile
        private var INSTANCE: PharmaDatabase? = null

        /**
         * Non-destructive migration from v1 -> v2 preserving ALL existing questions,
         * FSRS-6 progress, exam attempts, calculation stats, FEFO stock, AI cache, and outbox rows.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN packId TEXT NOT NULL DEFAULT 'starter_core_v1'")
                db.execSQL("ALTER TABLE questions ADD COLUMN packVersion INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE questions ADD COLUMN reviewedBy TEXT NOT NULL DEFAULT 'system_verified_seed'")
                db.execSQL("ALTER TABLE questions ADD COLUMN reviewNotes TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN clientMutationId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN attemptCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN lastError TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS qbank_packs (
                        packId TEXT NOT NULL PRIMARY KEY,
                        titleEn TEXT NOT NULL,
                        titleAr TEXT NOT NULL,
                        country TEXT NOT NULL,
                        examTrack TEXT NOT NULL,
                        specialty TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        packVersion INTEGER NOT NULL,
                        schemaVersion INTEGER NOT NULL,
                        language TEXT NOT NULL,
                        questionCount INTEGER NOT NULL,
                        chunkCount INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        sourceLicenseSummary TEXT NOT NULL,
                        contentSha256 TEXT NOT NULL,
                        reviewedBy TEXT NOT NULL,
                        reviewedAtEpochMs INTEGER NOT NULL,
                        reviewNotes TEXT NOT NULL,
                        lastSyncedEpochMs INTEGER NOT NULL,
                        stagedQuestionsJson TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PharmaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaDatabase::class.java,
                    "pharmapath_offline_v1.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(db: PharmaDatabase) {
            val dao = db.dao()
            if (dao.getQuestionCount() == 0) {
                val seedItems = SeedQBank.all
                val checksum = QBankPackEngine.computePackChecksum(seedItems)
                dao.commitVerifiedPackAtomic(
                    pack = QBankPackEntity(
                        packId = "starter_core_v1",
                        titleEn = "PharmaPath Core Starter Pack (Yemen / GCC / Global)",
                        titleAr = "الحزمة التأسيسية الأساسية (اليمن والخليج والعالم)",
                        country = "GLOBAL_MENA",
                        examTrack = "MULTI_TRACK",
                        specialty = "Pharmacy Core",
                        topic = "9 Academic Subjects",
                        packVersion = 1,
                        schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                        language = "bilingual",
                        questionCount = seedItems.size,
                        chunkCount = 2,
                        status = ContentReviewStatus.APPROVED,
                        sourceLicenseSummary = "OpenFDA / DailyMed (Public Domain) + WHO EML + StatPearls (CC BY 4.0) + Yemen Law 26/2002",
                        contentSha256 = checksum,
                        reviewedBy = "system_verified_seed",
                        reviewedAtEpochMs = System.currentTimeMillis(),
                        reviewNotes = "Pre-bundled verified starter pack",
                        lastSyncedEpochMs = System.currentTimeMillis()
                    ),
                    approvedQuestions = seedItems.map { QuestionEntity.fromDomain(it) }
                )
            }
        }

        /**
         * Validates a pasted JSON batch via QBankPackEngine.
         * Never auto-approves; returns BatchValidationReport with PENDING_HUMAN_REVIEW items and full error report.
         */
        fun validateJsonBatchForHumanReview(
            jsonText: String,
            existingQuestionIds: Set<String> = emptySet()
        ): BatchValidationReport = QBankPackEngine.parseAndValidateBatch(jsonText, existingQuestionIds)

        /**
         * Backwards-compatible helper returning Result<List<QuestionEntity>> in PENDING_HUMAN_REVIEW state.
         */
        fun parseVerifiedJsonBatch(
            jsonText: String,
            existingQuestionIds: Set<String> = emptySet()
        ): Result<List<QuestionEntity>> {
            val report = validateJsonBatchForHumanReview(jsonText, existingQuestionIds)
            if (!report.isValid) {
                val msg = buildList {
                    if (report.duplicateIds.isNotEmpty()) {
                        add("Duplicate question IDs rejected: ${report.duplicateIds.joinToString(", ")}")
                    }
                    addAll(report.errors)
                }.joinToString(" | ")
                return Result.failure(IllegalArgumentException(msg))
            }
            return Result.success(
                report.validQuestions.map {
                    QuestionEntity.fromDomain(
                        q = it.copy(verificationStatus = ContentReviewStatus.PENDING_HUMAN_REVIEW),
                        packId = "staged_import",
                        packVersion = 1,
                        reviewedBy = "",
                        reviewNotes = ""
                    )
                }
            )
        }
    }
}
