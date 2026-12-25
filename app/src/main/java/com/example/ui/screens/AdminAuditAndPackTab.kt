package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.local.QBankPackDraftEntity
import com.example.data.local.QBankPackEntity
import com.example.domain.BatchValidationReport
import com.example.domain.ContentReviewStatus
import com.example.domain.ScientificAuditReport
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
internal fun AdminQBankReviewTab(
    isArabic: Boolean,
    packDrafts: List<QBankPackDraftEntity>,
    qbankPacks: List<QBankPackEntity>,
    validationReport: BatchValidationReport?,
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
    onSyncCloudPacks: () -> Unit
) {
    var packId by remember { mutableStateOf("al_adham_batch_1") }
    var packTitleAr by remember { mutableStateOf("حزمة الأدهم السريرية 1") }
    var packTitleEn by remember { mutableStateOf("Al-Adham Clinical Pack 1") }
    var packCountry by remember { mutableStateOf("YEMEN") }
    var packTrack by remember { mutableStateOf("YEMEN_SANAA") }
    var packSpecialty by remember { mutableStateOf("Pharmacology") }
    var packTopic by remember { mutableStateOf("Core Licensure Batch") }
    var packLicense by remember { mutableStateOf("OpenFDA / WHO EML / Original Authoring") }
    var rawJson by remember { mutableStateOf("") }
    var reviewNotes by remember { mutableStateOf("") }

    val multiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportBackupFiles(uris)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = bi(
                isArabic,
                "معمارية المسودات المعزولة (Hybrid v3): أي استيراد (لصق أو ملفات JSON/GZIP متعددة) يدخل جدول المسودات PENDING_HUMAN_REVIEW ولا يمس الحزم المنشورة إلا بعد الاعتماد البشري، مع حفظ سجل FSRS وإضافة شارة تنبيه علمي عند تغير الإجابة.",
                "Isolated Drafts Architecture (Hybrid v3): All imports stage into qbank_pack_drafts as PENDING_HUMAN_REVIEW without touching live packs until human approval, preserving FSRS history."
            ),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(10.dp)
        )
    }

    OutlinedButton(
        onClick = { multiFilePicker.launch(arrayOf("application/json", "application/gzip", "application/x-gzip", "*/*")) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_saf_import_button")
    ) {
        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(bi(isArabic, "استيراد ملف أو ملفات JSON / GZIP متعددة للمراجعة", "Import Multiple JSON / GZIP Files (SAF)"))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = packId, onValueChange = { packId = it }, label = { Text("Pack ID") }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = packTrack, onValueChange = { packTrack = it }, label = { Text(bi(isArabic, "المسار", "Exam Track")) }, modifier = Modifier.weight(1f), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = packTitleAr, onValueChange = { packTitleAr = it }, label = { Text(bi(isArabic, "العنوان (عربي)", "Title (AR)")) }, modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = packTitleEn, onValueChange = { packTitleEn = it }, label = { Text("Title (EN)") }, modifier = Modifier.weight(1f), singleLine = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = packCountry, onValueChange = { packCountry = it }, label = { Text(bi(isArabic, "الدولة", "Country")) }, modifier = Modifier.weight(0.8f), singleLine = true)
        OutlinedTextField(value = packSpecialty, onValueChange = { packSpecialty = it }, label = { Text(bi(isArabic, "التخصص", "Specialty")) }, modifier = Modifier.weight(1f), singleLine = true)
    }
    OutlinedTextField(value = packLicense, onValueChange = { packLicense = it }, label = { Text(bi(isArabic, "المصدر والترخيص", "Source & License")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(
        value = rawJson,
        onValueChange = { rawJson = it },
        modifier = Modifier.fillMaxWidth().testTag("admin_json_input"),
        minLines = 3,
        maxLines = 6,
        label = { Text(bi(isArabic, "لصق JSON مباشر (مصفوفة أو غلاف)", "Paste JSON Array or Envelope")) }
    )
    Button(
        onClick = {
            onStageJsonPack(packId, packTitleAr, packTitleEn, packCountry, packTrack, packSpecialty, packTopic, packLicense, rawJson)
        },
        enabled = rawJson.trim().startsWith("[") || rawJson.trim().startsWith("{"),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_import_json_button")
    ) {
        Text(bi(isArabic, "فحص وتجهيز مسودة للمراجعة البشرية", "Validate & Stage Draft for Review"))
    }

    if (validationReport != null) {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("validation_report_card"),
            colors = CardDefaults.cardColors(containerColor = if (validationReport.isValid) EmeraldGreen.copy(alpha = 0.12f) else CrimsonError.copy(alpha = 0.12f))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (validationReport.isValid) {
                        bi(isArabic, "✓ الفحص ناجح: ${validationReport.validQuestions.size} سؤالاً في المسودة", "✓ Valid: ${validationReport.validQuestions.size} Qs staged")
                    } else {
                        bi(isArabic, "✗ أخطاء التحقق (${validationReport.errors.size})", "✗ Errors (${validationReport.errors.size})")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                validationReport.errors.take(5).forEach { err -> Text("• $err", style = MaterialTheme.typography.bodySmall, color = CrimsonError) }
            }
        }
    }

    HorizontalDivider()
    OutlinedTextField(
        value = reviewNotes,
        onValueChange = { reviewNotes = it },
        label = { Text(bi(isArabic, "ملاحظات المراجعة البشرية (≥ 5 أحرف للاعتماد/العزل)", "Review Notes (≥ 5 chars)")) },
        modifier = Modifier.fillMaxWidth().testTag("admin_review_notes_input"),
        minLines = 2
    )

    Text("${bi(isArabic, "مسودات قيد المراجعة", "Isolated Drafts")} (${packDrafts.size}):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (packDrafts.isEmpty()) {
        Text(bi(isArabic, "لا توجد مسودات معلّقة حالياً.", "No pending drafts."), style = MaterialTheme.typography.bodySmall)
    } else {
        packDrafts.forEach { draft ->
            val stColor = if (draft.status == ContentReviewStatus.REJECTED) CrimsonError else WarningAmber
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, stColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${draft.targetPackId} (v${draft.targetPackVersion})", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(draft.status, color = stColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(bi(isArabic, draft.titleAr, draft.titleEn), style = MaterialTheme.typography.bodySmall)
                    Text("${draft.questionCount} Qs · SHA:${draft.contentSha256.take(10)}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    if (draft.status != ContentReviewStatus.REJECTED) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveAndPublishDraft(draft.draftId, reviewNotes) },
                                enabled = reviewNotes.trim().length >= 5,
                                modifier = Modifier.testTag("approve_draft_${draft.targetPackId}")
                            ) {
                                Text(bi(isArabic, "اعتماد ونشر ذرّي", "Approve & Publish"))
                            }
                            OutlinedButton(
                                onClick = { onRejectDraft(draft.draftId, reviewNotes) },
                                enabled = reviewNotes.trim().length >= 5
                            ) {
                                Text(bi(isArabic, "رفض المسودة", "Reject"), color = CrimsonError)
                            }
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("${bi(isArabic, "الحزم المعتمدة النشطة", "Active Published Packs")} (${qbankPacks.size}):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onSyncCloudPacks) {
            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(bi(isArabic, "مزامنة السحابة", "Sync Cloud"))
        }
    }
    qbankPacks.forEach { pack ->
        val statusColor = if (pack.status == ContentReviewStatus.APPROVED) EmeraldGreen else CrimsonError
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${pack.packId} (v${pack.packVersion})", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(pack.status, color = statusColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }
                Text(bi(isArabic, pack.titleAr, pack.titleEn), style = MaterialTheme.typography.bodySmall)
                if (pack.packId != "starter_core_v1" && pack.status == ContentReviewStatus.APPROVED) {
                    OutlinedButton(
                        onClick = { onQuarantinePack(pack.packId, reviewNotes) },
                        enabled = reviewNotes.trim().length >= 5
                    ) {
                        Text(bi(isArabic, "عزل الحزمة (Quarantine)", "Quarantine"), color = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminScientificAuditTab(
    isArabic: Boolean,
    auditReport: ScientificAuditReport?,
    onRefreshAudit: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = bi(isArabic, "وكيل التدقيق العلمي ونواقص المراجع", "Scientific Audit & Reference Gap Agent"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedButton(onClick = onRefreshAudit, modifier = Modifier.testTag("admin_refresh_audit_button")) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(bi(isArabic, "فحص", "Audit"))
        }
    }

    if (auditReport == null) {
        Text(bi(isArabic, "جارٍ تجهيز تقرير التدقيق العلمي...", "Preparing audit report..."), style = MaterialTheme.typography.bodySmall)
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            auditReport.findingsAr.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("admin_provenance_breakdown_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bi(isArabic, "مصادر ومستويات موثوقية الأسئلة:", "Question Provenance Breakdown:"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text("✓ ${bi(isArabic, "مدقق بشرياً (Human Verified):", "Peer Reviewed:")} ${auditReport.humanVerifiedCount}", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
            Text("★ ${bi(isArabic, "نواة سريرية منتقاة (Curated Seed):", "Curated Clinical Core:")} ${auditReport.curatedSeedCount}", style = MaterialTheme.typography.bodySmall)
            Text("⚠ ${bi(isArabic, "أرشيف مستورد قيد التدقيق (Legacy Archive):", "Legacy Archive (Pending Peer Review):")} ${auditReport.legacyImportCount}", style = MaterialTheme.typography.bodySmall, color = WarningAmber)
            Text("✎ ${bi(isArabic, "إضافات شخصية (User Authored):", "Personal Authored:")} ${auditReport.userAuthoredCount}", style = MaterialTheme.typography.bodySmall)
        }
    }

    Text(bi(isArabic, "تغطية الأبواب الأكاديمية:", "Subject Coverage Audit:"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    auditReport.categoryCoverage.forEach { cov ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(bi(isArabic, cov.subject.labelAr, cov.subject.labelEn), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(
                text = "${cov.approvedCount} Qs" + if (cov.isThin) bi(isArabic, " (يحتاج دعم)", " (Thin)") else " ✓",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (cov.isThin) WarningAmber else EmeraldGreen
            )
        }
    }

    HorizontalDivider()
    Text(bi(isArabic, "نواقص المراجع العلمية المطلوب تزويدها:", "Missing References & Books Requested:"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    auditReport.gapsAndMissingReferences.forEach { gap ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = WarningAmberContainer.copy(alpha = 0.7f)),
            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                    Text("${gap.subjectAr} — ${gap.title}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Text(gap.descriptionAr, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
