package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FsrsCardEntity
import com.example.data.local.PharmaDatabase
import com.example.data.local.QBankPackEntity
import com.example.data.local.QuestionEntity
import com.example.domain.AcademicSubject
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.OfflinePharmacistChatEngine
import com.example.domain.OfflineSearchEngine
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditAgent
import com.example.domain.SearchHitType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AtlasSearchAuditAndSeedTest {

    @Test
    fun `offline asset seeder populates 2400+ bilingual MCQs and medical references`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            PharmaDatabase.ensureSeeded(db, context)
            val dao = db.dao()
            val qCount = dao.getQuestionCount()
            val refCount = dao.getReferenceCount()

            assertTrue("Expected 2400+ seeded offline questions, got $qCount", qCount >= 2400)
            assertTrue("Expected >= 15 medical references, got $refCount", refCount >= 15)

            val qs = dao.observeQuestions("test_uid").first().map { it.toDomain() }
            val refs = dao.observeReferences().first()
            val doors = dao.observeCustomDoors("test_uid").first()

            // Offline Search Lens hits across Drug Families, Plants, Lab Values, Rx/LASA & QBank
            val lisinoprilHits = OfflineSearchEngine.searchAll("Lisinopril", qs, refs, doors)
            assertTrue(lisinoprilHits.any { it.type == SearchHitType.DRUG_FAMILY || it.type == SearchHitType.DRUG_MONOGRAPH })

            val plantHits = OfflineSearchEngine.searchAll("Digitalis", qs, refs, doors)
            assertTrue(plantHits.any { it.type == SearchHitType.PHARMACOGNOSY })

            val labHits = OfflineSearchEngine.searchAll("INR", qs, refs, doors)
            assertTrue(labHits.any { it.type == SearchHitType.LAB_VALUE })

            val lasaHits = OfflineSearchEngine.searchAll("Hydralazine", qs, refs, doors)
            assertTrue(lasaHits.any { it.type == SearchHitType.RX_LASA })

            // Scientific Audit & Missing Reference Gaps report
            val audit = ScientificAuditAgent.runFullAudit(
                questions = qs,
                packs = dao.observeAllPacks().first(),
                drafts = dao.observeAllDrafts().first(),
                references = refs
            )
            assertEquals(qCount, audit.totalApprovedQuestions)
            assertTrue(audit.gapsAndMissingReferences.any { it.isMissingAlert })
            assertTrue(audit.findingsAr.isNotEmpty())

            // Offline Pharmacist Chat Synthesis works offline
            val offlineChat = OfflinePharmacistChatEngine.answerOffline(
                userPrompt = "Warfarin",
                questionContext = null,
                allQuestions = qs,
                references = refs,
                customDoors = doors,
                language = "ar"
            )
            assertTrue(offlineChat.contains("الأدهم") || offlineChat.contains("Warfarin"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `atomic pack commit preserves FSRS progress and marks updated answer alert badge`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val q1 = QuestionItem(
                id = "UPD-001",
                subject = AcademicSubject.PHARMACOLOGY,
                fipCluster = FipCluster.PHARMACEUTICAL_CARE,
                fipDomain = "2.4",
                examTracks = listOf("YEMEN_SANAA"),
                bloomLevel = "application",
                difficulty = "medium",
                hasCalculation = false,
                stemEn = "Original stem",
                stemArSummary = "نص السؤال",
                optionA = "Opt A",
                optionB = "Opt B",
                optionC = "Opt C",
                optionD = "Opt D",
                correctKey = "A",
                rationaleCorrectEn = "Initial rationale",
                rationaleCorrectAr = "تعليل مبدئي",
                distractorRationales = emptyMap(),
                evidenceQuote = "Ref quote",
                referenceCitation = "Ref 2026"
            )
            val packV1 = QBankPackEntity(
                packId = "test_pack",
                titleEn = "Test",
                titleAr = "اختبار",
                country = "YEMEN",
                examTrack = "YEMEN_SANAA",
                specialty = "Pharmacology",
                topic = "Core",
                packVersion = 1,
                schemaVersion = 1,
                language = "bilingual",
                questionCount = 1,
                chunkCount = 1,
                status = ContentReviewStatus.APPROVED,
                sourceLicenseSummary = "OpenFDA",
                contentSha256 = "abc"
            )
            dao.commitVerifiedPackAtomic(packV1, listOf(QuestionEntity.fromDomain(q1, packId = "test_pack", packVersion = 1)))

            // User studies question UPD-001 and builds FSRS history
            dao.upsertFsrsCard(
                FsrsCardEntity(
                    ownerUid = "test_uid",
                    questionId = "UPD-001",
                    stability = 14.5,
                    difficulty = 4.2,
                    reps = 5,
                    isBookmarked = true,
                    totalAttempts = 5,
                    correctAttempts = 4
                )
            )

            // Clinical correction changes correctKey A -> B in v2
            val q1Updated = q1.copy(correctKey = "B", rationaleCorrectAr = "تم تحديث الإجابة بناءً على الدليل الجديد")
            dao.commitVerifiedPackAtomic(
                packV1.copy(packVersion = 2),
                listOf(QuestionEntity.fromDomain(q1Updated, packId = "test_pack", packVersion = 2))
            )

            // Verify FSRS card was NOT wiped AND updatedScientificBadge was stamped
            val fsrsAfter = dao.getFsrsCard("test_uid", "UPD-001")!!
            assertEquals(5, fsrsAfter.reps)
            assertEquals(14.5, fsrsAfter.stability, 1e-6)
            assertTrue(fsrsAfter.isBookmarked)

            val savedQ = dao.getQuestionsByPackId("test_pack").first()
            assertEquals("B", savedQ.correctKey)
            assertEquals("تم تحديث الإجابة / تنبيه علمي", savedQ.updatedScientificBadge)
        } finally {
            db.close()
        }
    }
}
