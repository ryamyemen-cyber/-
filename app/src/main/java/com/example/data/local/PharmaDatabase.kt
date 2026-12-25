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
    version = 4,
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

        /**
         * Non-destructive migration v2 -> v3 preserving ALL questions, FSRS-6 progress, exam attempts,
         * calculations stats, FEFO stock, AI cache, and outbox rows while adding drafts, custom doors,
         * medical references, and 2..N bilingual question fields.
         */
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

        /**
         * Non-destructive migration v3 -> v4 adding explicit provenanceTier and normalizing
         * provenance metadata for bundled imported archives vs curated seeds.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN provenanceTier TEXT NOT NULL DEFAULT 'CURATED_CLINICAL_SEED'")
                db.execSQL("UPDATE questions SET provenanceTier = 'LEGACY_UNAUDITED_IMPORT', reviewedBy = 'bundled_asset_import' WHERE packId = 'adham_master_2363_v1'")
                db.execSQL("UPDATE questions SET provenanceTier = 'USER_AUTHORED' WHERE packId = 'user_authored_v1'")
                db.execSQL("UPDATE qbank_packs SET reviewedBy = 'bundled_asset_import', reviewNotes = 'Bundled offline archive — structural validation passed; ongoing peer review' WHERE packId = 'adham_master_2363_v1'")
            }
        }

        fun getInstance(context: Context): PharmaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaDatabase::class.java,
                    "pharmapath_offline_v1.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun ensureSeeded(db: PharmaDatabase) {
            ensureSeeded(db, null)
        }

        suspend fun ensureSeeded(db: PharmaDatabase, context: Context?) {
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
