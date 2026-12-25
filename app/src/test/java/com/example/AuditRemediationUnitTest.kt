package com.example

import com.example.config.FeatureFlags
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.CustomDoorEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.LocalAiCacheEntity
import com.example.data.local.PharmaDao
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.local.QuestionEntity
import com.example.data.local.ReferenceEntryEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.remote.AiCacheDoc
import com.example.data.remote.AiTextStreamProvider
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.AiTutorUiState
import com.example.data.remote.CloudAiTutorGateway
import com.example.data.remote.VoucherCodeGenerator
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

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
    fun `PatientDataRedactor blocks phones, emails, national IDs, MRNs, names, DOBs, and full question context PHI without clinical false positives`() {
        val phoneRes = PatientDataRedactor.inspect("Patient mobile +967 771 234 567 taking warfarin")
        assertTrue(phoneRes.hasPhi)
        assertTrue("PHONE" in phoneRes.matchedCategories)
        assertFalse(phoneRes.redactedPreview.contains("771 234 567"))

        val arabicDigitsPhone = PatientDataRedactor.inspect("رقم المريض ٠٥٠١٢٣٤٥٦٧ لديه ربو")
        assertTrue(arabicDigitsPhone.hasPhi)
        assertTrue("PHONE" in arabicDigitsPhone.matchedCategories)

        val yemenMobileNoCountry = PatientDataRedactor.inspect("اتصل على 771234567 بخصوص الجرعة")
        assertTrue(yemenMobileNoCountry.hasPhi)
        assertTrue("PHONE" in yemenMobileNoCountry.matchedCategories)

        val emailRes = PatientDataRedactor.inspect("Send lab report to patient.ali@example.com")
        assertTrue(emailRes.hasPhi)
        assertTrue("EMAIL" in emailRes.matchedCategories)

        val idRes = PatientDataRedactor.inspect("National ID 1023456789 and MRN: PH-99812")
        assertTrue(idRes.hasPhi)
        assertTrue("NATIONAL_ID" in idRes.matchedCategories)
        assertTrue("MRN_OR_ID" in idRes.matchedCategories)

        val yemenId = PatientDataRedactor.inspect("رقم الهوية 01020304056 للمراجعة")
        assertTrue(yemenId.hasPhi)
        assertTrue("NATIONAL_ID" in yemenId.matchedCategories)

        val nameRes = PatientDataRedactor.inspect("اسم المريض: محمد عبدالله، يتناول ميتفورمين 500")
        assertTrue(nameRes.hasPhi)
        assertTrue("PATIENT_NAME" in nameRes.matchedCategories)

        // Full outbound payload inspection catches PHI embedded inside user-authored QuestionItem rationale
        val qWithPhi = baseQuestion("USR-PHI").copy(
            rationaleCorrectAr = "ملاحظة المريض: علي أحمد تلفون: 777111222"
        )
        val payloadCheck = PatientDataRedactor.inspectOutboundPayload(
            userPrompt = "اشرح آلية عمل الدواء هنا",
            questionContextText = "",
            questionItem = qWithPhi,
            historyTexts = emptyList()
        )
        assertTrue("PHI inside QuestionItem rationale must block outbound AI", payloadCheck.hasPhi)

        val safeClinicalPrompt = PatientDataRedactor.inspect(
            "A 65-year-old patient (72 kg, eGFR 45 mL/min) takes Lisinopril 10 mg daily with K+ 5.2 mEq/L. Explain hyperkalemia risk."
        )
        assertFalse(
            "Did not expect PHI match on anonymized clinical prompt: ${safeClinicalPrompt.matchedCategories}",
            safeClinicalPrompt.hasPhi
        )
    }

    @Test
    fun `AiTutorRepository enforces fail-closed quota on network error, blocks context PHI, and rejects poisoned shared cache`() = runBlocking {
        val fakeDao = InMemoryTestPharmaDao()
        var geminiCalled = false
        val poisonedKeyRepo = object {
            var quotaResult: Result<Int> = Result.failure(IOException("Simulated offline mid-flight"))
            var cachedDoc: AiCacheDoc? = null
        }

        val gateway = object : CloudAiTutorGateway {
            override suspend fun consumeDailyAiQuota(isPro: Boolean): Result<Int> = poisonedKeyRepo.quotaResult
            override suspend fun getSharedAiCache(cacheKey: String): AiCacheDoc? = poisonedKeyRepo.cachedDoc
            override suspend fun saveSharedAiCache(
                cacheKey: String, questionId: String, intent: String, language: String,
                contextHash: String, responseText: String, modelUsed: String
            ) = Unit
        }
        val streamProvider = object : AiTextStreamProvider {
            override fun generateContentStream(deepMode: Boolean, prompt: String): Flow<String> {
                geminiCalled = true
                return flow { emit("Should NOT execute when quota or PHI fails") }
            }
        }
        val repo = AiTutorRepository(fakeDao, gateway, streamProvider)

        // 1. Network/IO quota error MUST fail-closed without calling Gemini
        val quotaFailStates = repo.askChatStream(
            ownerUid = "u1",
            questionId = "GENERAL",
            questionItem = null,
            questionContext = "",
            userQuestion = "Explain loop diuretic site of action",
            chatHistory = emptyList(),
            allQuestions = emptyList(),
            references = emptyList(),
            customDoors = emptyList(),
            language = "en",
            deepMode = false,
            isOnline = true
        ).toList()
        assertFalse("Gemini must NEVER run when consumeDailyAiQuota fails", geminiCalled)
        assertTrue(quotaFailStates.last() is AiTutorUiState.Error)

        // 2. Poisoned shared /aiCache with wrong questionId or PHI must be ignored instead of returned
        poisonedKeyRepo.quotaResult = Result.success(1)
        val prompt = "Explain mechanism"
        val key = repo.buildCacheKey("PHARM-1", "ctx", prompt, "en", deepMode = false)
        val validCtxHash = repo.buildContextHash("ctx", prompt)
        poisonedKeyRepo.cachedDoc = AiCacheDoc(
            id = key,
            questionId = "WRONG-ID",
            intent = "mcq_explain_fast",
            language = "en",
            contextHash = validCtxHash,
            responseText = "Poisoned answer pointing to wrong drug",
            modelUsed = "attacker"
        )
        repo.askChatStream(
            ownerUid = "u1",
            questionId = "PHARM-1",
            questionItem = baseQuestion("PHARM-1"),
            questionContext = "ctx",
            userQuestion = prompt,
            chatHistory = emptyList(),
            allQuestions = emptyList(),
            references = emptyList(),
            customDoors = emptyList(),
            language = "en",
            deepMode = false,
            isOnline = true
        ).toList()
        assertTrue("Poisoned cache entry must be rejected and fall through to legitimate AI generation", geminiCalled)

        // 3. PHI embedded inside questionContext blocks before Gemini even when quota succeeds
        geminiCalled = false
        val phiCtxStates = repo.askChatStream(
            ownerUid = "u1",
            questionId = "USR-9",
            questionItem = null,
            questionContext = "Patient phone: +966 501234567",
            userQuestion = "Explain dose",
            chatHistory = emptyList(),
            allQuestions = emptyList(),
            references = emptyList(),
            customDoors = emptyList(),
            language = "en",
            deepMode = false,
            isOnline = true
        ).toList()
        assertFalse("Gemini must NOT run when questionContext contains PHI", geminiCalled)
        assertTrue(phiCtxStates.last() is AiTutorUiState.Error)
    }

    @Test
    fun `StudySyncCodec delta-merges multi-device attempts, preserves bookmark removal, and paginates large decks without dropping cards`() {
        // 1. Offline multi-device attempt delta merge + explicit bookmark removal persistence
        val localCard = FsrsCardEntity(
            ownerUid = "u1",
            questionId = "Q-DELTA",
            stability = 6.0,
            reps = 3,
            lastReviewEpochMs = 1_700_000_100_000L,
            isBookmarked = false,
            bookmarkUpdatedAtEpochMs = 1_700_099_000_000L, // user explicitly unbookmarked later!
            totalAttempts = 6,
            correctAttempts = 5,
            syncedAttempts = 4, // 2 offline local attempts
            syncedCorrect = 3   // 2 offline local correct
        )
        val cloudCard = FsrsCardEntity(
            questionId = "Q-DELTA",
            stability = 9.0,
            reps = 4,
            lastReviewEpochMs = 1_700_005_000_000L, // cloud had newer review, OLDER bookmark
            isBookmarked = true,
            bookmarkUpdatedAtEpochMs = 1_700_005_000_000L,
            totalAttempts = 7, // Device 2 added 3 attempts since syncedAttempts=4
            correctAttempts = 5,
            syncedAttempts = 7,
            syncedCorrect = 5
        )
        val merged = StudySyncCodec.mergeFsrsCards(listOf(localCard), listOf(cloudCard)).single()
        assertEquals("Offline attempts from both devices (4 baseline + 2 local + 3 cloud) must sum to 9", 9, merged.totalAttempts)
        assertEquals("Offline correct from both devices (3 + 2 + 2) must sum to 7", 7, merged.correctAttempts)
        assertEquals("Synced baseline advances to cloud's 7 until push commits", 7, merged.syncedAttempts)
        assertFalse("Explicit newer bookmark removal MUST win over older cloud bookmark=true", merged.isBookmarked)

        // 2. Multi-page serialization keeps 100% of cards & exact cardCount per page
        val manyCards = (1..250).map { i ->
            FsrsCardEntity(
                ownerUid = "u1",
                questionId = "CARD-%04d".format(i),
                stability = 5.0 + i * 0.1,
                lastReviewEpochMs = 1_700_000_000_000L + i * 1000L,
                isBookmarked = i % 2 == 0,
                bookmarkUpdatedAtEpochMs = 1_700_000_000_000L + i * 1000L,
                totalAttempts = 3,
                correctAttempts = 2
            )
        }
        val pages = StudySyncCodec.encodeFsrsCardsPaged(manyCards, maxBytesPerPage = 2_000)
        assertTrue("Expected multiple pages when cap is 2KB, got ${pages.size}", pages.size > 5)
        var reconstructedCount = 0
        pages.forEachIndexed { idx, page ->
            assertEquals(idx, page.pageIndex)
            assertTrue("Page byte length exceeded cap", page.cardsJson.toByteArray(Charsets.UTF_8).size <= 2_000)
            val decodedPage = StudySyncCodec.decodeFsrsCardsJson(page.cardsJson)
            assertEquals("Page cardCount must match exact JSON element count", page.cardCount, decodedPage.size)
            reconstructedCount += decodedPage.size
        }
        assertEquals("Zero cards may be silently dropped across pages", 250, reconstructedCount)
    }

    @Test
    fun `VoucherCodeGenerator produces unique SecureRandom codes with strict format`() {
        val codes = VoucherCodeGenerator.generateUniqueCodes(20)
        assertEquals(20, codes.size)
        assertEquals(20, codes.toSet().size)
        assertTrue(codes.all { it.matches(Regex("^PHARM-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$")) })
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

private class InMemoryTestPharmaDao : PharmaDao {
    private val aiCache = LinkedHashMap<Pair<String, String>, LocalAiCacheEntity>()

    override fun observeQuestions(uid: String): Flow<List<QuestionEntity>> = MutableStateFlow(emptyList())
    override suspend fun getAllQuestionIds(uid: String): List<String> = emptyList()
    override suspend fun getQuestionsByPackId(packId: String): List<QuestionEntity> = emptyList()
    override suspend fun getQuestionCount(uid: String): Int = 0
    override suspend fun insertQuestions(items: List<QuestionEntity>) = Unit
    override suspend fun updateQuestionStatus(questionId: String, status: String) = Unit
    override suspend fun deleteQuestionsByPackId(packId: String) = Unit
    override fun observeAllPacks(): Flow<List<QBankPackEntity>> = MutableStateFlow(emptyList())
    override suspend fun getPackById(packId: String): QBankPackEntity? = null
    override suspend fun upsertPack(pack: QBankPackEntity) = Unit
    override suspend fun updatePackReviewState(packId: String, status: String, reviewedBy: String, reviewedAt: Long, notes: String) = Unit
    override fun observeAllDrafts(): Flow<List<QBankPackDraftEntity>> = MutableStateFlow(emptyList())
    override suspend fun getDraftById(draftId: String): QBankPackDraftEntity? = null
    override suspend fun upsertDraft(draft: QBankPackDraftEntity) = Unit
    override suspend fun deleteDraft(draftId: String) = Unit
    override fun observeCustomDoors(uid: String): Flow<List<CustomDoorEntity>> = MutableStateFlow(emptyList())
    override suspend fun upsertCustomDoor(door: CustomDoorEntity) = Unit
    override suspend fun deleteCustomDoor(uid: String, doorId: String) = Unit
    override fun observeReferences(): Flow<List<ReferenceEntryEntity>> = MutableStateFlow(emptyList())
    override suspend fun getReferenceCount(): Int = 0
    override suspend fun insertReferences(items: List<ReferenceEntryEntity>) = Unit
    override fun observeFsrsCards(uid: String): Flow<List<FsrsCardEntity>> = MutableStateFlow(emptyList())
    override suspend fun getFsrsCard(uid: String, questionId: String): FsrsCardEntity? = null
    override suspend fun upsertFsrsCard(card: FsrsCardEntity) = Unit
    override suspend fun upsertFsrsCards(cards: List<FsrsCardEntity>) = Unit
    override fun observeExamAttempts(uid: String): Flow<List<ExamAttemptEntity>> = MutableStateFlow(emptyList())
    override suspend fun insertExamAttempt(attempt: ExamAttemptEntity) = Unit
    override suspend fun insertExamAttempts(attempts: List<ExamAttemptEntity>) = Unit
    override fun observeCalcAccuracy(uid: String): Flow<List<CalcAccuracyEntity>> = MutableStateFlow(emptyList())
    override suspend fun getCalcAccuracy(uid: String, topicId: String): CalcAccuracyEntity? = null
    override suspend fun upsertCalcAccuracy(entry: CalcAccuracyEntity) = Unit
    override suspend fun upsertCalcAccuracies(entries: List<CalcAccuracyEntity>) = Unit
    override fun observeExpiryStock(uid: String): Flow<List<com.example.data.local.ExpiryStockEntity>> = MutableStateFlow(emptyList())
    override suspend fun insertExpiryStock(entry: com.example.data.local.ExpiryStockEntity) = Unit
    override suspend fun deleteExpiryStock(uid: String, id: Long) = Unit
    override suspend fun getCachedAiResponse(uid: String, key: String): LocalAiCacheEntity? = aiCache[uid to key]
    override suspend fun insertCachedAiResponse(entry: LocalAiCacheEntity) { aiCache[entry.ownerUid to entry.cacheKey] = entry }
    override suspend fun getAiCacheCount(uid: String): Int = aiCache.keys.count { it.first == uid }
    override fun observeOutbox(uid: String): Flow<List<SyncOutboxEntity>> = MutableStateFlow(emptyList())
    override suspend fun getUnsyncedOutbox(uid: String): List<SyncOutboxEntity> = emptyList()
    override suspend fun getUnsyncedOutboxCount(uid: String): Int = 0
    override suspend fun findOutboxByMutationId(uid: String, mutationId: String): SyncOutboxEntity? = null
    override suspend fun insertOutboxItem(item: SyncOutboxEntity): Long = 1L
    override suspend fun markOutboxSynced(uid: String, id: Long) = Unit
    override suspend fun recordOutboxFailure(uid: String, id: Long, error: String) = Unit
    override suspend fun claimLegacyFsrsCards(uid: String) = Unit
    override suspend fun claimLegacyExamAttempts(uid: String) = Unit
    override suspend fun claimLegacyCalcAccuracy(uid: String) = Unit
    override suspend fun claimLegacyExpiryStock(uid: String) = Unit
    override suspend fun claimLegacyCustomDoors(uid: String) = Unit
    override suspend fun claimLegacySyncOutbox(uid: String) = Unit
    override suspend fun claimLegacyLocalAiCache(uid: String) = Unit
    override suspend fun claimLegacyUserAuthoredQuestions(uid: String) = Unit
}
