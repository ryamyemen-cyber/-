package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpiryStockEntity
import com.example.data.local.ReferenceEntryEntity
import com.example.domain.ClinicalToolboxData
import com.example.domain.DrugInteractionService
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicalToolsScreen(
    isArabic: Boolean,
    initialTab: Int = 0,
    expiryStock: List<ExpiryStockEntity>,
    references: List<ReferenceEntryEntity>,
    onAddExpiryBatch: (drugName: String, batchNumber: String, qty: Int, expiryEpochMs: Long, notes: String) -> Unit,
    onDeleteExpiryBatch: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 9)) }
    LaunchedEffect(initialTab) {
        if (initialTab in 0..9) selectedTab = initialTab
    }

    val tabs = listOf(
        bi(isArabic, "عائلات الأدوية SAR", "Drug Families & SAR"),
        bi(isArabic, "علم العقاقير", "Pharmacognosy"),
        bi(isArabic, "الفحوصات الطبيعية", "Lab Values"),
        bi(isArabic, "قراءة الوصفات وLASA", "Rx & LASA"),
        bi(isArabic, "حاسبات سريرية", "Calculators"),
        bi(isArabic, "40 دواء + DDI", "40 Drugs & DDI"),
        bi(isArabic, "الفيتامينات والقوانين", "Vitamins & Laws"),
        bi(isArabic, "المراجع والنواقص", "Refs & Gaps"),
        bi(isArabic, "الصلاحية FEFO", "Expiry FEFO"),
        bi(isArabic, "بطاقات OTC", "OTC Cards")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bi(isArabic, "أطلس الأدهم والأدوات السريرية (أوفلاين)", "Al-Adham Atlases & Clinical Hub (Offline)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_settings_account_button")
            ) {
                Text(bi(isArabic, "الاشتراك والإعدادات", "Pro & Settings"))
            }
        }

        PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("clinical_tab_$idx")
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> DrugFamiliesAtlasTab(isArabic = isArabic)
                1 -> PharmacognosyAtlasTab(isArabic = isArabic)
                2 -> LabNormalValuesAtlasTab(isArabic = isArabic)
                3 -> RxSafetyAndLasaTab(isArabic = isArabic)
                4 -> ClinicalCalculatorsTab(isArabic = isArabic)
                5 -> DrugMonographsAndDdiTab(isArabic = isArabic)
                6 -> VitaminsAndLawsTab(isArabic = isArabic)
                7 -> ReferencesAndGapsTab(isArabic = isArabic, references = references)
                8 -> ExpiryFefoTab(isArabic = isArabic, stock = expiryStock, onAdd = onAddExpiryBatch, onDelete = onDeleteExpiryBatch)
                9 -> OtcCounselingTab(isArabic = isArabic)
            }
        }
    }
}

@Composable
private fun DrugMonographsAndDdiTab(isArabic: Boolean) {
    var searchQuery by remember { mutableStateOf("") }
    var ddiDrugA by remember { mutableStateOf("Warfarin") }
    var ddiDrugB by remember { mutableStateOf("Metronidazole") }
    val ddiProvider = DrugInteractionService.activeProvider
    val ddiResult = remember(ddiDrugA, ddiDrugB) { ddiProvider.checkInteraction(ddiDrugA, ddiDrugB) }

    val filteredMonographs = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) ClinicalToolboxData.monographs
        else ClinicalToolboxData.monographs.filter {
            it.genericName.lowercase().contains(q) ||
                it.drugClassEn.lowercase().contains(q) ||
                it.drugClassAr.contains(q) ||
                it.sfdaYemenTrades.lowercase().contains(q)
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth().testTag("ddi_checker_card"), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(bi(isArabic, "فاحص التداخلات الدوائية أوفلاين (${ddiProvider.curatedPairCount} زوجاً منتقى)", "Offline DDI Checker (${ddiProvider.curatedPairCount} Curated Pairs)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarningAmberContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth().testTag("ddi_scope_warning_banner")
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                            Text(
                                text = bi(isArabic, ddiProvider.scopeNoticeAr, ddiProvider.scopeNoticeEn),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ddiDrugA, onValueChange = { ddiDrugA = it }, label = { Text(bi(isArabic, "الدواء 1", "Drug 1")) }, modifier = Modifier.weight(1f).testTag("ddi_drug_1_input"), singleLine = true)
                        OutlinedTextField(value = ddiDrugB, onValueChange = { ddiDrugB = it }, label = { Text(bi(isArabic, "الدواء 2", "Drug 2")) }, modifier = Modifier.weight(1f).testTag("ddi_drug_2_input"), singleLine = true)
                    }
                    if (ddiResult != null) {
                        Surface(shape = RoundedCornerShape(12.dp), color = if (ddiResult.severity == "MODERATE") WarningAmberContainer else CrimsonErrorContainer, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    Text("${ddiResult.severity}: ${ddiResult.drugA} + ${ddiResult.drugB}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = CrimsonError)
                                }
                                Text(bi(isArabic, ddiResult.mechanismAr, ddiResult.mechanismEn), style = MaterialTheme.typography.bodySmall)
                                Text(bi(isArabic, ddiResult.managementAr, ddiResult.managementEn), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Text(bi(isArabic, "غير مدرج ضمن القائمة المحلية المنتقاة (${ddiProvider.curatedPairCount} زوجاً) — لا يعني ذلك انعدام التداخل، راجع مرجعاً شاملاً. جرّب: Sildenafil + Nitroglycerin أو Methotrexate + Ibuprofen.", "Not matched in the ${ddiProvider.curatedPairCount}-pair offline set — absence does NOT rule out an interaction. Try Sildenafil + Nitroglycerin or Methotrexate + Ibuprofen."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(bi(isArabic, "ابحث في 40 دواءً...", "Search 40 drug monographs...")) },
                modifier = Modifier.fillMaxWidth().testTag("drug_monograph_search"), singleLine = true
            )
        }
        items(filteredMonographs, key = { it.rxNormCui + it.genericName }) { drug ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(drug.genericName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("RxCUI ${drug.rxNormCui}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(bi(isArabic, drug.drugClassAr, drug.drugClassEn), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${bi(isArabic, "الآلية:", "MOA:")} ${bi(isArabic, drug.moaAr, drug.moaEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "أسماء تجارية:", "Trades:")} ${drug.sfdaYemenTrades}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    Text("${bi(isArabic, "نصيحة الصرف:", "Counseling:")} ${bi(isArabic, drug.counselingAr, drug.counselingEn)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun OtcCounselingTab(isArabic: Boolean) {
    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
        items(ClinicalToolboxData.otcCards, key = { it.id }) { card ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(bi(isArabic, card.conditionAr, card.conditionEn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${bi(isArabic, "تقييم WWHAM:", "WWHAM:")} ${bi(isArabic, card.wwhamChecklistAr, card.wwhamChecklistEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "الخيار الأول OTC:", "1st-Line OTC:")} ${bi(isArabic, card.firstLineOtcAr, card.firstLineOtcEn)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = EmeraldGreen)
                    Surface(shape = RoundedCornerShape(8.dp), color = CrimsonErrorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text("⚠️ ${bi(isArabic, card.redFlagsAr, card.redFlagsEn)}", style = MaterialTheme.typography.bodySmall, color = CrimsonError, modifier = Modifier.padding(8.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, card.patientShareAr) }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Arabic Counseling Card"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("share_otc_${card.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(bi(isArabic, "مشاركة بطاقة الإرشاد العربية", "Share Arabic Counseling Card"))
                    }
                }
            }
        }
    }
}
