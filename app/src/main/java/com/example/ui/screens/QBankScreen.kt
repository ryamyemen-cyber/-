package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FsrsCardEntity
import com.example.domain.AcademicSubject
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

@Composable
fun QBankScreen(
    isArabic: Boolean,
    selectedTrackCode: String,
    questions: List<QuestionItem>,
    fsrsCards: List<FsrsCardEntity>,
    examAttempts: List<ExamAttemptEntity>,
    onRecordPracticeAnswer: (questionId: String, isCorrect: Boolean) -> Unit,
    onToggleBookmark: (questionId: String) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit,
    onReportError: (questionId: String, details: String) -> Unit,
    onSaveExamAttempt: (trackCode: String, score: Int, total: Int, durationSec: Int, answers: Map<String, Boolean>, summaryNote: String) -> Unit
) {
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Instant Practice, 1 = Timed Exam Simulator

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .testTag("qbank_mode_switcher")
        ) {
            SegmentedButton(
                selected = modeIndex == 0,
                onClick = { modeIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text(bi(isArabic, "تدريب فوري وشرح", "Instant Practice"))
            }
            SegmentedButton(
                selected = modeIndex == 1,
                onClick = { modeIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text(bi(isArabic, "محاكي الاختبار المؤقت", "Timed Simulator"))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (modeIndex == 0) {
            InstantPracticeSection(
                isArabic = isArabic,
                selectedTrackCode = selectedTrackCode,
                questions = questions,
                fsrsCards = fsrsCards,
                onRecordAnswer = onRecordPracticeAnswer,
                onToggleBookmark = onToggleBookmark,
                onAskAiTutor = onAskAiTutor,
                onReportError = onReportError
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
    fsrsCards: List<FsrsCardEntity>,
    onRecordAnswer: (String, Boolean) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit,
    onReportError: (String, String) -> Unit
) {
    val cardMap = remember(fsrsCards) { fsrsCards.associateBy { it.questionId } }

    var filterSubject by remember { mutableStateOf<AcademicSubject?>(null) }
    var filterCluster by remember { mutableStateOf<FipCluster?>(null) }
    var filterDifficulty by remember { mutableStateOf<String?>(null) }
    var filterUnseenOnly by remember { mutableStateOf(false) }
    var filterTrackOnly by remember { mutableStateOf(false) }

    val filteredQuestions = remember(
        questions,
        cardMap,
        filterSubject,
        filterCluster,
        filterDifficulty,
        filterUnseenOnly,
        filterTrackOnly,
        selectedTrackCode
    ) {
        questions.filter { q ->
            (filterSubject == null || q.subject == filterSubject) &&
                (filterCluster == null || q.fipCluster == filterCluster) &&
                (filterDifficulty == null || q.difficulty.equals(filterDifficulty, ignoreCase = true)) &&
                (!filterUnseenOnly || (cardMap[q.id]?.totalAttempts ?: 0) == 0) &&
                (!filterTrackOnly || q.examTracks.contains(selectedTrackCode))
        }
    }

    var currentIndex by remember(filteredQuestions) { mutableIntStateOf(0) }
    var selectedOption by remember(currentIndex, filteredQuestions) { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    val currentQuestion = filteredQuestions.getOrNull(currentIndex)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filters Row 1: Quick toggles (Track, Unseen, Difficulty)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filterTrackOnly,
                            onClick = { filterTrackOnly = !filterTrackOnly },
                            label = { Text(bi(isArabic, "مساري فقط", "My Track")) },
                            modifier = Modifier.testTag("filter_track_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterUnseenOnly,
                            onClick = { filterUnseenOnly = !filterUnseenOnly },
                            label = { Text(bi(isArabic, "غير محلول", "Unseen")) },
                            modifier = Modifier.testTag("filter_unseen_chip")
                        )
                    }
                    items(listOf("easy", "medium", "hard")) { diff ->
                        val label = when (diff) {
                            "easy" -> bi(isArabic, "سهل", "Easy")
                            "medium" -> bi(isArabic, "متوسط", "Medium")
                            else -> bi(isArabic, "صعب", "Hard")
                        }
                        FilterChip(
                            selected = filterDifficulty == diff,
                            onClick = { filterDifficulty = if (filterDifficulty == diff) null else diff },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Filters Row 2: 9 Academic Subjects
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = filterSubject == null,
                            onClick = { filterSubject = null },
                            label = { Text(bi(isArabic, "كل المواد (9)", "All Subjects")) }
                        )
                    }
                    items(AcademicSubject.entries) { subj ->
                        FilterChip(
                            selected = filterSubject == subj,
                            onClick = { filterSubject = if (filterSubject == subj) null else subj },
                            label = { Text(bi(isArabic, subj.labelAr, subj.labelEn)) }
                        )
                    }
                }
            }

            // Filters Row 3: 4 FIP GbCF v2 Clusters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FipCluster.entries) { cluster ->
                        FilterChip(
                            selected = filterCluster == cluster,
                            onClick = { filterCluster = if (filterCluster == cluster) null else cluster },
                            label = { Text(bi(isArabic, cluster.labelAr, cluster.labelEn)) }
                        )
                    }
                }
            }

            if (currentQuestion == null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = bi(isArabic, "لا توجد أسئلة مطابقة للتصفية الحالية.", "No questions match the selected filters."),
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedButton(onClick = {
                                filterSubject = null
                                filterCluster = null
                                filterDifficulty = null
                                filterUnseenOnly = false
                                filterTrackOnly = false
                            }) {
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_question_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${currentIndex + 1}/${filteredQuestions.size} · ${currentQuestion.id}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = currentQuestion.difficulty.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = { onToggleBookmark(currentQuestion.id) },
                                        modifier = Modifier.testTag("bookmark_question_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = bi(isArabic, "حفظ السؤال", "Bookmark question"),
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${bi(isArabic, currentQuestion.subject.labelAr, currentQuestion.subject.labelEn)} · FIP ${currentQuestion.fipDomain}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )

                            // Clinical Stem (English primary + Arabic summary when Arabic active)
                            Text(
                                text = currentQuestion.stemEn,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            if (isArabic && currentQuestion.stemArSummary.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = currentQuestion.stemArSummary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4 MCQ Options
                item {
                    val options = listOf(
                        "A" to currentQuestion.optionA,
                        "B" to currentQuestion.optionB,
                        "C" to currentQuestion.optionC,
                        "D" to currentQuestion.optionD
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { (key, text) ->
                            val isLocked = selectedOption != null
                            val isSelected = selectedOption == key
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clickable(enabled = !isLocked) {
                                        selectedOption = key
                                        onRecordAnswer(currentQuestion.id, isCorrectKey)
                                    }
                                    .testTag("mcq_option_$key"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = bgColor),
                                border = BorderStroke(if (isLocked && (isCorrectKey || isSelected)) 2.dp else 1.dp, borderColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isLocked && isCorrectKey) EmeraldGreen else if (isLocked && isSelected) CrimsonError else MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLocked && (isCorrectKey || isSelected)) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isLocked && isCorrectKey) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen)
                                    } else if (isLocked && isSelected && !isCorrectKey) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bilingual Structured Rationale + Distractor Deconstruction (shown after answer lock)
                if (selectedOption != null) {
                    item {
                        val isCorrect = selectedOption.equals(currentQuestion.correctKey, ignoreCase = true)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rationale_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, if (isCorrect) EmeraldGreen else CrimsonError)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isCorrect) {
                                        bi(isArabic, "✓ إجابة صحيحة — الشرح العلمي المفصّل", "✓ Correct Answer — Verified Clinical Rationale")
                                    } else {
                                        bi(isArabic, "✗ إجابة خاطئة (أُضيف تلقائياً لبنك الأخطاء وFSRS-6)", "✗ Incorrect (Auto-added to Mistake Bank & FSRS-6)")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCorrect) EmeraldGreen else CrimsonError
                                )

                                // Primary rationale in selected language + secondary language
                                Text(
                                    text = if (isArabic) currentQuestion.rationaleCorrectAr else currentQuestion.rationaleCorrectEn,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (isArabic) currentQuestion.rationaleCorrectEn else currentQuestion.rationaleCorrectAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Distractor Deconstruction for all 3 wrong options
                                if (currentQuestion.distractorRationales.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = bi(isArabic, "لماذا الخيارات الأخرى خاطئة؟", "Distractor Deconstruction:"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    currentQuestion.distractorRationales.forEach { (optKey, biText) ->
                                        if (!optKey.equals(currentQuestion.correctKey, ignoreCase = true)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "$optKey:",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CrimsonError
                                                )
                                                Text(
                                                    text = bi(isArabic, biText.ar.ifBlank { biText.en }, biText.en.ifBlank { biText.ar }),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    }
                                }

                                // Evidence Quote & Citation Badge
                                HorizontalDivider()
                                if (currentQuestion.evidenceQuote.isNotBlank()) {
                                    Text(
                                        text = "“${currentQuestion.evidenceQuote}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${bi(isArabic, "المرجع:", "Ref:")} ${currentQuestion.referenceCitation}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                // Ask AI Tutor + Report Scientific Error buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onAskAiTutor(currentQuestion) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("practice_ask_ai_button")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(bi(isArabic, "اسأل الرفيق الذكي", "Ask AI Tutor"))
                                    }
                                    OutlinedButton(
                                        onClick = { showReportDialog = true },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("practice_report_error_button")
                                    ) {
                                        Icon(Icons.Default.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(bi(isArabic, "بلاغ علمي", "Report"))
                                    }
                                }
                            }
                        }
                    }
                }

                // Prev / Next Question Navigation
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { if (currentIndex > 0) currentIndex-- },
                            enabled = currentIndex > 0,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("practice_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(bi(isArabic, "السابق", "Previous"))
                        }
                        Button(
                            onClick = { if (currentIndex < filteredQuestions.lastIndex) currentIndex++ },
                            enabled = currentIndex < filteredQuestions.lastIndex,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("practice_next_button")
                        ) {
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
        ReportErrorDialog(
            isArabic = isArabic,
            questionId = currentQuestion.id,
            reportType = "SCIENTIFIC_ERROR",
            onDismiss = { showReportDialog = false },
            onSubmit = { details -> onReportError(currentQuestion.id, details) }
        )
    }
}
