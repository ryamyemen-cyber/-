package com.example

import com.example.config.PaymentConfig
import com.example.data.local.PharmaDatabase
import com.example.domain.ContentReviewStatus
import com.example.domain.OpenFdaOfflineDdiAdapter
import com.example.domain.QBankPackEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicalDdiAndJsonBatchTest {

    private val ddi = OpenFdaOfflineDdiAdapter()

    @Test
    fun `DDI adapter finds major and contraindicated pairs symmetrically regardless of case or whitespace`() {
        val fwd = ddi.checkInteraction("Warfarin", "Metronidazole")
        val rev = ddi.checkInteraction("  metronidazole ", "WARFARIN")

        assertNotNull(fwd)
        assertNotNull(rev)
        assertEquals("MAJOR", fwd!!.severity)
        assertEquals(fwd.severity, rev!!.severity)
        assertTrue("Source attribution must be present", fwd.source.isNotBlank())

        val contra = ddi.checkInteraction("sildenafil", "Nitroglycerin")
        assertNotNull(contra)
        assertEquals("CONTRAINDICATED", contra!!.severity)
        assertTrue(contra.managementAr.isNotBlank())
        assertTrue(contra.managementEn.isNotBlank())
    }

    @Test
    fun `DDI adapter returns null for blank, identical, or non-interacting pairs`() {
        assertNull(ddi.checkInteraction("", "Warfarin"))
        assertNull(ddi.checkInteraction("Warfarin", "   "))
        assertNull(ddi.checkInteraction("Warfarin", "warfarin"))
        assertNull(ddi.checkInteraction("Paracetamol", "Amoxicillin"))
    }

    @Test
    fun `JSON batch parser accepts valid array and envelope and ALWAYS stages as PENDING_HUMAN_REVIEW`() {
        val envelopeJson = """
            {
              "schema_version": 1,
              "questions": [
                {
                  "id": "YEM-TEST-001",
                  "subject": "pharmacology",
                  "fip_cluster": "pharmaceutical_care",
                  "exam_tracks": ["YEMEN_SANAA", "KSA_SPLE"],
                  "stem_en": "A 62-year-old patient on warfarin starts metronidazole. Which monitoring action is most appropriate?",
                  "stem_ar_summary": "مريض يستخدم الوارفارين وبدأ ميترونيدازول.",
                  "options": {
                    "A": "Check INR within 3-5 days and consider warfarin dose reduction",
                    "B": "Double the warfarin dose immediately",
                    "C": "No interaction exists",
                    "D": "Switch warfarin to aspirin 81 mg"
                  },
                  "correct_key": "A",
                  "rationale_correct_en": "Metronidazole inhibits CYP2C9, markedly increasing S-warfarin exposure and INR.",
                  "rationale_correct_ar": "ميترونيدازول يثبط إنزيم CYP2C9 ويرفع INR.",
                  "reference_citation": "DailyMed FDA SPL (Public Domain)",
                  "verification_status": "APPROVED"
                }
              ]
            }
        """.trimIndent()

        val report = QBankPackEngine.parseAndValidateBatch(envelopeJson)
        assertTrue("Valid envelope should pass validation: ${report.errors}", report.isValid)
        assertEquals(1, report.validQuestions.size)
        assertEquals(1, report.detectedSchemaVersion)
        assertEquals(64, report.contentSha256.length)
        // CRITICAL: Even when input JSON claims "APPROVED", parser MUST force PENDING_HUMAN_REVIEW
        assertEquals(ContentReviewStatus.PENDING_HUMAN_REVIEW, report.validQuestions.first().verificationStatus)

        val dbResult = PharmaDatabase.parseVerifiedJsonBatch(envelopeJson)
        assertTrue(dbResult.isSuccess)
        assertEquals(ContentReviewStatus.PENDING_HUMAN_REVIEW, dbResult.getOrThrow().first().verificationStatus)
    }

    @Test
    fun `JSON batch parser rejects malformed JSON, unsupported schema_version, missing fields, and duplicate IDs`() {
        // 1. Malformed syntax
        val badSyntax = QBankPackEngine.parseAndValidateBatch("[{broken json")
        assertFalse(badSyntax.isValid)
        assertTrue(badSyntax.errors.first().contains("Invalid JSON"))

        // 2. Unsupported schema_version
        val badSchema = QBankPackEngine.parseAndValidateBatch("""{"schema_version":99,"questions":[]}""")
        assertFalse(badSchema.isValid)
        assertTrue(badSchema.errors.first().contains("Unsupported schema_version=99"))

        // 3. Missing required fields & invalid correct_key
        val missingFields = QBankPackEngine.parseAndValidateBatch(
            """
            [
              {
                "id": "BAD-01",
                "stem_en": "Too short",
                "options": {"A": "One", "B": "", "C": "Three", "D": "Four"},
                "correct_key": "E",
                "rationale_correct_en": "Short",
                "reference_citation": ""
              }
            ]
            """.trimIndent()
        )
        assertFalse(missingFields.isValid)
        assertTrue(missingFields.errors.any { it.contains("correct_key") })
        assertTrue(missingFields.errors.any { it.contains("reference_citation") })
        assertTrue(missingFields.errors.any { it.contains("options A, B, C, D") })

        // 4. Duplicate IDs within batch and against existing DB
        val singleValidItem = """
            {
              "id": "DUP-01",
              "stem_en": "Which oral beta-lactam requires clavulanate to inhibit beta-lactamase enzymes?",
              "options": {"A": "Amoxicillin", "B": "Vancomycin", "C": "Linezolid", "D": "Daptomycin"},
              "correct_key": "A",
              "rationale_correct_en": "Clavulanic acid irreversibly inhibits class A beta-lactamases to protect amoxicillin.",
              "reference_citation": "WHO EML 2025"
            }
        """.trimIndent()
        val dupInBatch = QBankPackEngine.parseAndValidateBatch("[$singleValidItem, $singleValidItem]")
        assertFalse(dupInBatch.isValid)
        assertEquals(listOf("DUP-01"), dupInBatch.duplicateIds)

        val dupInDb = QBankPackEngine.parseAndValidateBatch("[$singleValidItem]", existingQuestionIds = setOf("DUP-01"))
        assertFalse(dupInDb.isValid)
        assertEquals(listOf("DUP-01"), dupInDb.duplicateIds)
    }

    @Test
    fun `JSON batch parser excludes QUARANTINED items from reviewable output`() {
        val json = """
            [
              {
                "id": "Q-QUAR-1",
                "final_status": "QUARANTINE",
                "stem_en": "This item failed clinical check and must be quarantined.",
                "options": {"A": "1", "B": "2", "C": "3", "D": "4"},
                "correct_key": "A",
                "rationale_correct_en": "Quarantined rationale text here.",
                "reference_citation": "Test Ref"
              }
            ]
        """.trimIndent()
        val report = QBankPackEngine.parseAndValidateBatch(json)
        assertEquals(1, report.quarantinedCount)
        assertTrue(report.validQuestions.isEmpty())
        assertFalse(report.isValid)
    }

    @Test
    fun `placeholder Yemen payment numbers and WhatsApp checkout are strictly disabled`() {
        assertFalse(PaymentConfig.IS_MERCHANT_PAYMENT_CONFIGURED)
        assertFalse(PaymentConfig.isWhatsAppCheckoutEnabled())
        assertTrue(PaymentConfig.MERCHANT_WHATSAPP_NUMBER.isBlank())
        assertTrue(PaymentConfig.yemenWallets.none { it.isConfigured || it.accountValue.isNotBlank() })
    }
}
