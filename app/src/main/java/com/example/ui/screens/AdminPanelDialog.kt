package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.config.FeatureFlags
import com.example.data.local.QBankPackEntity
import com.example.data.remote.ErrorReportDoc
import com.example.data.remote.VoucherDoc
import com.example.domain.BatchValidationReport
import com.example.domain.ContentReviewStatus
import com.example.ui.components.bi
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.DiagnosticsSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelSheet(
    isArabic: Boolean,
    vouchers: List<VoucherDoc>,
    lastGeneratedVouchers: List<String>,
    errorReports: List<ErrorReportDoc>,
    qbankPacks: List<QBankPackEntity>,
    validationReport: BatchValidationReport?,
    diagnostics: DiagnosticsSnapshot,
    onDismiss: () -> Unit,
    onLoadData: () -> Unit,
    onGenerateVouchers: (count: Int, planType: String, durationDays: Long, ambassadorCode: String) -> Unit,
    onUpdateReportStatus: (ErrorReportDoc, String) -> Unit,
    onStageJsonPack: (
        packId: String,
        titleAr: String,
        titleEn: String,
        country: String,
        examTrack: String,
        specialty: String,
        topic: String,
        sourceLicense: String,
        rawJson: String
    ) -> Unit,
    onApproveAndPublishPack: (packId: String, reviewNotes: String) -> Unit,
    onRejectOrQuarantinePack: (packId: String, newStatus: String, reviewNotes: String) -> Unit,
    onSyncCloudPacks: () -> Unit
) {
    LaunchedEffect(Unit) { onLoadData() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        bi(isArabic, "الأكواد", "Vouchers"),
        bi(isArabic, "البلاغات", "Reports"),
        bi(isArabic, "حزم الأسئلة والمراجعة", "QBank Review"),
        bi(isArabic, "فحص الصحة", "Diagnostics")
    )

    // Voucher generator state
    var countStr by remember { mutableStateOf("5") }
    var selectedPlan by remember { mutableStateOf("EXAM_PASS_3M") }
    var ambassadorCode by remember { mutableStateOf("") }

    // QBank Pack Staging + Human Review state
    var packId by remember { mutableStateOf("yemen_pharm_pack_1") }
    var packTitleAr by remember { mutableStateOf("حزمة الصيدلة السريرية - اليمن 1") }
    var packTitleEn by remember { mutableStateOf("Yemen Clinical Pharmacy Pack 1") }
    var packCountry by remember { mutableStateOf("YEMEN") }
    var packTrack by remember { mutableStateOf("YEMEN_SANAA") }
    var packSpecialty by remember { mutableStateOf("Pharmacology") }
    var packTopic by remember { mutableStateOf("Core Licensure Batch") }
    var packLicense by remember { mutableStateOf("OpenFDA / WHO EML / Original Authoring") }
    var rawJson by remember { mutableStateOf("") }
    var reviewNotes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("admin_panel_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bi(isArabic, "لوحة إدارة PharmaPath (Founder)", "PharmaPath Founder Admin Panel"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = bi(isArabic, "إغلاق", "Close"))
                }
            }

            PrimaryScrollableTabRow(selectedTabIndex = tabIdx, edgePadding = 0.dp) {
                tabs.forEachIndexed { idx, title ->
                    Tab(selected = tabIdx == idx, onClick = { tabIdx = idx }, text = { Text(title) })
                }
            }

            when (tabIdx) {
                0 -> {
                    Text(bi(isArabic, "توليد دفعة أكواد تفعيل (Single-Use):", "Generate Single-Use Voucher Batch:"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MONTHLY" to 30L, "EXAM_PASS_3M" to 90L, "ANNUAL" to 365L).forEach { (plan, _) ->
                            FilterChip(selected = selectedPlan == plan, onClick = { selectedPlan = plan }, label = { Text(plan) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = countStr, onValueChange = { countStr = it },
                            label = { Text(bi(isArabic, "العدد (1-20)", "Count")) },
                            modifier = Modifier.weight(0.6f), singleLine = true
                        )
                        OutlinedTextField(
                            value = ambassadorCode, onValueChange = { ambassadorCode = it },
                            label = { Text(bi(isArabic, "كود السفير (اختياري)", "Ambassador Code")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            val dur = when (selectedPlan) {
                                "MONTHLY" -> 30L
                                "ANNUAL" -> 365L
                                else -> 90L
                            }
                            onGenerateVouchers(countStr.toIntOrNull() ?: 5, selectedPlan, dur, ambassadorCode)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_generate_vouchers_button")
                    ) {
                        Text(bi(isArabic, "توليد الأكواد وحفظها في Firestore", "Generate & Save Vouchers to Firestore"))
                    }

                    if (lastGeneratedVouchers.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(bi(isArabic, "الأكواد المولّدة حديثاً:", "Newly Generated Codes:"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                lastGeneratedVouchers.forEach { code ->
                                    Text(code, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("${bi(isArabic, "أحدث الأكواد", "Recent Vouchers")} (${vouchers.size}):", style = MaterialTheme.typography.labelLarge)
                    vouchers.take(15).forEach { v ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(v.id, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${v.planType} · ${v.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (v.status == "ACTIVE") EmeraldGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                1 -> {
                    Text("${bi(isArabic, "بلاغات الأخطاء العلمية وAI", "Scientific & AI Flag Reports")} (${errorReports.size}):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (errorReports.isEmpty()) {
                        Text(bi(isArabic, "لا توجد بلاغات مفتوحة حالياً.", "No error reports submitted yet."), style = MaterialTheme.typography.bodySmall)
                    } else {
                        errorReports.forEach { rep ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${rep.questionId} · ${rep.reportType} · [${rep.status}]", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onUpdateReportStatus(rep, "QUARANTINED") }) {
                                            Text(bi(isArabic, "عزل السؤال (Quarantine)", "Quarantine"), color = CrimsonError)
                                        }
                                        Button(onClick = { onUpdateReportStatus(rep, "RESOLVED") }) {
                                            Text(bi(isArabic, "تم الحل", "Resolve"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Mandatory Human Clinical Review Workflow (Stage -> Validate -> Human Review -> Publish)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bi(
                                isArabic,
                                "بوابة المراجعة العلمية البشرية الإلزامية: أي دفعة JSON تُستورد بحالة PENDING_HUMAN_REVIEW ولا تظهر للمتعلمين حتى اعتمادها بشرياً بملاحظات مراجعة موثقة.",
                                "Mandatory Human Clinical Review Gate: JSON imports stage as PENDING_HUMAN_REVIEW and stay hidden from learners until human approval with documented review notes."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = packId, onValueChange = { packId = it },
                            label = { Text(bi(isArabic, "معرّف الحزمة (packId)", "Pack ID")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = packTrack, onValueChange = { packTrack = it },
                            label = { Text(bi(isArabic, "المسار", "Exam Track")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = packTitleAr, onValueChange = { packTitleAr = it },
                            label = { Text(bi(isArabic, "عنوان الحزمة (عربي)", "Title (AR)")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = packTitleEn, onValueChange = { packTitleEn = it },
                            label = { Text(bi(isArabic, "Title (EN)", "Title (EN)")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = packCountry, onValueChange = { packCountry = it },
                            label = { Text(bi(isArabic, "الدولة", "Country")) },
                            modifier = Modifier.weight(0.8f), singleLine = true
                        )
                        OutlinedTextField(
                            value = packSpecialty, onValueChange = { packSpecialty = it },
                            label = { Text(bi(isArabic, "التخصص", "Specialty")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = packLicense, onValueChange = { packLicense = it },
                        label = { Text(bi(isArabic, "المصدر والترخيص القانوني", "Source & License Summary")) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        modifier = Modifier.fillMaxWidth().testTag("admin_json_input"),
                        minLines = 4,
                        maxLines = 7,
                        label = { Text(bi(isArabic, "مصفوفة JSON أو غلاف schema_version=1", "JSON Array or schema_version=1 Envelope")) },
                        placeholder = { Text("[{\"id\":\"YEM-050\",\"subject\":\"pharmacology\",\"stem_en\":\"...\",\"options\":{\"A\":\"...\",\"B\":\"...\",\"C\":\"...\",\"D\":\"...\"},\"correct_key\":\"A\",\"rationale_correct_en\":\"...\",\"reference_citation\":\"DailyMed 2026\"}]") }
                    )
                    Button(
                        onClick = {
                            onStageJsonPack(
                                packId, packTitleAr, packTitleEn,
                                packCountry, packTrack, packSpecialty, packTopic, packLicense, rawJson
                            )
                        },
                        enabled = rawJson.trim().startsWith("[") || rawJson.trim().startsWith("{"),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_import_json_button")
                    ) {
                        Text(bi(isArabic, "1) فحص وتجهيز للمراجعة البشرية (PENDING_HUMAN_REVIEW)", "1) Validate & Stage for Human Review"))
                    }

                    // Detailed Validation Error / Duplicate Report
                    if (validationReport != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("validation_report_card"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (validationReport.isValid) {
                                    EmeraldGreen.copy(alpha = 0.12f)
                                } else {
                                    CrimsonError.copy(alpha = 0.12f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (validationReport.isValid) {
                                        bi(isArabic, "✓ الفحص الهيكلي ناجح: ${validationReport.validQuestions.size} سؤال جاهز للمراجعة البشرية", "✓ Schema Valid: ${validationReport.validQuestions.size} Qs staged")
                                    } else {
                                        bi(isArabic, "✗ تقرير أخطاء التحقق (${validationReport.errors.size} أخطاء · ${validationReport.duplicateIds.size} مكرر):", "✗ Validation Report (${validationReport.errors.size} errors · ${validationReport.duplicateIds.size} duplicates):")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (validationReport.duplicateIds.isNotEmpty()) {
                                    Text(
                                        text = "Duplicates: ${validationReport.duplicateIds.take(8).joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrimsonError
                                    )
                                }
                                validationReport.errors.take(6).forEach { err ->
                                    Text("• $err", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                                }
                                if (validationReport.contentSha256.isNotBlank()) {
                                    Text(
                                        text = "SHA-256: ${validationReport.contentSha256.take(16)}...",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Review Notes & Staged/Published Packs Management
                    OutlinedTextField(
                        value = reviewNotes,
                        onValueChange = { reviewNotes = it },
                        label = { Text(bi(isArabic, "ملاحظات المراجعة السريرية البشرية (إلزامية للاعتماد/العزل)", "Human Clinical Review Notes (required >= 5 chars)")) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_review_notes_input"),
                        minLines = 2
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${bi(isArabic, "الحزم المحلية والسحابية", "Local & Cloud Packs")} (${qbankPacks.size}):",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(onClick = onSyncCloudPacks) {
                            Text(bi(isArabic, "مزامنة السحابة", "Sync Cloud"))
                        }
                    }

                    qbankPacks.forEach { pack ->
                        val statusColor = when (pack.status) {
                            ContentReviewStatus.APPROVED -> EmeraldGreen
                            ContentReviewStatus.PENDING_HUMAN_REVIEW -> WarningAmber
                            else -> CrimsonError
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${pack.packId} (v${pack.packVersion})", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                    Text(pack.status, color = statusColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(bi(isArabic, pack.titleAr, pack.titleEn), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "${pack.questionCount} Qs · ${pack.chunkCount} chunks · SHA:${pack.contentSha256.take(10)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                if (pack.reviewedBy.isNotBlank()) {
                                    Text(
                                        text = "Reviewed by: ${pack.reviewedBy.take(16)} · ${pack.reviewNotes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (pack.status == ContentReviewStatus.PENDING_HUMAN_REVIEW && pack.stagedQuestionsJson.isNotBlank()) {
                                        Button(
                                            onClick = { onApproveAndPublishPack(pack.packId, reviewNotes) },
                                            enabled = reviewNotes.trim().length >= 5,
                                            modifier = Modifier.testTag("approve_pack_${pack.packId}")
                                        ) {
                                            Text(bi(isArabic, "اعتماد ونشر للسحابة", "Approve & Publish"))
                                        }
                                    }
                                    if (pack.packId != "starter_core_v1" && pack.status != ContentReviewStatus.QUARANTINED) {
                                        OutlinedButton(
                                            onClick = {
                                                onRejectOrQuarantinePack(
                                                    pack.packId,
                                                    if (pack.status == ContentReviewStatus.APPROVED) ContentReviewStatus.QUARANTINED else ContentReviewStatus.REJECTED,
                                                    reviewNotes
                                                )
                                            }
                                        ) {
                                            Text(
                                                bi(
                                                    isArabic,
                                                    if (pack.status == ContentReviewStatus.APPROVED) "عزل الحزمة" else "رفض",
                                                    if (pack.status == ContentReviewStatus.APPROVED) "Quarantine" else "Reject"
                                                ),
                                                color = CrimsonError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    Text(bi(isArabic, "فحص صحة النظام والأداء (Diagnostics)", "System Diagnostics & Health Check"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("• Local Room QBank (APPROVED): ${diagnostics.questionCount} MCQs", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• QBank Packs: ${diagnostics.approvedPackCount} approved / ${diagnostics.pendingPackCount} pending review", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• FSRS-6 Tracked Cards: ${diagnostics.fsrsCardCount}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• Local Semantic AI Cache: ${diagnostics.aiCacheCount} entries", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• Offline Sync Outbox Pending: ${diagnostics.pendingOutboxCount}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• Network Status: ${if (diagnostics.isOnline) "ONLINE" else "OFFLINE"}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            if (diagnostics.lastSyncSummary.isNotBlank()) {
                                Text("• Last Sync Log: ${diagnostics.lastSyncSummary}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            }
                            HorizontalDivider()
                            Text("Modular Feature Flags (T0–T6):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("T0 Clinical Modules: ${FeatureFlags.ENABLE_CLINICAL_MODULES}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            Text("T1 Paid Gemini Tier: ${FeatureFlags.ENABLE_PAID_GEMINI_TIER}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            Text("T3 Play Billing: ${FeatureFlags.ENABLE_PLAY_BILLING}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            Text("T4 Commercial DDI API: ${FeatureFlags.ENABLE_COMMERCIAL_DDI_API}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                            Text("T6 Stripe/GCC Gateways: ${FeatureFlags.ENABLE_STRIPE_GCC_GATEWAYS}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
