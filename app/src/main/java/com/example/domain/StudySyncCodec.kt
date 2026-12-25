package com.example.domain

import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import kotlin.math.roundToLong

/**
 * Compact schema-v1 codec and conflict-safe merger for cross-device cloud sync
 * of FSRS-6 scheduling cards, clinical calculation accuracy, and exam attempt history
 * stored under /users/{uid}/syncState/fsrs_snapshot.
 */
object StudySyncCodec {
    const val SNAPSHOT_SCHEMA_VERSION = 1L
    private const val MAX_CARDS_JSON_BYTES = 440_000

    fun encodeFsrsCardsJson(
        cards: List<FsrsCardEntity>,
        maxBytes: Int = MAX_CARDS_JSON_BYTES
    ): String {
        val sorted = cards.sortedByDescending { it.lastReviewEpochMs }
        val sb = StringBuilder("[")
        var appended = 0
        for (c in sorted) {
            val itemJson = buildString {
                append('{')
                append("\"q\":${QBankPackEngine.jsonString(c.questionId)},")
                append("\"s\":${(c.stability * 1000.0).roundToLong() / 1000.0},")
                append("\"d\":${(c.difficulty * 1000.0).roundToLong() / 1000.0},")
                append("\"r\":${c.reps},")
                append("\"l\":${c.lapses},")
                append("\"st\":${c.state},")
                append("\"lr\":${c.lastReviewEpochMs},")
                append("\"du\":${c.dueEpochMs},")
                append("\"m\":${if (c.isMistake) 1 else 0},")
                append("\"b\":${if (c.isBookmarked) 1 else 0},")
                append("\"lc\":${if (c.lastCorrect) 1 else 0},")
                append("\"ta\":${c.totalAttempts},")
                append("\"ca\":${c.correctAttempts}")
                append('}')
            }
            val addedBytes = itemJson.toByteArray(Charsets.UTF_8).size + if (appended > 0) 1 else 0
            if (sb.toString().toByteArray(Charsets.UTF_8).size + addedBytes + 1 > maxBytes) {
                break
            }
            if (appended > 0) sb.append(',')
            sb.append(itemJson)
            appended++
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeFsrsCardsJson(raw: String): List<FsrsCardEntity> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val list = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val qId = (m["q"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val ta = (m["ta"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val ca = (m["ca"] as? Number)?.toInt()?.coerceIn(0, ta) ?: 0
            FsrsCardEntity(
                questionId = qId,
                stability = (m["s"] as? Number)?.toDouble() ?: 0.0,
                difficulty = (m["d"] as? Number)?.toDouble() ?: 5.0,
                reps = (m["r"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                lapses = (m["l"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                state = (m["st"] as? Number)?.toInt()?.coerceIn(0, 3) ?: 0,
                lastReviewEpochMs = (m["lr"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                dueEpochMs = (m["du"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                isMistake = ((m["m"] as? Number)?.toInt() ?: 0) != 0,
                isBookmarked = ((m["b"] as? Number)?.toInt() ?: 0) != 0,
                lastCorrect = ((m["lc"] as? Number)?.toInt() ?: 0) != 0,
                totalAttempts = ta,
                correctAttempts = ca
            )
        }
    }

    fun mergeFsrsCards(
        local: List<FsrsCardEntity>,
        cloud: List<FsrsCardEntity>
    ): List<FsrsCardEntity> {
        val byId = LinkedHashMap<String, FsrsCardEntity>(local.size + cloud.size)
        local.forEach { byId[it.questionId] = it }
        cloud.forEach { c ->
            val l = byId[c.questionId]
            if (l == null) {
                byId[c.questionId] = c
            } else {
                val useCloudSchedule = c.lastReviewEpochMs > l.lastReviewEpochMs ||
                    (c.lastReviewEpochMs == l.lastReviewEpochMs && c.totalAttempts > l.totalAttempts)
                val primary = if (useCloudSchedule) c else l
                val mergedAttempts = maxOf(l.totalAttempts, c.totalAttempts)
                val mergedCorrect = maxOf(l.correctAttempts, c.correctAttempts).coerceAtMost(mergedAttempts)
                val mergedBookmark = when {
                    c.lastReviewEpochMs > l.lastReviewEpochMs -> c.isBookmarked
                    l.lastReviewEpochMs > c.lastReviewEpochMs -> l.isBookmarked
                    else -> l.isBookmarked || c.isBookmarked
                }
                byId[c.questionId] = primary.copy(
                    totalAttempts = mergedAttempts,
                    correctAttempts = mergedCorrect,
                    isBookmarked = mergedBookmark
                )
            }
        }
        return byId.values.toList()
    }

    fun encodeCalcAccuracyJson(entries: List<CalcAccuracyEntity>): String {
        val sb = StringBuilder("[")
        entries.take(100).forEachIndexed { idx, e ->
            if (idx > 0) sb.append(',')
            sb.append("{\"t\":${QBankPackEngine.jsonString(e.topicId)},\"a\":${e.attempts},\"c\":${e.correctCount}}")
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeCalcAccuracyJson(raw: String): List<CalcAccuracyEntity> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val list = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val topicId = (m["t"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val a = (m["a"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val c = (m["c"] as? Number)?.toInt()?.coerceIn(0, a) ?: 0
            CalcAccuracyEntity(topicId = topicId, attempts = a, correctCount = c)
        }
    }

    fun mergeCalcAccuracy(
        local: List<CalcAccuracyEntity>,
        cloud: List<CalcAccuracyEntity>
    ): List<CalcAccuracyEntity> {
        val map = LinkedHashMap<String, CalcAccuracyEntity>(local.size + cloud.size)
        local.forEach { map[it.topicId] = it }
        cloud.forEach { c ->
            val l = map[c.topicId]
            if (l == null) {
                map[c.topicId] = c
            } else {
                val mergedAttempts = maxOf(l.attempts, c.attempts)
                val mergedCorrect = maxOf(l.correctCount, c.correctCount).coerceAtMost(mergedAttempts)
                map[c.topicId] = CalcAccuracyEntity(c.topicId, mergedAttempts, mergedCorrect)
            }
        }
        return map.values.toList()
    }

    fun encodeExamAttemptsJson(attempts: List<ExamAttemptEntity>): String {
        val sb = StringBuilder("[")
        attempts.sortedByDescending { it.completedAtEpochMs }.take(30).forEachIndexed { idx, a ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"tr\":${QBankPackEngine.jsonString(a.trackCode)},")
            sb.append("\"sc\":${a.score},")
            sb.append("\"to\":${a.total},")
            sb.append("\"du\":${a.durationSeconds},")
            sb.append("\"at\":${a.completedAtEpochMs},")
            sb.append("\"no\":${QBankPackEngine.jsonString(a.summaryNote.take(240))}")
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeExamAttemptsJson(raw: String): List<ExamAttemptEntity> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val list = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val track = (m["tr"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val total = (m["to"] as? Number)?.toInt()?.coerceAtLeast(1) ?: return@mapNotNull null
            val score = (m["sc"] as? Number)?.toInt()?.coerceIn(0, total) ?: 0
            val dur = (m["du"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val at = (m["at"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val note = (m["no"] as? String).orEmpty()
            ExamAttemptEntity(
                trackCode = track,
                score = score,
                total = total,
                durationSeconds = dur,
                completedAtEpochMs = at,
                summaryNote = note
            )
        }
    }

    fun filterNewCloudExamAttempts(
        local: List<ExamAttemptEntity>,
        cloud: List<ExamAttemptEntity>
    ): List<ExamAttemptEntity> {
        fun sig(a: ExamAttemptEntity) = "${a.trackCode}|${a.score}|${a.total}|${a.durationSeconds}|${a.completedAtEpochMs}"
        val existingSigs = local.mapTo(HashSet(local.size)) { sig(it) }
        return cloud.filter { sig(it) !in existingSigs }
    }
}
