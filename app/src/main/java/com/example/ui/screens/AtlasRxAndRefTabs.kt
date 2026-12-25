package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ReferenceEntryEntity
import com.example.domain.PharmacyAtlasesData
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun RxSafetyAndLasaTab(isArabic: Boolean) {
    val revealedChallenges = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_rx_lab_banner_1798218072898),
                contentDescription = bi(isArabic, "محاكي قراءة الوصفات وأخطاء الصرف", "Rx Reading & LASA Safety"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }

        item {
            Text(
                text = bi(isArabic, "تدريب عملي: اكتشف الخطأ في الوصفة (Rx Error Challenges):", "Interactive Rx Error Challenges:"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(PharmacyAtlasesData.rxCaseChallenges, key = { it.id }) { rx ->
            val revealed = revealedChallenges[rx.id] == true
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(rx.rxHeaderAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                        Text(rx.rxBody, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                    }
                    OutlinedButton(onClick = { revealedChallenges[rx.id] = !revealed }) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (revealed) bi(isArabic, "إخفاء التحليل", "Hide Analysis") else bi(isArabic, "كشف الخطأ والتدخل الصيدلاني", "Reveal Error & Action"))
                    }
                    if (revealed) {
                        Surface(shape = RoundedCornerShape(8.dp), color = CrimsonErrorContainer, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("✗ ${rx.errorSummaryAr}", style = MaterialTheme.typography.bodySmall, color = CrimsonError, fontWeight = FontWeight.Bold)
                                Text("✓ ${rx.actionAr}", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider()
            Text(
                text = bi(isArabic, "أزواج التشابه الخطير (LASA — Tall-Man Lettering):", "LASA High-Alert Pairs (Tall-Man):"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(PharmacyAtlasesData.lasaPairs, key = { it.id }) { lp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${lp.tallManA}  ↔  ${lp.tallManB}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, color = CrimsonError)
                    Text("${lp.classAAr} vs ${lp.classBAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(lp.riskNoteAr, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            HorizontalDivider()
            Text(
                text = bi(isArabic, "اختصارات الوصفات المحظورة (ISMP Do-Not-Use):", "ISMP Error-Prone Abbreviations:"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(PharmacyAtlasesData.rxAbbreviations, key = { it.abbr }) { ab ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarningAmberContainer,
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${ab.abbr} (${ab.intendedMeaningAr} — ${ab.intendedMeaningEn})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(ab.hazardReasonAr, style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "البديل الآمن:", "Safe Standard:")} ${ab.safeStandard}", style = MaterialTheme.typography.labelMedium, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        item { EducationalDisclaimerBanner(isArabic = isArabic) }
    }
}

@Composable
fun VitaminsAndLawsTab(isArabic: Boolean) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = bi(isArabic, "التشريعات الصيدلانية (اليمن 26/2002 والسعودية SPLE):", "Pharmacy Regulations (Yemen 26/2002 & Saudi SPLE):"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(PharmacyAtlasesData.regulatoryGuides, key = { it.id }) { reg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(reg.regionAr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Text(reg.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(reg.detailsAr, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            HorizontalDivider()
            Text(
                text = bi(isArabic, "دليل الفيتامينات والمعادن والأعراض السريرية:", "Vitamins & Minerals Clinical Guide:"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(PharmacyAtlasesData.vitaminsAndMinerals, key = { it.id }) { vit ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${vit.nameAr} (${vit.nameEn})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${bi(isArabic, "الدور الحيوي:", "Role:")} ${vit.roleAr}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "أعراض النقص:", "Deficiency:")} ${vit.deficiencyAr}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("${bi(isArabic, "السمية والتداخلات:", "Toxicity & DDI:")} ${vit.toxicityOrInteractionAr}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                }
            }
        }
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
    }
}

@Composable
fun ReferencesAndGapsTab(
    isArabic: Boolean,
    references: List<ReferenceEntryEntity>
) {
    var search by remember { mutableStateOf("") }
    var onlyMissing by remember { mutableStateOf(false) }

    val filtered = remember(references, search, onlyMissing) {
        val q = search.trim().lowercase()
        references.filter { ref ->
            (!onlyMissing || ref.isMissingAlert) &&
                (q.isBlank() || ref.title.lowercase().contains(q) || ref.subjectAr.contains(q) || ref.descriptionAr.contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(bi(isArabic, "ابحث في المراجع العلمية المفهرسة أوفلاين...", "Search offline medical references...")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("references_search_input")
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilterChip(
                    selected = !onlyMissing,
                    onClick = { onlyMissing = false },
                    label = { Text(bi(isArabic, "كل المراجع (${references.size})", "All (${references.size})")) }
                )
                androidx.compose.material3.FilterChip(
                    selected = onlyMissing,
                    onClick = { onlyMissing = true },
                    label = { Text(bi(isArabic, "نواقص مطلوبة للتزويد (${references.count { it.isMissingAlert }})", "Missing Gaps (${references.count { it.isMissingAlert }})")) }
                )
            }
        }
        items(filtered, key = { it.refId }) { ref ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (ref.isMissingAlert) WarningAmberContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (ref.isMissingAlert) WarningAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (ref.isMissingAlert) Icons.Default.Warning else Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = if (ref.isMissingAlert) WarningAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(ref.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (ref.isMissingAlert) CrimsonErrorContainer else EmeraldGreenContainer
                    ) {
                        Text(
                            text = "${ref.subjectAr} · ${ref.tag}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (ref.isMissingAlert) CrimsonError else EmeraldGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(ref.descriptionAr, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
