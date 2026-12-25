package com.example

import com.example.data.local.QuestionEntity
import com.example.domain.AcademicSubject
import com.example.domain.BilingualText
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QBankPackEngine
import com.example.domain.QBankPackMetadata
import com.example.domain.QuestionItem
import com.example.domain.SyncConflictResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QBankPackSyncTest {

    private fun sampleQuestions(count: Int, prefix: String = "PACKQ"): List<QuestionItem> =
        (1..count).map { i ->
            val id = "%s-%03d".format(prefix, i)
            QuestionItem(
                id = id,
                subject = AcademicSubject.PHARMACOLOGY,
                fipCluster = FipCluster.PHARMACEUTICAL_CARE,
                fipDomain = "2.4 Monitor medicines therapy",
                examTracks = listOf("YEMEN_SANAA", "KSA_SPLE"),
                bloomLevel = "application",
                difficulty = "medium",
                hasCalculation = false,
                stemEn = "Clinical pharmacy verification question #$i evaluating safe drug dosing.",
                stemArSummary = "سؤال صيدلاني رقم $i حول مأمونية الجرعة.",
                optionA = "Correct clinical option A for #$i",
                optionB = "Distractor B for #$i",
                optionC = "Distractor C for #$i",
                optionD = "Distractor D for #$i",
                correctKey = "A",
                rationaleCorrectEn = "Evidence-based clinical rationale explaining option A for question #$i.",
                rationaleCorrectAr = "شرح علمي موثق للإجابة الصحيحة رقم $i.",
                distractorRationales = mapOf("B" to BilingualText("Why B is wrong", "سبب خطأ ب")),
                evidenceQuote = "DailyMed official dosing guidance",
                referenceCitation = "OpenFDA / DailyMed 2026",
                verificationStatus = ContentReviewStatus.APPROVED
            )
        }

    @Test
    fun `multi-chunk splitting and SHA-256 verified reassembly succeeds for 55 questions across 3 chunks`() {
        val questions = sampleQuestions(55)
        val wholeChecksum = QBankPackEngine.computePackChecksum(questions)
        val chunks = QBankPackEngine.splitIntoChunks(
            packId = "yemen_cardio_v1",
            packVersion = 2,
            questions = questions,
            chunkSize = 25
        )

        assertEquals(3, chunks.size)
        assertEquals(25, chunks[0].questionCount)
        assertEquals(25, chunks[1].questionCount)
        assertEquals(5, chunks[2].questionCount)
        assertEquals(64, wholeChecksum.length)

        val metadata = QBankPackMetadata(
            packId = "yemen_cardio_v1",
            titleEn = "Yemen Cardio Pack",
            titleAr = "حزمة أمراض القلب",
            country = "YEMEN",
            examTrack = "YEMEN_SANAA",
            specialty = "Cardiology",
            topic = "Hypertension & Anticoagulants",
            packVersion = 2,
            schemaVersion = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
            language = "bilingual",
            questionCount = 55,
            chunkCount = 3,
            status = ContentReviewStatus.APPROVED,
            sourceLicenseSummary = "OpenFDA + WHO EML",
            contentSha256 = wholeChecksum,
            reviewedBy = "admin_uid",
            reviewNotes = "Human verified against AHA/ESC guidelines"
        )

        // Shuffled chunk order should still reassemble deterministically
        val reassembled = QBankPackEngine.verifyAndReassembleChunks(metadata, chunks.reversed())
        assertTrue("Reassembly failed: ${reassembled.exceptionOrNull()}", reassembled.isSuccess)
        val list = reassembled.getOrThrow()
        assertEquals(55, list.size)
        assertTrue(list.all { it.verificationStatus == ContentReviewStatus.APPROVED })
    }

    @Test
    fun `SHA-256 tamper detection, missing chunk, and unapproved pack status are strictly rejected`() {
        val questions = sampleQuestions(10)
        val wholeChecksum = QBankPackEngine.computePackChecksum(questions)
        val chunks = QBankPackEngine.splitIntoChunks("pack_sec", 1, questions, chunkSize = 5)
        val validMeta = QBankPackMetadata(
            packId = "pack_sec",
            titleEn = "Security Pack",
            titleAr = "حزمة الأمان",
            country = "KSA",
            examTrack = "KSA_SPLE",
            specialty = "Pharmacology",
            topic = "Safety",
            packVersion = 1,
            schemaVersion = 1,
            questionCount = 10,
            chunkCount = 2,
            status = ContentReviewStatus.APPROVED,
            sourceLicenseSummary = "OpenFDA",
            contentSha256 = wholeChecksum
        )

        // 1. Tampered chunk payload fails chunk SHA-256 check
        val tamperedChunk = chunks[0].copy(questionsJson = chunks[0].questionsJson.replace("option A", "TAMPERED A"))
        val tamperRes = QBankPackEngine.verifyAndReassembleChunks(validMeta, listOf(tamperedChunk, chunks[1]))
        assertTrue(tamperRes.isFailure)
        assertTrue(tamperRes.exceptionOrNull()!!.message!!.contains("SHA-256"))

        // 2. Missing chunk fails chunkCount check
        val missingChunkRes = QBankPackEngine.verifyAndReassembleChunks(validMeta, listOf(chunks[0]))
        assertTrue(missingChunkRes.isFailure)
        assertTrue(missingChunkRes.exceptionOrNull()!!.message!!.contains("Chunk count mismatch"))

        // 3. Unapproved pack status is rejected
        val pendingMeta = validMeta.copy(status = ContentReviewStatus.PENDING_HUMAN_REVIEW)
        val pendingRes = QBankPackEngine.verifyAndReassembleChunks(pendingMeta, chunks)
        assertTrue(pendingRes.isFailure)
        assertTrue(pendingRes.exceptionOrNull()!!.message!!.contains("not APPROVED"))

        // 4. Whole-pack checksum mismatch is rejected
        val badWholeHashMeta = validMeta.copy(contentSha256 = "f".repeat(64))
        val badHashRes = QBankPackEngine.verifyAndReassembleChunks(badWholeHashMeta, chunks)
        assertTrue(badHashRes.isFailure)
        assertTrue(badHashRes.exceptionOrNull()!!.message!!.contains("Whole-pack SHA-256"))
    }

    @Test
    fun `pack upgrade and user progress conflict resolution never downgrade newer local state`() {
        val hashA = QBankPackEngine.sha256Hex("pack_v1")
        val hashB = QBankPackEngine.sha256Hex("pack_v2")
        assertNotEquals(hashA, hashB)

        // Pack conflict resolution
        assertEquals(SyncConflictResolution.APPLY_CLOUD, QBankPackEngine.resolvePackUpgrade(null, null, 1, hashA))
        assertEquals(SyncConflictResolution.NO_OP_IDENTICAL, QBankPackEngine.resolvePackUpgrade(2, hashA, 2, hashA))
        assertEquals(SyncConflictResolution.APPLY_CLOUD, QBankPackEngine.resolvePackUpgrade(2, hashA, 3, hashB))
        assertEquals(SyncConflictResolution.KEEP_LOCAL, QBankPackEngine.resolvePackUpgrade(3, hashB, 2, hashA))
        assertEquals(SyncConflictResolution.APPLY_CLOUD, QBankPackEngine.resolvePackUpgrade(2, hashA, 2, hashB))

        // Progress conflict resolution
        assertEquals(
            SyncConflictResolution.KEEP_LOCAL,
            QBankPackEngine.resolveProgressConflict(
                localUpdatedEpochMs = 2000L,
                cloudUpdatedEpochMs = 1000L,
                localAnsweredCount = 50L,
                cloudAnsweredCount = 30L
            )
        )
        assertEquals(
            SyncConflictResolution.APPLY_CLOUD,
            QBankPackEngine.resolveProgressConflict(
                localUpdatedEpochMs = 1000L,
                cloudUpdatedEpochMs = 2000L,
                localAnsweredCount = 30L,
                cloudAnsweredCount = 55L
            )
        )
        assertEquals(
            SyncConflictResolution.NO_OP_IDENTICAL,
            QBankPackEngine.resolveProgressConflict(2000L, 2000L, 40L, 40L)
        )
    }

    @Test
    fun `Room QuestionEntity mapping preserves review metadata and distractors cleanly`() {
        val original = sampleQuestions(1, "ROOM").first()
        val entity = QuestionEntity.fromDomain(
            q = original,
            packId = "yemen_core_v2",
            packVersion = 2,
            reviewedBy = "admin_founder_uid",
            reviewNotes = "Verified against WHO EML"
        )
        assertEquals("yemen_core_v2", entity.packId)
        assertEquals(2, entity.packVersion)
        assertEquals("admin_founder_uid", entity.reviewedBy)
        assertEquals("Verified against WHO EML", entity.reviewNotes)

        val roundTrip = entity.toDomain()
        assertEquals(original.id, roundTrip.id)
        assertEquals(original.stemEn, roundTrip.stemEn)
        assertEquals(original.distractorRationales["B"]?.ar, roundTrip.distractorRationales["B"]?.ar)
        assertEquals(original.referenceCitation, roundTrip.referenceCitation)
    }
}
