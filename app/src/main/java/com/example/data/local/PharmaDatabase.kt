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
import com.example.domain.SupplementarySeedQBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        QuestionEntity::class,
        QBankPackEntity::class,
        QBankPackDraftEntity::class,
        CustomDoorEntity::class,
        ReferenceEntryEntity::class,
        FsrsCardEntity::class,
        ExamAttemptEntity::class,
        CalcAccuracyEntity::class,
        ExpiryStockEntity::class,
        LocalAiCacheEntity::class,
        SyncOutboxEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class PharmaDatabase : RoomDatabase() {
    abstract fun dao(): PharmaDao

    companion object {
        @Volatile
        private var INSTANCE: PharmaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN packId TEXT NOT NULL DEFAULT 'starter_core_v1'")
                db.execSQL("ALTER TABLE questions ADD COLUMN packVersion INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE questions ADD COLUMN reviewedBy TEXT NOT NULL DEFAULT 'curated_clinical_seed'")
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN optionsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN displayNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN source TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN hintAr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN typoAlert TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN cardsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN contentSha256 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN updatedScientificBadge TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE questions ADD COLUMN customDoorId TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE qbank_packs ADD COLUMN statusRevision INTEGER NOT NULL DEFAULT 1")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS qbank_pack_drafts (
                        draftId TEXT NOT NULL PRIMARY KEY,
                        targetPackId TEXT NOT NULL,
                        targetPackVersion INTEGER NOT NULL,
                        titleEn TEXT NOT NULL,
                        titleAr TEXT NOT NULL,
                        country TEXT NOT NULL,
                        examTrack TEXT NOT NULL,
                        specialty TEXT NOT NULL,
                        topic TEXT NOT NULL,
                        schemaVersion INTEGER NOT NULL,
                        language TEXT NOT NULL,
                        questionCount INTEGER NOT NULL,
                        chunkCount INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        sourceLicenseSummary TEXT NOT NULL,
                        contentSha256 TEXT NOT NULL,
                        stagedQuestionsJson TEXT NOT NULL,
                        auditWarningsJson TEXT NOT NULL,
                        reviewNotes TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_doors (
                        doorId TEXT NOT NULL PRIMARY KEY,
                        titleAr TEXT NOT NULL,
                        titleEn TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        descriptionEn TEXT NOT NULL,
                        subjectId TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS medical_references (
                        refId TEXT NOT NULL PRIMARY KEY,
                        subjectAr TEXT NOT NULL,
                        title TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        tag TEXT NOT NULL,
                        isMissingAlert INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN provenanceTier TEXT NOT NULL DEFAULT 'CURATED_CLINICAL_SEED'")
                db.execSQL("UPDATE questions SET provenanceTier = 'LEGACY_UNAUDITED_IMPORT', reviewedBy = 'bundled_asset_import' WHERE packId = 'adham_master_2363_v1'")
                db.execSQL("UPDATE questions SET provenanceTier = 'USER_AUTHORED' WHERE packId = 'user_authored_v1'")
                db.execSQL("UPDATE qbank_packs SET reviewedBy = 'bundled_asset_import', reviewNotes = 'Bundled offline archive — structural validation passed; ongoing peer review' WHERE packId = 'adham_master_2363_v1'")
            }
        }

        /**
         * Non-destructive migration v4 -> v5 adding per-UID isolation (ownerUid + composite keys)
         * and sync baseline / bookmark timestamp tracking WITHOUT wiping any existing user data.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN ownerUid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exam_attempts ADD COLUMN ownerUid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE expiry_stock ADD COLUMN ownerUid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_outbox ADD COLUMN ownerUid TEXT NOT NULL DEFAULT ''")

                // 1. Recreate fsrs_cards with composite primary key (ownerUid, questionId) + sync metadata
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS fsrs_cards_v5 (
                        ownerUid TEXT NOT NULL DEFAULT '',
                        questionId TEXT NOT NULL,
                        stability REAL NOT NULL,
                        difficulty REAL NOT NULL,
                        reps INTEGER NOT NULL,
                        lapses INTEGER NOT NULL,
                        state INTEGER NOT NULL,
                        lastReviewEpochMs INTEGER NOT NULL,
                        dueEpochMs INTEGER NOT NULL,
                        isMistake INTEGER NOT NULL,
                        isBookmarked INTEGER NOT NULL,
                        lastCorrect INTEGER NOT NULL,
                        totalAttempts INTEGER NOT NULL,
                        correctAttempts INTEGER NOT NULL,
                        syncedAttempts INTEGER NOT NULL DEFAULT 0,
                        syncedCorrect INTEGER NOT NULL DEFAULT 0,
                        bookmarkUpdatedAtEpochMs INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(ownerUid, questionId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO fsrs_cards_v5 (
                        ownerUid, questionId, stability, difficulty, reps, lapses, state,
                        lastReviewEpochMs, dueEpochMs, isMistake, isBookmarked, lastCorrect,
                        totalAttempts, correctAttempts, syncedAttempts, syncedCorrect, bookmarkUpdatedAtEpochMs
                    )
                    SELECT '', questionId, stability, difficulty, reps, lapses, state,
                           lastReviewEpochMs, dueEpochMs, isMistake, isBookmarked, lastCorrect,
                           totalAttempts, correctAttempts, 0, 0, lastReviewEpochMs
                    FROM fsrs_cards
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE fsrs_cards")
                db.execSQL("ALTER TABLE fsrs_cards_v5 RENAME TO fsrs_cards")

                // 2. Recreate calc_accuracy with composite primary key (ownerUid, topicId) + sync baseline
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS calc_accuracy_v5 (
                        ownerUid TEXT NOT NULL DEFAULT '',
                        topicId TEXT NOT NULL,
                        attempts INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        syncedAttempts INTEGER NOT NULL DEFAULT 0,
                        syncedCorrect INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(ownerUid, topicId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO calc_accuracy_v5 (ownerUid, topicId, attempts, correctCount, syncedAttempts, syncedCorrect)
                    SELECT '', topicId, attempts, correctCount, 0, 0 FROM calc_accuracy
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE calc_accuracy")
                db.execSQL("ALTER TABLE calc_accuracy_v5 RENAME TO calc_accuracy")

                // 3. Recreate custom_doors with composite primary key (ownerUid, doorId)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_doors_v5 (
                        ownerUid TEXT NOT NULL DEFAULT '',
                        doorId TEXT NOT NULL,
                        titleAr TEXT NOT NULL,
                        titleEn TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        descriptionEn TEXT NOT NULL,
                        subjectId TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        PRIMARY KEY(ownerUid, doorId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO custom_doors_v5 (ownerUid, doorId, titleAr, titleEn, descriptionAr, descriptionEn, subjectId, iconKey, createdAtEpochMs)
                    SELECT '', doorId, titleAr, titleEn, descriptionAr, descriptionEn, subjectId, iconKey, createdAtEpochMs
                    FROM custom_doors
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE custom_doors")
                db.execSQL("ALTER TABLE custom_doors_v5 RENAME TO custom_doors")

                // 4. Recreate local_ai_cache with composite primary key (ownerUid, cacheKey)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_ai_cache_v5 (
                        ownerUid TEXT NOT NULL DEFAULT '',
                        cacheKey TEXT NOT NULL,
                        questionId TEXT NOT NULL,
                        intent TEXT NOT NULL,
                        language TEXT NOT NULL,
                        responseText TEXT NOT NULL,
                        modelUsed TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        PRIMARY KEY(ownerUid, cacheKey)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO local_ai_cache_v5 (ownerUid, cacheKey, questionId, intent, language, responseText, modelUsed, createdAtEpochMs)
                    SELECT '', cacheKey, questionId, intent, language, responseText, modelUsed, createdAtEpochMs
                    FROM local_ai_cache
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE local_ai_cache")
                db.execSQL("ALTER TABLE local_ai_cache_v5 RENAME TO local_ai_cache")
            }
        }

        fun getInstance(context: Context): PharmaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaDatabase::class.java,
                    "pharmapath_offline_v1.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(db: PharmaDatabase) {
            ensureSeeded(db, null)
        }

        suspend fun ensureSeeded(db: PharmaDatabase, context: Context?) = withContext(Dispatchers.IO) {
            val dao = db.dao()
            val now = System.currentTimeMillis()

            if (dao.getPackById("starter_core_v1") == null) {
                val seedItems = SeedQBank.all.map {
                    it.copy(provenanceTier = com.example.domain.ContentProvenanceTier.CURATED_CLINICAL_SEED)
                }
                val checksum = QBankPackEngine.computePackChecksum(seedItems)
                dao.commitVerifiedPackAtomic(
                    pack = QBankPackEntity(
                        packId = "starter_core_v1",
                        titleEn = "Al-Adham Core Starter Pack (Yemen / GCC / Global)",
                        titleAr = "الحزمة التأسيسية الأساسية (اليمن والخليج والعالم)",
                        country = "GLOBAL_MENA",
                        examTrack = "MULTI_TRACK",
                        specialty = "Pharmacy Core",
                        topic = "Academic Core",
                        packVersion = 1,
                        schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                        language = "bilingual",
                        questionCount = seedItems.size,
                        chunkCount = 2,
                        status = ContentReviewStatus.APPROVED,
                        sourceLicenseSummary = "OpenFDA / DailyMed + WHO EML + Yemen Law 26/2002",
                        contentSha256 = checksum,
                        reviewedBy = "curated_clinical_seed",
                        reviewedAtEpochMs = now,
                        reviewNotes = "Curated starter bank with explicit pharmacology references",
                        lastSyncedEpochMs = now
                    ),
                    approvedQuestions = seedItems.map {
                        QuestionEntity.fromDomain(
                            q = it,
                            packId = "starter_core_v1",
                            reviewedBy = "curated_clinical_seed",
                            provenanceTier = com.example.domain.ContentProvenanceTier.CURATED_CLINICAL_SEED
                        )
                    }
                )
            }

            if (dao.getPackById("adham_supplementary_v1") == null) {
                val supItems = SupplementarySeedQBank.all.map {
                    it.copy(provenanceTier = com.example.domain.ContentProvenanceTier.CURATED_CLINICAL_SEED)
                }
                val supChecksum = QBankPackEngine.computePackChecksum(supItems)
                dao.commitVerifiedPackAtomic(
                    pack = QBankPackEntity(
                        packId = "adham_supplementary_v1",
                        titleEn = "Al-Adham University Subjects & Rx/Lab Expansion",
                        titleAr = "ملحق التوسعة الأكاديمية وقراءة الوصفات والفحوصات",
                        country = "GLOBAL_MENA",
                        examTrack = "MULTI_TRACK",
                        specialty = "Organic, Micro, Rx & Labs",
                        topic = "Organic Chem, Microbiology, Rx Reading, Lab Values, Calc, OTC",
                        packVersion = 1,
                        schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                        language = "bilingual",
                        questionCount = supItems.size,
                        chunkCount = 2,
                        status = ContentReviewStatus.APPROVED,
                        sourceLicenseSummary = "ISMP Safety + ADA + Jawetz + Wilson & Gisvold + Ansel",
                        contentSha256 = supChecksum,
                        reviewedBy = "curated_clinical_seed",
                        reviewedAtEpochMs = now,
                        reviewNotes = "Curated supplementary academic doors bank",
                        lastSyncedEpochMs = now
                    ),
                    approvedQuestions = supItems.map {
                        QuestionEntity.fromDomain(
                            q = it,
                            packId = "adham_supplementary_v1",
                            reviewedBy = "curated_clinical_seed",
                            provenanceTier = com.example.domain.ContentProvenanceTier.CURATED_CLINICAL_SEED
                        )
                    }
                )
            }

            val bundledRefs = mutableListOf<ReferenceEntryEntity>()
            if (context != null && dao.getPackById("adham_master_2363_v1") == null) {
                val parsed = runCatching { AssetsQBankSeeder.parseFromAssets(context) }.getOrNull()
                if (parsed != null && parsed.questions.isNotEmpty()) {
                    bundledRefs.addAll(parsed.references)
                    val masterSha = QBankPackEngine.computePackChecksum(parsed.questions.map { it.toDomain() })
                    dao.commitVerifiedPackAtomic(
                        pack = QBankPackEntity(
                            packId = "adham_master_2363_v1",
                            titleEn = "Al-Adham Pharma Master QBank (2,363 Imported MCQs)",
                            titleAr = "بنك الأدهم فارما الشامل (2,363 سؤالاً — أرشيف مستورد)",
                            country = "YEMEN_KSA_GCC",
                            examTrack = "MULTI_TRACK",
                            specialty = "Full Pharmacy Curriculum & SPLE",
                            topic = "14 Pharmacy Subjects + SPLE 1000Q + Law 26/2002",
                            packVersion = 1,
                            schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
                            language = "bilingual",
                            questionCount = parsed.questions.size,
                            chunkCount = (parsed.questions.size + 99) / 100,
                            status = ContentReviewStatus.APPROVED,
                            sourceLicenseSummary = "Al-Adham Legacy Archive (Katzung, Lippincott, Radwan, Law 26/2002, SPLE 1000Q)",
                            contentSha256 = masterSha,
                            reviewedBy = "bundled_asset_import",
                            reviewedAtEpochMs = now,
                            reviewNotes = "Bundled offline archive — structural validation passed; ongoing clinical peer review",
                            lastSyncedEpochMs = now
                        ),
                        approvedQuestions = parsed.questions
                    )
                }
            }

            if (dao.getReferenceCount() == 0 || bundledRefs.isNotEmpty()) {
                val allRefs = (bundledRefs + SupplementarySeedQBank.defaultReferences).distinctBy { it.refId }
                if (allRefs.isNotEmpty()) {
                    dao.insertReferences(allRefs)
                }
            }
        }

        fun validateJsonBatchForHumanReview(
            jsonText: String,
            existingQuestionIds: Set<String> = emptySet()
        ): BatchValidationReport = QBankPackEngine.parseAndValidateBatch(jsonText, existingQuestionIds)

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
