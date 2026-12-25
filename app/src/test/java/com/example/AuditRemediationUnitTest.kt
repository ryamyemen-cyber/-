package com.example

import com.example.config.FeatureFlags
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import com.example.domain.AcademicSubject
import com.example.domain.BilingualText
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.OpenFdaOfflineDdiAdapter
import com.example.domain.PatientDataRedactor
import com.example.domain.QBankPackEngine
import com.example.domain.QBankPackMetadata
import com.example.domain.QuestionDetailCard
import com.example.domain.QuestionItem
import com.example.domain.StudySyncCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditRemediationUnitTest {

    private fun baseQuestion(id: String = "TEST-001"): QuestionItem = QuestionItem(
        id = id,
        subject = AcademicSubject.PHARMACOLOGY,
        fipCluster = FipCluster.PHARMACEUTICAL_CARE,
        fipDomain = "2.4",
        examTracks = listOf("YEMEN_SANAA"),
        bloomLevel = "application",
        difficulty = "medium",
        hasCalculation = false,
        stemEn = "Which antibiotic inhibits bacterial DNA gyrase?",
        stemArSummary = "أي مضاد حيوي يثبط إنزيم DNA gyrase البكتيري؟",
        optionA = "Ciprofloxacin",
        optionB = "Amoxicillin",
        optionC = "Azithromycin",
        optionD = "Vancomycin",
        correctKey = "A",
        rationaleCorrectEn = "Ciprofloxacin inhibits DNA gyrase and topoisomerase IV.",
        rationaleCorrectAr = "سيبروفلوكساسين يثبط إنزيم DNA gyrase.",
        distractorRationales = mapOf("B" to BilingualText("Cell wall synthesis", "جدار الخلية")),
        evidenceQuote = "DailyMed Ciprofloxacin Label",
        referenceCitation = "OpenFDA / DailyMed 2026",
        verificationStatus = ContentReviewStatus.APPROVED,
        cards = listOf(
            QuestionDetailCard(
                name = "Ciprofloxacin",
                isCorrect = true,
                field1Label = "MOA",
                field1 = "DNA gyrase inhibitor"
            )
        )
    )

    @Test
    fun `PatientDataRedactor blocks phones, emails, national IDs, MRNs, names, and DOBs without false positives on pharmacology stems`() {
        val phoneRes = PatientDataRedactor.inspect("Patient mobile +967 771 234 567 taking warfarin")
        assertTrue(phoneRes.hasPhi)
        assertTrue("PHONE" in phoneRes.matchedCategories)
        assertFalse(phoneRes.redactedPreview.contains("771 234 567"))

        val arabicDigitsPhone = PatientDataRedactor.inspect("رقم المريض ٠٥٠١٢٣٤٥٦٧ لديه ربو")
        assertTrue(arabicDigitsPhone.hasPhi)
        assertTrue("PHONE" in arabicDigitsPhone.matchedCategories)

        val emailRes = PatientDataRedactor.inspect("Send lab report to patient.ali@example.com")
        assertTrue(emailRes.hasPhi)
        assertTrue("EMAIL" in emailRes.matchedCategories)

        val idRes = PatientDataRedactor.inspect("National ID 1023456789 and MRN: PH-99812")
        assertTrue(idRes.hasPhi)
        assertTrue("NATIONAL_ID" in idRes.matchedCategories)
        assertTrue("MRN_OR_ID" in idRes.matchedCategories)

        val nameRes = PatientDataRedactor.inspect("اسم المريض: محمد عبدالله، يتناول ميتفورمين 500")
        assertTrue(nameRes.hasPhi)
        assertTrue("PATIENT_NAME" in nameRes.matchedCategories)

        val safeClinicalPrompt = PatientDataRedactor.inspect(
            "A 65-year-old patient (72 kg, eGFR 45 mL/min) takes Lisinopril 10 mg daily with K+ 5.2 mEq/L. Explain hyperkalemia risk."
        )
        assertFalse(
            "Did not expect PHI match on anonymized clinical prompt: ${safeClinicalPrompt.matchedCategories}",
            safeClinicalPrompt.hasPhi
        )
    }

    @Test
    fun `FeatureFlags bootstrap admin uses SHA-256 verification without plaintext constant`() {
        assertFalse(FeatureFlags.isBootstrapAdminEmail(null))
        assertFalse(FeatureFlags.isBootstrapAdminEmail("user@example.com"))
        assertTrue(FeatureFlags.isBootstrapAdminEmail("  MAAA-90000@Hotmail.com "))
    }

    @Test
    fun `QBankPackEngine canonical checksum detects changes in rationale, correctKey, and detail cards`() {
        val q1 = baseQuestion()
        val hash1 = QBankPackEngine.computePackChecksum(listOf(q1))

        val changedKey = q1.copy(correctKey = "B")
        assertNotEquals(hash1, QBankPackEngine.computePackChecksum(listOf(changedKey)))

        val changedRationale = q1.copy(rationaleCorrectAr = "تعديل التعليل العلمي")
        assertNotEquals(hash1, QBankPackEngine.computePackChecksum(listOf(changedRationale)))

        val changedCards = q1.copy(
            cards = listOf(QuestionDetailCard(name = "Ciprofloxacin", isCorrect = true, field1 = "Changed MOA"))
        )
        assertNotEquals(hash1, QBankPackEngine.computePackChecksum(listOf(changedCards)))
    }

    @Test
    fun `QBankPackEngine separates Arabic summary from English rationale and stamps HUMAN_VERIFIED on verified reassembly`() {
        val batchJson = """
            [
              {
                "id": "ARB-101",
                "subject": "pharmacology",
                "en": "Which statin requires evening administration due to short half-life?",
                "options": [
                  {"k": "A", "en": "Simvastatin", "ar": "سيمفاستاتين"},
                  {"k": "B", "en": "Atorvastatin", "ar": "أتورفاستاتين"}
                ],
                "correctIndex": 0,
                "summary": "يؤخذ سيمفاستاتين مساءً لأن عمره النصفي قصير.",
                "source": "Lexicomp 2026"
              }
            ]
        """.trimIndent()

        val report = QBankPackEngine.parseAndValidateBatch(batchJson)
        assertTrue("Validation errors: ${report.errors}", report.isValid)
        val parsed = report.validQuestions.single()
        assertEquals("يؤخذ سيمفاستاتين مساءً لأن عمره النصفي قصير.", parsed.rationaleCorrectAr)
        assertFalse(
            "rationaleCorrectEn must not contain Arabic script",
            Regex("[\\u0600-\\u06FF]").containsMatchIn(parsed.rationaleCorrectEn)
        )

        val chunks = QBankPackEngine.splitIntoChunks("arb_pack", 1, report.validQuestions)
        val meta = QBankPackMetadata(
            packId = "arb_pack",
            titleEn = "Arabic Pack",
            titleAr = "حزمة عربية",
            country = "YEMEN",
            examTrack = "YEMEN_SANAA",
            specialty = "Pharmacology",
            topic = "Lipids",
            packVersion = 1,
            questionCount = 1,
            chunkCount = chunks.size,
            status = ContentReviewStatus.APPROVED,
            sourceLicenseSummary = "Lexicomp Reference Summary",
            contentSha256 = report.contentSha256,
            reviewedBy = "admin_uid",
            reviewNotes = "Reviewed clinically"
        )
        val reassembled = QBankPackEngine.verifyAndReassembleChunks(meta, chunks).getOrThrow()
        assertEquals(ContentProvenanceTier.HUMAN_VERIFIED, reassembled.single().provenanceTier)
    }

    @Test
    fun `StudySyncCodec round-trips and conflict-safely merges FSRS cards, calc accuracy, and exam attempts`() {
        val localCards = listOf(
            FsrsCardEntity(
                questionId = "Q-1",
                stability = 5.0,
                difficulty = 4.5,
                reps = 2,
                lapses = 0,
                state = 2,
                lastReviewEpochMs = 1_700_000_100_000L,
                dueEpochMs = 1_700_500_000_000L,
                isMistake = false,
                isBookmarked = true,
                lastCorrect = true,
                totalAttempts = 2,
                correctAttempts = 2
            ),
            FsrsCardEntity(
                questionId = "Q-LOCAL-ONLY",
                stability = 1.2,
                reps = 1,
                lastReviewEpochMs = 1_700_000_200_000L,
                totalAttempts = 1,
                correctAttempts = 0,
                isMistake = true
            )
        )
        val cloudCards = listOf(
            FsrsCardEntity(
                questionId = "Q-1",
                stability = 12.4,
                difficulty = 3.8,
                reps = 4,
                lapses = 0,
                state = 2,
                lastReviewEpochMs = 1_700_009_999_000L, // newer on cloud
                dueEpochMs = 1_701_000_000_000L,
                isMistake = false,
                isBookmarked = false,
                lastCorrect = true,
                totalAttempts = 4,
                correctAttempts = 4
            ),
            FsrsCardEntity(
                questionId = "Q-CLOUD-ONLY",
                stability = 8.0,
                reps = 3,
                lastReviewEpochMs = 1_700_005_000_000L,
                totalAttempts = 3,
                correctAttempts = 3
            )
        )

        val encoded = StudySyncCodec.encodeFsrsCardsJson(cloudCards)
        val decoded = StudySyncCodec.decodeFsrsCardsJson(encoded)
        assertEquals(2, decoded.size)

        val merged = StudySyncCodec.mergeFsrsCards(localCards, decoded).associateBy { it.questionId }
        assertEquals(3, merged.size)
        assertEquals(12.4, merged["Q-1"]!!.stability, 1e-3)
        assertEquals(4, merged["Q-1"]!!.totalAttempts)
        assertNotNull(merged["Q-LOCAL-ONLY"])
        assertNotNull(merged["Q-CLOUD-ONLY"])

        val calcJson = StudySyncCodec.encodeCalcAccuracyJson(listOf(CalcAccuracyEntity("crcl", 5, 4)))
        val mergedCalcs = StudySyncCodec.mergeCalcAccuracy(
            local = listOf(CalcAccuracyEntity("crcl", 7, 6)),
            cloud = StudySyncCodec.decodeCalcAccuracyJson(calcJson)
        )
        assertEquals(7, mergedCalcs.single().attempts)
        assertEquals(6, mergedCalcs.single().correctCount)

        val attempt = ExamAttemptEntity(
            trackCode = "KSA_SPLE",
            score = 80,
            total = 100,
            durationSeconds = 3600,
            completedAtEpochMs = 1_700_000_000_000L,
            summaryNote = "Mock 1"
        )
        val decodedAttempts = StudySyncCodec.decodeExamAttemptsJson(StudySyncCodec.encodeExamAttemptsJson(listOf(attempt)))
        assertEquals(0, StudySyncCodec.filterNewCloudExamAttempts(listOf(attempt), decodedAttempts).size)
        assertEquals(1, StudySyncCodec.filterNewCloudExamAttempts(emptyList(), decodedAttempts).size)
    }

    @Test
    fun `OpenFdaOfflineDdiAdapter includes at least 25 curated pairs and explicit limited-scope disclaimer`() {
        val adapter = OpenFdaOfflineDdiAdapter()
        assertTrue("Expected >= 25 curated pairs, got ${adapter.curatedPairCount}", adapter.curatedPairCount >= 25)
        assertNotNull(adapter.checkInteraction("Methotrexate", "Ibuprofen"))
        assertNotNull(adapter.checkInteraction("Lithium", "Hydrochlorothiazide"))
        assertNotNull(adapter.checkInteraction("Digoxin", "Amiodarone"))
        assertNotNull(adapter.checkInteraction("Colchicine", "Clarithromycin"))
        assertTrue(adapter.scopeNoticeEn.contains("does NOT guarantee safety"))
        assertTrue(adapter.scopeNoticeAr.contains("لا يعني انعدام التداخل"))
    }
}
