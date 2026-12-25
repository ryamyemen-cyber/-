package com.example.domain

data class PiiCheckResult(
    val hasPhi: Boolean,
    val matchedCategories: List<String>,
    val redactedPreview: String
)

/**
 * Client-side PHI/PII detector and redactor applied BEFORE any prompt or context
 * reaches online Gemini (Firebase AI Logic) or Firestore shared cache.
 * Designed carefully to avoid false positives on normal clinical doses, lab values,
 * anonymized age/weight descriptors, or pharmacology drug codes.
 */
object PatientDataRedactor {

    private val EMAIL_REGEX = Regex("""\b[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}\b""")

    private val INTL_OR_LOCAL_PHONE_REGEX = Regex(
        """(?<!\d)(?:\+(?:967|966|971|974|968|973|965|962|20|1|44)[\s\-]?\d[\d\s\-]{6,12}\d|\+\d{1,3}[\s\-]\d[\d\s\-]{6,12}\d|00(?:967|966|971|974|968|973|965|962|20)\d{7,10}|0?5\d[\s\-]?\d{3}[\s\-]?\d{4}|(?:967[\s\-]?)?0?7[01378]\d[\s\-]?\d{3}[\s\-]?\d{3}|01\d[\s\-]?\d{3}[\s\-]?\d{4})(?!\d)"""
    )

    private val LABELED_PHONE_REGEX = Regex(
        """(?i)(?:\b(?:tel|telephone|phone|mobile|cell|whatsapp|contact)\b|(?:هاتف|تلفون|تليفون|جوال|موبايل|واتس(?:اب)?|رقم\s*(?:التواصل|الهاتف|الجوال)))\s*[:#\-]?\s*\+?\d[\d\s\-]{6,14}\d"""
    )

    private val SAUDI_OR_GCC_ID_REGEX = Regex("""(?<!\d)[12]\d{9}(?!\d)""")
    private val YEMEN_11_DIGIT_ID_REGEX = Regex("""(?<!\d)0\d{10}(?!\d)""")
    private val SSN_REGEX = Regex("""(?<!\d)\d{3}-\d{2}-\d{4}(?!\d)""")

    private val MRN_OR_FILE_REGEX = Regex(
        """(?i)\b(?:mrn|patient\s*id|pt\s*id|file\s*(?:no|number|#)|medical\s*record|national\s*id|iqama|passport\s*(?:no|number|#)?)\s*[:#\-]?\s*[a-z0-9\-]{3,20}\b|(?:رقم\s*الملف|رقم\s*السجل|ملف\s*رقم|رقم\s*الهوية|الهوية\s*الوطنية|البطاقة\s*الشخصية|رقم\s*الإقامة|رقم\s*البطاقة|رقم\s*الجواز)\s*[:#\-]?\s*[\p{L}0-9\-]{3,20}"""
    )

    private val PATIENT_NAME_REGEX = Regex(
        """(?i)\b(?:patient\s*name|pt\s*name|full\s*name|mr\.?|mrs\.?|ms\.?)\s*[:\-]\s*[^\n,;]{2,45}|(?:اسم\s*المريض(?:ة)?|المريض(?:ة)?\s*المدعو|الأخ|الأخت|الاسم\s*الكامل)\s*[:\-]\s*[^\n,;،]{2,45}"""
    )

    private val DOB_REGEX = Regex(
        """(?i)(?:\bdob\b|date\s*of\s*birth|born\s*on|تاريخ\s*الميلاد|مواليد)\s*[:\-]?\s*\d{1,4}(?:[/\-]\d{1,2}[/\-]\d{1,4})?"""
    )

    private fun normalizeArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                    in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun inspect(rawText: String): PiiCheckResult {
        if (rawText.isBlank()) {
            return PiiCheckResult(hasPhi = false, matchedCategories = emptyList(), redactedPreview = rawText)
        }

        val normalized = normalizeArabicDigits(rawText)
        val categories = linkedSetOf<String>()
        var redacted = normalized

        if (EMAIL_REGEX.containsMatchIn(redacted)) {
            categories.add("EMAIL")
            redacted = EMAIL_REGEX.replace(redacted, "[REDACTED_EMAIL]")
        }
        if (INTL_OR_LOCAL_PHONE_REGEX.containsMatchIn(redacted)) {
            categories.add("PHONE")
            redacted = INTL_OR_LOCAL_PHONE_REGEX.replace(redacted, "[REDACTED_PHONE]")
        }
        if (LABELED_PHONE_REGEX.containsMatchIn(redacted)) {
            categories.add("PHONE")
            redacted = LABELED_PHONE_REGEX.replace(redacted, "[REDACTED_PHONE]")
        }
        if (SAUDI_OR_GCC_ID_REGEX.containsMatchIn(redacted)) {
            categories.add("NATIONAL_ID")
            redacted = SAUDI_OR_GCC_ID_REGEX.replace(redacted, "[REDACTED_NATIONAL_ID]")
        }
        if (YEMEN_11_DIGIT_ID_REGEX.containsMatchIn(redacted)) {
            categories.add("NATIONAL_ID")
            redacted = YEMEN_11_DIGIT_ID_REGEX.replace(redacted, "[REDACTED_NATIONAL_ID]")
        }
        if (SSN_REGEX.containsMatchIn(redacted)) {
            categories.add("NATIONAL_ID")
            redacted = SSN_REGEX.replace(redacted, "[REDACTED_SSN]")
        }
        if (MRN_OR_FILE_REGEX.containsMatchIn(redacted)) {
            categories.add("MRN_OR_ID")
            redacted = MRN_OR_FILE_REGEX.replace(redacted, "[REDACTED_ID]")
        }
        if (PATIENT_NAME_REGEX.containsMatchIn(redacted)) {
            categories.add("PATIENT_NAME")
            redacted = PATIENT_NAME_REGEX.replace(redacted, "[REDACTED_PATIENT_NAME]")
        }
        if (DOB_REGEX.containsMatchIn(redacted)) {
            categories.add("DOB")
            redacted = DOB_REGEX.replace(redacted, "[REDACTED_DOB]")
        }

        return PiiCheckResult(
            hasPhi = categories.isNotEmpty(),
            matchedCategories = categories.toList(),
            redactedPreview = redacted
        )
    }

    /**
     * Inspects multiple text segments together and aggregates any PHI/PII findings.
     */
    fun inspectAll(vararg segments: String?): PiiCheckResult {
        val categories = linkedSetOf<String>()
        var firstPreview = ""
        for (segment in segments) {
            if (segment.isNullOrBlank()) continue
            val res = inspect(segment)
            if (firstPreview.isEmpty()) firstPreview = res.redactedPreview
            categories.addAll(res.matchedCategories)
        }
        return PiiCheckResult(
            hasPhi = categories.isNotEmpty(),
            matchedCategories = categories.toList(),
            redactedPreview = firstPreview
        )
    }

    /**
     * Inspects the ENTIRE outbound AI payload: user prompt, session context text,
     * every field on the active QuestionItem (important for user-authored or imported items),
     * and recent chat history turns BEFORE any cloud call or cache write.
     */
    fun inspectOutboundPayload(
        userPrompt: String,
        questionContextText: String,
        questionItem: QuestionItem?,
        historyTexts: List<String>
    ): PiiCheckResult {
        val segments = mutableListOf<String>()
        segments.add(userPrompt)
        if (questionContextText.isNotBlank()) segments.add(questionContextText)
        historyTexts.filter { it.isNotBlank() }.forEach { segments.add(it) }

        if (questionItem != null) {
            segments.add(questionItem.stemEn)
            segments.add(questionItem.stemArSummary)
            segments.add(questionItem.optionA)
            segments.add(questionItem.optionB)
            segments.add(questionItem.optionC)
            segments.add(questionItem.optionD)
            questionItem.resolvedOptions().forEach { opt ->
                segments.add(opt.en)
                segments.add(opt.ar)
            }
            segments.add(questionItem.rationaleCorrectEn)
            segments.add(questionItem.rationaleCorrectAr)
            questionItem.distractorRationales.values.forEach { b ->
                segments.add(b.en)
                segments.add(b.ar)
            }
            segments.add(questionItem.evidenceQuote)
            segments.add(questionItem.referenceCitation)
            segments.add(questionItem.hintAr)
            segments.add(questionItem.typoAlert)
            questionItem.cards.forEach { card ->
                segments.add(card.name)
                segments.add(card.field1Label)
                segments.add(card.field1)
                segments.add(card.field2Label)
                segments.add(card.field2)
                segments.add(card.field3Label)
                segments.add(card.field3)
            }
        }

        val combined = inspectAll(*segments.toTypedArray())
        val userPreview = inspect(userPrompt).redactedPreview
        return combined.copy(redactedPreview = userPreview)
    }
}
