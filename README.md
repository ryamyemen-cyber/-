# الأدهم فارما — Al-Adham Pharma (`PharmaPath Universal`)

Offline-first Android pharmacy education, licensure exam preparation, and clinical reference companion built with Kotlin, Jetpack Compose (Material 3), Room v4, FSRS-6 spaced repetition, and Firebase (Auth, Firestore, App Check, Firebase AI Logic).

---

## Core Architecture

- **Offline-First Persistence (`Room` v4 + `DataStore`)**:
  - Bundled bilingual QBank (`adham_master_2363.json` + curated clinical seed + supplementary items) with explicit `ContentProvenanceTier` badges (`HUMAN_VERIFIED`, `CURATED_CLINICAL_SEED`, `LEGACY_UNAUDITED_IMPORT`, `USER_AUTHORED`).
  - `MIGRATION_3_4` upgrades existing databases non-destructively while preserving all historical `fsrs_cards`, `exam_attempts`, `calc_accuracy`, `custom_doors`, and `expiry_stock`.
  - **FSRS-6 Engine** (`Fsrs6Engine.kt`) schedules spaced repetition and syncs full snapshots across devices via `/users/{uid}/syncState/fsrs_snapshot` using conflict-safe merging (`StudySyncCodec`).
- **Hybrid Versioned QBank Pipeline (`QBankPackEngine` + `QBankSyncCoordinator`)**:
  - Imports stage into isolated `qbank_pack_drafts` (`PENDING_HUMAN_REVIEW`) with cross-draft + live `questionId` uniqueness validation and real canonical SHA-256 checksums (including detail `cards`).
  - Published packs use immutable versioned chunk collections (`/qbankPacks/{packId}/versions/v{version}/chunks/{chunkId}`), atomic Firestore transactions with optimistic locking, and instant quarantine revocation via `/qbankPackStatuses/{packId}`.
- **AI Privacy & Server Quota Guardrails**:
  - `PatientDataRedactor` inspects prompts & chat history client-side before any cloud call, blocking emails, phone numbers, national IDs, MRNs/file numbers, patient names, and DOBs from reaching Gemini or Firestore.
  - Shared Firestore `/aiCache` is restricted strictly to canonical MCQ contexts (`questionId != 'GENERAL'`) and categorical intents (`mcq_explain_fast`, `mcq_explain_deep`, `mcq_distractors`).
  - Daily AI usage is enforced server-side via Firestore transactions on `/users/{uid}/quotas/{yyyy-MM-dd}` (`5/day` Free, `50/day` active Pro).
- **Zero-Trust Firestore Security (`firestore.rules`)**:
  - Admin access supports Firebase Auth Custom Claims (`admin: true`), `/admins/{uid}` allowlist registry, and SHA-256 verified bootstrap matching (zero plaintext admin email in rules or client APK).

---

## Local Verification & Testing

### 1. Android Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest --console=plain
# Include additional Robolectric suites when Android SDK jars are cached:
./gradlew :app:testDebugUnitTest -PincludeRobolectric=true --console=plain
```

### 2. Firestore Security Rules Emulator Suite
Requires Node.js, Java, and Firebase CLI (`@firebase/rules-unit-testing`):
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

### 3. Secrets & Firebase Configuration
- Do **not** commit `.env`, `google-services.json` signing secrets, or upload keystores.
- Configure any runtime build secrets in the **Secrets panel** (matching `.env.example`) rather than `local.properties`.
- Grant production moderators/admins either the Firebase Auth custom claim `{ "admin": true }` or create `/admins/{uid}` via Firebase Admin SDK / Console.

---

## Educational & Clinical Safety Disclaimer

- **Study Aid Only**: This application is strictly an educational study and reference aid for pharmacy students, interns, and licensure candidates. It does **not** diagnose, prescribe, or replace clinical judgment.
- **Offline DDI Scope**: The offline DDI checker screens **25 curated high-risk pairs** from OpenFDA / DailyMed SPL labels. Absence of a warning does **not** rule out a clinically significant interaction — always verify with Lexicomp, Micromedex, UpToDate, or official SPL labeling before dispensing.
- **Content Provenance**: Questions imported from legacy archives are explicitly labeled as `LEGACY_UNAUDITED_IMPORT` until human clinical peer review promotes them to `HUMAN_VERIFIED`.
