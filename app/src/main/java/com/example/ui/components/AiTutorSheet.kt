package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.config.FeatureFlags
import com.example.data.remote.AiTutorUiState
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.ClinicalTealContainer
import com.example.ui.theme.OnClinicalTealContainer
import com.example.ui.viewmodel.AiTutorSessionContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiTutorBottomSheet(
    isArabic: Boolean,
    isOnline: Boolean,
    isProActive: Boolean,
    dailyUsedCount: Int,
    context: AiTutorSessionContext,
    uiState: AiTutorUiState,
    onDismiss: () -> Unit,
    onAsk: (prompt: String, deepMode: Boolean) -> Unit,
    onFlagResponse: (questionId: String, details: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var userInput by remember { mutableStateOf("") }
    var deepMode by remember { mutableStateOf(false) }
    var showFlagDialog by remember { mutableStateOf(false) }

    val dailyCap = if (isProActive || FeatureFlags.ENABLE_PAID_GEMINI_TIER) {
        FeatureFlags.PRO_DAILY_AI_LIMIT
    } else {
        FeatureFlags.FREE_DAILY_AI_LIMIT
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("ai_tutor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = bi(isArabic, "الرفيق الصيدلاني الذكي", "PharmaPath AI Study Companion"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = bi(isArabic, context.titleAr, context.titleEn),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_ai_tutor_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = bi(isArabic, "إغلاق", "Close"))
                }
            }

            // Mandatory EU AI Act Art. 50 Transparency Badge + Daily Quota
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ClinicalTealContainer,
                border = BorderStroke(1.dp, ClinicalTeal.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(
                            isArabic,
                            "رد مولَّد بالذكاء الاصطناعي للتعليم فقط · بدون تشخيص طبي",
                            "AI-Generated Educational Explanation · Non-Diagnostic"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OnClinicalTealContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$dailyUsedCount/$dailyCap",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnClinicalTealContainer
                    )
                }
            }

            // Fast vs Deep Clinical Mode selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !deepMode,
                    onClick = { deepMode = false },
                    label = {
                        Text(bi(isArabic, "سريع (Flash-Lite)", "Fast (Flash-Lite)"))
                    },
                    modifier = Modifier.testTag("ai_mode_fast_chip")
                )
                FilterChip(
                    selected = deepMode,
                    onClick = { deepMode = true },
                    leadingIcon = {
                        Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(bi(isArabic, "تحليل سريري عميق", "Deep Clinical"))
                    },
                    modifier = Modifier.testTag("ai_mode_deep_chip")
                )
            }

            // Quick Study Prompts (1-tap cache-friendly)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val presets = listOf(
                    bi(isArabic, "اشرح ببساطة", "Explain simply") to
                        bi(isArabic, "اشرح هذا السؤال والإجابة الصحيحة بأسلوب مبسط جداً", "Explain this question and the correct answer simply"),
                    bi(isArabic, "لماذا بقية الخيارات خاطئة؟", "Why are distractors wrong?") to
                        bi(isArabic, "لماذا الخيارات الثلاثة الأخرى خاطئة مقارنة بالإجابة الصحيحة؟", "Why are the other 3 distractors wrong compared to the correct answer?"),
                    bi(isArabic, "قاعدة للحفظ (Mnemonic)", "Clinical Mnemonic") to
                        bi(isArabic, "أعطني قاعدة ذهنية سريعة (Mnemonic) لتذكر هذه النقطة في الاختبار", "Give me a high-yield clinical mnemonic to remember this for the exam")
                )
                presets.forEachIndexed { idx, (label, prompt) ->
                    AssistChip(
                        onClick = { onAsk(prompt, deepMode) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("ai_preset_chip_$idx")
                    )
                }
            }

            // Custom Prompt Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    placeholder = {
                        Text(
                            bi(
                                isArabic,
                                "اسأل عن الآلية أو الجرعة أو التداخل (بدون بيانات مرضى)...",
                                "Ask about mechanism, dosing, or interactions (No PHI)..."
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (userInput.isNotBlank()) {
                            onAsk(userInput, deepMode)
                            userInput = ""
                        }
                    },
                    enabled = userInput.isNotBlank() && uiState !is AiTutorUiState.Loading,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = bi(isArabic, "إرسال", "Send"),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider()

            // Response Area
            when (uiState) {
                AiTutorUiState.Idle -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isOnline) {
                                bi(
                                    isArabic,
                                    "اختر أحد الأزرار السريعة أعلاه أو اكتب سؤالك الصيدلاني. يتم حفظ الإجابات في الكاش الذكي للرجوع إليها لاحقاً بدون إنترنت.",
                                    "Tap a quick study prompt above or type your pharmacy question. Answers are semantically cached locally for instant offline reuse."
                                )
                            } else {
                                bi(
                                    isArabic,
                                    "المعلم الذكي (Gemini) يعمل عند توفر الإنترنت فقط. في وضع أوفلاين الحالي، ستظهر الإجابات المحفوظة مسبقاً في الكاش المحلي أو الشرح المرجعي الثابت فقط.",
                                    "Gemini AI Tutor requires an active internet connection. While offline, only previously cached responses or the pre-bundled static rationale are available."
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                AiTutorUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = bi(isArabic, "جاري استدعاء الشرح الصيدلاني...", "Preparing verified pharmacy explanation..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                is AiTutorUiState.Streaming -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "● ${uiState.modelLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = uiState.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is AiTutorUiState.Success -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_response_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.modelLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = { showFlagDialog = true },
                                    modifier = Modifier.testTag("flag_ai_response_button")
                                ) {
                                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = bi(isArabic, "إبلاغ عن خطأ", "Flag AI"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = uiState.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is AiTutorUiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (!uiState.offlineFallbackText.isNullOrBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.25f))
                                Text(
                                    text = uiState.offlineFallbackText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            EducationalDisclaimerBanner(isArabic = isArabic)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showFlagDialog) {
        ReportErrorDialog(
            isArabic = isArabic,
            questionId = context.questionId,
            reportType = "AI_FLAG",
            onDismiss = { showFlagDialog = false },
            onSubmit = { details -> onFlagResponse(context.questionId, details) }
        )
    }
}
