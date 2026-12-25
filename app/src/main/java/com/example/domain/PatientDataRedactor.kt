package com.example.domain

data class PiiCheckResult(
    val hasPhi: Boolean,
    val matchedCategories: List<String>,
    val redactedPreview: String
)

/**
 * Client-side PHI/PII detector and redactor applied BEFORE any prompt reaches
 * online Gemini (Firebase AI Logic) or Firestore shared cache.
 * Designed carefully to avoid false positives on normal clinical doses, lab values,
 * patient age/weight descriptors, or pharmacology drug codes.
 */
object PatientDataRedactor {

    private val EMAIL_REGEX = Regex("""\b[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}\b""")
    private val INTL_OR_LOCAL_PHONE_REGEX = Regex(
        """(?<!\d)(?:\+(?:967|966|971|974|968|973|20|1|44)[\s\-]?\d[\d\s\-]{6,12}\d|00(?:967|966|971|974|968|973)\d{7,10}|05\d[\s\-]?\d{3}[\s\-]?\d{4}|7[01378]\d[\s\-]?\d{3}[\s\-]?\d{3})(?!\d)"""
    )
    private val SAUDI_OR_GCC_ID_REGEX = Regex("""(?<!\d)[12]\d{9}(?!\d)""")
    private val MRN_OR_FILE_REGEX = Regex(
        """(?i)\b(?:mrn|patient\s*id|pt\s*id|file\s*(?:no|number|#)|national\s*id|iqama)\s*[:#\-]?\s*[a-z0-9\-]{3,20}\b|(?:رقم\s*الملف|رقم\s*السجل|ملف\s*رقم|رقم\s*الهوية|الهوية\s*الوطنية|رقم\s*الإقامة|رقم\s*البطاقة)\s*[:#\-]?\s*[\p{L}0-9\-]{3,20}"""
    )
    private val PATIENT_NAME_REGEX = Regex(
        """(?i)\b(?:patient\s*name|pt\s*name|full\s*name)\s*[:\-]\s*[^\n,;]{2,45}|(?:اسم\s*المريض(?:ة)?|المريض(?:ة)?)\s*[:\-]\s*[^\n,;،]{2,45}"""
    )
    private val DOB_REGEX = Regex(
        """(?i)(?:\bdob\b|date\s*of\s*birth|تاريخ\s*الميلاد)\s*[:\-]?\s*\d{1,4}[/\-]\d{1,2}[/\-]\d{1,4}"""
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
        if (SAUDI_OR_GCC_ID_REGEX.containsMatchIn(redacted)) {
            categories.add("NATIONAL_ID")
            redacted = SAUDI_OR_GCC_ID_REGEX.replace(redacted, "[REDACTED_NATIONAL_ID]")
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
}
