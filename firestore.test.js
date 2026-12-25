const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const crypto = require("node:crypto");

function computeAiCacheKey(questionId, intent, language, contextHash) {
  return crypto
    .createHash("sha256")
    .update(`v3|${questionId}|${intent}|${language}|${contextHash}`, "utf8")
    .digest("hex")
    .toLowerCase();
}

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pharm_123";
const BOB_UID = "bob_pharm_456";
const ADMIN_UID = "admin_founder_789";
const ADMIN_EMAIL = "maaa-90000@hotmail.com";
const VALID_SHA256 = "a".repeat(64);
const VALID_CHUNK_JSON = '[{"id":"YEM-900","stem_en":"Clinical pharmacy verification sample stem text."}]';

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function buildPackPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    packId: "yemen_pharmacology_v1",
    titleEn: "Yemen Pharmacology Pack v1",
    titleAr: "حزمة علم الأدوية اليمنية 1",
    country: "YEMEN",
    examTrack: "YEMEN_SANAA",
    specialty: "Pharmacology",
    topic: "Cardiovascular & Antimicrobials",
    packVersion: 1,
    schemaVersion: 1,
    language: "bilingual",
    questionCount: 25,
    chunkCount: 1,
    status: "APPROVED",
    statusRevision: 1,
    sourceLicenseSummary: "OpenFDA Public Domain + WHO EML + Yemen Law 26/2002",
    contentSha256: VALID_SHA256,
    createdBy: ADMIN_UID,
    reviewedBy: ADMIN_UID,
    reviewedAt: now,
    reviewNotes: "Clinically verified against DailyMed and WHO EML 2025.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildStatusPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    packId: "yemen_pharmacology_v1",
    activeVersion: 1,
    status: "APPROVED",
    statusRevision: 1,
    reviewedBy: ADMIN_UID,
    reviewNotes: "Approved initial v1 release after human review.",
    reviewedAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildChunkPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    packId: "yemen_pharmacology_v1",
    packVersion: 1,
    schemaVersion: 1,
    chunkIndex: 0,
    questionCount: 1,
    chunkSha256: VALID_SHA256,
    questionsJson: VALID_CHUNK_JSON,
    packStatus: "APPROVED",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("1. Unauthenticated users cannot read or write any collection including qbankPacks & statuses", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("errorReports").get());
  await assertFails(db.collection("vouchers").doc("PHARM-1111-2222-3333").get());
  await assertFails(db.collection("qbankPacks").where("status", "==", "APPROVED").get());
  await assertFails(db.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").get());
  await assertFails(
    db.collection("qbankPacks").doc("yemen_pharmacology_v1").collection("versions").doc("v1").collection("chunks").doc("c000").get()
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      role: "STUDENT",
      selectedTrack: "YEMEN_SANAA",
      preferredLang: "ar",
      answeredCount: 0,
      correctCount: 0,
      fsrsDueCount: 0,
      streakDays: 0,
      proPlan: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("2. User isolation: create & update own UserProgress, cannot self-upgrade proPlan or access other users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dr. Alice",
      role: "CANDIDATE",
      selectedTrack: "YEMEN_SANAA",
      preferredLang: "ar",
      answeredCount: 10,
      correctCount: 8,
      fsrsDueCount: 2,
      streakDays: 3,
      proPlan: "FREE",
      mistakeIds: ["PHARM-0001"],
      bookmarkedIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      answeredCount: 15,
      correctCount: 12,
      streakDays: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      proPlan: "ANNUAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "ADMIN" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("3. Hybrid Versioned QBank: immutable chunks, optimistic statusRevision, and immediate Quarantine revocation", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    adminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").set(buildPackPayload())
  );
  await assertSucceeds(
    adminDb.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").set(buildStatusPayload())
  );
  const chunkRef = adminDb
    .collection("qbankPacks")
    .doc("yemen_pharmacology_v1")
    .collection("versions")
    .doc("v1")
    .collection("chunks")
    .doc("c000");
  await assertSucceeds(chunkRef.set(buildChunkPayload()));

  // Published chunk MUST be immutable (even Admin update fails!)
  await assertFails(
    chunkRef.update({
      questionsJson: '[{"id":"TAMPERED","stem_en":"Mutated after publish"}]',
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Normal learner reads APPROVED pack + versioned chunks
  await assertSucceeds(aliceDb.collection("qbankPacks").doc("yemen_pharmacology_v1").get());
  await assertSucceeds(
    aliceDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("versions")
      .doc("v1")
      .collection("chunks")
      .where("packStatus", "==", "APPROVED")
      .get()
  );

  // Non-monotonic statusRevision update fails (optimistic lock)
  await assertFails(
    adminDb.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").update({
      status: "QUARANTINED",
      statusRevision: 1,
      reviewedBy: ADMIN_UID,
      reviewedAt: new Date(Date.now() - 500),
      reviewNotes: "Skipped statusRevision increment should fail.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid Quarantine via statusRevision + 1 immediately revokes learner access to versioned chunks!
  await assertSucceeds(
    adminDb.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").update({
      status: "QUARANTINED",
      statusRevision: 2,
      reviewedBy: ADMIN_UID,
      reviewedAt: new Date(Date.now() - 500),
      reviewNotes: "Quarantined due to unit conversion review.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("versions")
      .doc("v1")
      .collection("chunks")
      .doc("c000")
      .get()
  );
});

test("4. QBank Packs: normal users & spoofed admins CANNOT publish, approve, or forge reviewedBy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("hack_pack_1")
      .set(buildPackPayload({ packId: "hack_pack_1", createdBy: ALICE_UID, reviewedBy: ADMIN_UID }))
  );

  await assertFails(
    spoofedAdminDb
      .collection("qbankPacks")
      .doc("spoof_pack_1")
      .set(buildPackPayload({ packId: "spoof_pack_1", createdBy: "spoof_uid", reviewedBy: "spoof_uid" }))
  );

  await assertFails(
    adminDb
      .collection("qbankPacks")
      .doc("forged_reviewer_pack")
      .set(buildPackPayload({ packId: "forged_reviewer_pack", reviewedBy: ALICE_UID }))
  );

  await assertFails(
    adminDb
      .collection("qbankPacks")
      .doc("empty_notes_pack")
      .set(buildPackPayload({ packId: "empty_notes_pack", reviewNotes: "ok" }))
  );
});

test("5. Atomic voucher creation by verified admin & single-use redemption by user", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("vouchers").doc("PHARM-ABCD-1234-EFGH").set({
      planType: "EXAM_PASS_3M",
      durationDays: 90,
      ambassadorCode: "TAIZ01",
      status: "ACTIVE",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(aliceDb.collection("vouchers").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "CANDIDATE",
      selectedTrack: "KSA_SPLE",
      preferredLang: "ar",
      answeredCount: 0,
      correctCount: 0,
      fsrsDueCount: 0,
      streakDays: 0,
      proPlan: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  const batch = aliceDb.batch();
  const redeemTime = new Date(Date.now() - 500);
  batch.update(aliceDb.collection("vouchers").doc("PHARM-ABCD-1234-EFGH"), {
    status: "REDEEMED",
    redeemedBy: ALICE_UID,
    redeemedAt: redeemTime,
    updatedAt: redeemTime,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    proPlan: "EXAM_PASS_3M",
    proExpiresAtEpoch: Date.now() + 90 * 86400 * 1000,
    redeemedVoucherCode: "PHARM-ABCD-1234-EFGH",
    updatedAt: redeemTime,
  });
  await assertSucceeds(batch.commit());

  await assertFails(
    bobDb.collection("vouchers").doc("PHARM-ABCD-1234-EFGH").update({
      status: "REDEEMED",
      redeemedBy: BOB_UID,
      redeemedAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("6. Error reports & anti-poisoning /aiCache permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("errorReports").doc("rep_001").set({
      userId: ALICE_UID,
      questionId: "PHARM-0001",
      reportType: "SCIENTIFIC_ERROR",
      details: "Check dose unit conversion in distractor C.",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("errorReports").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("errorReports").get());
  await assertSucceeds(adminDb.collection("errorReports").get());

  const validContextHash = "0123456789abcdef01234567";
  const validCacheKey = computeAiCacheKey("PHARM-0001", "mcq_explain_fast", "ar", validContextHash);

  // Normal learner CANNOT poison shared /aiCache even with a valid key
  await assertFails(
    aliceDb.collection("aiCache").doc(validCacheKey).set({
      questionId: "PHARM-0001",
      intent: "mcq_explain_fast",
      language: "ar",
      contextHash: validContextHash,
      responseText: "محاولة تسميم الكاش المشترك بإجابة خاطئة...",
      modelUsed: "gemini-3.5-flash-lite",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Even admin CANNOT write an entry whose document ID disagrees with SHA-256 preimage
  await assertFails(
    adminDb.collection("aiCache").doc("f".repeat(64)).set({
      questionId: "PHARM-0001",
      intent: "mcq_explain_fast",
      language: "ar",
      contextHash: validContextHash,
      responseText: "Mismatched cacheKey document id must be rejected.",
      modelUsed: "gemini-3.5-flash-lite",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // General free-text prompts CANNOT be written to shared aiCache even by admin
  await assertFails(
    adminDb.collection("aiCache").doc(computeAiCacheKey("GENERAL", "mcq_explain_fast", "ar", validContextHash)).set({
      questionId: "GENERAL",
      intent: "mcq_explain_fast",
      language: "ar",
      contextHash: validContextHash,
      responseText: "Response text here...",
      modelUsed: "gemini-3.5-flash-lite",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified Admin write with exact canonical cacheKey succeeds & learners can read
  await assertSucceeds(
    adminDb.collection("aiCache").doc(validCacheKey).set({
      questionId: "PHARM-0001",
      intent: "mcq_explain_fast",
      language: "ar",
      contextHash: validContextHash,
      responseText: "الشرح التعليمي المبسط والموثق لآلية عمل الدواء...",
      modelUsed: "gemini-3.5-flash-lite",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("aiCache").doc(validCacheKey).get());
  await assertFails(bobDb.collection("aiCache").get());
});

test("7. activeVersion chunk gating: pre-activation v2 denied & old v1 revoked after v2 activation", async () => {
  const claimAdminDb = testEnv
    .authenticatedContext("claims_admin_1", { admin: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Publish v1 active
  await assertSucceeds(
    claimAdminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").set(buildPackPayload({ createdBy: "claims_admin_1", reviewedBy: "claims_admin_1" }))
  );
  await assertSucceeds(
    claimAdminDb.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").set(buildStatusPayload({ reviewedBy: "claims_admin_1" }))
  );
  await assertSucceeds(
    claimAdminDb
      .collection("qbankPacks").doc("yemen_pharmacology_v1")
      .collection("versions").doc("v1").collection("chunks").doc("c000")
      .set(buildChunkPayload({ createdBy: "claims_admin_1" }))
  );

  // Phase 1 of v2 upgrade: write v2 chunk BEFORE flipping activeVersion
  await assertSucceeds(
    claimAdminDb
      .collection("qbankPacks").doc("yemen_pharmacology_v1")
      .collection("versions").doc("v2").collection("chunks").doc("c000")
      .set(buildChunkPayload({ packVersion: 2, createdBy: "claims_admin_1" }))
  );

  // Learner CANNOT read pre-activation v2 chunk while activeVersion == 1
  await assertFails(
    aliceDb
      .collection("qbankPacks").doc("yemen_pharmacology_v1")
      .collection("versions").doc("v2").collection("chunks").doc("c000")
      .get()
  );

  // Phase 2: activate v2 atomically
  await assertSucceeds(
    claimAdminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").update({
      packVersion: 2,
      statusRevision: 2,
      reviewedBy: "claims_admin_1",
      reviewedAt: now,
      reviewNotes: "Activated v2 pack after review.",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    claimAdminDb.collection("qbankPackStatuses").doc("yemen_pharmacology_v1").update({
      activeVersion: 2,
      status: "APPROVED",
      statusRevision: 2,
      reviewedBy: "claims_admin_1",
      reviewedAt: now,
      reviewNotes: "Activated v2 pack after review.",
      updatedAt: now,
    })
  );

  // Learner CAN read v2 now, and old v1 chunk is immediately revoked
  await assertSucceeds(
    aliceDb
      .collection("qbankPacks").doc("yemen_pharmacology_v1")
      .collection("versions").doc("v2").collection("chunks").doc("c000")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("qbankPacks").doc("yemen_pharmacology_v1")
      .collection("versions").doc("v1").collection("chunks").doc("c000")
      .get()
  );
});

test("8. Server-enforced UTC daily AI quota & paged FSRS syncState isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const serverTodayUtc = new Date().toISOString().slice(0, 10);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dr. Alice",
      role: "CANDIDATE",
      selectedTrack: "YEMEN_SANAA",
      preferredLang: "ar",
      answeredCount: 5,
      correctCount: 4,
      fsrsDueCount: 1,
      streakDays: 2,
      proPlan: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Manipulated past/future dates MUST fail serverUtcDayKey() check!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotas").doc("2099-01-01").set({
      userId: ALICE_UID,
      dayKey: "2099-01-01",
      count: 1,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotas").doc("2020-01-01").set({
      userId: ALICE_UID,
      dayKey: "2020-01-01",
      count: 1,
      updatedAt: now,
    })
  );

  const quotaRef = aliceDb.collection("users").doc(ALICE_UID).collection("quotas").doc(serverTodayUtc);
  await assertSucceeds(quotaRef.set({ userId: ALICE_UID, dayKey: serverTodayUtc, count: 1, updatedAt: now }));
  await assertSucceeds(quotaRef.update({ count: 2, updatedAt: now }));
  // Cannot jump or reset or delete quota
  await assertFails(quotaRef.update({ count: 1, updatedAt: now }));
  await assertFails(quotaRef.delete());

  // Increment to cap 5 -> 6 fails for FREE user
  await assertSucceeds(quotaRef.update({ count: 3, updatedAt: now }));
  await assertSucceeds(quotaRef.update({ count: 4, updatedAt: now }));
  await assertSucceeds(quotaRef.update({ count: 5, updatedAt: now }));
  await assertFails(quotaRef.update({ count: 6, updatedAt: now }));

  // Paged FSRS syncState snapshot isolation
  const syncRef = aliceDb.collection("users").doc(ALICE_UID).collection("syncState").doc("fsrs_snapshot");
  await assertSucceeds(
    syncRef.set({
      userId: ALICE_UID,
      schemaVersion: 1,
      cardsJson: '[{"q":"PHARM-001","s":12.4,"d":4.1}]',
      calcJson: "[]",
      attemptsJson: "[]",
      cardCount: 1,
      totalCardCount: 1,
      pageCount: 1,
      revision: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(syncRef.get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("syncState").doc("fsrs_snapshot").get());
});

