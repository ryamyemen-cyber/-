package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FsrsCardEntity
import com.example.data.local.PharmaDatabase
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiCacheDoc
import com.example.data.remote.AiTextStreamProvider
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.AiTutorUiState
import com.example.data.remote.CloudAiTutorGateway
import com.example.data.remote.configureAppCheck
import com.example.domain.AcademicSubject
import com.example.domain.ContentProvenanceTier
import com.example.domain.ContentReviewStatus
import com.example.domain.FipCluster
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditReport
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalculationsLabScreen
import com.example.ui.screens.ClinicalToolsScreen
import com.example.ui.screens.FsrsReviewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QBankScreen
import com.example.ui.screens.SettingsMonetizationScreen
import com.example.ui.theme.PharmaPathTheme
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppStartupAndScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleQuestion(): QuestionItem = QuestionItem(
        id = "UI-TEST-Q1",
        subject = AcademicSubject.PHARMACOLOGY,
        fipCluster = FipCluster.PHARMACEUTICAL_CARE,
        fipDomain = "2.4",
        examTracks = listOf("YEMEN_SANAA", "KSA_SPLE"),
        bloomLevel = "application",
        difficulty = "medium",
        hasCalculation = false,
        stemEn = "Which beta-blocker is cardioselective at low therapeutic doses?",
        stemArSummary = "أي حاصر بيتا انتقائي للقلب بجرعاته العلاجية المنخفضة؟",
        optionA = "Bisoprolol",
        optionB = "Propranolol",
        optionC = "Carvedilol",
        optionD = "Sotalol",
        correctKey = "A",
        rationaleCorrectEn = "Bisoprolol selectively blocks beta-1 adrenergic receptors.",
        rationaleCorrectAr = "بيسوبرولول يثبط مستقبلات بيتا-1 بشكل انتقائي.",
        distractorRationales = emptyMap(),
        evidenceQuote = "BMA / BNF",
        referenceCitation = "BNF 2026",
        verificationStatus = ContentReviewStatus.APPROVED,
        provenanceTier = ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT
    )

    private fun sampleDueCard(questionId: String) = FsrsCardEntity(
        ownerUid = "u_ui",
        questionId = questionId,
        stability = 4.0,
        reps = 1,
        dueEpochMs = System.currentTimeMillis() - 60_000L
    )

    @Test
    fun `Firebase config resources, default_web_client_id, and App Check initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = context.getString(R.string.default_web_client_id)
        val dbId = context.getString(R.string.firestore_database_id)
        val recaptcha = context.getString(R.string.recaptcha_site_key)

        assertTrue("default_web_client_id must be generated from google-services.json", clientId.endsWith(".apps.googleusercontent.com"))
        assertEquals("ai-studio-android-pharmapa-eeeef612-6e98-4003-9f39-e8a9290740e5", dbId)
        assertTrue("recaptcha_site_key must be non-blank", recaptcha.isNotBlank())

        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        assertNotNull(FirebaseApp.getInstance())
        configureAppCheck(context, null)
    }

    @Test
    fun `MainActivity cold starts without crash and sets up Compose hierarchy`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        try {
            val activity = controller.setup().get()
            assertFalse(activity.isFinishing)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun `AuthScreen renders Google Sign-In button in Arabic RTL`() {
        composeRule.setContent {
            PharmaPathTheme(isArabic = true, darkTheme = false) {
                AuthScreen(isArabic = true, onToggleLanguage = {}, onSignedIn = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `HomeScreen renders Arabic RTL offline status and audit metrics cleanly`() {
        val sampleQ = sampleQuestion()
        val prefs = UserPrefsState(isArabic = true, selectedTrack = "YEMEN_SANAA")
        composeRule.setContent {
            PharmaPathTheme(isArabic = true, darkTheme = false) {
                HomeScreen(
                    prefs = prefs,
                    userDisplayName = "Dr. Al-Adham",
                    isOnline = false,
                    isSyncing = false,
                    questions = listOf(sampleQ),
                    customDoors = emptyList(),
                    fsrsCards = listOf(sampleDueCard(sampleQ.id)),
                    calcAccuracies = emptyList(),
                    auditReport = ScientificAuditReport(
                        totalApprovedQuestions = 1,
                        totalPendingDrafts = 0,
                        totalQuarantinedPacks = 0,
                        updatedAnswerAlertsCount = 0,
                        typoAlertsCount = 0,
                        legacyImportCount = 1,
                        categoryCoverage = emptyList(),
                        gapsAndMissingReferences = emptyList(),
                        findingsAr = emptyList()
                    ),
                    onSelectRole = {},
                    onSelectTrack = {},
                    onSyncNow = {},
                    onNavigateToTab = {},
                    onOpenSubjectInQBank = { _, _ -> },
                    onOpenAtlasTab = {},
                    onOpenAiTutor = {},
                    onOpenUniversalSearch = {},
                    onCreateCustomDoor = { _, _, _, _ -> },
                    onDeleteCustomDoor = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("أوفلاين", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `QBankScreen renders question and provenance badge cleanly`() {
        val sampleQ = sampleQuestion()
        composeRule.setContent {
            PharmaPathTheme(isArabic = false, darkTheme = false) {
                QBankScreen(
                    isArabic = false,
                    selectedTrackCode = "YEMEN_SANAA",
                    questions = listOf(sampleQ),
                    customDoors = emptyList(),
                    fsrsCards = listOf(sampleDueCard(sampleQ.id)),
                    examAttempts = emptyList(),
                    onRecordPracticeAnswer = { _, _ -> },
                    onToggleBookmark = {},
                    onAskAiTutor = {},
                    onReportError = { _, _ -> },
                    onSaveExamAttempt = { _, _, _, _, _, _ -> },
                    onCreateUserQuestion = { _, _, _, _, _, _, _, _ -> },
                    onImportBackupFiles = {},
                    onExportBackup = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qbank_mode_switcher").assertIsDisplayed()
        composeRule.onNodeWithText("Instant Practice", substring = true).assertIsDisplayed()
    }

    @Test
    fun `CalculationsLabScreen renders pediatric dosing generator cleanly`() {
        composeRule.setContent {
            PharmaPathTheme(isArabic = false, darkTheme = false) {
                CalculationsLabScreen(
                    isArabic = false,
                    calcAccuracies = emptyList(),
                    onRecordCalcAttempt = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Pediatric", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `FsrsReviewScreen renders due review queue cleanly`() {
        val sampleQ = sampleQuestion()
        composeRule.setContent {
            PharmaPathTheme(isArabic = false, darkTheme = false) {
                FsrsReviewScreen(
                    isArabic = false,
                    targetExamDateEpoch = 0L,
                    questions = listOf(sampleQ),
                    fsrsCards = listOf(sampleDueCard(sampleQ.id)),
                    onSetTargetExamDate = {},
                    onRateCard = { _, _ -> },
                    onAskAiTutor = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fsrs_mistakes_only_chip").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("FSRS-6", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `ClinicalToolsScreen renders DDI tab cleanly`() {
        composeRule.setContent {
            PharmaPathTheme(isArabic = false, darkTheme = false) {
                ClinicalToolsScreen(
                    isArabic = false,
                    initialTab = 5,
                    expiryStock = emptyList(),
                    references = emptyList(),
                    onAddExpiryBatch = { _, _, _, _, _ -> },
                    onDeleteExpiryBatch = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("DDI", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `SettingsMonetizationScreen renders dark RTL settings and sign out button cleanly`() {
        val prefs = UserPrefsState(isArabic = true, darkTheme = true, selectedTrack = "YEMEN_SANAA")
        composeRule.setContent {
            PharmaPathTheme(isArabic = true, darkTheme = true) {
                SettingsMonetizationScreen(
                    prefs = prefs,
                    userDisplayName = "Dr. Al-Adham",
                    userEmail = "student@example.com",
                    isAdmin = false,
                    isOnline = false,
                    onBack = {},
                    onToggleLanguage = {},
                    onToggleDarkTheme = {},
                    onSyncNow = {},
                    onRedeemVoucher = {},
                    onOpenAdminPanel = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_out_button").assertIsDisplayed()
    }

    @Test
    fun `AiTutorRepository works completely offline and caches online responses per ownerUid in Room`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PharmaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val gateway = object : CloudAiTutorGateway {
                override suspend fun consumeDailyAiQuota(isPro: Boolean): Result<Int> = Result.success(1)
                override suspend fun getSharedAiCache(cacheKey: String): AiCacheDoc? = null
                override suspend fun saveSharedAiCache(
                    cacheKey: String, questionId: String, intent: String, language: String,
                    contextHash: String, responseText: String, modelUsed: String
                ) = Unit
            }
            val streamProvider = object : AiTextStreamProvider {
                override fun generateContentStream(deepMode: Boolean, prompt: String): Flow<String> = flow {
                    emit("Online pharmacological rationale: ")
                    emit("Bisoprolol is beta-1 selective.")
                }
            }
            val repo = AiTutorRepository(dao, gateway, streamProvider)
            val q = sampleQuestion()

            val offlineStates = repo.askChatStream(
                ownerUid = "uid_offline_test",
                questionId = q.id,
                questionItem = q,
                questionContext = q.rationaleCorrectEn,
                userQuestion = "Explain why Bisoprolol is preferred",
                chatHistory = emptyList(),
                allQuestions = listOf(q),
                references = emptyList(),
                customDoors = emptyList(),
                language = "en",
                deepMode = false,
                isOnline = false
            ).toList()

            val offlineLast = offlineStates.last() as AiTutorUiState.Success
            assertTrue(offlineLast.isOfflineSynthesis)
            assertTrue(offlineLast.text.contains("Bisoprolol"))

            val onlineStates = repo.askChatStream(
                ownerUid = "uid_offline_test",
                questionId = q.id,
                questionItem = q,
                questionContext = q.rationaleCorrectEn,
                userQuestion = "Explain why Bisoprolol is preferred",
                chatHistory = emptyList(),
                allQuestions = listOf(q),
                references = emptyList(),
                customDoors = emptyList(),
                language = "en",
                deepMode = false,
                isOnline = true
            ).toList()
            val onlineLast = onlineStates.last() as AiTutorUiState.Success
            assertFalse(onlineLast.isOfflineSynthesis)
            assertEquals(1, dao.getAiCacheCount("uid_offline_test"))
            assertEquals(0, dao.getAiCacheCount("uid_other_user"))
        } finally {
            db.close()
        }
    }
}
