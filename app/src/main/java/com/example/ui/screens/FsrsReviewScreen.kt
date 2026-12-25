package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FsrsCardEntity
import com.example.domain.Fsrs6Engine
import com.example.domain.QuestionItem
import com.example.ui.components.bi
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FsrsReviewScreen(
    isArabic: Boolean,
    targetExamDateEpoch: Long,
    questions: List<QuestionItem>,
    fsrsCards: List<FsrsCardEntity>,
    onSetTargetExamDate: (Long) -> Unit,
    onRateCard: (questionId: String, rating: Fsrs6Engine.Rating) -> Unit,
    onAskAiTutor: (QuestionItem) -> Unit
) {
    val now = System.currentTimeMillis()
    val cardMap = remember(fsrsCards) { fsrsCards.associateBy { it.questionId } }
    var filterMistakesOnly by remember { mutableStateOf(false) }

    val queue = remember(questions, cardMap, filterMistakesOnly) {
        val currentNow = System.currentTimeMillis()
        val withCards = questions.mapNotNull { q ->
            val card = cardMap[q.id]
            if (filterMistakesOnly) {
                if (card?.isMistake == true) q to card else null
            } else {
                // Due cards first, then mistakes, then unseen starter cards so review queue is always immediately useful
                if (card == null || card.isMistake || card.dueEpochMs <= currentNow) q to card else null
            }
        }
        withCards.sortedWith(
            compareByDescending<Pair<QuestionItem, FsrsCardEntity?>> { it.second?.isMistake == true }
                .thenBy { it.second?.dueEpochMs ?: Long.MAX_VALUE }
        )
    }

    val activePair = queue.firstOrNull()
    var revealed by remember(activePair?.first?.id) { mutableStateOf(false) }

    val dueCount = fsrsCards.count { (it.dueEpochMs in 1L..now) || it.isMistake }
    val mistakeCount = fsrsCards.count { it.isMistake }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // FSRS-6 Summary & Target Exam Date Selector
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Replay, contentDescription = null, tint = EmeraldGreen)
                                Column {
                                    Text(
                                        text = bi(isArabic, "محرك FSRS-6 وبنك الأخطاء", "FSRS-6 Spaced Repetition & Mistake Bank"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bi(
                                            isArabic,
                                            "مستحق للمراجعة: $dueCount · أخطاء سابقة: $mistakeCount",
                                            "Due today: $dueCount · Mistake Bank: $mistakeCount"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Target Exam Date Selector (adjusts FSRS-6 interval clamping)
                        val targetLabel = if (targetExamDateEpoch > now) {
                            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(targetExamDateEpoch))
                        } else {
                            bi(isArabic, "غير محدد (تلقائي)", "Not set (Default)")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = bi(isArabic, "تاريخ اختبارك المستهدف: $targetLabel", "Target Exam Date: $targetLabel"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val presets = listOf(30, 60, 90, 180)
                            items(presets.size) { idx ->
                                val days = presets[idx]
                                val targetMs = now + days * 86_400_000L
                                FilterChip(
                                    selected = targetExamDateEpoch > now && kotlin.math.abs(targetExamDateEpoch - targetMs) < 3 * 86_400_000L,
                                    onClick = { onSetTargetExamDate(targetMs) },
                                    label = { Text(bi(isArabic, "بعد $days يوم", "+$days days")) },
                                    modifier = Modifier.testTag("fsrs_target_${days}d")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !filterMistakesOnly,
                                onClick = { filterMistakesOnly = false },
                                label = { Text(bi(isArabic, "طابور FSRS الكامل (${queue.size})", "Full FSRS Queue (${queue.size})")) }
                            )
                            FilterChip(
                                selected = filterMistakesOnly,
                                onClick = { filterMistakesOnly = true },
                                label = { Text(bi(isArabic, "بنك الأخطاء فقط ($mistakeCount)", "Mistakes Only ($mistakeCount)")) },
                                modifier = Modifier.testTag("fsrs_mistakes_only_chip")
                            )
                        }
                    }
                }
            }

            if (activePair == null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(44.dp))
                            Text(
                                text = bi(
                                    isArabic,
                                    "ممتاز! أكملت كل البطاقات المستحقة في هذا الطابور.",
                                    "All caught up! No cards due in this queue right now."
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (filterMistakesOnly) {
                                OutlinedButton(onClick = { filterMistakesOnly = false }) {
                                    Text(bi(isArabic, "عرض طابور FSRS الكامل", "View Full FSRS Queue"))
                                }
                            }
                        }
                    }
                }
            } else {
                val (q, entity) = activePair
                val cardState = entity?.let {
                    Fsrs6Engine.CardState(
                        stability = it.stability,
                        difficulty = it.difficulty,
                        reps = it.reps,
                        lapses = it.lapses,
                        state = it.state,
                        lastReviewEpochMs = it.lastReviewEpochMs,
                        dueEpochMs = it.dueEpochMs
                    )
                } ?: Fsrs6Engine.CardState()
                val retrievabilityPct = if (cardState.reps > 0) {
                    (Fsrs6Engine.currentRetrievability(cardState, now) * 100).toInt()
                } else 100
                val targetDateOrNull = targetExamDateEpoch.takeIf { it > now }

                // FSRS-6 Memory Metrics Bar (S, D, R%)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FsrsMetricChip(
                            label = bi(isArabic, "الثبات (S)", "Stability (S)"),
                            value = "${cardState.stability}d",
                            modifier = Modifier.weight(1f)
                        )
                        FsrsMetricChip(
                            label = bi(isArabic, "الصعوبة (D)", "Difficulty (D)"),
                            value = "${cardState.difficulty}/10",
                            modifier = Modifier.weight(1f)
                        )
                        FsrsMetricChip(
                            label = bi(isArabic, "التذكّر (R%)", "Recall (R%)"),
                            value = "$retrievabilityPct%",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Flashcard Stem & Answer Reveal
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fsrs_active_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${q.id} · ${bi(isArabic, q.subject.labelAr, q.subject.labelEn)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(q.stemEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (isArabic && q.stemArSummary.isNotBlank()) {
                                Text(q.stemArSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            if (!revealed) {
                                Button(
                                    onClick = { revealed = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("fsrs_reveal_answer_button")
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "إظهار الإجابة والشرح المرجعي", "Reveal Answer & Verified Rationale"))
                                }
                            } else {
                                HorizontalDivider()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${bi(isArabic, "الإجابة الصحيحة:", "Correct Answer:")} ${q.correctKey}) ${q.optionText(q.correctKey)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Text(
                                    text = if (isArabic) q.rationaleCorrectAr else q.rationaleCorrectEn,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${bi(isArabic, "المرجع:", "Citation:")} ${q.referenceCitation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )

                                OutlinedButton(
                                    onClick = { onAskAiTutor(q) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "اسأل الرفيق الذكي عن هذه البطاقة", "Ask AI Tutor about this card"))
                                }

                                HorizontalDivider()
                                Text(
                                    text = bi(isArabic, "قيّم تذكّرك لجدولة المراجعة القادمة (FSRS-6):", "Rate Recall to Schedule Next FSRS-6 Review:"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val ratingButtons = listOf(
                                        Fsrs6Engine.Rating.AGAIN to CrimsonError,
                                        Fsrs6Engine.Rating.HARD to WarningAmber,
                                        Fsrs6Engine.Rating.GOOD to PrimaryBlue,
                                        Fsrs6Engine.Rating.EASY to EmeraldGreen
                                    )
                                    ratingButtons.forEach { (rating, color) ->
                                        val preview = Fsrs6Engine.schedule(cardState, rating, now, targetDateOrNull)
                                        val intervalTxt = Fsrs6Engine.formatInterval(preview.scheduledDays, isArabic)
                                        Button(
                                            onClick = {
                                                onRateCard(q.id, rating)
                                                revealed = false
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = color),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .testTag("fsrs_rate_${rating.name.lowercase()}")
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = bi(isArabic, rating.labelAr, rating.labelEn),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = intervalTxt,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FsrsMetricChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = ClinicalTeal
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
