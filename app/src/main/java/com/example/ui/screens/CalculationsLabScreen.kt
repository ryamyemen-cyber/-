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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CalcAccuracyEntity
import com.example.domain.CalcTopic
import com.example.domain.CalculationsEngine
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CalculationsLabScreen(
    isArabic: Boolean,
    calcAccuracies: List<CalcAccuracyEntity>,
    onRecordCalcAttempt: (topicId: String, isCorrect: Boolean) -> Unit
) {
    val accuracyMap = remember(calcAccuracies) { calcAccuracies.associateBy { it.topicId } }
    var selectedTopic by remember { mutableStateOf(CalcTopic.PEDIATRIC_DOSING) }
    var problem by remember(selectedTopic) { mutableStateOf(CalculationsEngine.generate(selectedTopic)) }
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Free-Entry (±1%), 1 = 4-Option MCQ
    var numericInput by remember(problem) { mutableStateOf("") }
    var selectedMcqValue by remember(problem) { mutableStateOf<Double?>(null) }
    var evaluatedResult by remember(problem) { mutableStateOf<Boolean?>(null) }
    var showWalkthrough by remember(problem) { mutableStateOf(false) }

    val weakestTopic = remember(accuracyMap) {
        CalcTopic.entries.minByOrNull { topic ->
            val stat = accuracyMap[topic.id]
            if (stat == null || stat.attempts == 0) 0.5 else stat.correctCount.toDouble() / stat.attempts
        } ?: CalcTopic.PEDIATRIC_DOSING
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Banner + Weakest Topic 1-Tap Action
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = bi(
                                    isArabic,
                                    "مختبر الحسابات الصيدلانية (100% أوفلاين · 0 أخطاء ذكاء اصطناعي)",
                                    "Deterministic Pharmaceutical Calculations Lab (100% Offline)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                selectedTopic = weakestTopic
                                problem = CalculationsEngine.generate(weakestTopic)
                            },
                            modifier = Modifier.testTag("practice_weakest_calc_button")
                        ) {
                            Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                bi(
                                    isArabic,
                                    "درّبني على أضعف موضوع: ${weakestTopic.titleAr}",
                                    "Practice Weakest Topic: ${weakestTopic.titleEn}"
                                )
                            )
                        }
                    }
                }
            }

            // All 10 Calculation Topics Selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CalcTopic.entries, key = { it.id }) { topic ->
                        val stat = accuracyMap[topic.id]
                        val pctStr = if (stat != null && stat.attempts > 0) {
                            " (${(stat.correctCount * 100) / stat.attempts}%)"
                        } else ""
                        FilterChip(
                            selected = topic == selectedTopic,
                            onClick = { selectedTopic = topic },
                            label = { Text("${bi(isArabic, topic.titleAr, topic.titleEn)}$pctStr") },
                            modifier = Modifier.testTag("calc_topic_${topic.id}")
                        )
                    }
                }
            }

            // Mode Toggle: Free-Entry (±1% Tolerance) vs 4-Option MCQ Mode
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_mode_toggle")
                ) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text(bi(isArabic, "إدخال رقمي حر (GPhC/NAPLEX)", "Free-Entry (±1%)"))
                    }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text(bi(isArabic, "اختيار من متعدد (4 خيارات)", "4-Option MCQ"))
                    }
                }
            }

            // Active Randomized Problem Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_problem_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = selectedTopic.formulaTag,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { problem = CalculationsEngine.generate(selectedTopic) },
                                modifier = Modifier.testTag("new_calc_problem_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(bi(isArabic, "مسألة جديدة", "New Problem"))
                            }
                        }

                        Text(
                            text = if (isArabic) problem.promptAr else problem.promptEn,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        if (isArabic) {
                            Text(
                                text = problem.promptEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (modeIndex == 0) {
                            // Numerical Free-Entry Mode (±1% tolerance)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = numericInput,
                                    onValueChange = { numericInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calc_numeric_input"),
                                    label = { Text("${bi(isArabic, "إجابتك بـ", "Answer in")} (${problem.unit})") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    enabled = evaluatedResult == null
                                )
                                Button(
                                    onClick = {
                                        val parsed = numericInput.trim().replace(",", ".").toDoubleOrNull()
                                        if (parsed != null) {
                                            val ok = problem.isCorrectNumeric(parsed)
                                            evaluatedResult = ok
                                            showWalkthrough = true
                                            onRecordCalcAttempt(selectedTopic.id, ok)
                                        }
                                    },
                                    enabled = evaluatedResult == null && numericInput.trim().replace(",", ".").toDoubleOrNull() != null,
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("calc_check_button")
                                ) {
                                    Text(bi(isArabic, "تحقق", "Check"))
                                }
                            }
                        } else {
                            // 4-Option MCQ Mode with realistic distractors
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                problem.mcqOptions.forEachIndexed { idx, optVal ->
                                    val locked = evaluatedResult != null
                                    val isCorrectOpt = problem.isCorrectNumeric(optVal)
                                    val isSelected = selectedMcqValue == optVal
                                    val bg = when {
                                        !locked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        isCorrectOpt -> EmeraldGreenContainer
                                        isSelected && !isCorrectOpt -> CrimsonErrorContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .clickable(enabled = !locked) {
                                                selectedMcqValue = optVal
                                                evaluatedResult = isCorrectOpt
                                                showWalkthrough = true
                                                onRecordCalcAttempt(selectedTopic.id, isCorrectOpt)
                                            }
                                            .testTag("calc_mcq_opt_$idx"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = bg),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                locked && isCorrectOpt -> EmeraldGreen
                                                locked && isSelected && !isCorrectOpt -> CrimsonError
                                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$optVal ${problem.unit}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (locked && isCorrectOpt) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen)
                                            } else if (locked && isSelected && !isCorrectOpt) {
                                                Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonError)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Result Feedback
                        if (evaluatedResult != null) {
                            val ok = evaluatedResult == true
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (ok) EmeraldGreenContainer else CrimsonErrorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (ok) {
                                        bi(
                                            isArabic,
                                            "✓ إجابة دقيقة! الناتج الدقيق: ${problem.exactAnswer} ${problem.unit} (سماحية التقريب ±1%)",
                                            "✓ Correct! Exact value: ${problem.exactAnswer} ${problem.unit} (±1% tolerance)"
                                        )
                                    } else {
                                        bi(
                                            isArabic,
                                            "✗ غير دقيق. الناتج الصحيح هو: ${problem.exactAnswer} ${problem.unit}",
                                            "✗ Incorrect. Exact answer is: ${problem.exactAnswer} ${problem.unit}"
                                        )
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ok) EmeraldGreen else CrimsonError,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Collapsible Step-by-Step Formula Walkthrough
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showWalkthrough = !showWalkthrough }
                                .padding(vertical = 4.dp)
                                .testTag("calc_walkthrough_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bi(isArabic, "خطوات الحل والقانون (Step-by-Step)", "Step-by-Step Formula Walkthrough"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showWalkthrough) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (showWalkthrough) {
                            val steps = if (isArabic) problem.walkthroughAr else problem.walkthroughEn
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    steps.forEach { step ->
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = JetBrainsMonoFontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accuracy Breakdown Per Topic
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = bi(isArabic, "دقتك في المواضيع (${CalcTopic.entries.size}):", "Accuracy Across All ${CalcTopic.entries.size} Topics:"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        CalcTopic.entries.forEach { topic ->
                            val stat = accuracyMap[topic.id]
                            val attempts = stat?.attempts ?: 0
                            val correct = stat?.correctCount ?: 0
                            val ratio = if (attempts > 0) correct.toFloat() / attempts else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(bi(isArabic, topic.titleAr, topic.titleEn), style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        if (attempts > 0) "$correct/$attempts (${(ratio * 100).toInt()}%)" else "-",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            item {
                EducationalDisclaimerBanner(isArabic = isArabic)
            }
        }
    }
}
