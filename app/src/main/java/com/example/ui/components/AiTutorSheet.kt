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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.OfflineBolt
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
import com.example.data.remote.ChatMessage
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
    chatMessages: List<ChatMessage>,
    uiState: AiTutorUiState,
    onDismiss: () -> Unit,
    onClearChat: () -> Unit,
    onAsk: (prompt: String, deepMode: Boolean, preferOffline: Boolean) -> Unit,
    onFlagResponse: (questionId: String, details: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var userInput by remember { mutableStateOf("") }
    var deepMode by remember { mutableStateOf(false) }
    var preferOffline by remember { mutableStateOf(!isOnline) }
    var showFlagDialog by remember { mutableStateOf(false) }

    val dailyCap = if (isProActive || FeatureFlags.ENABLE_PAID_GEMINI_TIER) FeatureFlags.PRO_DAILY_AI_LIMIT else FeatureFlags.FREE_DAILY_AI_LIMIT

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = Modifier.testTag("ai_tutor_sheet")) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(bi(isArabic, "الشات الصيدلاني الهجين (أوفلاين + Gemini)", "Hybrid Pharmacist Study Chat"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(bi(isArabic, context.titleAr, context.titleEn), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onClearChat) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = bi(isArabic, "مسح المحادثة", "Clear chat"))
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_ai_tutor_button")) {
                    Icon(Icons.Default.Close, contentDescription = bi(isArabic, "إغلاق", "Close"))
                }
            }

            Surface(shape = RoundedCornerShape(10.dp), color = ClinicalTealContainer, border = BorderStroke(1.dp, ClinicalTeal.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        bi(isArabic, "مساعد تعليمي غير تشخيصي (EU AI Act Art. 50) · بدون بيانات مرضى", "Educational Aid Only · Non-Diagnostic · Zero-PHI"),
                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = OnClinicalTealContainer, modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("$dailyUsedCount/$dailyCap", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OnClinicalTealContainer)
                }
            }

            // Hybrid Mode Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferOffline || !isOnline,
                    onClick = { preferOffline = true },
                    leadingIcon = { Icon(Icons.Default.OfflineBolt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(bi(isArabic, "أوفلاين فوري (غير محدود)", "Instant Offline (Unlimited)")) },
                    modifier = Modifier.testTag("ai_mode_offline_chip")
                )
                FilterChip(
                    selected = !preferOffline && isOnline && !deepMode,
                    onClick = { preferOffline = false; deepMode = false },
                    enabled = isOnline,
                    label = { Text(bi(isArabic, "Gemini سريع", "Gemini Fast")) },
                    modifier = Modifier.testTag("ai_mode_fast_chip")
                )
                FilterChip(
                    selected = !preferOffline && isOnline && deepMode,
                    onClick = { preferOffline = false; deepMode = true },
                    enabled = isOnline,
                    leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(bi(isArabic, "تحليل سريري عميق", "Deep Clinical")) },
                    modifier = Modifier.testTag("ai_mode_deep_chip")
                )
            }

            // Quick Study Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val presets = listOf(
                    bi(isArabic, "اشرح ببساطة", "Explain simply") to bi(isArabic, "اشرح هذا السؤال والإجابة الصحيحة بأسلوب مبسط", "Explain this question and answer simply"),
                    bi(isArabic, "Lisinopril / SAR", "Lisinopril / SAR") to "Lisinopril",
                    bi(isArabic, "فحص INR", "INR Lab") to "INR",
                    bi(isArabic, "قاعدة للحفظ", "Mnemonic") to bi(isArabic, "أعطني قاعدة ذهنية سريعة لحفظ هذه النقطة", "Give me a high-yield clinical mnemonic")
                )
                presets.forEachIndexed { idx, (label, prompt) ->
                    AssistChip(onClick = { onAsk(prompt, deepMode, preferOffline) }, label = { Text(label, style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.testTag("ai_preset_chip_$idx"))
                }
            }

            // Multi-turn Chat Thread
            if (chatMessages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chatMessages.forEach { msg ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (msg.isUser) bi(isArabic, "أنت", "You") else msg.modelLabel.ifBlank { "Al-Adham Study Tutor" },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!msg.isUser) {
                                        OutlinedButton(onClick = { showFlagDialog = true }, modifier = Modifier.testTag("flag_ai_response_button")) {
                                            Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(bi(isArabic, "إبلاغ", "Flag"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (uiState is AiTutorUiState.Loading) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(bi(isArabic, "جاري استدعاء الرد الصيدلاني...", "Generating response..."), style = MaterialTheme.typography.bodySmall)
                }
            } else if (uiState is AiTutorUiState.Streaming) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("● ${uiState.modelLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(uiState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            HorizontalDivider()

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                    placeholder = { Text(bi(isArabic, "اسأل عن دواء، وصفة، فحص، أو SAR...", "Ask about drug, Rx, lab, or SAR..."), style = MaterialTheme.typography.bodySmall) },
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (userInput.isNotBlank()) {
                            onAsk(userInput, deepMode, preferOffline)
                            userInput = ""
                        }
                    },
                    enabled = userInput.isNotBlank() && uiState !is AiTutorUiState.Loading,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = bi(isArabic, "إرسال", "Send"), modifier = Modifier.size(18.dp))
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
