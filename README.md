# الأدهم فارما — Al-Adham Pharma (`PharmaPath Universal`)

Offline-first Android pharmacy education, licensure exam preparation, and clinical reference companion built with Kotlin, Jetpack Compose (Material 3), Room v5, FSRS-6 spaced repetition, and Firebase (Auth, Firestore, App Check, Firebase AI Logic).

---

## Core Architecture

- **Strict Multi-Account Local Isolation (`Room` v5 + Per-UID `DataStore`)**:
  - Personal study tables (`fsrs_cards`, `exam_attempts`, `calc_accuracy`, `expiry_stock`, `custom_doors`, `local_ai_cache`, `sync_outbox`, and `USER_AUTHORED` questions) are keyed and filtered by `ownerUid`.
  - `MIGRATION_4_5` upgrades existing databases non-destructively (preserving all prior rows) and claims legacy unscoped data once for the upgrading user via `PreferencesManager.claimLegacyDataIfFirstUser(uid)`, leaving subsequent accounts cleanly isolated.
  - Bundled bilingual QBank (`adham_master_2363.json` + curated clinical seed + supplementary items) loads off the main thread (`Dispatchers.IO`) with explicit `ContentProvenanceTier` provenance tags.
- **Transactional Paged FSRS-6 Sync (`StudySyncCodec` + `CloudSyncRepository`)**:
  - Syncs FSRS-6 cards, calculation accuracies, and exam attempts via Firestore Transactions under `/users/{uid}/syncState/{fsrs_snapshot, fsrs_page_N}` with delta-based attempt merging, explicit `bookmarkUpdatedAtEpochMs` conflict resolution, and overflow paging above 400 KB.
- **Hybrid Versioned QBank Pipeline (`QBankPackEngine` + `QBankSyncCoordinator`)**:
  - Imports stage into isolated `qbank_pack_drafts` (`PENDING_HUMAN_REVIEW`) with cross-draft + live `questionId` uniqueness validation and canonical SHA-256 checksums.
  - Published packs use immutable versioned chunk collections (`/qbankPacks/{packId}/versions/v{version}/chunks/{chunkId}`), atomic Firestore transactions with optimistic locking, and instant quarantine revocation via `/qbankPackStatuses/{packId}`.
- **Full-Payload PHI Guard, Fail-Closed Quota & Anti-Poison Shared Cache**:
  - `PatientDataRedactor.inspectOutboundPayload(...)` inspects prompts, active `QuestionItem` fields, context text, and chat history before any cloud call or AI cache write.
  - Daily AI usage is enforced fail-closed against `/users/{uid}/quotas/{yyyy-MM-dd UTC}` validated in `firestore.rules` using server `request.time` (`serverUtcDayKey()`, `5/day` Free, `50/day` active Pro).
  - Shared `/aiCache/{cacheKey}` accepts admin-curated writes only, verified by SHA-256 preimage hash (`v3|questionId|intent|language|contextHash`) in `firestore.rules` and verified client-side before caching.
- **Android Auto Backup & Device Transfer Policy**:
  - `backup_rules.xml` and `data_extraction_rules.xml` include `pharmapath_offline_v1.db` (per-UID isolated tables) and `datastore/pharmapath_prefs.preferences_pb` while excluding Firebase Auth / App Check SharedPreferences. Disclosed in the in-app Privacy Policy.

---

## Local Verification & CI Setup

### 1. Android Unit & Robolectric Tests
All unit and Robolectric tests run by default (no silent class exclusions):
```bash
./gradlew :app:testDebugUnitTest --stacktrace --console=plain
./gradlew :app:assembleDebug :app:compileReleaseKotlin --stacktrace --console=plain
```

### 2. Firestore Security Rules Emulator Suite
Requires Node.js 22+, Java 25+ (`firebase-tools`), and `@firebase/rules-unit-testing`:
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

### 3. GitHub Actions CI & Debug APK Artifacts
- `app/google-services.json` is listed in `.gitignore` so live config is never exposed in git history.
- Before running `.github/workflows/android-ci.yml`, configure repository secret **`GOOGLE_SERVICES_JSON_BASE64`** (base64-encoded `app/google-services.json`).
- Trigger `Build Debug APK & Run Security Gates` automatically on push/PR or manually via `workflow_dispatch`; download `Al-Adham-Pharma-Debug-APK` (`app-debug.apk` + `.sha256`) from workflow artifacts.

---

## Educational & Clinical Safety Disclaimer

- **Study Aid Only**: Strictly an educational study and reference aid for pharmacy students, interns, and licensure candidates. It does **not** diagnose, prescribe, or replace clinical judgment.
- **Offline DDI Scope**: The offline DDI checker screens **25 curated high-risk pairs** from OpenFDA / DailyMed SPL labels. Absence of a warning does **not** rule out a clinically significant interaction — always verify with Lexicomp, Micromedex, UpToDate, or official SPL labeling before dispensing.
- **Content Provenance**: Questions imported from legacy archives are explicitly labeled `LEGACY_UNAUDITED_IMPORT` until human clinical peer review promotes them to `HUMAN_VERIFIED`.
