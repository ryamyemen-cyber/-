package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamAttemptEntity
import com.example.domain.ExamTracks
import com.example.domain.QuestionItem
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlinx.coroutines.delay

private enum class SimPhase { SETUP, RUNNING, DIAGNOSTIC }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamSimulatorSection(
    isArabic: Boolean,
    initialTrackCode: String,
    allQuestions: List<QuestionItem>,
    pastAttempts: List<ExamAttemptEntity>,
    onSaveAttempt: (trackCode: String, score: Int, total: Int, durationSec: Int, answers: Map<String, Boolean>, summaryNote: String) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit
) {
    var phase by remember { mutableStateOf(SimPhase.SETUP) }
    var selectedTrackCode by remember { mutableStateOf(initialTrackCode) }
    val preset = ExamTracks.byCode(selectedTrackCode)

    val maxAvailable = allQuestions.size.coerceAtLeast(1)
    var customCount by remember(selectedTrackCode, maxAvailable) {
        mutableIntStateOf(minOf(preset.defaultQuestions, maxAvailable).coerceAtLeast(1))
    }
    var customMinutes by remember(selectedTrackCode) {
        mutableIntStateOf(
            if (preset.editableConfig) preset.defaultMinutes else minOf(preset.defaultMinutes, maxOf(10, customCount * 2))
        )
    }

    var simQuestions by remember { mutableStateOf<List<QuestionItem>>(emptyList()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, String>() }
    val flaggedIds = remember { mutableStateMapOf<String, Boolean>() }
    val struckOptions = remember { mutableStateMapOf<String, Set<String>>() }
    var reviewMistakesOnly by remember { mutableStateOf(false) }
    var showSpleInfo by remember { mutableStateOf(false) }

    fun finishExam() {
        if (phase != SimPhase.RUNNING) return
        val resultsMap = simQuestions.associate { q ->
            q.id to (selectedAnswers[q.id]?.equals(q.correctKey, ignoreCase = true) == true)
        }
        val score = resultsMap.values.count { it }
        onSaveAttempt(
            selectedTrackCode,
            score,
            simQuestions.size,
            elapsedSeconds,
            resultsMap,
            "${preset.code}: $score/${simQuestions.size}"
        )
        reviewMistakesOnly = false
        phase = SimPhase.DIAGNOSTIC
    }

    // Countdown Timer
    LaunchedEffect(phase) {
        if (phase == SimPhase.RUNNING) {
            while (remainingSeconds > 0 && phase == SimPhase.RUNNING) {
                delay(1000L)
                remainingSeconds--
                elapsedSeconds++
            }
            if (remainingSeconds <= 0 && phase == SimPhase.RUNNING) {
                finishExam()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (phase) {
            SimPhase.SETUP -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = bi(isArabic, "اختر الاختبار المراد محاكاته (13 مساراً):", "Select Exam Track Preset (13 Tracks):"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ExamTracks.all, key = { it.code }) { t ->
                                FilterChip(
                                    selected = t.code == selectedTrackCode,
                                    onClick = { selectedTrackCode = t.code },
                                    label = { Text(bi(isArabic, t.nameAr, t.nameEn)) },
                                    modifier = Modifier.testTag("sim_track_${t.code.lowercase()}")
                                )
                            }
                        }
                    }

                    // Blueprint & Editable Config Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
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
                                    Text(
                                        text = bi(isArabic, preset.nameAr, preset.nameEn),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (preset.code == "KSA_SPLE") {
                                        IconButton(
                                            onClick = { showSpleInfo = true },
                                            modifier = Modifier.testTag("sple_info_button")
                                        ) {
                                            Icon(Icons.Default.Info, contentDescription = "SPLE 536 Rule", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Text(
                                    text = bi(isArabic, preset.blueprintSummaryAr, preset.blueprintSummaryEn),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (preset.specialNoteEn.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = WarningAmberContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = bi(isArabic, preset.specialNoteAr, preset.specialNoteEn),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                HorizontalDivider()

                                // Quick Mock Presets (10 / 20 / 30 Qs) + Sliders
                                Text(
                                    text = bi(isArabic, "اختبار سريع أو تخصيص العدد والوقت:", "Quick Mock or Customize Questions & Timer:"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(10, 20, minOf(30, maxAvailable)).distinct().forEach { count ->
                                        val safe = count.coerceAtMost(maxAvailable)
                                        FilterChip(
                                            selected = customCount == safe,
                                            onClick = {
                                                customCount = safe
                                                customMinutes = (safe * 1.5).toInt().coerceAtLeast(10)
                                            },
                                            label = { Text(bi(isArabic, "$safe أسئلة", "$safe Qs")) }
                                        )
                                    }
                                }

                                Text(
                                    text = bi(
                                        isArabic,
                                        "عدد الأسئلة في الجلسة: $customCount (المتاح محلياً: $maxAvailable)",
                                        "Session Questions: $customCount (Available offline: $maxAvailable)"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (maxAvailable > 1) {
                                    Slider(
                                        value = customCount.toFloat(),
                                        onValueChange = { customCount = it.toInt().coerceIn(1, maxAvailable) },
                                        valueRange = 1f..maxAvailable.toFloat()
                                    )
                                }

                                Text(
                                    text = bi(isArabic, "الزمن المحدد: $customMinutes دقيقة", "Timer Duration: $customMinutes minutes"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = customMinutes.toFloat(),
                                    onValueChange = { customMinutes = it.toInt().coerceIn(5, 240) },
                                    valueRange = 5f..240f
                                )

                                Button(
                                    onClick = {
                                        val trackMatched = allQuestions.filter { it.examTracks.contains(selectedTrackCode) }
                                        val pool = (trackMatched.shuffled() + allQuestions.filterNot { it in trackMatched }.shuffled())
                                            .take(customCount)
                                        simQuestions = pool
                                        selectedAnswers.clear()
                                        flaggedIds.clear()
                                        struckOptions.clear()
                                        currentIdx = 0
                                        elapsedSeconds = 0
                                        remainingSeconds = customMinutes * 60
                                        phase = SimPhase.RUNNING
                                    },
                                    enabled = allQuestions.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("start_exam_simulator_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "بدء محاكاة الاختبار المؤقت", "Start Timed Exam Simulation"))
                                }
                            }
                        }
                    }

                    // Past Attempts Summary
                    if (pastAttempts.isNotEmpty()) {
                        item {
                            Text(
                                text = bi(isArabic, "آخر محاولات المحاكي:", "Recent Simulator Attempts:"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(pastAttempts.take(5)) { attempt ->
                            val pct = if (attempt.total > 0) (attempt.score * 100) / attempt.total else 0
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        val t = ExamTracks.byCode(attempt.trackCode)
                                        Text(bi(isArabic, t.nameAr, t.nameEn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${attempt.score}/${attempt.total} (${attempt.durationSeconds / 60}m)", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (pct >= 60) EmeraldGreenContainer else CrimsonErrorContainer
                                    ) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pct >= 60) EmeraldGreen else CrimsonError,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SimPhase.RUNNING -> {
                val q = simQuestions.getOrNull(currentIdx)
                val mm = remainingSeconds / 60
                val ss = remainingSeconds % 60
                val timerText = String.format("%02d:%02d", mm, ss)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Exam Top Status Bar (Countdown + Finish)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(
                                        text = timerText,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("sim_countdown_timer")
                                    )
                                }
                                Text(
                                    text = "${selectedAnswers.size}/${simQuestions.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = { finishExam() },
                                    modifier = Modifier.testTag("sim_submit_exam_button")
                                ) {
                                    Text(bi(isArabic, "إنهاء وتسليم", "Submit Exam"))
                                }
                            }
                        }
                    }

                    // Question Navigator Grid
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            simQuestions.forEachIndexed { idx, itemQ ->
                                val answered = selectedAnswers.containsKey(itemQ.id)
                                val flagged = flaggedIds[itemQ.id] == true
                                val isCurrent = idx == currentIdx
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        flagged -> WarningAmberContainer
                                        answered -> EmeraldGreenContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { currentIdx = idx }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (q != null) {
                        val isFlagged = flaggedIds[q.id] == true
                        val struckSet = struckOptions[q.id].orEmpty()

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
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
                                        Text(
                                            text = "${bi(isArabic, "سؤال", "Q")} ${currentIdx + 1}/${simQuestions.size}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        OutlinedButton(
                                            onClick = { flaggedIds[q.id] = !isFlagged },
                                            modifier = Modifier.testTag("sim_flag_button")
                                        ) {
                                            Icon(
                                                Icons.Default.Flag,
                                                contentDescription = null,
                                                tint = if (isFlagged) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isFlagged) bi(isArabic, "مُعلَّم للمراجعة", "Flagged") else bi(isArabic, "تعليم للمراجعة", "Flag"))
                                        }
                                    }
                                    Text(q.stemEn, style = MaterialTheme.typography.bodyLarge)
                                    if (isArabic && q.stemArSummary.isNotBlank()) {
                                        Text(
                                            q.stemArSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val opts = q.resolvedOptions().map { opt ->
                                val label = if (isArabic && opt.ar.isNotBlank() && opt.ar != opt.en) "${opt.en}\n${opt.ar}" else opt.en.ifBlank { opt.ar }
                                opt.key to label
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                opts.forEach { (key, text) ->
                                    val chosen = selectedAnswers[q.id] == key
                                    val isStruck = key in struckSet
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedAnswers[q.id] = key }
                                            .testTag("sim_option_$key"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            if (chosen) 2.dp else 1.dp,
                                            if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "$key)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (isStruck) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val next = if (isStruck) struckSet - key else struckSet + key
                                                    struckOptions[q.id] = next
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.StrikethroughS,
                                                    contentDescription = bi(isArabic, "شطب الخيار", "Strikethrough option"),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(
                                    onClick = { if (currentIdx > 0) currentIdx-- },
                                    enabled = currentIdx > 0,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(bi(isArabic, "السابق", "Previous"))
                                }
                                Button(
                                    onClick = {
                                        if (currentIdx < simQuestions.lastIndex) currentIdx++ else finishExam()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        if (currentIdx < simQuestions.lastIndex) bi(isArabic, "التالي", "Next")
                                        else bi(isArabic, "تسليم الاختبار", "Finish Exam")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SimPhase.DIAGNOSTIC -> {
                val correctTotal = simQuestions.count { q -> selectedAnswers[q.id]?.equals(q.correctKey, ignoreCase = true) == true }
                val totalQ = simQuestions.size.coerceAtLeast(1)
                val pct = (correctTotal * 100) / totalQ
                val bySubject = simQuestions.groupBy { it.subject }
                val byCluster = simQuestions.groupBy { it.fipCluster }
                val reviewList = if (reviewMistakesOnly) {
                    simQuestions.filter { q -> selectedAnswers[q.id]?.equals(q.correctKey, ignoreCase = true) != true }
                } else {
                    simQuestions
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sim_diagnostic_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (pct >= preset.passPercent) EmeraldGreenContainer else CrimsonErrorContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = bi(isArabic, "التقرير التشخيصي بعد الاختبار", "Post-Exam Diagnostic Report"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$correctTotal / $totalQ ($pct%)",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pct >= preset.passPercent) EmeraldGreen else CrimsonError
                                )
                                if (preset.code == "KSA_SPLE") {
                                    Text(
                                        text = bi(
                                            isArabic,
                                            "ملاحظة SPLE: هذه نسبة إتقان حقيقية للمجالات الأربعة (درجة النجاح الرسمية 536 على مقياس معياري 200–800).",
                                            "SPLE Note: Authentic % domain mastery reported (official SCFHS pass score is 536 on a 200–800 scaled scale)."
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { reviewMistakesOnly = !reviewMistakesOnly },
                                        modifier = Modifier.testTag("review_mistakes_only_button")
                                    ) {
                                        Text(
                                            if (reviewMistakesOnly) bi(isArabic, "عرض كل الأسئلة", "Show All Questions")
                                            else bi(isArabic, "مراجعة الأخطاء فقط", "Review Mistakes Only")
                                        )
                                    }
                                    OutlinedButton(onClick = { phase = SimPhase.SETUP }) {
                                        Text(bi(isArabic, "اختبار جديد", "New Exam"))
                                    }
                                }
                            }
                        }
                    }

                    // Breakdown by Academic Subject & FIP Cluster
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = bi(isArabic, "الأداء حسب المادة العلمية:", "Performance by Academic Subject:"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                bySubject.forEach { (subj, list) ->
                                    val c = list.count { selectedAnswers[it.id]?.equals(it.correctKey, ignoreCase = true) == true }
                                    val ratio = c.toFloat() / list.size.coerceAtLeast(1)
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(bi(isArabic, subj.labelAr, subj.labelEn), style = MaterialTheme.typography.bodySmall)
                                            Text("$c/${list.size} (${(ratio * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = bi(isArabic, "الأداء حسب مجموعات FIP GbCF v2:", "Performance by FIP GbCF v2 Cluster:"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                byCluster.forEach { (cluster, list) ->
                                    val c = list.count { selectedAnswers[it.id]?.equals(it.correctKey, ignoreCase = true) == true }
                                    val ratio = c.toFloat() / list.size.coerceAtLeast(1)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(bi(isArabic, cluster.labelAr, cluster.labelEn), style = MaterialTheme.typography.bodySmall)
                                        Text("$c/${list.size} (${(ratio * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Item Review
                    items(reviewList, key = { it.id }) { q ->
                        val picked = selectedAnswers[q.id] ?: "-"
                        val ok = picked.equals(q.correctKey, ignoreCase = true)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (ok) EmeraldGreen else CrimsonError)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${q.id} · ${bi(isArabic, "إجابتك: $picked | الصحيح: ${q.correctKey}", "Yours: $picked | Correct: ${q.correctKey}")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ok) EmeraldGreen else CrimsonError
                                    )
                                    if (ok) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                }
                                Text(q.stemEn, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (isArabic) q.rationaleCorrectAr else q.rationaleCorrectEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(onClick = { onAskAiTutor(q) }) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "اشرح بالرفيق الذكي", "Explain with AI Tutor"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpleInfo) {
        AlertDialog(
            onDismissRequest = { showSpleInfo = false },
            title = { Text(bi(isArabic, "قاعدة النجاح الرسمية لاختبار SPLE", "Official SCFHS SPLE Scoring Rule")) },
            text = {
                Text(
                    bi(
                        isArabic,
                        "تعتمد هيئة التخصصات الصحية السعودية درجة نجاح معيارية قدرها 536 على مقياس (200 إلى 800) وليست نسبة مئوية خام. لذلك يعرض لك PharmaPath نسبة الإتقان الحقيقية في المجالات الأربعة (الحيوية 10%، الصيدلانية 35%، الإدارية/القانون 20%، السريرية 35%) بدقة وأمانة علمية.",
                        "SCFHS uses an equated 200–800 scaled score with a passing standard of 536 (NOT a raw percentage). PharmaPath reports your authentic % mastery across the 4 official SPLE domains without fabricating an artificial scaled score."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { showSpleInfo = false }) {
                    Text(bi(isArabic, "فهمت", "Got it"))
                }
            }
        )
    }
}
