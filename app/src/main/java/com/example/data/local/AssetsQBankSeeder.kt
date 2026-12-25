package com.example.data.local

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import com.example.domain.AcademicSubject
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QuestionDetailCard
import com.example.domain.QuestionItem
import com.example.domain.QuestionOption
import java.io.InputStreamReader

data class BundledAssetsParseResult(
    val questions: List<QuestionEntity>,
    val references: List<ReferenceEntryEntity>
)

/**
 * Memory-safe streaming JsonReader for the bundled 4.38 MB master QBank (2,363 MCQs + 15 references).
 * Runs in O(N) streaming fashion without allocating an intermediate multi-megabyte AST Map.
 */
object AssetsQBankSeeder {
    private const val ASSET_FILE_NAME = "qbank_master_2363.json"
    private val LETTERS = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
    private val ARABIC_SCRIPT_REGEX = Regex("[\\u0600-\\u06FF]")

    fun parseFromAssets(context: Context): BundledAssetsParseResult {
        val questions = ArrayList<QuestionEntity>(2400)
        val references = ArrayList<ReferenceEntryEntity>(24)

        context.assets.open(ASSET_FILE_NAME).use { inputStream ->
            JsonReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "questions" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readQuestion(reader)?.let { questions.add(it) }
                            }
                            reader.endArray()
                        }
                        "references" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                readReference(reader)?.let { references.add(it) }
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        return BundledAssetsParseResult(questions = questions, references = references)
    }

    private fun readQuestion(reader: JsonReader): QuestionEntity? {
        var uid = ""
        var category = "pharmacology"
        var displayNumber = ""
        var source = ""
        var en = ""
        var ar = ""
        var hint = ""
        var correctIndex = 0
        var typoAlert = ""
        var summary = ""
        val rawOptions = mutableListOf<Pair<String, String>>()
        val cards = mutableListOf<QuestionDetailCard>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "uid" -> uid = nextNullableString(reader)
                "category" -> category = nextNullableString(reader).ifBlank { "pharmacology" }
                "displayNumber" -> displayNumber = nextNullableString(reader)
                "source" -> source = nextNullableString(reader)
                "en" -> en = nextNullableString(reader)
                "ar" -> ar = nextNullableString(reader)
                "hint" -> hint = nextNullableString(reader)
                "correctIndex" -> correctIndex = nextNullableInt(reader, 0)
                "typoAlert" -> typoAlert = nextNullableString(reader)
                "summary" -> summary = nextNullableString(reader)
                "options" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            var optEn = ""
                            var optAr = ""
                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "en" -> optEn = nextNullableString(reader)
                                    "ar" -> optAr = nextNullableString(reader)
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                            rawOptions.add(optEn to optAr)
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                "cards" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            cards.add(readCard(reader))
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (uid.isBlank() || rawOptions.isEmpty()) return null

        val subject = AcademicSubject.fromId(category)
        val options = rawOptions.mapIndexed { index, pair ->
            val key = LETTERS.getOrElse(index) { "${index + 1}" }
            QuestionOption(key = key, en = pair.first, ar = pair.second)
        }
        val safeIdx = correctIndex.coerceIn(0, options.lastIndex)
        val correctKey = options[safeIdx].key
        val correctOptionEn = options[safeIdx].en.ifBlank { correctKey }
        val correctOptionAr = options[safeIdx].ar.ifBlank { correctOptionEn }

        val summaryIsArabic = summary.isNotBlank() && ARABIC_SCRIPT_REGEX.containsMatchIn(summary)
        val safeOptionEn = correctOptionEn.takeIf { it.isNotBlank() && !ARABIC_SCRIPT_REGEX.containsMatchIn(it) }.orEmpty()
        val safeSourceEn = source.takeIf { it.isNotBlank() && !ARABIC_SCRIPT_REGEX.containsMatchIn(it) }.orEmpty()
        val cardDetailEn = cards.firstOrNull { it.isCorrect }?.let { c ->
            listOf(c.name, c.field1, c.field2).filter { it.isNotBlank() && !ARABIC_SCRIPT_REGEX.containsMatchIn(it) }.joinToString(" · ")
        }.orEmpty()
        val optionLabelEn = if (safeOptionEn.isNotBlank()) "$correctKey ($safeOptionEn)" else "Option $correctKey"
        val rationaleEn = when {
            summary.isNotBlank() && !summaryIsArabic -> summary
            cardDetailEn.isNotBlank() -> "Keyed answer: $optionLabelEn — $cardDetailEn"
            safeSourceEn.isNotBlank() -> "Keyed answer: $optionLabelEn — Source: $safeSourceEn"
            else -> "Keyed answer: $optionLabelEn"
        }
        val rationaleAr = when {
            summaryIsArabic -> summary
            summary.isNotBlank() -> "الإجابة المسجلة ($correctKey): $correctOptionAr — $summary"
            else -> "الإجابة المسجلة ($correctKey): $correctOptionAr"
        }

        val domainItem = QuestionItem(
            id = uid,
            subject = subject,
            fipCluster = clusterForSubject(subject),
            fipDomain = domainForSubject(subject),
            examTracks = tracksForCategory(category, source),
            bloomLevel = "application",
            difficulty = "medium",
            hasCalculation = subject == AcademicSubject.CALCULATIONS,
            stemEn = en.ifBlank { ar },
            stemArSummary = ar.ifBlank { en },
            optionA = options.getOrNull(0)?.en.orEmpty(),
            optionB = options.getOrNull(1)?.en.orEmpty(),
            optionC = options.getOrNull(2)?.en.orEmpty(),
            optionD = options.getOrNull(3)?.en.orEmpty(),
            correctKey = correctKey,
            rationaleCorrectEn = rationaleEn,
            rationaleCorrectAr = rationaleAr,
            evidenceQuote = "",
            referenceCitation = source.ifBlank { "Al-Adham Pharma Legacy Archive" },
            verificationStatus = ContentReviewStatus.APPROVED,
            options = options,
            displayNumber = displayNumber,
            source = source,
            hintAr = hint,
            typoAlert = typoAlert,
            cards = cards,
            provenanceTier = ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT
        )

        return QuestionEntity.fromDomain(
            q = domainItem,
            packId = "adham_master_2363_v1",
            packVersion = 1,
            reviewedBy = "bundled_asset_import",
            reviewNotes = "Bundled offline archive — structural checks passed; clinical peer review ongoing",
            provenanceTier = ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT
        )
    }

    private fun readCard(reader: JsonReader): QuestionDetailCard {
        var name = ""
        var isCorrect = false
        var f1l = ""
        var f1 = ""
        var f2l = ""
        var f2 = ""
        var f3l = ""
        var f3 = ""
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "name" -> name = nextNullableString(reader)
                "isCorrect" -> isCorrect = nextNullableBoolean(reader)
                "field1Label" -> f1l = nextNullableString(reader)
                "field1" -> f1 = nextNullableString(reader)
                "field2Label" -> f2l = nextNullableString(reader)
                "field2" -> f2 = nextNullableString(reader)
                "field3Label" -> f3l = nextNullableString(reader)
                "field3" -> f3 = nextNullableString(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return QuestionDetailCard(
            name = name,
            isCorrect = isCorrect,
            field1Label = f1l,
            field1 = f1,
            field2Label = f2l,
            field2 = f2,
            field3Label = f3l,
            field3 = f3
        )
    }

    private fun readReference(reader: JsonReader): ReferenceEntryEntity? {
        var id = ""
        var subject = ""
        var book = ""
        var title = ""
        var desc = ""
        var ar = ""
        var en = ""
        var tag = ""
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = nextNullableString(reader)
                "subject" -> subject = nextNullableString(reader)
                "book" -> book = nextNullableString(reader)
                "title" -> title = nextNullableString(reader)
                "desc" -> desc = nextNullableString(reader)
                "ar" -> ar = nextNullableString(reader)
                "en" -> en = nextNullableString(reader)
                "tag" -> tag = nextNullableString(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (id.isBlank() || title.isBlank()) return null

        val combinedDesc = buildString {
            if (book.isNotBlank()) appendLine("الكتاب: $book")
            if (desc.isNotBlank()) appendLine(desc)
            if (ar.isNotBlank()) appendLine(ar)
            if (en.isNotBlank()) append(en)
        }.trim()

        return ReferenceEntryEntity(
            refId = id,
            subjectAr = subject.ifBlank { "مراجع صيدلانية" },
            title = title,
            descriptionAr = combinedDesc.ifBlank { desc },
            tag = tag.ifBlank { "مرجع علمي" },
            isMissingAlert = false
        )
    }

    private fun clusterForSubject(subject: AcademicSubject): FipCluster = when (subject) {
        AcademicSubject.LAW_ETHICS, AcademicSubject.PHARMACY_MANAGEMENT -> FipCluster.ORG_MANAGEMENT
        AcademicSubject.INDUSTRIAL_PHARMACY, AcademicSubject.PHARMACEUTICS -> FipCluster.ORG_MANAGEMENT
        AcademicSubject.OTC_CASES -> FipCluster.PUBLIC_HEALTH
        else -> FipCluster.PHARMACEUTICAL_CARE
    }

    private fun domainForSubject(subject: AcademicSubject): String = when (subject) {
        AcademicSubject.PHARMACOLOGY -> "2.1 Patient assessment & pharmacology"
        AcademicSubject.CLINICAL_PHARMACY, AcademicSubject.LAB_VALUES -> "2.4 Monitor medicines therapy"
        AcademicSubject.RX_READING -> "2.2 Dispensing & medication safety"
        AcademicSubject.CALCULATIONS -> "2.3 Pharmaceutical calculations"
        AcademicSubject.LAW_ETHICS -> "3.1 Legislation & ethics"
        AcademicSubject.PHARMACY_MANAGEMENT -> "3.2 Pharmacy workflow & inventory"
        else -> "1.2 Pharmaceutical sciences foundation"
    }

    private fun tracksForCategory(category: String, source: String): List<String> {
        val norm = category.trim().lowercase()
        val src = source.lowercase()
        val tracks = mutableListOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE")
        when {
            norm == "prometric_sa" || "sple" in src || "بروميترك" in src -> {
                tracks.addAll(listOf("UAE_DHA_PHARM", "QATAR_DHP", "OMAN_OMSB", "BAHRAIN_NHRA"))
            }
            norm == "clinical_pharmacy" || norm == "clinical" || norm == "otc_cases" -> {
                tracks.addAll(listOf("UAE_DHA_CLIN", "US_NAPLEX", "AU_OPRA"))
            }
            norm == "calculations" -> {
                tracks.addAll(listOf("UK_GPHC", "US_NAPLEX", "UAE_DHA_PHARM"))
            }
            norm == "ethics_law" || norm == "law" -> {
                return listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE")
            }
        }
        return tracks.distinct()
    }

    private fun nextNullableString(reader: JsonReader): String =
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            ""
        } else {
            reader.nextString().trim()
        }

    private fun nextNullableInt(reader: JsonReader, default: Int): Int =
        when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                default
            }
            JsonToken.NUMBER -> reader.nextInt()
            JsonToken.STRING -> reader.nextString().toIntOrNull() ?: default
            else -> {
                reader.skipValue()
                default
            }
        }

    private fun nextNullableBoolean(reader: JsonReader): Boolean =
        when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                false
            }
            JsonToken.BOOLEAN -> reader.nextBoolean()
            else -> {
                reader.skipValue()
                false
            }
        }
}
