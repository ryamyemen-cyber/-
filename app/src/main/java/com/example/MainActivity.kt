package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.PharmaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.data.remote.signOutUser
import com.example.ui.components.AiTutorBottomSheet
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.bi
import com.example.ui.screens.AdminPanelSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalculationsLabScreen
import com.example.ui.screens.ClinicalToolsScreen
import com.example.ui.screens.FsrsReviewScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QBankScreen
import com.example.ui.screens.SettingsMonetizationScreen
import com.example.ui.theme.PharmaPathTheme
import com.example.ui.viewmodel.PharmaPathViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // CRITICAL: Initialize Firebase App Check BEFORE setContent / ViewModels / any Firebase calls
        configureAppCheck(this, intent)

        setContent {
            val appContext = LocalContext.current.applicationContext
            val prefsManager = remember(appContext) { PreferencesManager(appContext) }
            val prefs by prefsManager.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefsState())
            val authUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val scope = rememberCoroutineScope()

            PharmaPathTheme(
                isArabic = prefs.isArabic,
                darkTheme = prefs.darkTheme
            ) {
                val user = authUser
                if (user == null) {
                    AuthScreen(
                        isArabic = prefs.isArabic,
                        onToggleLanguage = {
                            scope.launch { prefsManager.setArabic(!prefs.isArabic) }
                        },
                        onSignedIn = {}
                    )
                } else {
                    key(user.uid) {
                        PharmaPathAuthenticatedApp(
                            user = user,
                            prefsManager = prefsManager
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PharmaPathAuthenticatedApp(
    user: FirebaseUser,
    prefsManager: PreferencesManager
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PharmaPathViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val db = PharmaDatabase.getInstance(appContext)
                val cloudSync = CloudSyncRepository(appContext)
                val aiTutor = AiTutorRepository(db.dao(), cloudSync)
                val networkMonitor = NetworkMonitor(appContext)
                PharmaPathViewModel(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty(),
                    userEmail = user.email.orEmpty(),
                    db = db,
                    prefsManager = prefsManager,
                    cloudSync = cloudSync,
                    aiTutor = aiTutor,
                    networkMonitor = networkMonitor
                )
            }
        }
    )

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val fsrsCards by viewModel.fsrsCards.collectAsStateWithLifecycle()
    val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
    val calcAccuracies by viewModel.calcAccuracies.collectAsStateWithLifecycle()
    val expiryStock by viewModel.expiryStock.collectAsStateWithLifecycle()
    val aiState by viewModel.aiTutorState.collectAsStateWithLifecycle()
    val aiContext by viewModel.aiTutorContext.collectAsStateWithLifecycle()
    val isAiSheetOpen by viewModel.isAiSheetOpen.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val adminVouchers by viewModel.adminVouchers.collectAsStateWithLifecycle()
    val adminErrorReports by viewModel.adminErrorReports.collectAsStateWithLifecycle()
    val lastGeneratedVouchers by viewModel.lastGeneratedVouchers.collectAsStateWithLifecycle()
    val qbankPacks by viewModel.qbankPacks.collectAsStateWithLifecycle()
    val lastValidationReport by viewModel.lastValidationReport.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()

    val isArabic = prefs.isArabic
    var activeTab by remember { mutableIntStateOf(0) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Handle system back cleanly when on secondary tabs
    if (!showSettingsScreen && activeTab != 0) {
        BackHandler { activeTab = 0 }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (!showSettingsScreen) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = bi(isArabic, "مسار الصيدلة", "PharmaPath"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OfflineStatusPill(isOnline = isOnline, isArabic = isArabic)
                        }
                    },
                    actions = {
                        LanguageToggleChip(
                            isArabic = isArabic,
                            onToggle = { viewModel.toggleLanguage() }
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        IconButton(
                            onClick = { viewModel.openGeneralAiTutor() },
                            modifier = Modifier.testTag("topbar_ai_tutor_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = bi(isArabic, "الرفيق الذكي", "AI Tutor"),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showSettingsScreen = true },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = bi(isArabic, "الإعدادات والاشتراك", "Settings & Pro")
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (!showSettingsScreen) {
                NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
                    val navItems = listOf(
                        Triple(0, bi(isArabic, "الرئيسية", "Home"), Icons.Default.Home),
                        Triple(1, bi(isArabic, "الأسئلة", "QBank"), Icons.Default.Quiz),
                        Triple(2, bi(isArabic, "الحسابات", "Calc Lab"), Icons.Default.Calculate),
                        Triple(3, bi(isArabic, "المراجعة", "FSRS-6"), Icons.Default.Replay),
                        Triple(4, bi(isArabic, "الأدوات", "Tools"), Icons.Default.MedicalServices)
                    )
                    navItems.forEach { (idx, label, icon) ->
                        NavigationBarItem(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("nav_tab_$idx")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showSettingsScreen) {
                SettingsMonetizationScreen(
                    prefs = prefs,
                    userDisplayName = viewModel.userDisplayName,
                    userEmail = viewModel.userEmail,
                    isAdmin = viewModel.isAdmin,
                    isOnline = isOnline,
                    onBack = { showSettingsScreen = false },
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onToggleDarkTheme = { viewModel.toggleDarkTheme() },
                    onSyncNow = { viewModel.syncNow() },
                    onRedeemVoucher = { code -> viewModel.redeemVoucher(code) },
                    onOpenAdminPanel = { showAdminSheet = true },
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )
            } else {
                when (activeTab) {
                    0 -> HomeScreen(
                        prefs = prefs,
                        userDisplayName = viewModel.userDisplayName,
                        isOnline = isOnline,
                        isSyncing = isSyncing,
                        totalQuestions = questions.size,
                        fsrsCards = fsrsCards,
                        calcAccuracies = calcAccuracies,
                        onSelectRole = { viewModel.setRole(it) },
                        onSelectTrack = { viewModel.setSelectedTrack(it) },
                        onSyncNow = { viewModel.syncNow() },
                        onNavigateToTab = { activeTab = it },
                        onOpenAiTutor = { viewModel.openGeneralAiTutor() }
                    )

                    1 -> QBankScreen(
                        isArabic = isArabic,
                        selectedTrackCode = prefs.selectedTrack,
                        questions = questions,
                        fsrsCards = fsrsCards,
                        examAttempts = examAttempts,
                        onRecordPracticeAnswer = { qId, ok -> viewModel.recordPracticeAnswer(qId, ok) },
                        onToggleBookmark = { qId -> viewModel.toggleBookmark(qId) },
                        onAskAiTutor = { q -> viewModel.openAiTutorForQuestion(q) },
                        onReportError = { qId, details -> viewModel.submitErrorReport(qId, "SCIENTIFIC_ERROR", details) },
                        onSaveExamAttempt = { track, score, total, dur, answers, note ->
                            viewModel.saveExamAttempt(track, score, total, dur, answers, note)
                        }
                    )

                    2 -> CalculationsLabScreen(
                        isArabic = isArabic,
                        calcAccuracies = calcAccuracies,
                        onRecordCalcAttempt = { topicId, ok -> viewModel.recordCalcAttempt(topicId, ok) }
                    )

                    3 -> FsrsReviewScreen(
                        isArabic = isArabic,
                        targetExamDateEpoch = prefs.targetExamDateEpoch,
                        questions = questions,
                        fsrsCards = fsrsCards,
                        onSetTargetExamDate = { viewModel.setTargetExamDate(it) },
                        onRateCard = { qId, rating -> viewModel.rateFsrsCard(qId, rating) },
                        onAskAiTutor = { q -> viewModel.openAiTutorForQuestion(q) }
                    )

                    4 -> ClinicalToolsScreen(
                        isArabic = isArabic,
                        expiryStock = expiryStock,
                        onAddExpiryBatch = { name, batch, qty, exp, notes ->
                            viewModel.addExpiryBatch(name, batch, qty, exp, notes)
                        },
                        onDeleteExpiryBatch = { id -> viewModel.deleteExpiryBatch(id) },
                        onOpenSettings = { showSettingsScreen = true }
                    )
                }
            }
        }
    }

    if (isAiSheetOpen) {
        AiTutorBottomSheet(
            isArabic = isArabic,
            isOnline = isOnline,
            isProActive = prefs.isProActive,
            dailyUsedCount = prefs.dailyAiCount,
            context = aiContext,
            uiState = aiState,
            onDismiss = { viewModel.closeAiTutor() },
            onAsk = { prompt, deep -> viewModel.askAiTutor(prompt, deep) },
            onFlagResponse = { qId, details -> viewModel.submitErrorReport(qId, "AI_FLAG", details) }
        )
    }

    if (showAdminSheet && viewModel.isAdmin) {
        AdminPanelSheet(
            isArabic = isArabic,
            vouchers = adminVouchers,
            lastGeneratedVouchers = lastGeneratedVouchers,
            errorReports = adminErrorReports,
            qbankPacks = qbankPacks,
            validationReport = lastValidationReport,
            diagnostics = diagnostics,
            onDismiss = { showAdminSheet = false },
            onLoadData = { viewModel.loadAdminData() },
            onGenerateVouchers = { count, plan, days, amb ->
                viewModel.generateVoucherBatch(count, plan, days, amb)
            },
            onUpdateReportStatus = { rep, status ->
                viewModel.updateAdminReportStatus(rep, status)
            },
            onStageJsonPack = { pId, tAr, tEn, country, track, spec, topic, license, json ->
                viewModel.stageJsonBatchForHumanReview(pId, tAr, tEn, country, track, spec, topic, license, json)
            },
            onApproveAndPublishPack = { pId, notes ->
                viewModel.approveAndPublishPack(pId, notes)
            },
            onRejectOrQuarantinePack = { pId, status, notes ->
                viewModel.rejectOrQuarantinePack(pId, status, notes)
            },
            onSyncCloudPacks = {
                viewModel.syncCloudQBankPacks(silent = false)
            }
        )
    }
}
