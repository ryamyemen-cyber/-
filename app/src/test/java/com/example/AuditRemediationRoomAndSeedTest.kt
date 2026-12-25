package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.CustomDoorEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.ExpiryStockEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.LocalAiCacheEntity
import com.example.data.local.PharmaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.SyncOutboxEntity
import com.example.domain.AcademicSubject
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QBankPackEngine
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditAgent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuditRemediationRoomAndSeedTest {

    @Test
    fun `legacy archive seeding tags LEGACY_UNAUDITED_IMPORT and keeps Arabic out of rationaleCorrectEn`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            PharmaDatabase.ensureSeeded(db, context)
            val dao = db.dao()
            val questions = dao.observeQuestions().first().map { it.toDomain() }

            val legacyQuestions = questions.filter { it.provenanceTier == ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT }
            assertTrue("Expected legacy archive items to be tagged LEGACY_UNAUDITED_IMPORT", legacyQuestions.size >= 2000)

            val arabicRegex = Regex("[\\u0600-\\u06FF]")
            val contaminated = legacyQuestions.filter { arabicRegex.containsMatchIn(it.rationaleCorrectEn) }
            assertTrue(
                "Expected 0 legacy items with Arabic text in rationaleCorrectEn, found ${contaminated.size}",
                contaminated.isEmpty()
            )

            val pack = dao.getPackById("adham_master_2363_v1")!!
            assertTrue("Dummy colon placeholder hash should be replaced with 64-char SHA-256", pack.contentSha256.length == 64)

            val audit = ScientificAuditAgent.runFullAudit(
                questions = questions,
                packs = dao.observeAllPacks().first(),
                drafts = dao.observeAllDrafts().first(),
                references = dao.observeReferences().first()
            )
            assertEquals(legacyQuestions.size, audit.legacyImportCount)
            assertTrue(audit.curatedSeedCount > 0)
            assertTrue(audit.findingsAr.any { it.contains("أرشيف مستورد") })
        } finally {
            db.close()
        }
    }

    @Test
    fun `cross-draft questionId collision is rejected across pending drafts`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val draft1Json = """
                [
                  {
                    "id": "DRAFT-DUP-777",
                    "subject": "pharmacology",
                    "en": "First draft question stem with valid length?",
                    "options": [{"k": "A", "en": "Alpha"}, {"k": "B", "en": "Beta"}],
                    "correctIndex": 0,
                    "summary": "Alpha rationale",
                    "source": "Ref"
                  }
                ]
            """.trimIndent()
            val firstParsed = QBankPackEngine.parseAndValidateBatch(draft1Json)
            assertTrue(firstParsed.isValid)

            dao.upsertDraft(
                QBankPackDraftEntity(
                    draftId = "draft_1",
                    targetPackId = "pack_a",
                    targetPackVersion = 1,
                    titleEn = "Pack A",
                    titleAr = "حزمة أ",
                    country = "YEMEN",
                    examTrack = "YEMEN_SANAA",
                    specialty = "Pharmacology",
                    topic = "Core",
                    schemaVersion = 1,
                    language = "bilingual",
                    questionCount = 1,
                    chunkCount = 1,
                    status = ContentReviewStatus.PENDING_HUMAN_REVIEW,
                    sourceLicenseSummary = "Ref",
                    contentSha256 = firstParsed.contentSha256,
                    stagedQuestionsJson = QBankPackEngine.serializeQuestionsCanonical(firstParsed.validQuestions)
                )
            )

            val pendingIds = dao.observeAllDrafts().first()
                .filter { it.status != ContentReviewStatus.REJECTED }
                .flatMap { draft -> QBankPackEngine.parseAndValidateBatch(draft.stagedQuestionsJson).validQuestions.map { it.id } }
                .toSet()

            val knownIds = dao.getAllQuestionIds().toSet() + pendingIds
            val secondReport = QBankPackEngine.parseAndValidateBatch(draft1Json, existingQuestionIds = knownIds)
            assertFalse("Expected duplicate ID in pending draft to fail validation", secondReport.isValid)
            assertTrue("DRAFT-DUP-777" in secondReport.duplicateIds)
        } finally {
            db.close()
        }
    }

    @Test
    fun `Room MIGRATION_3_4 and MIGRATION_4_5 preserve all existing personal data non-destructively`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_3_4_5.db"
        context.deleteDatabase(dbName)

        // Create genuine v3 SQLite schema with all user tables populated
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS questions (
                                id TEXT NOT NULL PRIMARY KEY, subjectId TEXT NOT NULL, fipClusterId TEXT NOT NULL, fipDomain TEXT NOT NULL,
                                examTracksCsv TEXT NOT NULL, bloomLevel TEXT NOT NULL, difficulty TEXT NOT NULL, hasCalculation INTEGER NOT NULL,
                                stemEn TEXT NOT NULL, stemArSummary TEXT NOT NULL, optionA TEXT NOT NULL, optionB TEXT NOT NULL,
                                optionC TEXT NOT NULL, optionD TEXT NOT NULL, correctKey TEXT NOT NULL, rationaleCorrectEn TEXT NOT NULL,
                                rationaleCorrectAr TEXT NOT NULL, distractorAEn TEXT NOT NULL, distractorAAr TEXT NOT NULL,
                                distractorBEn TEXT NOT NULL, distractorBAr TEXT NOT NULL, distractorCEn TEXT NOT NULL, distractorCAr TEXT NOT NULL,
                                distractorDEn TEXT NOT NULL, distractorDAr TEXT NOT NULL, evidenceQuote TEXT NOT NULL,
                                referenceCitation TEXT NOT NULL, verificationStatus TEXT NOT NULL, packId TEXT NOT NULL, packVersion INTEGER NOT NULL,
                                reviewedBy TEXT NOT NULL, reviewNotes TEXT NOT NULL, optionsJson TEXT NOT NULL, displayNumber TEXT NOT NULL,
                                source TEXT NOT NULL, hintAr TEXT NOT NULL, typoAlert TEXT NOT NULL, cardsJson TEXT NOT NULL,
                                contentSha256 TEXT NOT NULL, updatedScientificBadge TEXT NOT NULL, customDoorId TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS fsrs_cards (
                                questionId TEXT NOT NULL PRIMARY KEY, stability REAL NOT NULL, difficulty REAL NOT NULL,
                                reps INTEGER NOT NULL, lapses INTEGER NOT NULL, state INTEGER NOT NULL,
                                lastReviewEpochMs INTEGER NOT NULL, dueEpochMs INTEGER NOT NULL,
                                isMistake INTEGER NOT NULL, isBookmarked INTEGER NOT NULL, lastCorrect INTEGER NOT NULL,
                                totalAttempts INTEGER NOT NULL, correctAttempts INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS qbank_packs (
                                packId TEXT NOT NULL PRIMARY KEY, titleEn TEXT NOT NULL, titleAr TEXT NOT NULL, country TEXT NOT NULL,
                                examTrack TEXT NOT NULL, specialty TEXT NOT NULL, topic TEXT NOT NULL, packVersion INTEGER NOT NULL,
                                schemaVersion INTEGER NOT NULL, language TEXT NOT NULL, questionCount INTEGER NOT NULL, chunkCount INTEGER NOT NULL,
                                status TEXT NOT NULL, sourceLicenseSummary TEXT NOT NULL, contentSha256 TEXT NOT NULL, reviewedBy TEXT NOT NULL,
                                reviewedAtEpochMs INTEGER NOT NULL, reviewNotes TEXT NOT NULL, lastSyncedEpochMs INTEGER NOT NULL,
                                stagedQuestionsJson TEXT NOT NULL, statusRevision INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS exam_attempts (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, trackCode TEXT NOT NULL, score INTEGER NOT NULL,
                                total INTEGER NOT NULL, durationSeconds INTEGER NOT NULL, completedAtEpochMs INTEGER NOT NULL, summaryNote TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS calc_accuracy (
                                topicId TEXT NOT NULL PRIMARY KEY, attempts INTEGER NOT NULL, correctCount INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS custom_doors (
                                doorId TEXT NOT NULL PRIMARY KEY, titleAr TEXT NOT NULL, titleEn TEXT NOT NULL,
                                descriptionAr TEXT NOT NULL, descriptionEn TEXT NOT NULL, subjectId TEXT NOT NULL,
                                iconKey TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS expiry_stock (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, drugName TEXT NOT NULL, batchNumber TEXT NOT NULL,
                                quantity INTEGER NOT NULL, expiryEpochMs INTEGER NOT NULL, notes TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS local_ai_cache (
                                cacheKey TEXT NOT NULL PRIMARY KEY, questionId TEXT NOT NULL, intent TEXT NOT NULL,
                                language TEXT NOT NULL, responseText TEXT NOT NULL, modelUsed TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS sync_outbox (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, reportType TEXT NOT NULL, questionId TEXT NOT NULL,
                                details TEXT NOT NULL, synced INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL,
                                clientMutationId TEXT NOT NULL, attemptCount INTEGER NOT NULL, lastError TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO qbank_packs VALUES (
                                'adham_master_2363_v1','Legacy','أرشيف','YEMEN','YEMEN_SANAA','Multi','Legacy',
                                1,1,'bilingual',2363,95,'APPROVED','Archive','old','curated_import',0,'old',0,'',1
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO questions (
                                id, subjectId, fipClusterId, fipDomain, examTracksCsv, bloomLevel, difficulty, hasCalculation,
                                stemEn, stemArSummary, optionA, optionB, optionC, optionD, correctKey, rationaleCorrectEn, rationaleCorrectAr,
                                distractorAEn, distractorAAr, distractorBEn, distractorBAr, distractorCEn, distractorCAr, distractorDEn, distractorDAr,
                                evidenceQuote, referenceCitation, verificationStatus, packId, packVersion, reviewedBy, reviewNotes,
                                optionsJson, displayNumber, source, hintAr, typoAlert, cardsJson, contentSha256, updatedScientificBadge, customDoorId
                            ) VALUES (
                                'MIG-Q1','pharmacology','care','2.4','YEMEN_SANAA','recall','easy',0,
                                'Stem EN','Stem AR','A','B','C','D','A','Rat EN','Rat AR',
                                '','','','','','','','','Quote','Ref','APPROVED',
                                'starter_core_v1',1,'curated','','[]','1','Ref','','','','abc','',''
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO fsrs_cards VALUES ('MIG-Q1', 9.5, 4.1, 3, 0, 2, 1700000000000, 1700500000000, 0, 1, 1, 3, 3)"
                        )
                        db.execSQL("INSERT INTO calc_accuracy VALUES ('crcl', 5, 4)")
                        db.execSQL("INSERT INTO exam_attempts (trackCode, score, total, durationSeconds, completedAtEpochMs, summaryNote) VALUES ('YEMEN_SANAA', 85, 100, 1200, 1700000000000, 'Done')")
                        db.execSQL("INSERT INTO custom_doors VALUES ('door_1', 'باب خاص', 'Door 1', 'وصف', 'Desc', 'pharmacology', 'menu_book', 1700000000000)")
                        db.execSQL("INSERT INTO expiry_stock (drugName, batchNumber, quantity, expiryEpochMs, notes) VALUES ('Amoxicillin', 'B-01', 12, 1800000000000, 'Shelf A')")
                        db.execSQL("INSERT INTO local_ai_cache VALUES ('key_1', 'MIG-Q1', 'mcq_explain_fast', 'ar', 'Explanation', 'gemini', 1700000000000)")
                        db.execSQL("INSERT INTO sync_outbox (reportType, questionId, details, synced, createdAtEpochMs, clientMutationId, attemptCount, lastError) VALUES ('SCIENTIFIC_ERROR', 'MIG-Q1', 'Note', 0, 1700000000000, 'mut1', 0, '')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        PharmaDatabase.MIGRATION_3_4.migrate(rawDb)
        PharmaDatabase.MIGRATION_4_5.migrate(rawDb)

        val qCursor = rawDb.query("SELECT id, provenanceTier, ownerUid FROM questions WHERE id = 'MIG-Q1'")
        assertTrue(qCursor.moveToFirst())
        assertEquals("MIG-Q1", qCursor.getString(0))
        assertEquals(ContentProvenanceTier.CURATED_CLINICAL_SEED, qCursor.getString(1))
        assertEquals("", qCursor.getString(2))
        qCursor.close()

        val fCursor = rawDb.query("SELECT ownerUid, stability, reps, isBookmarked, bookmarkUpdatedAtEpochMs FROM fsrs_cards WHERE questionId = 'MIG-Q1'")
        assertTrue(fCursor.moveToFirst())
        assertEquals("", fCursor.getString(0))
        assertEquals(9.5, fCursor.getDouble(1), 1e-6)
        assertEquals(3, fCursor.getInt(2))
        assertEquals(1, fCursor.getInt(3))
        assertEquals(1700000000000L, fCursor.getLong(4))
        fCursor.close()

        val cCursor = rawDb.query("SELECT attempts, correctCount FROM calc_accuracy WHERE topicId = 'crcl'")
        assertTrue(cCursor.moveToFirst())
        assertEquals(5, cCursor.getInt(0))
        assertEquals(4, cCursor.getInt(1))
        cCursor.close()

        val eCursor = rawDb.query("SELECT score FROM exam_attempts")
        assertTrue(eCursor.moveToFirst())
        assertEquals(85, eCursor.getInt(0))
        eCursor.close()

        val sCursor = rawDb.query("SELECT drugName FROM expiry_stock")
        assertTrue(sCursor.moveToFirst())
        assertEquals("Amoxicillin", sCursor.getString(0))
        sCursor.close()

        helper.close()
        context.deleteDatabase(dbName)
        Unit
    }

    @Test
    fun `multi-account per-UID isolation prevents personal data leakage when user B signs in after user A`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefsManager = PreferencesManager(context)
        val uidA = "user_alpha_111"
        val uidB = "user_beta_222"

        try {
            val dao = db.dao()

            // 1. User A creates comprehensive personal data in Room + DataStore
            dao.upsertFsrsCard(
                FsrsCardEntity(
                    ownerUid = uidA,
                    questionId = "Q-101",
                    stability = 18.0,
                    reps = 4,
                    isBookmarked = true,
                    totalAttempts = 4,
                    correctAttempts = 4,
                    bookmarkUpdatedAtEpochMs = 1_700_000_000_000L
                )
            )
            dao.insertExamAttempt(
                ExamAttemptEntity(
                    ownerUid = uidA,
                    trackCode = "KSA_SPLE",
                    score = 92,
                    total = 100,
                    durationSeconds = 1800,
                    summaryNote = "User A attempt"
                )
            )
            dao.upsertCalcAccuracy(CalcAccuracyEntity(ownerUid = uidA, topicId = "crcl", attempts = 7, correctCount = 6))
            dao.insertExpiryStock(
                ExpiryStockEntity(
                    ownerUid = uidA,
                    drugName = "Warfarin 5mg",
                    batchNumber = "W-99",
                    quantity = 20,
                    expiryEpochMs = 1_800_000_000_000L
                )
            )
            dao.upsertCustomDoor(
                CustomDoorEntity(
                    ownerUid = uidA,
                    doorId = "door_a1",
                    titleAr = "ملخصات ألفا",
                    titleEn = "Alpha Notes",
                    descriptionAr = "خاص بالمستخدم أ",
                    descriptionEn = "Private to user A",
                    subjectId = AcademicSubject.PHARMACOLOGY.id
                )
            )
            dao.insertOutboxItem(
                SyncOutboxEntity(
                    ownerUid = uidA,
                    reportType = "SCIENTIFIC_ERROR",
                    questionId = "Q-101",
                    details = "Alpha private report",
                    clientMutationId = "mut_a_1"
                )
            )
            dao.insertCachedAiResponse(
                LocalAiCacheEntity(
                    ownerUid = uidA,
                    cacheKey = "cache_a_1",
                    questionId = "Q-101",
                    intent = "mcq_explain_fast",
                    language = "ar",
                    responseText = "Alpha cached response",
                    modelUsed = "gemini-3.5-flash-lite"
                )
            )
            val userAQ = QuestionItem(
                id = "USR-ALPHA-1",
                subject = AcademicSubject.PHARMACOLOGY,
                fipCluster = FipCluster.PHARMACEUTICAL_CARE,
                fipDomain = "User",
                examTracks = listOf("YEMEN_SANAA"),
                bloomLevel = "application",
                difficulty = "medium",
                hasCalculation = false,
                stemEn = "Private question authored by user A?",
                stemArSummary = "سؤال خاص بالمستخدم أ؟",
                optionA = "Opt A",
                optionB = "Opt B",
                optionC = "Opt C",
                optionD = "Opt D",
                correctKey = "A",
                rationaleCorrectEn = "Alpha rationale",
                rationaleCorrectAr = "تعليل أ",
                distractorRationales = emptyMap(),
                evidenceQuote = "Personal",
                referenceCitation = "Personal Notes",
                provenanceTier = ContentProvenanceTier.USER_AUTHORED
            )
            dao.commitVerifiedPackAtomic(
                QBankPackEntity(
                    packId = "user_authored_$uidA",
                    titleEn = "User A Qs",
                    titleAr = "أسئلة أ",
                    country = "LOCAL",
                    examTrack = "MULTI_TRACK",
                    specialty = "User",
                    topic = "User",
                    packVersion = 1,
                    schemaVersion = 1,
                    language = "bilingual",
                    questionCount = 1,
                    chunkCount = 1,
                    status = ContentReviewStatus.APPROVED,
                    sourceLicenseSummary = "Personal",
                    contentSha256 = "abc"
                ),
                listOf(QuestionEntity.fromDomain(userAQ, packId = "user_authored_$uidA", ownerUid = uidA))
            )

            prefsManager.setProEntitlement(uidA, "ANNUAL", System.currentTimeMillis() + 86_400_000L)
            prefsManager.incrementDailyAiCount(uidA)
            prefsManager.setSelectedTrack(uidA, "KSA_SPLE")
            prefsManager.setStreakDays(uidA, 14)

            // 2. User B signs in on the SAME device
            assertEquals(0, dao.observeFsrsCards(uidB).first().size)
            assertNull(dao.getFsrsCard(uidB, "Q-101"))
            assertEquals(0, dao.observeExamAttempts(uidB).first().size)
            assertEquals(0, dao.observeCalcAccuracy(uidB).first().size)
            assertEquals(0, dao.observeExpiryStock(uidB).first().size)
            assertEquals(0, dao.observeCustomDoors(uidB).first().size)
            assertEquals(0, dao.getUnsyncedOutboxCount(uidB))
            assertEquals(0, dao.getAiCacheCount(uidB))
            assertNull(dao.getCachedAiResponse(uidB, "cache_a_1"))
            val bVisibleQuestions = dao.observeQuestions(uidB).first().map { it.id }
            assertFalse("User B must NOT see User A's private authored question", "USR-ALPHA-1" in bVisibleQuestions)

            // User B preferences must remain clean FREE defaults
            val bPrefs = prefsManager.prefsFlowForUser(uidB).first()
            assertEquals("FREE", bPrefs.proPlan)
            assertFalse(bPrefs.isProActive)
            assertEquals(0, bPrefs.dailyAiCount)
            assertEquals("YEMEN_SANAA", bPrefs.selectedTrack)
            assertEquals(1, bPrefs.streakDays)

            // User A's data remains intact when User A is queried
            assertEquals(1, dao.observeFsrsCards(uidA).first().size)
            assertTrue("USR-ALPHA-1" in dao.observeQuestions(uidA).first().map { it.id })
            val aPrefs = prefsManager.prefsFlowForUser(uidA).first()
            assertEquals("ANNUAL", aPrefs.proPlan)
            assertEquals(1, aPrefs.dailyAiCount)
            assertEquals("KSA_SPLE", aPrefs.selectedTrack)
        } finally {
            db.close()
        }
    }
}
