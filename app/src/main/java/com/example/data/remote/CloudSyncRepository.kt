package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.config.FeatureFlags
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import com.example.domain.ContentReviewStatus
import com.example.domain.QBankPackChunk
import com.example.domain.QBankPackEngine
import com.example.domain.QBankPackMetadata
import com.example.domain.StudySyncCodec
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class StudySyncPullBundle(
    val cloudCards: List<FsrsCardEntity>,
    val cloudCalcs: List<CalcAccuracyEntity>,
    val cloudAttempts: List<ExamAttemptEntity>,
    val pageCount: Int,
    val revision: Long
)

data class StudySyncPushOutcome(
    val mergedCards: List<FsrsCardEntity>,
    val mergedCalcs: List<CalcAccuracyEntity>,
    val newAttempts: List<ExamAttemptEntity>,
    val totalCardCount: Int,
    val pageCount: Int
)

internal object VoucherCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun generateUniqueCodes(count: Int): List<String> {
        val safeCount = count.coerceIn(1, 20)
        val codes = LinkedHashSet<String>(safeCount)
        while (codes.size < safeCount) {
            val seg1 = (1..4).map { ALPHABET[secureRandom.nextInt(ALPHABET.length)] }.joinToString("")
            val seg2 = (1..4).map { ALPHABET[secureRandom.nextInt(ALPHABET.length)] }.joinToString("")
            val seg3 = (1..4).map { ALPHABET[secureRandom.nextInt(ALPHABET.length)] }.joinToString("")
            codes.add("PHARM-$seg1-$seg2-$seg3")
        }
        return codes.toList()
    }
}

/**
 * Ultra-low-read Firestore sync repository engineered for $0 Spark Tier limits:
 * - Single compact document /users/{uid} (< 15 KB)
 * - Transactional paged StudySync snapshots under /users/{uid}/syncState/{fsrs_snapshot, fsrs_page_N}
 * - UTC day-keyed server-enforced AI quotas matching firestore.rules serverUtcDayKey()
 * - Hybrid Versioned QBank architecture with immutable chunks & optimistic locking
 * - SecureRandom voucher batch generation
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : CloudAiTutorGateway {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * Checks whether the signed-in user holds a Firebase Custom Claim (admin == true),
     * a verified /admins/{uid} document, or the SHA-256 matched verified founder email.
     */
    suspend fun checkIsCloudAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (FeatureFlags.isBootstrapAdminEmail(user.email) && user.isEmailVerified) {
            return true
        }
        val hasCustomClaim = runCatching {
            val token = user.getIdToken(false).await()
            token.claims["admin"] == true
        }.getOrDefault(false)
        if (hasCustomClaim) return true
        return runCatching {
            db.collection("admins").document(user.uid).get().await().exists()
        }.getOrDefault(false)
    }

    suspend fun pullUserProgress(): Result<UserProgressDoc?> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(snap.toObject(UserProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun pushUserProgress(
        displayName: String,
        role: String,
        selectedTrack: String,
        preferredLang: String,
        targetExamDateEpoch: Long,
        answeredCount: Long,
        correctCount: Long,
        fsrsDueCount: Long,
        streakDays: Long,
        mistakeIds: List<String>,
        bookmarkedIds: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Pharmacist" }.take(80)
            val safeTrack = selectedTrack.trim().ifBlank { "YEMEN_SANAA" }.take(40)
            val safeAnswered = answeredCount.coerceAtLeast(0L)
            val safeCorrect = correctCount.coerceIn(0L, safeAnswered)
            val safeMistakes = mistakeIds.take(200)
            val safeBookmarks = bookmarkedIds.take(200)

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "role" to role,
                    "selectedTrack" to safeTrack,
                    "preferredLang" to preferredLang,
                    "answeredCount" to safeAnswered,
                    "correctCount" to safeCorrect,
                    "fsrsDueCount" to fsrsDueCount.coerceAtLeast(0L),
                    "streakDays" to streakDays.coerceAtLeast(0L),
                    "proPlan" to "FREE",
                    "mistakeIds" to safeMistakes,
                    "bookmarkedIds" to safeBookmarks,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (targetExamDateEpoch > 0L) {
                    createPayload["targetExamDateEpoch"] = targetExamDateEpoch
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "role" to role,
                    "selectedTrack" to safeTrack,
                    "preferredLang" to preferredLang,
                    "answeredCount" to safeAnswered,
                    "correctCount" to safeCorrect,
                    "fsrsDueCount" to fsrsDueCount.coerceAtLeast(0L),
                    "streakDays" to streakDays.coerceAtLeast(0L),
                    "mistakeIds" to safeMistakes,
                    "bookmarkedIds" to safeBookmarks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (targetExamDateEpoch > 0L) {
                    updatePayload["targetExamDateEpoch"] = targetExamDateEpoch
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pullStudySyncPages(): Result<StudySyncPullBundle?> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid/syncState"
        return try {
            val snap = db.collection("users").document(uid)
                .collection("syncState")
                .limit(50)
                .get().await()
            if (snap.isEmpty) {
                return Result.success(null)
            }
            val docs = snap.toObjects(StudySyncSnapshotDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val primary = docs.firstOrNull { it.id == "fsrs_snapshot" } ?: docs.first()
            val allCloudCards = docs
                .sortedBy { if (it.id == "fsrs_snapshot") "" else it.id }
                .flatMap { StudySyncCodec.decodeFsrsCardsJson(it.cardsJson) }
            val mergedCloudCards = if (allCloudCards.isEmpty()) emptyList() else StudySyncCodec.mergeFsrsCards(emptyList(), allCloudCards)
            val calcs = StudySyncCodec.decodeCalcAccuracyJson(primary.calcJson)
            val attempts = StudySyncCodec.decodeExamAttemptsJson(primary.attemptsJson)
            Result.success(
                StudySyncPullBundle(
                    cloudCards = mergedCloudCards,
                    cloudCalcs = calcs,
                    cloudAttempts = attempts,
                    pageCount = docs.size,
                    revision = primary.revision.coerceAtLeast(1L)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun pushStudySyncSnapshot(
        cards: List<FsrsCardEntity>,
        calcs: List<CalcAccuracyEntity>,
        attempts: List<ExamAttemptEntity>
    ): Result<StudySyncPushOutcome> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val syncCol = db.collection("users").document(uid).collection("syncState")
        val primaryRef = syncCol.document("fsrs_snapshot")
        val path = "users/$uid/syncState/fsrs_snapshot"
        return try {
            // Read any existing overflow pages before transaction
            val existingDocs = runCatching {
                syncCol.limit(50).get().await()
                    .toObjects(StudySyncSnapshotDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrDefault(emptyList())
            val overflowCloudCards = existingDocs
                .filter { it.id != "fsrs_snapshot" }
                .flatMap { StudySyncCodec.decodeFsrsCardsJson(it.cardsJson) }

            data class TxResult(
                val outcome: StudySyncPushOutcome,
                val overflowPages: List<com.example.domain.EncodedFsrsPage>,
                val staleDocIds: List<String>
            )

            val txResult = db.runTransaction { tx ->
                val primarySnap = tx.get(primaryRef)
                val prevDoc = if (primarySnap.exists()) {
                    primarySnap.toObject(StudySyncSnapshotDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null

                val txCloudCards = buildList {
                    if (prevDoc != null) addAll(StudySyncCodec.decodeFsrsCardsJson(prevDoc.cardsJson))
                    addAll(overflowCloudCards)
                }
                val mergedCards = StudySyncCodec.mergeFsrsCards(cards, txCloudCards)

                val cloudCalcs = prevDoc?.let { StudySyncCodec.decodeCalcAccuracyJson(it.calcJson) }.orEmpty()
                val mergedCalcs = StudySyncCodec.mergeCalcAccuracy(calcs, cloudCalcs)

                val cloudAttempts = prevDoc?.let { StudySyncCodec.decodeExamAttemptsJson(it.attemptsJson) }.orEmpty()
                val newFromCloud = StudySyncCodec.filterNewCloudExamAttempts(attempts, cloudAttempts)
                val combinedAttempts = (attempts + newFromCloud)
                    .sortedByDescending { it.completedAtEpochMs }
                    .take(30)

                val pages = StudySyncCodec.encodeFsrsCardsPaged(mergedCards)
                val page0 = pages.first()
                val calcJson = StudySyncCodec.encodeCalcAccuracyJson(mergedCalcs)
                val attemptsJson = StudySyncCodec.encodeExamAttemptsJson(combinedAttempts)
                val nextRevision = (prevDoc?.revision ?: 0L) + 1L

                val primaryPayload = mapOf(
                    "userId" to uid,
                    "schemaVersion" to StudySyncCodec.SNAPSHOT_SCHEMA_VERSION,
                    "cardsJson" to page0.cardsJson,
                    "calcJson" to calcJson,
                    "attemptsJson" to attemptsJson,
                    "cardCount" to page0.cardCount.toLong(),
                    "totalCardCount" to mergedCards.size.toLong(),
                    "pageCount" to pages.size.toLong(),
                    "revision" to nextRevision,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(primaryRef, primaryPayload)

                val neededOverflowIds = pages.drop(1).mapTo(HashSet()) { "fsrs_page_${it.pageIndex}" }
                val staleIds = existingDocs
                    .map { it.id }
                    .filter { it != "fsrs_snapshot" && it !in neededOverflowIds }

                TxResult(
                    outcome = StudySyncPushOutcome(
                        mergedCards = mergedCards,
                        mergedCalcs = mergedCalcs,
                        newAttempts = newFromCloud,
                        totalCardCount = mergedCards.size,
                        pageCount = pages.size
                    ),
                    overflowPages = pages.drop(1),
                    staleDocIds = staleIds
                )
            }.await()

            if (txResult.overflowPages.isNotEmpty() || txResult.staleDocIds.isNotEmpty()) {
                val batch = db.batch()
                txResult.overflowPages.forEach { page ->
                    val pageRef = syncCol.document("fsrs_page_${page.pageIndex}")
                    batch.set(
                        pageRef,
                        mapOf(
                            "userId" to uid,
                            "schemaVersion" to StudySyncCodec.SNAPSHOT_SCHEMA_VERSION,
                            "cardsJson" to page.cardsJson,
                            "calcJson" to "[]",
                            "attemptsJson" to "[]",
                            "cardCount" to page.cardCount.toLong(),
                            "totalCardCount" to txResult.outcome.totalCardCount.toLong(),
                            "pageCount" to txResult.outcome.pageCount.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                txResult.staleDocIds.forEach { staleId ->
                    batch.delete(syncCol.document(staleId))
                }
                batch.commit().await()
            }

            Result.success(txResult.outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitErrorReport(
        questionId: String,
        reportType: String,
        details: String,
        clientMutationId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val sanitizedMutation = clientMutationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)
        val reportId = if (sanitizedMutation.isNotBlank()) {
            "rep_$sanitizedMutation"
        } else {
            "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val path = "errorReports/$reportId"
        val docRef = db.collection("errorReports").document(reportId)
        return try {
            val cleanDetails = details.trim().take(1000)
            require(cleanDetails.length >= 3) { "Report details must be at least 3 characters." }
            val payload = mapOf(
                "userId" to uid,
                "questionId" to questionId.trim().take(64).ifBlank { "GENERAL" },
                "reportType" to if (reportType == "AI_FLAG") "AI_FLAG" else "SCIENTIFIC_ERROR",
                "details" to cleanDetails,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (sanitizedMutation.isNotBlank()) {
                val alreadyExists = runCatching {
                    val snap = docRef.get().await()
                    snap.exists() && snap.getString("userId") == uid
                }.getOrDefault(false)
                if (alreadyExists) {
                    return Result.success(Unit)
                }
            }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Hybrid Versioned Cloud QBank Packs ---

    suspend fun fetchApprovedCloudPacks(): Result<Pair<List<QBankPackDoc>, Int>> {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Not authenticated"))
        }
        val path = "qbankPacks"
        return try {
            val snap = db.collection("qbankPacks")
                .whereEqualTo("status", ContentReviewStatus.APPROVED)
                .limit(50)
                .get()
                .await()
            val docs = snap.toObjects(QBankPackDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val reads = docs.size.coerceAtLeast(1)
            Result.success(docs to reads)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchPackChunks(packId: String, packVersion: Long = 1L): Result<Pair<List<QBankPackChunkDoc>, Int>> {
        if (auth.currentUser?.uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Not authenticated"))
        }
        val cleanPackId = packId.trim()
        val versionKey = "v$packVersion"
        val path = "qbankPacks/$cleanPackId/versions/$versionKey/chunks"
        return try {
            val snap = db.collection("qbankPacks")
                .document(cleanPackId)
                .collection("versions")
                .document(versionKey)
                .collection("chunks")
                .whereEqualTo("packStatus", ContentReviewStatus.APPROVED)
                .whereEqualTo("packVersion", packVersion)
                .limit(80)
                .get()
                .await()
            val docs = snap.toObjects(QBankPackChunkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val reads = docs.size.coerceAtLeast(1)
            Result.success(docs to reads)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun publishApprovedPackToCloud(
        metadata: QBankPackMetadata,
        chunks: List<QBankPackChunk>
    ): Result<Int> {
        val uid = requireUserId()
        val path = "qbankPacks/${metadata.packId}"
        return try {
            require(metadata.status == ContentReviewStatus.APPROVED) { "Only APPROVED packs can be published." }
            require(metadata.reviewNotes.trim().length >= 5) { "Human review notes (>= 5 chars) are mandatory." }
            require(chunks.isNotEmpty() && chunks.size == metadata.chunkCount) { "Invalid chunk list for pack." }
            require(chunks.size <= 80) { "Pack exceeds 80 chunks safety cap." }

            val packRef = db.collection("qbankPacks").document(metadata.packId)
            val statusRef = db.collection("qbankPackStatuses").document(metadata.packId)
            val versionKey = "v${metadata.packVersion}"
            val versionChunksCol = packRef.collection("versions").document(versionKey).collection("chunks")

            val chunkBatch = db.batch()
            chunks.forEach { chunk ->
                val chunkDocId = "c${chunk.chunkIndex.toString().padStart(3, '0')}"
                val chunkRef = versionChunksCol.document(chunkDocId)
                val chunkPayload = mapOf(
                    "packId" to metadata.packId,
                    "packVersion" to metadata.packVersion.toLong(),
                    "schemaVersion" to QBankPackEngine.SUPPORTED_SCHEMA_VERSION.toLong(),
                    "chunkIndex" to chunk.chunkIndex.toLong(),
                    "questionCount" to chunk.questionCount.toLong(),
                    "chunkSha256" to chunk.chunkSha256.lowercase(),
                    "questionsJson" to chunk.questionsJson,
                    "packStatus" to ContentReviewStatus.APPROVED,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                chunkBatch.set(chunkRef, chunkPayload)
            }
            chunkBatch.commit().await()

            db.runTransaction { tx ->
                val existingPack = tx.get(packRef)
                val existingStatus = tx.get(statusRef)
                val nextStatusRev = if (existingStatus.exists()) {
                    (existingStatus.getLong("statusRevision") ?: 1L) + 1L
                } else {
                    1L
                }
                if (existingPack.exists()) {
                    val prevVer = existingPack.getLong("packVersion") ?: 0L
                    require(metadata.packVersion.toLong() > prevVer) {
                        "Optimistic lock conflict: cloud packVersion=$prevVer >= incoming=${metadata.packVersion}"
                    }
                }

                val packPayload = mutableMapOf<String, Any>(
                    "packId" to metadata.packId,
                    "titleEn" to metadata.titleEn.trim().take(140),
                    "titleAr" to metadata.titleAr.trim().take(140),
                    "country" to metadata.country.trim().take(40),
                    "examTrack" to metadata.examTrack.trim().take(40),
                    "specialty" to metadata.specialty.trim().take(80),
                    "topic" to metadata.topic.trim().take(100),
                    "packVersion" to metadata.packVersion.toLong(),
                    "schemaVersion" to QBankPackEngine.SUPPORTED_SCHEMA_VERSION.toLong(),
                    "language" to metadata.language,
                    "questionCount" to metadata.questionCount.toLong(),
                    "chunkCount" to chunks.size.toLong(),
                    "status" to ContentReviewStatus.APPROVED,
                    "statusRevision" to nextStatusRev,
                    "sourceLicenseSummary" to metadata.sourceLicenseSummary.trim().take(500),
                    "contentSha256" to metadata.contentSha256.lowercase(),
                    "reviewedBy" to uid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "reviewNotes" to metadata.reviewNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                if (!existingPack.exists()) {
                    packPayload["createdBy"] = uid
                    packPayload["createdAt"] = FieldValue.serverTimestamp()
                    tx.set(packRef, packPayload)
                } else {
                    tx.update(packRef, packPayload)
                }

                val statusPayload = mapOf(
                    "packId" to metadata.packId,
                    "activeVersion" to metadata.packVersion.toLong(),
                    "status" to ContentReviewStatus.APPROVED,
                    "statusRevision" to nextStatusRev,
                    "reviewedBy" to uid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "reviewNotes" to metadata.reviewNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!existingStatus.exists()) {
                    tx.set(statusRef, statusPayload)
                } else {
                    tx.update(statusRef, statusPayload)
                }
            }.await()

            Result.success(chunks.size + 2)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCloudPackStatus(
        packId: String,
        newStatus: String,
        reviewNotes: String
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "qbankPacks/$packId"
        return try {
            require(newStatus in setOf(ContentReviewStatus.REJECTED, ContentReviewStatus.QUARANTINED)) {
                "Invalid status transition: $newStatus"
            }
            require(reviewNotes.trim().length >= 5) { "Review notes (>= 5 chars) are required." }
            val packRef = db.collection("qbankPacks").document(packId)
            val statusRef = db.collection("qbankPackStatuses").document(packId)

            db.runTransaction { tx ->
                val snap = tx.get(packRef)
                if (!snap.exists()) return@runTransaction
                val statusSnap = tx.get(statusRef)
                val nextRev = (statusSnap.getLong("statusRevision") ?: snap.getLong("statusRevision") ?: 1L) + 1L
                val activeVer = snap.getLong("packVersion") ?: 1L

                tx.update(
                    packRef,
                    mapOf(
                        "status" to newStatus,
                        "statusRevision" to nextRev,
                        "reviewedBy" to uid,
                        "reviewedAt" to FieldValue.serverTimestamp(),
                        "reviewNotes" to reviewNotes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val statusPayload = mapOf(
                    "packId" to packId,
                    "activeVersion" to activeVer,
                    "status" to newStatus,
                    "statusRevision" to nextRev,
                    "reviewedBy" to uid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "reviewNotes" to reviewNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!statusSnap.exists()) tx.set(statusRef, statusPayload) else tx.update(statusRef, statusPayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemVoucherAtomic(rawCode: String): Result<Pair<String, Long>> {
        val uid = requireUserId()
        val code = rawCode.trim().uppercase()
        if (!code.matches(Regex("^[A-Z0-9_\\-]{6,64}$"))) {
            return Result.failure(IllegalArgumentException("Invalid voucher format. Expected PHARM-XXXX-XXXX-XXXX."))
        }
        val voucherPath = "vouchers/$code"
        return try {
            val voucherRef = db.collection("vouchers").document(code)
            val snap = voucherRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Voucher code not found."))
            }
            val voucher = snap.toObject(VoucherDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid voucher data."))
            if (voucher.status != "ACTIVE") {
                return Result.failure(IllegalStateException("This voucher code has already been redeemed."))
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val safeName = auth.currentUser?.displayName?.take(80)?.ifBlank { "Pharmacist" } ?: "Pharmacist"
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "role" to "CANDIDATE",
                        "selectedTrack" to "YEMEN_SANAA",
                        "preferredLang" to "ar",
                        "answeredCount" to 0L,
                        "correctCount" to 0L,
                        "fsrsDueCount" to 0L,
                        "streakDays" to 1L,
                        "proPlan" to "FREE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val expiresAtEpoch = System.currentTimeMillis() + voucher.durationDays * 86_400_000L
            val batch = db.batch()
            batch.update(
                voucherRef,
                mapOf(
                    "status" to "REDEEMED",
                    "redeemedBy" to uid,
                    "redeemedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "proPlan" to voucher.planType,
                    "proExpiresAtEpoch" to expiresAtEpoch,
                    "redeemedVoucherCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(voucher.planType to expiresAtEpoch)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, voucherPath)
            Result.failure(e)
        }
    }

    private fun todayQuotaKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())

    suspend fun fetchTodayAiQuotaCount(): Int? {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return null
        val dayKey = todayQuotaKey()
        return runCatching {
            val snap = db.collection("users").document(uid)
                .collection("quotas").document(dayKey)
                .get().await()
            if (snap.exists()) (snap.getLong("count") ?: 0L).toInt() else 0
        }.getOrNull()
    }

    /**
     * Atomically reserves 1 daily AI query on Firestore /users/{uid}/quotas/{yyyy-MM-dd UTC}.
     * Enforced server-side by firestore.rules (serverUtcDayKey(), 5/day FREE, 50/day Pro).
     */
    override suspend fun consumeDailyAiQuota(isPro: Boolean): Result<Int> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val dayKey = todayQuotaKey()
        val cap = if (isPro) FeatureFlags.PRO_DAILY_AI_LIMIT else FeatureFlags.FREE_DAILY_AI_LIMIT
        val quotaRef = db.collection("users").document(uid).collection("quotas").document(dayKey)
        val path = "users/$uid/quotas/$dayKey"
        return try {
            val nextCount = db.runTransaction { tx ->
                val snap = tx.get(quotaRef)
                val current = if (snap.exists()) (snap.getLong("count") ?: 0L).toInt() else 0
                if (current >= cap) {
                    throw IllegalStateException("DAILY_AI_QUOTA_EXCEEDED:$current:$cap")
                }
                val next = current + 1
                val payload = mapOf(
                    "userId" to uid,
                    "dayKey" to dayKey,
                    "count" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (snap.exists()) {
                    tx.update(quotaRef, payload)
                } else {
                    tx.set(quotaRef, payload)
                }
                next
            }.await()
            Result.success(nextCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun getSharedAiCache(cacheKey: String): AiCacheDoc? {
        if (auth.currentUser?.uid.isNullOrBlank()) return null
        val path = "aiCache/$cacheKey"
        return try {
            val snap = db.collection("aiCache").document(cacheKey).get().await()
            if (snap.exists()) {
                snap.toObject(AiCacheDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    override suspend fun saveSharedAiCache(
        cacheKey: String,
        questionId: String,
        intent: String,
        language: String,
        contextHash: String,
        responseText: String,
        modelUsed: String
    ) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        val cleanQId = questionId.trim().take(64)
        val allowedIntents = setOf("mcq_explain_fast", "mcq_explain_deep", "mcq_distractors")
        if (cleanQId == "GENERAL" ||
            !cleanQId.matches(Regex("^[a-zA-Z0-9_\\-]{3,64}$")) ||
            intent !in allowedIntents ||
            !contextHash.matches(Regex("^[0-9a-f]{24}$"))
        ) {
            return
        }
        val path = "aiCache/$cacheKey"
        try {
            val payload = mapOf(
                "questionId" to cleanQId,
                "intent" to intent,
                "language" to if (language == "en") "en" else "ar",
                "contextHash" to contextHash,
                "responseText" to responseText.take(6000),
                "modelUsed" to modelUsed.take(64),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("aiCache").document(cacheKey).set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun generateVoucherBatch(
        count: Int,
        planType: String,
        durationDays: Long,
        ambassadorCode: String
    ): Result<List<String>> {
        val uid = requireUserId()
        return try {
            val generated = VoucherCodeGenerator.generateUniqueCodes(count)
            val batch = db.batch()
            generated.forEach { code ->
                val payload = mutableMapOf<String, Any>(
                    "planType" to planType,
                    "durationDays" to durationDays,
                    "status" to "ACTIVE",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ambassadorCode.isNotBlank()) {
                    payload["ambassadorCode"] = ambassadorCode.trim().uppercase().take(40)
                }
                batch.set(db.collection("vouchers").document(code), payload)
            }
            batch.commit().await()
            Result.success(generated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "vouchers")
            Result.failure(e)
        }
    }

    suspend fun fetchAdminVouchers(): Result<List<VoucherDoc>> {
        return try {
            val snap = db.collection("vouchers").limit(100).get().await()
            Result.success(snap.toObjects(VoucherDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "vouchers")
            Result.failure(e)
        }
    }

    suspend fun fetchAdminErrorReports(): Result<List<ErrorReportDoc>> {
        return try {
            val snap = db.collection("errorReports").limit(100).get().await()
            Result.success(snap.toObjects(ErrorReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "errorReports")
            Result.failure(e)
        }
    }

    suspend fun updateErrorReportStatus(reportId: String, newStatus: String): Result<Unit> {
        val path = "errorReports/$reportId"
        return try {
            db.collection("errorReports").document(reportId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
