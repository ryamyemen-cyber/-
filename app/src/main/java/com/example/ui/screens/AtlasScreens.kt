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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.PharmacyAtlasesData
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.ClinicalTealContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun DrugFamiliesAtlasTab(isArabic: Boolean) {
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<String?>(null) }

    val categories = remember { PharmacyAtlasesData.drugFamilies.map { it.categoryAr }.distinct() }
    val filtered = remember(search, selectedCat) {
        val q = search.trim().lowercase()
        PharmacyAtlasesData.drugFamilies.filter { fam ->
            (selectedCat == null || fam.categoryAr == selectedCat) &&
                (q.isBlank() ||
                    fam.familyNameEn.lowercase().contains(q) ||
                    fam.familyNameAr.contains(q) ||
                    fam.prototypeDrugs.lowercase().contains(q) ||
                    fam.yemenSaudiTrades.lowercase().contains(q) ||
                    fam.chemicalClassAndSarAr.contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_atlas_clinical_1798217713773),
                contentDescription = bi(isArabic, "أطلس الأدوية والـ SAR", "Drug Families & SAR Atlas"),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(bi(isArabic, "ابحث في العائلات، الستركشر SAR، الأسماء التجارية في اليمن والسعودية...", "Search drug families, SAR, Yemen/Saudi trades...")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("drug_families_search")
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCat == null,
                        onClick = { selectedCat = null },
                        label = { Text(bi(isArabic, "الكل (${PharmacyAtlasesData.drugFamilies.size})", "All")) }
                    )
                }
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = if (selectedCat == cat) null else cat },
                        label = { Text(cat) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { fam ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Biotech, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bi(isArabic, fam.familyNameAr, fam.familyNameEn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(fam.familyNameEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = ClinicalTealContainer) {
                            Text(fam.categoryAr, style = MaterialTheme.typography.labelSmall, color = ClinicalTeal, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Text("${bi(isArabic, "الأفراد العلميون:", "Prototypes:")} ${fam.prototypeDrugs}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("${bi(isArabic, "التجاري (اليمن/السعودية):", "Trades:")} ${fam.yemenSaudiTrades}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    HorizontalDivider()
                    Text("${bi(isArabic, "التركيب الكيميائي و SAR:", "Chemical Class & SAR:")} ${bi(isArabic, fam.chemicalClassAndSarAr, fam.chemicalClassAndSarEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "آلية العمل (MOA):", "MOA:")} ${bi(isArabic, fam.moaAr, fam.moaEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "الاستخدامات:", "Uses:")} ${fam.usesAr}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "الجرعة وضبط الكلى:", "Dosing/Renal:")} ${fam.dosingRenalAr}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "الأعراض والمحاذير:", "ADRs/Contraindications:")} ${fam.sideEffectsContraindicationsAr}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    Text("${bi(isArabic, "التداخلات:", "Interactions:")} ${fam.interactionsAr}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
    }
}

@Composable
fun PharmacognosyAtlasTab(isArabic: Boolean) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) PharmacyAtlasesData.pharmacognosyPlants
        else PharmacyAtlasesData.pharmacognosyPlants.filter {
            it.nameAr.contains(q) ||
                it.latinName.lowercase().contains(q) ||
                it.activeConstituents.lowercase().contains(q) ||
                it.groupAr.contains(q)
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
                placeholder = { Text(bi(isArabic, "ابحث في علم العقاقير والنباتات الطبية والمادة الفعالة...", "Search plants, active constituents, chemical tests...")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("pharmacognosy_search")
            )
        }
        items(filtered, key = { it.id }) { plant ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Eco, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                        Text("${plant.nameAr} · ${plant.latinName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldGreenContainer) {
                        Text("${plant.family} · ${plant.groupAr}", style = MaterialTheme.typography.labelSmall, color = EmeraldGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Text("${bi(isArabic, "الجزء المستعمل:", "Part Used:")} ${plant.partUsedAr}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "المواد الفعالة:", "Constituents:")} ${plant.activeConstituents}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("${bi(isArabic, "الاختبار الكيميائي/البنية:", "Test / Structure:")} ${plant.testOrStructureNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("${bi(isArabic, "الاستخدام والسلامة:", "Uses & Safety:")} ${plant.usesAndSafetyAr}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
    }
}

@Composable
fun LabNormalValuesAtlasTab(isArabic: Boolean) {
    var search by remember { mutableStateOf("") }
    var selectedPanel by remember { mutableStateOf<String?>(null) }
    val panels = remember { PharmacyAtlasesData.labValues.map { it.panelAr }.distinct() }

    val filtered = remember(search, selectedPanel) {
        val q = search.trim().lowercase()
        PharmacyAtlasesData.labValues.filter { lab ->
            (selectedPanel == null || lab.panelAr == selectedPanel) &&
                (q.isBlank() ||
                    lab.testNameEn.lowercase().contains(q) ||
                    lab.testNameAr.contains(q) ||
                    lab.drugsRaising.lowercase().contains(q) ||
                    lab.drugsLowering.lowercase().contains(q))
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
                placeholder = { Text(bi(isArabic, "ابحث في الفحوصات والقيم الطبيعية أو الدواء المؤثر...", "Search lab tests, normal ranges, or drugs...")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("lab_values_search")
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedPanel == null,
                        onClick = { selectedPanel = null },
                        label = { Text(bi(isArabic, "كل الفحوصات", "All Panels")) }
                    )
                }
                items(panels) { panel ->
                    FilterChip(
                        selected = selectedPanel == panel,
                        onClick = { selectedPanel = if (selectedPanel == panel) null else panel },
                        label = { Text(panel) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { lab ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Bloodtype, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(20.dp))
                        Text(bi(isArabic, "${lab.testNameAr} (${lab.testNameEn})", "${lab.testNameEn} — ${lab.testNameAr}"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = "${bi(isArabic, "الطبيعي:", "Normal:")} ${lab.normalRange} ${lab.unit}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text("${bi(isArabic, "الحرج:", "Critical:")} ${lab.criticalHighLow}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    Text("${bi(isArabic, "أدوية ترفعه:", "Raised by:")} ${lab.drugsRaising}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "أدوية تخفضه:", "Lowered by:")} ${lab.drugsLowering}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text("${bi(isArabic, "تفسير الصيدلي:", "Pharmacist Note:")} ${lab.pharmacistNoteAr}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
    }
}
