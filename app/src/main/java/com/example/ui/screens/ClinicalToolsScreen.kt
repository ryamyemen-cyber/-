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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpiryStockEntity
import com.example.domain.ClinicalToolboxData
import com.example.domain.DrugInteractionService
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonErrorContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicalToolsScreen(
    isArabic: Boolean,
    expiryStock: List<ExpiryStockEntity>,
    onAddExpiryBatch: (drugName: String, batchNumber: String, qty: Int, expiryEpochMs: Long, notes: String) -> Unit,
    onDeleteExpiryBatch: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        bi(isArabic, "الحاسبات السريرية", "Calculators"),
        bi(isArabic, "دليل 40 دواء + DDI", "40 Drugs & DDI"),
        bi(isArabic, "الصلاحية FEFO", "Expiry FEFO"),
        bi(isArabic, "بطاقات OTC (15)", "OTC Cards")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bi(isArabic, "صندوق الأدوات السريرية (أوفلاين · Zero-PHI)", "Offline Clinical Toolbox (Zero-PHI)"),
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
                0 -> ClinicalCalculatorsTab(isArabic = isArabic)
                1 -> DrugMonographsAndDdiTab(isArabic = isArabic)
                2 -> ExpiryFefoTab(
                    isArabic = isArabic,
                    stock = expiryStock,
                    onAdd = onAddExpiryBatch,
                    onDelete = onDeleteExpiryBatch
                )
                3 -> OtcCounselingTab(isArabic = isArabic)
            }
        }
    }
}

@Composable
private fun ClinicalCalculatorsTab(isArabic: Boolean) {
    var ageStr by remember { mutableStateOf("62") }
    var weightKgStr by remember { mutableStateOf("75") }
    var heightCmStr by remember { mutableStateOf("170") }
    var scrStr by remember { mutableStateOf("1.2") }
    var isFemale by remember { mutableStateOf(false) }

    // Pediatric quick calc state
    var pedWeightStr by remember { mutableStateOf("15") }
    var pedMgKgStr by remember { mutableStateOf("45") }
    var pedDosesDayStr by remember { mutableStateOf("3") }
    var pedStrengthMgPer5Str by remember { mutableStateOf("250") }

    // Steroid converter state
    val steroids = listOf(
        "Hydrocortisone" to 20.0,
        "Prednisone / Prednisolone" to 5.0,
        "Methylprednisolone" to 4.0,
        "Dexamethasone" to 0.75,
        "Betamethasone" to 0.75
    )
    var fromSteroidIdx by remember { mutableIntStateOf(1) }
    var toSteroidIdx by remember { mutableIntStateOf(3) }
    var steroidDoseStr by remember { mutableStateOf("20") }

    val age = ageStr.toDoubleOrNull() ?: 60.0
    val weightKg = weightKgStr.toDoubleOrNull() ?: 70.0
    val heightCm = heightCmStr.toDoubleOrNull() ?: 170.0
    val scr = (scrStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.2)

    val heightInches = heightCm / 2.54
    val ibw = ((if (isFemale) 45.5 else 50.0) + 2.3 * max(0.0, heightInches - 60.0))
    val adjBw = ibw + 0.4 * max(0.0, weightKg - ibw)
    val dosingWt = when {
        weightKg < ibw -> weightKg
        weightKg > ibw * 1.2 -> adjBw
        else -> ibw
    }
    val crcl = ((140.0 - age) * dosingWt) / (72.0 * scr) * if (isFemale) 0.85 else 1.0

    // CKD-EPI 2021 (Race-free creatinine equation)
    val kappa = if (isFemale) 0.7 else 0.9
    val alpha = if (isFemale) -0.241 else -0.302
    val scrRatio = scr / kappa
    val egfr2021 = 142.0 *
        min(scrRatio, 1.0).pow(alpha) *
        max(scrRatio, 1.0).pow(-1.200) *
        0.9938.pow(age) *
        if (isFemale) 1.012 else 1.0

    val pedW = pedWeightStr.toDoubleOrNull() ?: 15.0
    val pedMgKg = pedMgKgStr.toDoubleOrNull() ?: 45.0
    val pedDiv = (pedDosesDayStr.toDoubleOrNull() ?: 3.0).coerceAtLeast(1.0)
    val pedStrength = (pedStrengthMgPer5Str.toDoubleOrNull() ?: 250.0).coerceAtLeast(1.0)
    val pedSingleMg = (pedW * pedMgKg) / pedDiv
    val pedSingleMl = (pedSingleMg * 5.0) / pedStrength

    val steroidInput = steroidDoseStr.toDoubleOrNull() ?: 20.0
    val steroidEquiv = steroidInput * (steroids[toSteroidIdx].second / steroids[fromSteroidIdx].second)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { EducationalDisclaimerBanner(isArabic = isArabic) }

        // Card 1: Renal (CrCl Cockcroft-Gault + eGFR CKD-EPI 2021 + IBW/AdjBW)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = bi(isArabic, "حاسبة الكلى والوزن (CrCl + CKD-EPI 2021 + IBW/AdjBW)", "Renal & Weight Suite (CrCl + CKD-EPI 2021 + IBW/AdjBW)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isFemale, onClick = { isFemale = false }, label = { Text(bi(isArabic, "ذكر", "Male")) })
                        FilterChip(selected = isFemale, onClick = { isFemale = true }, label = { Text(bi(isArabic, "أنثى", "Female")) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageStr, onValueChange = { ageStr = it },
                            label = { Text(bi(isArabic, "العمر", "Age")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = weightKgStr, onValueChange = { weightKgStr = it },
                            label = { Text(bi(isArabic, "الوزن (kg)", "Wt (kg)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = heightCmStr, onValueChange = { heightCmStr = it },
                            label = { Text(bi(isArabic, "الطول (cm)", "Ht (cm)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = scrStr, onValueChange = { scrStr = it },
                            label = { Text("SCr (mg/dL)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CrCl (Cockcroft-Gault): ${String.format(Locale.US, "%.1f", crcl)} mL/min",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "eGFR (CKD-EPI 2021 Race-Free): ${String.format(Locale.US, "%.1f", egfr2021)} mL/min/1.73m²",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "IBW: ${String.format(Locale.US, "%.1f", ibw)} kg · AdjBW: ${String.format(Locale.US, "%.1f", adjBw)} kg · Used: ${String.format(Locale.US, "%.1f", dosingWt)} kg",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Text(
                                text = bi(isArabic, "المرجع: Cockcroft-Gault (1976) & KDIGO / CKD-EPI 2021", "Ref: Cockcroft-Gault (1976) & KDIGO / CKD-EPI 2021"),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Pediatric Dose Calculator
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(isArabic, "حاسبة جرعات الأطفال (mg/kg/day → mL)", "Pediatric Dose Calculator (mg/kg/day → mL)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pedWeightStr, onValueChange = { pedWeightStr = it },
                            label = { Text(bi(isArabic, "الوزن kg", "Wt kg")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = pedMgKgStr, onValueChange = { pedMgKgStr = it },
                            label = { Text("mg/kg/day") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pedDosesDayStr, onValueChange = { pedDosesDayStr = it },
                            label = { Text(bi(isArabic, "جرعات/يوم", "Doses/day")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = pedStrengthMgPer5Str, onValueChange = { pedStrengthMgPer5Str = it },
                            label = { Text("mg / 5mL") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                    }
                    Text(
                        text = "${bi(isArabic, "الجرعة الواحدة:", "Single Dose:")} ${String.format(Locale.US, "%.1f", pedSingleMg)} mg = ${String.format(Locale.US, "%.2f", pedSingleMl)} mL",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGreen
                    )
                }
            }
        }

        // Card 3: Corticosteroid Equivalence Converter
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(isArabic, "محوّل مكافئات الكورتيكوستيرويدات", "Corticosteroid Equivalence Converter"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = steroidDoseStr,
                        onValueChange = { steroidDoseStr = it },
                        label = { Text("${bi(isArabic, "الجرعة من", "Dose of")} ${steroids[fromSteroidIdx].first} (mg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text(bi(isArabic, "من:", "From:"), style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        steroids.take(3).forEachIndexed { i, (name, _) ->
                            FilterChip(selected = fromSteroidIdx == i, onClick = { fromSteroidIdx = i }, label = { Text(name.substringBefore(" ")) })
                        }
                    }
                    Text(bi(isArabic, "إلى:", "To:"), style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 3).forEach { i ->
                            FilterChip(selected = toSteroidIdx == i, onClick = { toSteroidIdx = i }, label = { Text(steroids[i].first.substringBefore(" ")) })
                        }
                    }
                    Text(
                        text = "≈ ${String.format(Locale.US, "%.2f", steroidEquiv)} mg ${steroids[toSteroidIdx].first}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Anti-inflammatory ratio: Hydrocortisone 20 = Prednisone 5 = Methylpred 4 = Dexamethasone 0.75 mg",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Offline DDI Checker Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ddi_checker_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(isArabic, "فاحص التداخلات الدوائية أوفلاين (DDI)", "Offline Drug-Drug Interaction (DDI) Checker"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ddiProvider.providerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ddiDrugA, onValueChange = { ddiDrugA = it },
                            label = { Text(bi(isArabic, "الدواء الأول", "Drug 1")) },
                            modifier = Modifier.weight(1f).testTag("ddi_drug_1_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = ddiDrugB, onValueChange = { ddiDrugB = it },
                            label = { Text(bi(isArabic, "الدواء الثاني", "Drug 2")) },
                            modifier = Modifier.weight(1f).testTag("ddi_drug_2_input"),
                            singleLine = true
                        )
                    }
                    if (ddiResult != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (ddiResult.severity == "MODERATE") WarningAmberContainer else CrimsonErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${ddiResult.severity}: ${ddiResult.drugA} + ${ddiResult.drugB}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonError
                                    )
                                }
                                Text(bi(isArabic, ddiResult.mechanismAr, ddiResult.mechanismEn), style = MaterialTheme.typography.bodySmall)
                                Text(bi(isArabic, ddiResult.managementAr, ddiResult.managementEn), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("Source: ${ddiResult.source}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else {
                        Text(
                            text = bi(
                                isArabic,
                                "لم يُرصد تداخل مصنّف بين هذين الدواءين في الحزمة المحلية. جرّب: Sildenafil + Nitroglycerin أو Clopidogrel + Omeprazole.",
                                "No flagged major pair in offline pack. Try: Sildenafil + Nitroglycerin or Clopidogrel + Omeprazole."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Instant Search across 40 Monographs
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(bi(isArabic, "ابحث في 40 دواءً (بالاسم العلمي أو التجاري في اليمن والخليج)...", "Search 40 drug monographs (generic or GCC/Yemen trade)...")) },
                modifier = Modifier.fillMaxWidth().testTag("drug_monograph_search"),
                singleLine = true
            )
        }

        items(filteredMonographs, key = { it.rxNormCui + it.genericName }) { drug ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(drug.genericName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("RxCUI ${drug.rxNormCui}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    Text(bi(isArabic, drug.drugClassAr, drug.drugClassEn), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${bi(isArabic, "الآلية:", "MOA:")} ${bi(isArabic, drug.moaAr, drug.moaEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "الحمل/الرضاعة:", "Pregnancy:")} ${bi(isArabic, drug.pregnancyLactationAr, drug.pregnancyLactationEn)}", style = MaterialTheme.typography.bodySmall)
                    Text("${bi(isArabic, "أسماء تجارية (اليمن/الخليج):", "Trade Examples:")} ${drug.sfdaYemenTrades}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    Text("${bi(isArabic, "نصيحة الصرف:", "Counseling:")} ${bi(isArabic, drug.counselingAr, drug.counselingEn)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ExpiryFefoTab(
    isArabic: Boolean,
    stock: List<ExpiryStockEntity>,
    onAdd: (drugName: String, batchNumber: String, qty: Int, expiryEpochMs: Long, notes: String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var drugName by remember { mutableStateOf("") }
    var batchNo by remember { mutableStateOf("") }
    var qtyStr by remember { mutableStateOf("10") }
    var daysUntilExpiryStr by remember { mutableStateOf("45") }
    val now = System.currentTimeMillis()
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bi(isArabic, "إضافة تشغيلة دوائية (متتبع الصلاحية FEFO أوفلاين)", "Add Medication Batch (Offline FEFO Expiry Tracker)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = drugName, onValueChange = { drugName = it },
                        label = { Text(bi(isArabic, "اسم الدواء والتركيز", "Drug Name & Strength")) },
                        modifier = Modifier.fillMaxWidth().testTag("fefo_drug_name_input"),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = batchNo, onValueChange = { batchNo = it },
                            label = { Text(bi(isArabic, "رقم التشغيلة", "Batch #")) },
                            modifier = Modifier.weight(1f), singleLine = true
                        )
                        OutlinedTextField(
                            value = qtyStr, onValueChange = { qtyStr = it },
                            label = { Text(bi(isArabic, "الكمية", "Qty")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f), singleLine = true
                        )
                        OutlinedTextField(
                            value = daysUntilExpiryStr, onValueChange = { daysUntilExpiryStr = it },
                            label = { Text(bi(isArabic, "متبقي (يوم)", "Days left")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f), singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            if (drugName.isNotBlank()) {
                                val days = (daysUntilExpiryStr.toLongOrNull() ?: 60L).coerceIn(1L, 1800L)
                                val expiryMs = now + days * 86_400_000L
                                onAdd(drugName, batchNo, qtyStr.toIntOrNull() ?: 1, expiryMs, "")
                                drugName = ""
                                batchNo = ""
                            }
                        },
                        enabled = drugName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("fefo_add_batch_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(bi(isArabic, "حفظ في سجل الصلاحية (FEFO)", "Save to FEFO Stock Tracker"))
                    }
                }
            }
        }

        if (stock.isEmpty()) {
            item {
                Text(
                    text = bi(
                        isArabic,
                        "لا توجد تشغيلات مسجلة بعد. أضف أصناف صيدليتك لترتيبها تلقائياً حسب الأقرب انتهاءً (أحمر <30 يوماً، برتقالي <60، أخضر >90).",
                        "No batches tracked yet. Add stock items to auto-sort FEFO (Red <30d, Amber <60d, Green >90d)."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(stock, key = { it.id }) { item ->
                val daysLeft = ((item.expiryEpochMs - now) / 86_400_000.0).roundToInt()
                val (badgeBg, badgeFg, statusLabel) = when {
                    daysLeft <= 30 -> Triple(CrimsonErrorContainer, CrimsonError, bi(isArabic, "حرج ≤30 يوم", "Critical ≤30d"))
                    daysLeft <= 60 -> Triple(WarningAmberContainer, WarningAmber, bi(isArabic, "قريب ≤60 يوم", "Soon ≤60d"))
                    daysLeft <= 90 -> Triple(WarningAmberContainer, WarningAmber, bi(isArabic, "تنبيه ≤90 يوم", "Watch ≤90d"))
                    else -> Triple(EmeraldGreenContainer, EmeraldGreen, bi(isArabic, "آمن", "Safe"))
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.drugName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${bi(isArabic, "تشغيلة:", "Batch:")} ${item.batchNumber} · ${bi(isArabic, "الكمية:", "Qty:")} ${item.quantity}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${bi(isArabic, "ينتهي:", "Exp:")} ${dateFmt.format(Date(item.expiryEpochMs))} ($daysLeft d)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = bi(isArabic, "حذف", "Delete"), tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtcCounselingTab(isArabic: Boolean) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { EducationalDisclaimerBanner(isArabic = isArabic) }

        items(ClinicalToolboxData.otcCards, key = { it.id }) { card ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = bi(isArabic, card.conditionAr, card.conditionEn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${bi(isArabic, "تقييم WWHAM:", "WWHAM:")} ${bi(isArabic, card.wwhamChecklistAr, card.wwhamChecklistEn)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${bi(isArabic, "الخيار الأول OTC:", "1st-Line OTC:")} ${bi(isArabic, card.firstLineOtcAr, card.firstLineOtcEn)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGreen
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CrimsonErrorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${bi(isArabic, "⚠️ علامات الخطر للإحالة:", "⚠️ Referral Red Flags:")} ${bi(isArabic, card.redFlagsAr, card.redFlagsEn)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonError,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, card.patientShareAr)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Arabic Counseling Card"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("share_otc_${card.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(bi(isArabic, "مشاركة بطاقة الإرشاد العربية عبر واتساب", "Share Arabic Counseling Card (WhatsApp)"))
                    }
                }
            }
        }
    }
}
