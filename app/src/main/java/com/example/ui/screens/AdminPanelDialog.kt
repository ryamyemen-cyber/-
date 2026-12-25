package com.example.ui.screens

import android.net.Uri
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
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.data.remote.ErrorReportDoc
import com.example.data.remote.VoucherDoc
import com.example.domain.BatchValidationReport
import com.example.domain.ScientificAuditReport
import com.example.ui.components.bi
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
    packDrafts: List<QBankPackDraftEntity>,
    qbankPacks: List<QBankPackEntity>,
    validationReport: BatchValidationReport?,
    auditReport: ScientificAuditReport?,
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
    onImportBackupFiles: (List<Uri>) -> Unit,
    onApproveAndPublishDraft: (draftId: String, reviewNotes: String) -> Unit,
    onRejectDraft: (draftId: String, reviewNotes: String) -> Unit,
    onQuarantinePack: (packId: String, reviewNotes: String) -> Unit,
    onSyncCloudPacks: () -> Unit,
    onRefreshAudit: () -> Unit
) {
    LaunchedEffect(Unit) { onLoadData() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        bi(isArabic, "الأكواد", "Vouchers"),
        bi(isArabic, "البلاغات", "Reports"),
        bi(isArabic, "المسودات والحزم", "Drafts & Packs"),
        bi(isArabic, "التدقيق والنواقص", "Audit & Gaps"),
        bi(isArabic, "فحص الصحة", "Diagnostics")
    )

    var countStr by remember { mutableStateOf("5") }
    var selectedPlan by remember { mutableStateOf("EXAM_PASS_3M") }
    var ambassadorCode by remember { mutableStateOf("") }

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
                    text = bi(isArabic, "لوحة إدارة الأدهم فارما (Founder)", "Al-Adham Pharma Admin Panel"),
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

                2 -> AdminQBankReviewTab(
                    isArabic = isArabic,
                    packDrafts = packDrafts,
                    qbankPacks = qbankPacks,
                    validationReport = validationReport,
                    onStageJsonPack = onStageJsonPack,
                    onImportBackupFiles = onImportBackupFiles,
                    onApproveAndPublishDraft = onApproveAndPublishDraft,
                    onRejectDraft = onRejectDraft,
                    onQuarantinePack = onQuarantinePack,
                    onSyncCloudPacks = onSyncCloudPacks
                )

                3 -> AdminScientificAuditTab(
                    isArabic = isArabic,
                    auditReport = auditReport,
                    onRefreshAudit = onRefreshAudit
                )

                4 -> {
                    Text(bi(isArabic, "فحص صحة النظام والأداء (Diagnostics)", "System Diagnostics & Health Check"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("• Local Room QBank (APPROVED): ${diagnostics.questionCount} MCQs", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• Packs / Drafts: ${diagnostics.approvedPackCount} approved / ${diagnostics.pendingDraftCount} pending drafts", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                            Text("• References Indexed: ${diagnostics.referenceCount} · Custom Doors: ${diagnostics.customDoorCount}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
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
