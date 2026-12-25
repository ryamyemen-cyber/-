const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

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

test("1. Unauthenticated users cannot read or write any collection including qbankPacks", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("errorReports").get());
  await assertFails(db.collection("vouchers").doc("PHARM-1111-2222-3333").get());
  await assertFails(db.collection("qbankPacks").where("status", "==", "APPROVED").get());
  await assertFails(db.collection("qbankPacks").doc("yemen_pharmacology_v1").get());
  await assertFails(
    db.collection("qbankPacks").doc("yemen_pharmacology_v1").collection("chunks").doc("v1_c000").get()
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

test("2. User isolation: create & update own UserProgress, cannot self-upgrade proPlan, escalate admin, or access other users", async () => {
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

  // Valid partial progress sync succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      answeredCount: 15,
      correctCount: 12,
      streakDays: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self-upgrade to ANNUAL without voucher fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      proPlan: "ANNUAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin privilege escalation via /admins/{uid} or ghost field fails
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "ADMIN" }));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("3. QBank Packs: normal users read ONLY APPROVED packs & chunks, cannot read DRAFT/PENDING/REJECTED/QUARANTINED", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Verified admin publishes an APPROVED pack + chunk
  await assertSucceeds(
    adminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").set(buildPackPayload())
  );
  await assertSucceeds(
    adminDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("chunks")
      .doc("v1_c000")
      .set(buildChunkPayload())
  );

  // Verified admin stages a PENDING_HUMAN_REVIEW pack (not yet approved)
  await assertSucceeds(
    adminDb.collection("qbankPacks").doc("ksa_sple_pending_v1").set(
      buildPackPayload({
        packId: "ksa_sple_pending_v1",
        status: "PENDING_HUMAN_REVIEW",
        reviewedBy: "",
        reviewNotes: "",
      })
    )
  );
  await assertSucceeds(
    adminDb
      .collection("qbankPacks")
      .doc("ksa_sple_pending_v1")
      .collection("chunks")
      .doc("v1_c000")
      .set(buildChunkPayload({ packId: "ksa_sple_pending_v1", packStatus: "PENDING_HUMAN_REVIEW" }))
  );

  // Normal user CAN read APPROVED pack & list APPROVED packs
  await assertSucceeds(aliceDb.collection("qbankPacks").doc("yemen_pharmacology_v1").get());
  await assertSucceeds(
    aliceDb.collection("qbankPacks").where("status", "==", "APPROVED").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("chunks")
      .where("packStatus", "==", "APPROVED")
      .get()
  );

  // Normal user CANNOT list unfiltered packs or read PENDING pack or its chunks
  await assertFails(aliceDb.collection("qbankPacks").get());
  await assertFails(aliceDb.collection("qbankPacks").doc("ksa_sple_pending_v1").get());
  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("ksa_sple_pending_v1")
      .collection("chunks")
      .doc("v1_c000")
      .get()
  );

  // When Admin quarantines an APPROVED pack, learners immediately lose read access to pack AND chunks!
  await assertSucceeds(
    adminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").update({
      status: "QUARANTINED",
      reviewedBy: ADMIN_UID,
      reviewedAt: new Date(Date.now() - 500),
      reviewNotes: "Quarantined after dose unit error report.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("qbankPacks").doc("yemen_pharmacology_v1").get());
  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("chunks")
      .doc("v1_c000")
      .get()
  );
});

test("4. QBank Packs: normal users & spoofed admins CANNOT publish, approve, modify, or forge reviewedBy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Regular user cannot create or publish any pack (even trying to forge reviewedBy = ADMIN_UID)
  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("hack_pack_1")
      .set(buildPackPayload({ packId: "hack_pack_1", createdBy: ALICE_UID, reviewedBy: ADMIN_UID }))
  );

  // Spoofed unverified email claiming admin email cannot publish
  await assertFails(
    spoofedAdminDb
      .collection("qbankPacks")
      .doc("spoof_pack_1")
      .set(buildPackPayload({ packId: "spoof_pack_1", createdBy: "spoof_uid", reviewedBy: "spoof_uid" }))
  );

  // Even a real Admin CANNOT approve a pack while forging reviewedBy to another UID or omitting reviewNotes!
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
  await assertFails(
    adminDb
      .collection("qbankPacks")
      .doc("bad_sha_pack")
      .set(buildPackPayload({ packId: "bad_sha_pack", contentSha256: "not-a-valid-sha256" }))
  );
  await assertFails(
    adminDb
      .collection("qbankPacks")
      .doc("bad_schema_pack")
      .set(buildPackPayload({ packId: "bad_schema_pack", schemaVersion: 99 }))
  );

  // Admin publishes valid pack; normal user cannot tamper or delete pack or chunks
  await assertSucceeds(
    adminDb.collection("qbankPacks").doc("yemen_pharmacology_v1").set(buildPackPayload())
  );
  await assertFails(
    aliceDb.collection("qbankPacks").doc("yemen_pharmacology_v1").update({
      titleEn: "Tampered Pack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("qbankPacks").doc("yemen_pharmacology_v1").delete());
  await assertFails(
    aliceDb
      .collection("qbankPacks")
      .doc("yemen_pharmacology_v1")
      .collection("chunks")
      .doc("v1_c000")
      .set(buildChunkPayload({ createdBy: ALICE_UID }))
  );
});

test("5. Atomic voucher creation by verified admin & single-use redemption by user", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofedAdminDb.collection("vouchers").doc("PHARM-ABCD-1234-EFGH").set({
      planType: "EXAM_PASS_3M",
      durationDays: 90,
      ambassadorCode: "TAIZ01",
      status: "ACTIVE",
      createdBy: "spoof_1",
      createdAt: now,
      updatedAt: now,
    })
  );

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

test("6. Error reports scoped to owner & admin; filtered list succeeds, unfiltered fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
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

  await assertSucceeds(
    aliceDb.collection("errorReports").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("errorReports").get());

  await assertSucceeds(adminDb.collection("errorReports").get());
  await assertSucceeds(
    adminDb.collection("errorReports").doc("rep_001").update({
      status: "QUARANTINED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("7. AI Cache allows exact get & create, blocks list scraping and user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("aiCache").doc("PHARM-0001_explain_ar").set({
      questionId: "PHARM-0001",
      intent: "explain_rationale",
      language: "ar",
      responseText: "الشرح التعليمي المبسط لآلية عمل الدواء...",
      modelUsed: "gemini-3.5-flash-lite",
      createdBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("aiCache").doc("PHARM-0001_explain_ar").get());
  await assertFails(bobDb.collection("aiCache").get());
  await assertFails(
    bobDb.collection("aiCache").doc("PHARM-0001_explain_ar").update({
      responseText: "Tampered text",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
