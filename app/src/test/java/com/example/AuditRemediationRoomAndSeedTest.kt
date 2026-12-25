package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PharmaDatabase
import com.example.data.local.QBankPackDraftEntity
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.QBankPackEngine
import com.example.domain.ScientificAuditAgent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `Room MIGRATION_3_4 preserves existing questions and FSRS cards while adding provenanceTier column`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_3_4.db"
        context.deleteDatabase(dbName)

        // Create a genuine v3 SQLite schema without provenanceTier column
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS questions (
                                id TEXT NOT NULL PRIMARY KEY,
                                subjectId TEXT NOT NULL,
                                fipClusterId TEXT NOT NULL,
                                fipDomain TEXT NOT NULL,
                                examTracksCsv TEXT NOT NULL,
                                bloomLevel TEXT NOT NULL,
                                difficulty TEXT NOT NULL,
                                hasCalculation INTEGER NOT NULL,
                                stemEn TEXT NOT NULL,
                                stemArSummary TEXT NOT NULL,
                                optionA TEXT NOT NULL,
                                optionB TEXT NOT NULL,
                                optionC TEXT NOT NULL,
                                optionD TEXT NOT NULL,
                                correctKey TEXT NOT NULL,
                                rationaleCorrectEn TEXT NOT NULL,
                                rationaleCorrectAr TEXT NOT NULL,
                                distractorAEn TEXT NOT NULL,
                                distractorAAr TEXT NOT NULL,
                                distractorBEn TEXT NOT NULL,
                                distractorBAr TEXT NOT NULL,
                                distractorCEn TEXT NOT NULL,
                                distractorCAr TEXT NOT NULL,
                                distractorDEn TEXT NOT NULL,
                                distractorDAr TEXT NOT NULL,
                                evidenceQuote TEXT NOT NULL,
                                referenceCitation TEXT NOT NULL,
                                verificationStatus TEXT NOT NULL,
                                packId TEXT NOT NULL,
                                packVersion INTEGER NOT NULL,
                                reviewedBy TEXT NOT NULL,
                                reviewNotes TEXT NOT NULL,
                                optionsJson TEXT NOT NULL,
                                displayNumber TEXT NOT NULL,
                                source TEXT NOT NULL,
                                hintAr TEXT NOT NULL,
                                typoAlert TEXT NOT NULL,
                                cardsJson TEXT NOT NULL,
                                contentSha256 TEXT NOT NULL,
                                updatedScientificBadge TEXT NOT NULL,
                                customDoorId TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS fsrs_cards (
                                questionId TEXT NOT NULL PRIMARY KEY,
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
                                correctAttempts INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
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
                                stagedQuestionsJson TEXT NOT NULL,
                                statusRevision INTEGER NOT NULL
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
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawV3 = helper.writableDatabase
        PharmaDatabase.MIGRATION_3_4.migrate(rawV3)

        val qCursor = rawV3.query("SELECT id, provenanceTier FROM questions WHERE id = 'MIG-Q1'")
        assertTrue(qCursor.moveToFirst())
        assertEquals("MIG-Q1", qCursor.getString(0))
        assertEquals(ContentProvenanceTier.CURATED_CLINICAL_SEED, qCursor.getString(1))
        qCursor.close()

        val pCursor = rawV3.query("SELECT reviewedBy FROM qbank_packs WHERE packId = 'adham_master_2363_v1'")
        assertTrue(pCursor.moveToFirst())
        assertEquals("bundled_asset_import", pCursor.getString(0))
        pCursor.close()

        val fCursor = rawV3.query("SELECT stability, reps, isBookmarked FROM fsrs_cards WHERE questionId = 'MIG-Q1'")
        assertTrue(fCursor.moveToFirst())
        assertEquals(9.5, fCursor.getDouble(0), 1e-6)
        assertEquals(3, fCursor.getInt(1))
        assertEquals(1, fCursor.getInt(2))
        fCursor.close()

        helper.close()
        context.deleteDatabase(dbName)
    }
}
