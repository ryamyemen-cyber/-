package com.example.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Mandatory clinical content lifecycle:
 * DRAFT -> PENDING_HUMAN_REVIEW -> APPROVED (with REJECTED / QUARANTINED gates).
 * Automated AI checks or JSON imports NEVER set APPROVED directly.
 */
object ContentReviewStatus {
    const val DRAFT = "DRAFT"
    const val PENDING_HUMAN_REVIEW = "PENDING_HUMAN_REVIEW"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val QUARANTINED = "QUARANTINED"

    val all: Set<String> = setOf(DRAFT, PENDING_HUMAN_REVIEW, APPROVED, REJECTED, QUARANTINED)
}

data class QBankPackMetadata(
    val packId: String,
    val titleEn: String,
    val titleAr: String,
    val country: String,
    val examTrack: String,
    val specialty: String,
    val topic: String,
    val packVersion: Int,
    val schemaVersion: Int = QBankPackEngine.SUPPORTED_SCHEMA_VERSION,
    val language: String = "bilingual",
    val questionCount: Int,
    val chunkCount: Int,
    val status: String = ContentReviewStatus.PENDING_HUMAN_REVIEW,
    val statusRevision: Int = 1,
    val sourceLicenseSummary: String,
    val contentSha256: String,
    val reviewedBy: String = "",
    val reviewedAtEpochMs: Long = 0L,
    val reviewNotes: String = "",
    val updatedAtEpochMs: Long = 0L
)

data class QBankPackChunk(
    val chunkIndex: Int,
    val packId: String,
    val packVersion: Int,
    val schemaVersion: Int,
    val questionCount: Int,
    val chunkSha256: String,
    val questionsJson: String
)

data class BatchValidationReport(
    val validQuestions: List<QuestionItem>,
    val errors: List<String>,
    val duplicateIds: List<String>,
    val quarantinedCount: Int,
    val detectedSchemaVersion: Int,
    val contentSha256: String
) {
    val isValid: Boolean
        get() = errors.isEmpty() && duplicateIds.isEmpty() && validQuestions.isNotEmpty()
}

enum class SyncConflictResolution {
    APPLY_CLOUD,
    KEEP_LOCAL,
    NO_OP_IDENTICAL
}

/**
 * Pure-Kotlin QBank Pack integrity, chunking, strict JSON validation, GZIP import/export,
 * and conflict-resolution engine.
 */
object QBankPackEngine {
    const val SUPPORTED_SCHEMA_VERSION = 1
    const val DEFAULT_CHUNK_SIZE = 25
    private val VALID_4_KEYS = setOf("A", "B", "C", "D")
    private val OPTION_LETTERS = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{3,64}$")

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun gzipCompress(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return out.toByteArray()
    }

    fun gunzipDecompress(bytes: ByteArray): String {
        val input = ByteArrayInputStream(bytes)
        return GZIPInputStream(input).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun serializeOptionsJson(options: List<QuestionOption>): String {
        val sb = StringBuilder("[")
        options.forEachIndexed { idx, opt ->
            if (idx > 0) sb.append(',')
            sb.append("{\"k\":${jsonString(opt.key)},\"en\":${jsonString(opt.en)},\"ar\":${jsonString(opt.ar)}}")
        }
        sb.append("]")
        return sb.toString()
    }

    fun parseOptionsJson(raw: String): List<QuestionOption> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val parsed = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return parsed.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val key = (map["k"] as? String)?.trim()?.ifBlank { null } ?: OPTION_LETTERS.getOrElse(idx) { "O$idx" }
            val en = (map["en"] as? String).orEmpty()
            val ar = (map["ar"] as? String).orEmpty()
            QuestionOption(key = key, en = en, ar = ar)
        }
    }

    fun serializeCardsJson(cards: List<QuestionDetailCard>): String {
        if (cards.isEmpty()) return ""
        val sb = StringBuilder("[")
        cards.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"name\":${jsonString(c.name)},")
            sb.append("\"isCorrect\":${c.isCorrect},")
            sb.append("\"f1l\":${jsonString(c.field1Label)},\"f1\":${jsonString(c.field1)},")
            sb.append("\"f2l\":${jsonString(c.field2Label)},\"f2\":${jsonString(c.field2)},")
            sb.append("\"f3l\":${jsonString(c.field3Label)},\"f3\":${jsonString(c.field3)}")
            sb.append('}')
        }
        sb.append("]")
        return sb.toString()
    }

    fun parseCardsJson(raw: String): List<QuestionDetailCard> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val parsed = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return parsed.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            QuestionDetailCard(
                name = (m["name"] as? String).orEmpty(),
                isCorrect = (m["isCorrect"] as? Boolean) ?: false,
                field1Label = ((m["f1l"] as? String) ?: (m["field1Label"] as? String)).orEmpty(),
                field1 = ((m["f1"] as? String) ?: (m["field1"] as? String)).orEmpty(),
                field2Label = ((m["f2l"] as? String) ?: (m["field2Label"] as? String)).orEmpty(),
                field2 = ((m["f2"] as? String) ?: (m["field2"] as? String)).orEmpty(),
                field3Label = ((m["f3l"] as? String) ?: (m["field3Label"] as? String)).orEmpty(),
                field3 = ((m["f3"] as? String) ?: (m["field3"] as? String)).orEmpty()
            )
        }
    }

    /**
     * Canonical deterministic JSON serialization for checksum calculation and chunk storage.
     */
    fun serializeQuestionsCanonical(questions: List<QuestionItem>): String {
        val sorted = questions.sortedBy { it.id }
        val sb = StringBuilder()
        sb.append('[')
        sorted.forEachIndexed { idx, q ->
            if (idx > 0) sb.append(',')
            val opts = q.resolvedOptions()
            val optMap = opts.associateBy { it.key.uppercase() }
            sb.append('{')
            sb.append("\"schema_version\":$SUPPORTED_SCHEMA_VERSION,")
            sb.append("\"id\":${jsonString(q.id)},")
            sb.append("\"subject\":${jsonString(q.subject.id)},")
            sb.append("\"fip_cluster\":${jsonString(q.fipCluster.id)},")
            sb.append("\"fip_domain\":${jsonString(q.fipDomain)},")
            sb.append("\"exam_tracks\":[${q.examTracks.joinToString(",") { jsonString(it) }}],")
            sb.append("\"bloom_level\":${jsonString(q.bloomLevel)},")
            sb.append("\"difficulty\":${jsonString(q.difficulty)},")
            sb.append("\"has_calculation\":${q.hasCalculation},")
            sb.append("\"stem_en\":${jsonString(q.stemEn)},")
            sb.append("\"stem_ar_summary\":${jsonString(q.stemArSummary)},")
            if (opts.size == 4 && opts.all { it.ar.isBlank() } &&
                optMap.keys.containsAll(VALID_4_KEYS)
            ) {
                sb.append("\"options\":{")
                sb.append("\"A\":${jsonString(optMap["A"]?.en ?: q.optionA)},")
                sb.append("\"B\":${jsonString(optMap["B"]?.en ?: q.optionB)},")
                sb.append("\"C\":${jsonString(optMap["C"]?.en ?: q.optionC)},")
                sb.append("\"D\":${jsonString(optMap["D"]?.en ?: q.optionD)}")
                sb.append("},")
            } else {
                sb.append("\"options\":${serializeOptionsJson(opts)},")
            }
            sb.append("\"correct_key\":${jsonString(q.correctKey.uppercase())},")
            sb.append("\"rationale_correct_en\":${jsonString(q.rationaleCorrectEn)},")
            sb.append("\"rationale_correct_ar\":${jsonString(q.rationaleCorrectAr)},")
            sb.append("\"distractor_analysis\":{")
            val distractorEntries = opts.mapNotNull { o ->
                q.distractorRationales[o.key]?.let { bt ->
                    "\"${o.key}\":{\"en\":${jsonString(bt.en)},\"ar\":${jsonString(bt.ar)}}"
                }
            }
            sb.append(distractorEntries.joinToString(","))
            sb.append("},")
            sb.append("\"evidence_quote\":${jsonString(q.evidenceQuote)},")
            sb.append("\"reference_citation\":${jsonString(q.referenceCitation)}")
            if (q.source.isNotBlank()) sb.append(",\"source\":${jsonString(q.source)}")
            if (q.hintAr.isNotBlank()) sb.append(",\"hint\":${jsonString(q.hintAr)}")
            if (q.typoAlert.isNotBlank()) sb.append(",\"typo_alert\":${jsonString(q.typoAlert)}")
            if (q.cards.isNotEmpty()) sb.append(",\"cards\":${serializeCardsJson(q.cards)}")
            if (q.customDoorId.isNotBlank()) sb.append(",\"custom_door_id\":${jsonString(q.customDoorId)}")
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun computePackChecksum(questions: List<QuestionItem>): String =
        sha256Hex(serializeQuestionsCanonical(questions))

    /**
     * Export questions into an Al-Adham Pharma compatible JSON backup string.
     */
    fun exportQuestionsBackupJson(packName: String, questions: List<QuestionItem>): String {
        return "{\"schema_version\":$SUPPORTED_SCHEMA_VERSION,\"packName\":${jsonString(packName)},\"questions\":${serializeQuestionsCanonical(questions)}}"
    }

    fun splitIntoChunks(
        packId: String,
        packVersion: Int,
        questions: List<QuestionItem>,
        chunkSize: Int = DEFAULT_CHUNK_SIZE
    ): List<QBankPackChunk> {
        require(chunkSize in 1..100) { "chunkSize must be between 1 and 100" }
        val sorted = questions.sortedBy { it.id }
        return sorted.chunked(chunkSize).mapIndexed { idx, subset ->
            val json = serializeQuestionsCanonical(subset)
            QBankPackChunk(
                chunkIndex = idx,
                packId = packId,
                packVersion = packVersion,
                schemaVersion = SUPPORTED_SCHEMA_VERSION,
                questionCount = subset.size,
                chunkSha256 = sha256Hex(json),
                questionsJson = json
            )
        }
    }

    fun verifyAndReassembleChunks(
        metadata: QBankPackMetadata,
        chunks: List<QBankPackChunk>
    ): Result<List<QuestionItem>> {
        if (metadata.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            return Result.failure(
                IllegalArgumentException("Unsupported pack schemaVersion=${metadata.schemaVersion}; expected $SUPPORTED_SCHEMA_VERSION")
            )
        }
        if (metadata.status != ContentReviewStatus.APPROVED) {
            return Result.failure(
                IllegalStateException("Pack ${metadata.packId} is not APPROVED (status=${metadata.status})")
            )
        }
        if (chunks.size != metadata.chunkCount) {
            return Result.failure(
                IllegalStateException("Chunk count mismatch: expected ${metadata.chunkCount}, got ${chunks.size}")
            )
        }
        val ordered = chunks.sortedBy { it.chunkIndex }
        val reassembled = mutableListOf<QuestionItem>()
        val seenIds = mutableSetOf<String>()

        ordered.forEachIndexed { expectedIdx, chunk ->
            if (chunk.chunkIndex != expectedIdx) {
                return Result.failure(IllegalStateException("Missing chunk index $expectedIdx (found ${chunk.chunkIndex})"))
            }
            if (chunk.packId != metadata.packId || chunk.packVersion != metadata.packVersion) {
                return Result.failure(IllegalStateException("Chunk ${chunk.chunkIndex} metadata mismatch"))
            }
            val computedChunkHash = sha256Hex(chunk.questionsJson)
            if (!computedChunkHash.equals(chunk.chunkSha256, ignoreCase = true)) {
                return Result.failure(IllegalStateException("Chunk ${chunk.chunkIndex} SHA-256 integrity check failed"))
            }
            val report = parseAndValidateBatch(chunk.questionsJson, existingQuestionIds = seenIds)
            if (!report.isValid) {
                return Result.failure(
                    IllegalArgumentException("Chunk ${chunk.chunkIndex} validation failed: ${(report.errors + report.duplicateIds).joinToString("; ")}")
                )
            }
            report.validQuestions.forEach { q ->
                seenIds.add(q.id)
                reassembled.add(
                    q.copy(
                        verificationStatus = ContentReviewStatus.APPROVED,
                        provenanceTier = ContentProvenanceTier.HUMAN_VERIFIED
                    )
                )
            }
        }

        if (reassembled.size != metadata.questionCount) {
            return Result.failure(
                IllegalStateException("Question count mismatch: expected ${metadata.questionCount}, got ${reassembled.size}")
            )
        }
        val wholeChecksum = computePackChecksum(reassembled)
        if (!wholeChecksum.equals(metadata.contentSha256, ignoreCase = true)) {
            return Result.failure(IllegalStateException("Whole-pack SHA-256 mismatch; keeping previous local version untouched."))
        }
        return Result.success(reassembled)
    }

    fun resolvePackUpgrade(
        localVersion: Int?,
        localSha256: String?,
        cloudVersion: Int,
        cloudSha256: String
    ): SyncConflictResolution {
        if (localVersion == null) return SyncConflictResolution.APPLY_CLOUD
        return when {
            cloudVersion > localVersion -> SyncConflictResolution.APPLY_CLOUD
            cloudVersion < localVersion -> SyncConflictResolution.KEEP_LOCAL
            !cloudSha256.equals(localSha256, ignoreCase = true) -> SyncConflictResolution.APPLY_CLOUD
            else -> SyncConflictResolution.NO_OP_IDENTICAL
        }
    }

    fun resolveProgressConflict(
        localUpdatedEpochMs: Long,
        cloudUpdatedEpochMs: Long,
        localAnsweredCount: Long,
        cloudAnsweredCount: Long
    ): SyncConflictResolution {
        return when {
            cloudUpdatedEpochMs > localUpdatedEpochMs && cloudAnsweredCount >= localAnsweredCount ->
                SyncConflictResolution.APPLY_CLOUD
            localUpdatedEpochMs > cloudUpdatedEpochMs -> SyncConflictResolution.KEEP_LOCAL
            cloudAnsweredCount > localAnsweredCount -> SyncConflictResolution.APPLY_CLOUD
            localAnsweredCount > cloudAnsweredCount -> SyncConflictResolution.KEEP_LOCAL
            else -> SyncConflictResolution.NO_OP_IDENTICAL
        }
    }

    /**
     * Strictly parses and validates BOTH:
     * 1) Canonical envelope/array format (options: {"A":...,"B":...,"C":...,"D":...}, correct_key)
     * 2) Al-Adham Pharma Backup format (uid, category, en, ar, options: [{"en":...,"ar":...}], correctIndex, summary, cards)
     * Always produces questions in PENDING_HUMAN_REVIEW status (NEVER auto-APPROVED).
     */
    fun parseAndValidateBatch(
        jsonText: String,
        existingQuestionIds: Set<String> = emptySet()
    ): BatchValidationReport {
        val errors = mutableListOf<String>()
        val duplicates = mutableListOf<String>()
        val valid = mutableListOf<QuestionItem>()
        var quarantined = 0
        var detectedSchema = SUPPORTED_SCHEMA_VERSION

        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) {
            return BatchValidationReport(emptyList(), listOf("JSON input is empty."), emptyList(), 0, detectedSchema, "")
        }

        val parsedRoot = try {
            SimpleJsonParser(trimmed).parseValue()
        } catch (e: Exception) {
            return BatchValidationReport(
                emptyList(),
                listOf("Invalid JSON syntax: ${e.message ?: "parse error"}"),
                emptyList(),
                0,
                detectedSchema,
                ""
            )
        }

        val itemsList: List<Any?> = when (parsedRoot) {
            is List<*> -> parsedRoot
            is Map<*, *> -> {
                val sv = (parsedRoot["schema_version"] as? Number)?.toInt() ?: SUPPORTED_SCHEMA_VERSION
                detectedSchema = sv
                if (sv != SUPPORTED_SCHEMA_VERSION) {
                    return BatchValidationReport(
                        emptyList(),
                        listOf("Unsupported schema_version=$sv (supported: $SUPPORTED_SCHEMA_VERSION)."),
                        emptyList(),
                        0,
                        sv,
                        ""
                    )
                }
                val qList = parsedRoot["questions"] as? List<*>
                if (qList == null) {
                    return BatchValidationReport(
                        emptyList(),
                        listOf("Envelope object must contain a 'questions' JSON array."),
                        emptyList(),
                        0,
                        sv,
                        ""
                    )
                }
                qList
            }
            else -> {
                return BatchValidationReport(
                    emptyList(),
                    listOf("Root JSON must be an array [...] or pack object {\"schema_version\":1,\"questions\":[...]}."),
                    emptyList(),
                    0,
                    detectedSchema,
                    ""
                )
            }
        }

        if (itemsList.isEmpty()) {
            return BatchValidationReport(emptyList(), listOf("JSON questions array is empty."), emptyList(), 0, detectedSchema, "")
        }

        val batchSeenIds = mutableSetOf<String>()

        itemsList.forEachIndexed { idx, rawItem ->
            val obj = rawItem as? Map<*, *>
            if (obj == null) {
                errors.add("Item #$idx is not a JSON object.")
                return@forEachIndexed
            }
            val itemSchema = (obj["schema_version"] as? Number)?.toInt() ?: detectedSchema
            if (itemSchema != SUPPORTED_SCHEMA_VERSION) {
                errors.add("Item #$idx has unsupported schema_version=$itemSchema.")
                return@forEachIndexed
            }

            val id = ((obj["id"] as? String) ?: (obj["uid"] as? String))?.trim().orEmpty()
            if (!VALID_ID_REGEX.matches(id)) {
                errors.add("Item #$idx has invalid or missing 'id' ('$id').")
                return@forEachIndexed
            }

            if (id in batchSeenIds || id in existingQuestionIds) {
                duplicates.add(id)
                return@forEachIndexed
            }
            batchSeenIds.add(id)

            val rawStatus = ((obj["final_status"] as? String) ?: (obj["verification_status"] as? String)).orEmpty()
            if (rawStatus.equals("QUARANTINE", ignoreCase = true) || rawStatus.equals("QUARANTINED", ignoreCase = true)) {
                quarantined++
                return@forEachIndexed
            }

            val rawSummary = (obj["summary"] as? String)?.trim().orEmpty()
            val summaryIsArabic = rawSummary.isNotBlank() && Regex("[\\u0600-\\u06FF]").containsMatchIn(rawSummary)
            val stemEn = ((obj["stem_en"] as? String) ?: (obj["en"] as? String))?.trim().orEmpty()
            val stemAr = ((obj["stem_ar_summary"] as? String) ?: (obj["ar"] as? String))?.trim().orEmpty()
            var rationaleEn = (obj["rationale_correct_en"] as? String)?.trim().orEmpty()
                .ifBlank { if (!summaryIsArabic) rawSummary else "" }
            var rationaleAr = (obj["rationale_correct_ar"] as? String)?.trim().orEmpty()
                .ifBlank { if (summaryIsArabic) rawSummary else "" }
            val source = (obj["source"] as? String)?.trim().orEmpty()
            val citation = ((obj["reference_citation"] as? String) ?: source).trim()

            if (stemEn.length < 5 && stemAr.length < 5) {
                errors.add("Item $id: missing or too short 'stem_en'.")
            }

            val rawOptions = obj["options"]
            val parsedOptions: List<QuestionOption>
            val correctKey: String

            when (rawOptions) {
                is Map<*, *> -> {
                    val optA = (rawOptions["A"] as? String)?.trim().orEmpty()
                    val optB = (rawOptions["B"] as? String)?.trim().orEmpty()
                    val optC = (rawOptions["C"] as? String)?.trim().orEmpty()
                    val optD = (rawOptions["D"] as? String)?.trim().orEmpty()
                    if (optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                        errors.add("Item $id: all four options A, B, C, D are required.")
                    }
                    correctKey = (obj["correct_key"] as? String)?.trim()?.uppercase().orEmpty()
                    if (correctKey !in VALID_4_KEYS) {
                        errors.add("Item $id: 'correct_key' must be A, B, C, or D (got '$correctKey').")
                    }
                    if (rationaleEn.length < 10) errors.add("Item $id: missing or too short 'rationale_correct_en'.")
                    if (citation.length < 3) errors.add("Item $id: missing 'reference_citation' (required for clinical traceability).")
                    parsedOptions = listOf(
                        QuestionOption("A", optA),
                        QuestionOption("B", optB),
                        QuestionOption("C", optC),
                        QuestionOption("D", optD)
                    )
                }
                is List<*> -> {
                    parsedOptions = rawOptions.mapIndexedNotNull { oIdx, item ->
                        val m = item as? Map<*, *> ?: return@mapIndexedNotNull null
                        val k = (m["k"] as? String)?.trim()?.ifBlank { null }
                            ?: OPTION_LETTERS.getOrElse(oIdx) { "${oIdx + 1}" }
                        val en = (m["en"] as? String)?.trim().orEmpty()
                        val ar = (m["ar"] as? String)?.trim().orEmpty()
                        if (en.isBlank() && ar.isBlank()) null else QuestionOption(k, en, ar)
                    }
                    if (parsedOptions.size < 2) {
                        errors.add("Item $id: at least 2 options are required.")
                    }
                    val ckFromStr = (obj["correct_key"] as? String)?.trim()?.uppercase().orEmpty()
                    val cIdx = (obj["correctIndex"] as? Number)?.toInt()
                    correctKey = when {
                        ckFromStr.isNotBlank() && parsedOptions.any { it.key.equals(ckFromStr, ignoreCase = true) } -> ckFromStr
                        cIdx != null && cIdx in parsedOptions.indices -> parsedOptions[cIdx].key
                        else -> ""
                    }
                    if (correctKey.isBlank()) {
                        errors.add("Item $id: valid 'correct_key' or 'correctIndex' is required.")
                    } else {
                        val corrOpt = parsedOptions.firstOrNull { it.key.equals(correctKey, ignoreCase = true) }
                        if (rationaleEn.isBlank() && corrOpt != null) {
                            val optEnSafe = corrOpt.en.takeIf { it.isNotBlank() && !Regex("[\\u0600-\\u06FF]").containsMatchIn(it) }
                            rationaleEn = if (optEnSafe != null) "Keyed answer: $correctKey ($optEnSafe)" else "Keyed answer: Option $correctKey"
                        }
                        if (rationaleAr.isBlank() && corrOpt != null) {
                            rationaleAr = "الإجابة المسجلة ($correctKey): ${corrOpt.ar.ifBlank { corrOpt.en }}"
                        }
                    }
                }
                else -> {
                    errors.add("Item $id: all four options A, B, C, D are required.")
                    parsedOptions = emptyList()
                    correctKey = ""
                }
            }

            if (errors.any { it.startsWith("Item $id:") }) {
                return@forEachIndexed
            }

            val distractorsMap = mutableMapOf<String, BilingualText>()
            val rawDistractors = obj["distractor_analysis"] as? Map<*, *>
            if (rawDistractors != null) {
                for (opt in parsedOptions) {
                    val dObj = rawDistractors[opt.key] as? Map<*, *> ?: continue
                    val dEn = (dObj["en"] as? String)?.trim().orEmpty()
                    val dAr = (dObj["ar"] as? String)?.trim().orEmpty()
                    if (dEn.isNotEmpty() || dAr.isNotEmpty()) {
                        distractorsMap[opt.key] = BilingualText(dEn, dAr)
                    }
                }
            }

            val cardsList = (obj["cards"] as? List<*>)?.mapNotNull { rawCard ->
                val c = rawCard as? Map<*, *> ?: return@mapNotNull null
                QuestionDetailCard(
                    name = (c["name"] as? String).orEmpty(),
                    isCorrect = (c["isCorrect"] as? Boolean) ?: false,
                    field1Label = ((c["f1l"] as? String) ?: (c["field1Label"] as? String)).orEmpty(),
                    field1 = ((c["f1"] as? String) ?: (c["field1"] as? String)).orEmpty(),
                    field2Label = ((c["f2l"] as? String) ?: (c["field2Label"] as? String)).orEmpty(),
                    field2 = ((c["f2"] as? String) ?: (c["field2"] as? String)).orEmpty(),
                    field3Label = ((c["f3l"] as? String) ?: (c["field3Label"] as? String)).orEmpty(),
                    field3 = ((c["f3"] as? String) ?: (c["field3"] as? String)).orEmpty()
                )
            }.orEmpty()

            val subjRaw = (obj["subject"] as? String) ?: (obj["category"] as? String)
            val tracks = (obj["exam_tracks"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?.ifEmpty { defaultTracksForCategory(subjRaw) }
                ?: defaultTracksForCategory(subjRaw)

            valid.add(
                QuestionItem(
                    id = id,
                    subject = AcademicSubject.fromId(subjRaw),
                    fipCluster = FipCluster.fromId(obj["fip_cluster"] as? String),
                    fipDomain = (obj["fip_domain"] as? String)?.trim()?.ifBlank { "2.4 Monitor medicines therapy" }
                        ?: "2.4 Monitor medicines therapy",
                    examTracks = tracks,
                    bloomLevel = (obj["bloom_level"] as? String)?.trim()?.ifBlank { "application" } ?: "application",
                    difficulty = (obj["difficulty"] as? String)?.trim()?.lowercase()?.takeIf { it in setOf("easy", "medium", "hard") } ?: "medium",
                    hasCalculation = (obj["has_calculation"] as? Boolean) ?: (subjRaw == "calculations"),
                    stemEn = stemEn.ifBlank { stemAr },
                    stemArSummary = stemAr,
                    optionA = parsedOptions.getOrNull(0)?.en.orEmpty(),
                    optionB = parsedOptions.getOrNull(1)?.en.orEmpty(),
                    optionC = parsedOptions.getOrNull(2)?.en.orEmpty(),
                    optionD = parsedOptions.getOrNull(3)?.en.orEmpty(),
                    correctKey = correctKey,
                    rationaleCorrectEn = rationaleEn.ifBlank { rationaleAr },
                    rationaleCorrectAr = rationaleAr.ifBlank { rationaleEn },
                    distractorRationales = distractorsMap,
                    evidenceQuote = (obj["evidence_quote"] as? String)?.trim().orEmpty(),
                    referenceCitation = citation.ifBlank { "Al-Adham Pharma Verified Bank" },
                    verificationStatus = ContentReviewStatus.PENDING_HUMAN_REVIEW,
                    options = parsedOptions,
                    displayNumber = (obj["displayNumber"] as? String).orEmpty(),
                    source = source,
                    hintAr = (obj["hint"] as? String).orEmpty(),
                    typoAlert = ((obj["typo_alert"] as? String) ?: (obj["typoAlert"] as? String)).orEmpty(),
                    cards = cardsList,
                    customDoorId = (obj["custom_door_id"] as? String).orEmpty(),
                    provenanceTier = ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT
                )
            )
        }

        if (valid.isEmpty() && errors.isEmpty() && duplicates.isEmpty()) {
            errors.add("No valid reviewable questions found in batch (quarantined=$quarantined).")
        }

        val checksum = if (valid.isNotEmpty()) computePackChecksum(valid) else ""
        return BatchValidationReport(
            validQuestions = valid,
            errors = errors,
            duplicateIds = duplicates,
            quarantinedCount = quarantined,
            detectedSchemaVersion = detectedSchema,
            contentSha256 = checksum
        )
    }

    fun defaultTracksForCategory(category: String?): List<String> {
        return when (category?.trim()?.lowercase()) {
            "prometric_sa" -> listOf("KSA_SPLE", "QATAR_DHP", "UAE_DHA_PHARM")
            "ethics_law", "law" -> listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE")
            "clinical", "clinical_pharmacy", "otc_cases" -> listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE", "UAE_DHA_CLIN", "US_NAPLEX")
            else -> listOf("YEMEN_SANAA", "YEMEN_ADEN", "KSA_SPLE")
        }
    }

    internal fun jsonString(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c.code < 0x20) sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}

/**
 * Minimal, strict RFC 8259 JSON parser in pure Kotlin (zero Android runtime stub dependency).
 */
internal class SimpleJsonParser(private val text: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWs()
        if (pos >= text.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val c = text[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$c' at index $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        skipWs()
        val map = linkedMapOf<String, Any?>()
        if (peek() == '}') {
            pos++
            return map
        }
        while (true) {
            skipWs()
            val key = parseString()
            skipWs()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWs()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        skipWs()
        val list = mutableListOf<Any?>()
        if (peek() == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWs()
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (pos < text.length) {
            val c = text[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= text.length) throw IllegalArgumentException("Unterminated escape at end of JSON")
                    when (val esc = text[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > text.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = text.substring(pos, pos + 4)
                            pos += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                    }
                }
                else -> sb.append(c)
            }
        }
        throw IllegalArgumentException("Unterminated string literal")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (peek() == '-') pos++
        while (pos < text.length && text[pos] in '0'..'9') pos++
        var isFloat = false
        if (peek() == '.') {
            isFloat = true
            pos++
            while (pos < text.length && text[pos] in '0'..'9') pos++
        }
        if (peek() == 'e' || peek() == 'E') {
            isFloat = true
            pos++
            if (peek() == '+' || peek() == '-') pos++
            while (pos < text.length && text[pos] in '0'..'9') pos++
        }
        val raw = text.substring(start, pos)
        return if (isFloat) raw.toDouble() else raw.toLong()
    }

    private fun parseLiteral(expected: String, result: Any?): Any? {
        if (!text.startsWith(expected, pos)) {
            throw IllegalArgumentException("Expected '$expected' at index $pos")
        }
        pos += expected.length
        return result
    }

    private fun skipWs() {
        while (pos < text.length && text[pos] in " \t\n\r") pos++
    }

    private fun peek(): Char? = if (pos < text.length) text[pos] else null

    private fun expect(ch: Char) {
        if (pos >= text.length || text[pos] != ch) {
            throw IllegalArgumentException("Expected '$ch' at index $pos")
        }
        pos++
    }
}
