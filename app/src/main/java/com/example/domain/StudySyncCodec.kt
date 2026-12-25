package com.example.domain

import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import kotlin.math.roundToLong

data class EncodedFsrsPage(
    val pageIndex: Int,
    val cardsJson: String,
    val cardCount: Int
)

/**
 * Compact schema-v1 codec and conflict-safe merger for cross-device cloud sync
 * of FSRS-6 scheduling cards, clinical calculation accuracy, and exam attempt history
 * stored under /users/{uid}/syncState/{fsrs_snapshot, fsrs_page_1..N}.
 *
 * Improvements over naive last-write-wins:
 * - Delta-based offline attempt merging (uses syncedAttempts / syncedCorrect baseline so
 *   independent offline attempts on two devices are summed cleanly without loss or double-counting).
 * - Explicit bookmarkUpdatedAtEpochMs ("bu") timestamp so bookmark removal persists across sync.
 * - Multi-page serialization so large decks (> 400 KB) never silently drop cards or inflate cardCount.
 */
object StudySyncCodec {
    const val SNAPSHOT_SCHEMA_VERSION = 1L
    private const val MAX_CARDS_JSON_BYTES = 400_000

    private fun encodeCardJson(c: FsrsCardEntity): String = buildString {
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
        append("\"bu\":${c.bookmarkUpdatedAtEpochMs},")
        append("\"lc\":${if (c.lastCorrect) 1 else 0},")
        append("\"ta\":${c.totalAttempts},")
        append("\"ca\":${c.correctAttempts}")
        append('}')
    }

    /**
     * Splits FSRS cards across 1..N pages under maxBytesPerPage so every card is preserved
     * and every page's cardCount matches the exact number of cards inside cardsJson.
     */
    fun encodeFsrsCardsPaged(
        cards: List<FsrsCardEntity>,
        maxBytesPerPage: Int = MAX_CARDS_JSON_BYTES
    ): List<EncodedFsrsPage> {
        val sorted = cards.sortedByDescending { maxOf(it.lastReviewEpochMs, it.bookmarkUpdatedAtEpochMs) }
        if (sorted.isEmpty()) {
            return listOf(EncodedFsrsPage(pageIndex = 0, cardsJson = "[]", cardCount = 0))
        }

        val pages = mutableListOf<EncodedFsrsPage>()
        var sb = StringBuilder("[")
        var currentBytes = 1 // "["
        var appendedInPage = 0

        for (c in sorted) {
            val itemJson = encodeCardJson(c)
            val itemBytes = itemJson.toByteArray(Charsets.UTF_8).size
            val commaBytes = if (appendedInPage > 0) 1 else 0
            // Keep room for closing ']'
            if (appendedInPage > 0 && currentBytes + commaBytes + itemBytes + 1 > maxBytesPerPage) {
                sb.append(']')
                pages.add(
                    EncodedFsrsPage(
                        pageIndex = pages.size,
                        cardsJson = sb.toString(),
                        cardCount = appendedInPage
                    )
                )
                sb = StringBuilder("[")
                currentBytes = 1
                appendedInPage = 0
            }

            if (appendedInPage > 0) {
                sb.append(',')
                currentBytes += 1
            }
            sb.append(itemJson)
            currentBytes += itemBytes
            appendedInPage++
        }

        sb.append(']')
        pages.add(
            EncodedFsrsPage(
                pageIndex = pages.size,
                cardsJson = sb.toString(),
                cardCount = appendedInPage
            )
        )
        return pages
    }

    fun encodeFsrsCardsJson(
        cards: List<FsrsCardEntity>,
        maxBytes: Int = MAX_CARDS_JSON_BYTES
    ): String = encodeFsrsCardsPaged(cards, maxBytes).first().cardsJson

    fun decodeFsrsCardsJson(raw: String): List<FsrsCardEntity> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val list = runCatching { SimpleJsonParser(trimmed).parseValue() as? List<*> }.getOrNull() ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val qId = (m["q"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val ta = (m["ta"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val ca = (m["ca"] as? Number)?.toInt()?.coerceIn(0, ta) ?: 0
            val lr = (m["lr"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val bu = (m["bu"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: lr
            FsrsCardEntity(
                questionId = qId,
                stability = (m["s"] as? Number)?.toDouble() ?: 0.0,
                difficulty = (m["d"] as? Number)?.toDouble() ?: 5.0,
                reps = (m["r"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                lapses = (m["l"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                state = (m["st"] as? Number)?.toInt()?.coerceIn(0, 3) ?: 0,
                lastReviewEpochMs = lr,
                dueEpochMs = (m["du"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
                isMistake = ((m["m"] as? Number)?.toInt() ?: 0) != 0,
                isBookmarked = ((m["b"] as? Number)?.toInt() ?: 0) != 0,
                lastCorrect = ((m["lc"] as? Number)?.toInt() ?: 0) != 0,
                totalAttempts = ta,
                correctAttempts = ca,
                syncedAttempts = ta,
                syncedCorrect = ca,
                bookmarkUpdatedAtEpochMs = bu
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

                val localDeltaAttempts = (l.totalAttempts - l.syncedAttempts).coerceAtLeast(0)
                val localDeltaCorrect = (l.correctAttempts - l.syncedCorrect).coerceIn(0, localDeltaAttempts)
                val mergedAttempts = maxOf(c.totalAttempts + localDeltaAttempts, l.totalAttempts)
                val mergedCorrect = maxOf(c.correctAttempts + localDeltaCorrect, l.correctAttempts).coerceIn(0, mergedAttempts)
                val newSyncedAttempts = maxOf(l.syncedAttempts, c.totalAttempts).coerceIn(0, mergedAttempts)
                val newSyncedCorrect = maxOf(l.syncedCorrect, c.correctAttempts).coerceIn(0, minOf(mergedCorrect, newSyncedAttempts))

                val lBkTs = if (l.bookmarkUpdatedAtEpochMs > 0L) l.bookmarkUpdatedAtEpochMs else l.lastReviewEpochMs
                val cBkTs = if (c.bookmarkUpdatedAtEpochMs > 0L) c.bookmarkUpdatedAtEpochMs else c.lastReviewEpochMs
                val mergedBookmark = when {
                    cBkTs > lBkTs -> c.isBookmarked
                    lBkTs > cBkTs -> l.isBookmarked
                    else -> l.isBookmarked || c.isBookmarked
                }
                val mergedBkTs = maxOf(lBkTs, cBkTs)

                byId[c.questionId] = primary.copy(
                    ownerUid = l.ownerUid.ifBlank { c.ownerUid },
                    totalAttempts = mergedAttempts,
                    correctAttempts = mergedCorrect,
                    syncedAttempts = newSyncedAttempts,
                    syncedCorrect = newSyncedCorrect,
                    isBookmarked = mergedBookmark,
                    bookmarkUpdatedAtEpochMs = mergedBkTs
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
            CalcAccuracyEntity(
                topicId = topicId,
                attempts = a,
                correctCount = c,
                syncedAttempts = a,
                syncedCorrect = c
            )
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
                val localDeltaA = (l.attempts - l.syncedAttempts).coerceAtLeast(0)
                val localDeltaC = (l.correctCount - l.syncedCorrect).coerceIn(0, localDeltaA)
                val mergedAttempts = maxOf(c.attempts + localDeltaA, l.attempts)
                val mergedCorrect = maxOf(c.correctCount + localDeltaC, l.correctCount).coerceIn(0, mergedAttempts)
                val newSyncedA = maxOf(l.syncedAttempts, c.attempts).coerceIn(0, mergedAttempts)
                val newSyncedC = maxOf(l.syncedCorrect, c.correctCount).coerceIn(0, minOf(mergedCorrect, newSyncedA))
                map[c.topicId] = CalcAccuracyEntity(
                    ownerUid = l.ownerUid.ifBlank { c.ownerUid },
                    topicId = c.topicId,
                    attempts = mergedAttempts,
                    correctCount = mergedCorrect,
                    syncedAttempts = newSyncedA,
                    syncedCorrect = newSyncedC
                )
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
