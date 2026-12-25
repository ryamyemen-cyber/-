package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.PharmaDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPrefsState
import com.example.data.remote.AiTutorRepository
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.data.remote.signOutUser
import com.example.domain.AcademicSubject
import com.example.domain.SearchHitType
import com.example.ui.components.AiTutorBottomSheet
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.OfflineStatusPill
import com.example.ui.components.UniversalSearchDialog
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

private object AppRoutes {
    const val HOME = "home"
    const val QBANK = "qbank"
    const val CALC = "calc"
    const val FSRS = "fsrs"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            val appContext = LocalContext.current.applicationContext
            val prefsManager = remember(appContext) { PreferencesManager(appContext) }
            val prefs by prefsManager.globalUiPrefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefsState())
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
                        AlAdhamAuthenticatedApp(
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
private fun AlAdhamAuthenticatedApp(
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
                    appContext = appContext,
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
    val isAdmin by viewModel.isAdminState.collectAsStateWithLifecycle()
    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val customDoors by viewModel.customDoors.collectAsStateWithLifecycle()
    val references by viewModel.references.collectAsStateWithLifecycle()
    val activeFsrsCards by viewModel.activeFsrsCards.collectAsStateWithLifecycle()
    val examAttempts by viewModel.examAttempts.collectAsStateWithLifecycle()
    val calcAccuracies by viewModel.calcAccuracies.collectAsStateWithLifecycle()
    val expiryStock by viewModel.expiryStock.collectAsStateWithLifecycle()
    val aiState by viewModel.aiTutorState.collectAsStateWithLifecycle()
    val aiContext by viewModel.aiTutorContext.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiSheetOpen by viewModel.isAiSheetOpen.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val adminVouchers by viewModel.adminVouchers.collectAsStateWithLifecycle()
    val adminErrorReports by viewModel.adminErrorReports.collectAsStateWithLifecycle()
    val lastGeneratedVouchers by viewModel.lastGeneratedVouchers.collectAsStateWithLifecycle()
    val packDrafts by viewModel.packDrafts.collectAsStateWithLifecycle()
    val qbankPacks by viewModel.qbankPacks.collectAsStateWithLifecycle()
    val lastValidationReport by viewModel.lastValidationReport.collectAsStateWithLifecycle()
    val auditReport by viewModel.auditReport.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()

    val isArabic = prefs.isArabic
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME
    val isSettingsRoute = currentRoute == AppRoutes.SETTINGS

    var qbankFilterSubject by remember { mutableStateOf<AcademicSubject?>(null) }
    var qbankFilterDoorId by remember { mutableStateOf<String?>(null) }
    var qbankJumpQuestionId by remember { mutableStateOf<String?>(null) }
    var clinicalInitialTab by remember { mutableIntStateOf(0) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showAdminSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navItems = listOf(
        Triple(AppRoutes.HOME, bi(isArabic, "الرئيسية", "Home"), Icons.Default.Home),
        Triple(AppRoutes.QBANK, bi(isArabic, "الأسئلة", "QBank"), Icons.Default.Quiz),
        Triple(AppRoutes.CALC, bi(isArabic, "الحسابات", "Calc Lab"), Icons.Default.Calculate),
        Triple(AppRoutes.FSRS, bi(isArabic, "المراجعة", "FSRS-6"), Icons.Default.Replay),
        Triple(AppRoutes.TOOLS, bi(isArabic, "الأطلس", "Atlases"), Icons.Default.MedicalServices)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isSettingsRoute) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = bi(isArabic, "الأدهم فارما", "Al-Adham Pharma"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OfflineStatusPill(isOnline = isOnline, isArabic = isArabic)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showSearchDialog = true },
                                modifier = Modifier.testTag("topbar_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = bi(isArabic, "العدسة الشاملة", "Universal Search")
                                )
                            }
                            LanguageToggleChip(isArabic = isArabic, onToggle = { viewModel.toggleLanguage() })
                            Spacer(modifier = Modifier.width(2.dp))
                            IconButton(
                                onClick = { viewModel.openGeneralAiTutor() },
                                modifier = Modifier.testTag("topbar_ai_tutor_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = bi(isArabic, "المساعد الصيدلاني", "Study Chat"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { navController.navigate(AppRoutes.SETTINGS) },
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
                if (!isSettingsRoute && !useRail) {
                    NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
                        navItems.forEachIndexed { idx, (route, label, icon) ->
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = { navigateToTopTab(route) },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_$idx")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isSettingsRoute && useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight().testTag("navigation_rail")) {
                        navItems.forEachIndexed { idx, (route, label, icon) ->
                            NavigationRailItem(
                                selected = currentRoute == route,
                                onClick = { navigateToTopTab(route) },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_$idx")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            prefs = prefs,
                            userDisplayName = viewModel.userDisplayName,
                            isOnline = isOnline,
                            isSyncing = isSyncing,
                            questions = questions,
                            customDoors = customDoors,
                            fsrsCards = activeFsrsCards,
                            calcAccuracies = calcAccuracies,
                            auditReport = auditReport,
                            onSelectRole = { viewModel.setRole(it) },
                            onSelectTrack = { viewModel.setSelectedTrack(it) },
                            onSyncNow = { viewModel.syncNow() },
                            onNavigateToTab = { idx ->
                                val target = listOf(AppRoutes.HOME, AppRoutes.QBANK, AppRoutes.CALC, AppRoutes.FSRS, AppRoutes.TOOLS)
                                    .getOrElse(idx) { AppRoutes.HOME }
                                navigateToTopTab(target)
                            },
                            onOpenSubjectInQBank = { subj, doorId ->
                                qbankFilterSubject = subj
                                qbankFilterDoorId = doorId
                                qbankJumpQuestionId = null
                                navigateToTopTab(AppRoutes.QBANK)
                            },
                            onOpenAtlasTab = { tabIdx ->
                                clinicalInitialTab = tabIdx
                                navigateToTopTab(AppRoutes.TOOLS)
                            },
                            onOpenAiTutor = { viewModel.openGeneralAiTutor() },
                            onOpenUniversalSearch = { showSearchDialog = true },
                            onCreateCustomDoor = { tAr, tEn, dAr, subj ->
                                viewModel.createCustomDoor(tAr, tEn, dAr, subj)
                            },
                            onDeleteCustomDoor = { doorId -> viewModel.deleteCustomDoor(doorId) }
                        )
                    }

                    composable(AppRoutes.QBANK) {
                        QBankScreen(
                            isArabic = isArabic,
                            selectedTrackCode = prefs.selectedTrack,
                            questions = questions,
                            customDoors = customDoors,
                            fsrsCards = activeFsrsCards,
                            examAttempts = examAttempts,
                            initialSubject = qbankFilterSubject,
                            initialCustomDoorId = qbankFilterDoorId,
                            initialQuestionId = qbankJumpQuestionId,
                            onRecordPracticeAnswer = { qId, ok -> viewModel.recordPracticeAnswer(qId, ok) },
                            onToggleBookmark = { qId -> viewModel.toggleBookmark(qId) },
                            onAskAiTutor = { q -> viewModel.openAiTutorForQuestion(q) },
                            onReportError = { qId, details -> viewModel.submitErrorReport(qId, "SCIENTIFIC_ERROR", details) },
                            onSaveExamAttempt = { track, score, total, dur, answers, note ->
                                viewModel.saveExamAttempt(track, score, total, dur, answers, note)
                            },
                            onCreateUserQuestion = { subj, doorId, stem, opts, idx, rat, cite, hint ->
                                viewModel.createUserQuestion(subj, doorId, stem, opts, idx, rat, cite, hint)
                            },
                            onImportBackupFiles = { uris -> viewModel.importBackupFiles(uris) },
                            onExportBackup = { uri, gz -> viewModel.exportBackup(uri, gz) }
                        )
                    }

                    composable(AppRoutes.CALC) {
                        CalculationsLabScreen(
                            isArabic = isArabic,
                            calcAccuracies = calcAccuracies,
                            onRecordCalcAttempt = { topicId, ok -> viewModel.recordCalcAttempt(topicId, ok) }
                        )
                    }

                    composable(AppRoutes.FSRS) {
                        FsrsReviewScreen(
                            isArabic = isArabic,
                            targetExamDateEpoch = prefs.targetExamDateEpoch,
                            questions = questions,
                            fsrsCards = activeFsrsCards,
                            onSetTargetExamDate = { viewModel.setTargetExamDate(it) },
                            onRateCard = { qId, rating -> viewModel.rateFsrsCard(qId, rating) },
                            onAskAiTutor = { q -> viewModel.openAiTutorForQuestion(q) }
                        )
                    }

                    composable(AppRoutes.TOOLS) {
                        ClinicalToolsScreen(
                            isArabic = isArabic,
                            initialTab = clinicalInitialTab,
                            expiryStock = expiryStock,
                            references = references,
                            onAddExpiryBatch = { name, batch, qty, exp, notes ->
                                viewModel.addExpiryBatch(name, batch, qty, exp, notes)
                            },
                            onDeleteExpiryBatch = { id -> viewModel.deleteExpiryBatch(id) },
                            onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        SettingsMonetizationScreen(
                            prefs = prefs,
                            userDisplayName = viewModel.userDisplayName,
                            userEmail = viewModel.userEmail,
                            isAdmin = isAdmin,
                            isOnline = isOnline,
                            onBack = { navController.popBackStack() },
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onToggleDarkTheme = { viewModel.toggleDarkTheme() },
                            onSyncNow = { viewModel.syncNow() },
                            onRedeemVoucher = { code -> viewModel.redeemVoucher(code) },
                            onOpenAdminPanel = { showAdminSheet = true },
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        UniversalSearchDialog(
            isArabic = isArabic,
            results = searchResults,
            onQueryChange = { viewModel.universalSearch(it) },
            onSelectHit = { hit ->
                showSearchDialog = false
                when (hit.type) {
                    SearchHitType.QUESTION -> {
                        qbankFilterSubject = hit.targetSubjectId?.let { AcademicSubject.fromId(it) }
                        qbankFilterDoorId = null
                        qbankJumpQuestionId = hit.targetQuestionId
                        navigateToTopTab(AppRoutes.QBANK)
                    }
                    SearchHitType.CUSTOM_DOOR -> {
                        qbankFilterSubject = hit.targetSubjectId?.let { AcademicSubject.fromId(it) }
                        qbankFilterDoorId = hit.id.removePrefix("door_")
                        qbankJumpQuestionId = null
                        navigateToTopTab(AppRoutes.QBANK)
                    }
                    SearchHitType.CALCULATION -> navigateToTopTab(AppRoutes.CALC)
                    else -> {
                        clinicalInitialTab = when (hit.targetAtlasTab) {
                            0 -> 0
                            1 -> 1
                            2 -> 2
                            3 -> 3
                            4 -> 6
                            5 -> 7
                            else -> 0
                        }
                        navigateToTopTab(AppRoutes.TOOLS)
                    }
                }
            },
            onDismiss = { showSearchDialog = false }
        )
    }

    if (isAiSheetOpen) {
        AiTutorBottomSheet(
            isArabic = isArabic,
            isOnline = isOnline,
            isProActive = prefs.isProActive,
            dailyUsedCount = prefs.dailyAiCount,
            context = aiContext,
            chatMessages = chatMessages,
            uiState = aiState,
            onDismiss = { viewModel.closeAiTutor() },
            onClearChat = { viewModel.clearAiChat() },
            onAsk = { prompt, deep, offline -> viewModel.askAiTutor(prompt, deep, offline) },
            onFlagResponse = { qId, details -> viewModel.submitErrorReport(qId, "AI_FLAG", details) }
        )
    }

    if (showAdminSheet && isAdmin) {
        AdminPanelSheet(
            isArabic = isArabic,
            vouchers = adminVouchers,
            lastGeneratedVouchers = lastGeneratedVouchers,
            errorReports = adminErrorReports,
            packDrafts = packDrafts,
            qbankPacks = qbankPacks,
            validationReport = lastValidationReport,
            auditReport = auditReport,
            diagnostics = diagnostics,
            onDismiss = { showAdminSheet = false },
            onLoadData = { viewModel.loadAdminData() },
            onGenerateVouchers = { count, plan, days, amb ->
                viewModel.generateVoucherBatch(count, plan, days, amb)
            },
            onUpdateReportStatus = { rep, status -> viewModel.updateAdminReportStatus(rep, status) },
            onStageJsonPack = { pId, tAr, tEn, country, track, spec, topic, license, json ->
                viewModel.stageJsonBatchForHumanReview(pId, tAr, tEn, country, track, spec, topic, license, json)
            },
            onImportBackupFiles = { uris -> viewModel.importBackupFiles(uris) },
            onApproveAndPublishDraft = { draftId, notes -> viewModel.approveAndPublishDraft(draftId, notes) },
            onRejectDraft = { draftId, notes -> viewModel.rejectDraft(draftId, notes) },
            onQuarantinePack = { packId, notes -> viewModel.quarantinePack(packId, notes) },
            onSyncCloudPacks = { viewModel.syncCloudQBankPacks(silent = false) },
            onRefreshAudit = { viewModel.refreshAuditAndDiagnostics() }
        )
    }
}
