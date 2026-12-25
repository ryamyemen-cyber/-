package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomDoorEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import com.example.domain.AcademicSubject
import com.example.domain.ContentProvenanceTier
import com.example.domain.FipCluster
import com.example.domain.QuestionItem
import com.example.ui.components.ReportErrorDialog
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.OnCrimsonErrorContainer
import com.example.ui.theme.OnEmeraldGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun QBankScreen(
    isArabic: Boolean,
    selectedTrackCode: String,
    questions: List<QuestionItem>,
    customDoors: List<CustomDoorEntity>,
    fsrsCards: List<FsrsCardEntity>,
    examAttempts: List<ExamAttemptEntity>,
    initialSubject: AcademicSubject? = null,
    initialCustomDoorId: String? = null,
    initialQuestionId: String? = null,
    onRecordPracticeAnswer: (questionId: String, isCorrect: Boolean) -> Unit,
    onToggleBookmark: (questionId: String) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit,
    onReportError: (questionId: String, details: String) -> Unit,
    onSaveExamAttempt: (trackCode: String, score: Int, total: Int, durationSec: Int, answers: Map<String, Boolean>, summaryNote: String) -> Unit,
    onCreateUserQuestion: (AcademicSubject, String, String, List<String>, Int, String, String, String) -> Unit,
    onImportBackupFiles: (List<Uri>) -> Unit,
    onExportBackup: (Uri, Boolean) -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).testTag("qbank_mode_switcher")
        ) {
            SegmentedButton(
                selected = modeIndex == 0,
                onClick = { modeIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) { Text(bi(isArabic, "تدريب فوري وشرح", "Instant Practice")) }
            SegmentedButton(
                selected = modeIndex == 1,
                onClick = { modeIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) { Text(bi(isArabic, "محاكي الاختبار المؤقت", "Timed Simulator")) }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (modeIndex == 0) {
            InstantPracticeSection(
                isArabic = isArabic,
                selectedTrackCode = selectedTrackCode,
                questions = questions,
                customDoors = customDoors,
                fsrsCards = fsrsCards,
                initialSubject = initialSubject,
                initialCustomDoorId = initialCustomDoorId,
                initialQuestionId = initialQuestionId,
                onRecordAnswer = onRecordPracticeAnswer,
                onToggleBookmark = onToggleBookmark,
                onAskAiTutor = onAskAiTutor,
                onReportError = onReportError,
                onCreateUserQuestion = onCreateUserQuestion,
                onImportBackupFiles = onImportBackupFiles,
                onExportBackup = onExportBackup
            )
        } else {
            ExamSimulatorSection(
                isArabic = isArabic,
                initialTrackCode = selectedTrackCode,
                allQuestions = questions,
                pastAttempts = examAttempts,
                onSaveAttempt = onSaveExamAttempt,
                onAskAiTutor = onAskAiTutor
            )
        }
    }
}

@Composable
private fun InstantPracticeSection(
    isArabic: Boolean,
    selectedTrackCode: String,
    questions: List<QuestionItem>,
    customDoors: List<CustomDoorEntity>,
    fsrsCards: List<FsrsCardEntity>,
    initialSubject: AcademicSubject?,
    initialCustomDoorId: String?,
    initialQuestionId: String?,
    onRecordAnswer: (String, Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit,
    onReportError: (String, String) -> Unit,
    onCreateUserQuestion: (AcademicSubject, String, String, List<String>, Int, String, String, String) -> Unit,
    onImportBackupFiles: (List<Uri>) -> Unit,
    onExportBackup: (Uri, Boolean) -> Unit
) {
    val cardMap = remember(fsrsCards) { fsrsCards.associateBy { it.questionId } }
    var filterSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var filterDoorId by remember(initialCustomDoorId) { mutableStateOf(initialCustomDoorId) }
    var filterCluster by remember { mutableStateOf<FipCluster?>(null) }
    var filterDifficulty by remember { mutableStateOf<String?>(null) }
    var filterUnseenOnly by remember { mutableStateOf(false) }
    var filterTrackOnly by remember { mutableStateOf(false) }

    val filteredQuestions = remember(questions, cardMap, filterSubject, filterDoorId, filterCluster, filterDifficulty, filterUnseenOnly, filterTrackOnly, selectedTrackCode) {
        questions.filter { q ->
            (filterSubject == null || q.subject == filterSubject) &&
                (filterDoorId.isNullOrBlank() || q.customDoorId == filterDoorId) &&
                (filterCluster == null || q.fipCluster == filterCluster) &&
                (filterDifficulty == null || q.difficulty.equals(filterDifficulty, ignoreCase = true)) &&
                (!filterUnseenOnly || (cardMap[q.id]?.totalAttempts ?: 0) == 0) &&
                (!filterTrackOnly || q.examTracks.contains(selectedTrackCode))
        }
    }

    var currentIndex by remember(filteredQuestions) { mutableIntStateOf(0) }
    LaunchedEffect(initialQuestionId, filteredQuestions) {
        if (!initialQuestionId.isNullOrBlank()) {
            val foundIdx = filteredQuestions.indexOfFirst { it.id == initialQuestionId }
            if (foundIdx >= 0) currentIndex = foundIdx
        }
    }

    var selectedOption by remember(currentIndex, filteredQuestions) { mutableStateOf<String?>(null) }
    var showHint by remember(currentIndex, filteredQuestions) { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onImportBackupFiles(uris)
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportBackup(uri, false)
    }
    val exportGzipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gzip")) { uri ->
        if (uri != null) onExportBackup(uri, true)
    }

    val currentQuestion = filteredQuestions.getOrNull(currentIndex)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Extensible Actions Toolbar: +Add Question, SAF Multi-File Import, JSON/GZIP Export
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedButton(onClick = { showAddQuestionDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("qbank_add_question_button")) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "إضافة سؤال", "Add Q"))
                        }
                    }
                    item {
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "application/gzip", "application/octet-stream", "*/*")) }, modifier = Modifier.heightIn(min = 48.dp).testTag("qbank_saf_import_button")) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "استيراد ملفات", "Import Files"))
                        }
                    }
                    item {
                        OutlinedButton(onClick = { exportJsonLauncher.launch("AlAdham_Backup.json") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "تصدير JSON", "Export JSON"))
                        }
                    }
                    item {
                        OutlinedButton(onClick = { exportGzipLauncher.launch("AlAdham_Backup.json.gz") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "تصدير مضغوط .gz", "Export .gz"))
                        }
                    }
                }
            }

            // Quick toggles
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { FilterChip(selected = filterTrackOnly, onClick = { filterTrackOnly = !filterTrackOnly }, label = { Text(bi(isArabic, "مساري فقط", "My Track")) }, modifier = Modifier.testTag("filter_track_chip")) }
                    item { FilterChip(selected = filterUnseenOnly, onClick = { filterUnseenOnly = !filterUnseenOnly }, label = { Text(bi(isArabic, "غير محلول", "Unseen")) }, modifier = Modifier.testTag("filter_unseen_chip")) }
                    items(listOf("easy", "medium", "hard")) { diff ->
                        val label = when (diff) { "easy" -> bi(isArabic, "سهل", "Easy"); "medium" -> bi(isArabic, "متوسط", "Medium"); else -> bi(isArabic, "صعب", "Hard") }
                        FilterChip(selected = filterDifficulty == diff, onClick = { filterDifficulty = if (filterDifficulty == diff) null else diff }, label = { Text(label) })
                    }
                }
            }

            // All 16 Academic Subjects + Custom Doors
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(selected = filterSubject == null && filterDoorId.isNullOrBlank(), onClick = { filterSubject = null; filterDoorId = null }, label = { Text(bi(isArabic, "كل الأبواب (${questions.size})", "All (${questions.size})")) })
                    }
                    items(AcademicSubject.entries) { subj ->
                        FilterChip(selected = filterSubject == subj && filterDoorId.isNullOrBlank(), onClick = { filterDoorId = null; filterSubject = if (filterSubject == subj) null else subj }, label = { Text(bi(isArabic, subj.shortAr, subj.labelEn)) })
                    }
                    items(customDoors, key = { it.doorId }) { door ->
                        FilterChip(selected = filterDoorId == door.doorId, onClick = { filterSubject = null; filterDoorId = if (filterDoorId == door.doorId) null else door.doorId }, label = { Text(bi(isArabic, door.titleAr, door.titleEn)) })
                    }
                }
            }

            if (currentQuestion == null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(bi(isArabic, "لا توجد أسئلة مطابقة للتصفية الحالية.", "No questions match selected filters."), style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { filterSubject = null; filterDoorId = null; filterCluster = null; filterDifficulty = null; filterUnseenOnly = false; filterTrackOnly = false }) {
                                Text(bi(isArabic, "إعادة ضبط الفلاتر", "Reset Filters"))
                            }
                        }
                    }
                }
            } else {
                val isBookmarked = cardMap[currentQuestion.id]?.isBookmarked == true

                // Question Stem Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().testTag("practice_question_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = "${currentIndex + 1}/${filteredQuestions.size} · ${currentQuestion.displayNumber.ifBlank { currentQuestion.id }}",
                                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(currentQuestion.difficulty.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    IconButton(onClick = { onToggleBookmark(currentQuestion.id) }, modifier = Modifier.testTag("bookmark_question_button")) {
                                        Icon(if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = bi(isArabic, "حفظ", "Bookmark"), tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            if (currentQuestion.updatedScientificBadge.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(8.dp), color = WarningAmberContainer) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.NewReleases, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Text(currentQuestion.updatedScientificBadge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            val (provLabel, provBg, provFg) = when (currentQuestion.provenanceTier) {
                                ContentProvenanceTier.HUMAN_VERIFIED -> Triple(
                                    bi(isArabic, "✓ مدقق بشرياً", "✓ Peer Reviewed"),
                                    EmeraldGreenContainer,
                                    OnEmeraldGreenContainer
                                )
                                ContentProvenanceTier.LEGACY_UNAUDITED_IMPORT -> Triple(
                                    bi(isArabic, "⚠ أرشيف مستورد — قيد التدقيق", "⚠ Legacy Archive · Audit Pending"),
                                    WarningAmberContainer,
                                    MaterialTheme.colorScheme.onSurface
                                )
                                ContentProvenanceTier.USER_AUTHORED -> Triple(
                                    bi(isArabic, "✎ إضافة شخصية", "✎ Personal"),
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                else -> Triple(
                                    bi(isArabic, "★ نواة منتقاة", "★ Curated Core"),
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = provBg,
                                modifier = Modifier.testTag("question_provenance_badge")
                            ) {
                                Text(
                                    text = provLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = provFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Text("${bi(isArabic, currentQuestion.subject.labelAr, currentQuestion.subject.labelEn)} · ${currentQuestion.source.ifBlank { "FIP ${currentQuestion.fipDomain}" }}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)

                            Text(currentQuestion.stemEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (isArabic && currentQuestion.stemArSummary.isNotBlank() && currentQuestion.stemArSummary != currentQuestion.stemEn) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                                    Text(currentQuestion.stemArSummary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                                }
                            }

                            if (currentQuestion.hintAr.isNotBlank()) {
                                TextButton(onClick = { showHint = !showHint }, modifier = Modifier.testTag("toggle_hint_button")) {
                                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (showHint) bi(isArabic, "إخفاء التلميح", "Hide Hint") else bi(isArabic, "إظهار تلميح سريري", "Show Clinical Hint"))
                                }
                                if (showHint) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = WarningAmberContainer.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                                        Text(currentQuestion.hintAr, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // 2..N Bilingual Options (A..J)
                item {
                    val options = currentQuestion.resolvedOptions()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { opt ->
                            val key = opt.key
                            val displayText = if (isArabic && opt.ar.isNotBlank() && opt.ar != opt.en) {
                                "${opt.en}\n${opt.ar}"
                            } else {
                                opt.en.ifBlank { opt.ar }
                            }
                            val isLocked = selectedOption != null
                            val isSelected = selectedOption.equals(key, ignoreCase = true)
                            val isCorrectKey = currentQuestion.correctKey.equals(key, ignoreCase = true)
                            val bgColor = when {
                                !isLocked -> MaterialTheme.colorScheme.surface
                                isCorrectKey -> EmeraldGreenContainer
                                isSelected && !isCorrectKey -> CrimsonErrorContainer
                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            }
                            val borderColor = when {
                                !isLocked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                isCorrectKey -> EmeraldGreen
                                isSelected && !isCorrectKey -> CrimsonError
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            }
                            val textColor = when {
                                isLocked && isCorrectKey -> OnEmeraldGreenContainer
                                isLocked && isSelected && !isCorrectKey -> OnCrimsonErrorContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                                    .clickable(enabled = !isLocked) { selectedOption = key; onRecordAnswer(currentQuestion.id, isCorrectKey) }
                                    .testTag("mcq_option_$key"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(if (isLocked && (isCorrectKey || isSelected)) 2.dp else 1.dp, borderColor)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = if (isLocked && isCorrectKey) EmeraldGreen else if (isLocked && isSelected) CrimsonError else MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(key, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isLocked && (isCorrectKey || isSelected)) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                    Text(displayText, style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.weight(1f))
                                    if (isLocked && isCorrectKey) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen)
                                    else if (isLocked && isSelected) Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonError)
                                }
                            }
                        }
                    }
                }

                // Rationale + Typo Alert + Drug Detail Cards
                if (selectedOption != null) {
                    item {
                        val isCorrect = selectedOption.equals(currentQuestion.correctKey, ignoreCase = true)
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("rationale_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, if (isCorrect) EmeraldGreen else CrimsonError)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isCorrect) bi(isArabic, "✓ إجابة صحيحة — الشرح العلمي المفصّل", "✓ Correct Answer — Verified Rationale") else bi(isArabic, "✗ إجابة خاطئة (أُضيف لبنك الأخطاء وFSRS-6)", "✗ Incorrect (Added to Mistake Bank & FSRS-6)"),
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    color = if (isCorrect) EmeraldGreen else CrimsonError
                                )
                                Text(if (isArabic) currentQuestion.rationaleCorrectAr else currentQuestion.rationaleCorrectEn, style = MaterialTheme.typography.bodyMedium)
                                if (currentQuestion.typoAlert.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = WarningAmberContainer, modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                            Text("${bi(isArabic, "تنبيه تصحيح علمي:", "Scientific Correction:")} ${currentQuestion.typoAlert}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                QuestionDetailCardsSection(isArabic = isArabic, cards = currentQuestion.cards)
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text("${bi(isArabic, "المرجع:", "Ref:")} ${currentQuestion.referenceCitation}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAskAiTutor(currentQuestion) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("practice_ask_ai_button")) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(bi(isArabic, "اسأل المساعد", "Ask Tutor"))
                                    }
                                    OutlinedButton(onClick = { showReportDialog = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("practice_report_error_button")) {
                                        Icon(Icons.Default.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(bi(isArabic, "بلاغ علمي", "Report"))
                                    }
                                }
                            }
                        }
                    }
                }

                // Prev / Next
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OutlinedButton(onClick = { if (currentIndex > 0) currentIndex-- }, enabled = currentIndex > 0, modifier = Modifier.heightIn(min = 48.dp).testTag("practice_prev_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "السابق", "Previous"))
                        }
                        Button(onClick = { if (currentIndex < filteredQuestions.lastIndex) currentIndex++ }, enabled = currentIndex < filteredQuestions.lastIndex, modifier = Modifier.heightIn(min = 48.dp).testTag("practice_next_button")) {
                            Text(bi(isArabic, "السؤال التالي", "Next Question"))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog && currentQuestion != null) {
        ReportErrorDialog(isArabic = isArabic, questionId = currentQuestion.id, reportType = "SCIENTIFIC_ERROR", onDismiss = { showReportDialog = false }, onSubmit = { onReportError(currentQuestion.id, it) })
    }
    if (showAddQuestionDialog) {
        AddUserQuestionDialog(
            isArabic = isArabic,
            initialSubject = filterSubject ?: AcademicSubject.PHARMACOLOGY,
            customDoors = customDoors,
            onDismiss = { showAddQuestionDialog = false },
            onCreate = { subj, doorId, stem, opts, cIdx, rat, cit, hint ->
                onCreateUserQuestion(subj, doorId, stem, opts, cIdx, rat, cit, hint)
                showAddQuestionDialog = false
            }
        )
    }
}
