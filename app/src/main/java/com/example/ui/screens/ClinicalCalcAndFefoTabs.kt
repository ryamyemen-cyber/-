package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpiryStockEntity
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

@Composable
fun ClinicalCalculatorsTab(isArabic: Boolean) {
    var ageStr by remember { mutableStateOf("62") }
    var weightKgStr by remember { mutableStateOf("75") }
    var heightCmStr by remember { mutableStateOf("170") }
    var scrStr by remember { mutableStateOf("1.2") }
    var isFemale by remember { mutableStateOf(false) }

    var pedWeightStr by remember { mutableStateOf("15") }
    var pedMgKgStr by remember { mutableStateOf("45") }
    var pedDosesDayStr by remember { mutableStateOf("3") }
    var pedStrengthMgPer5Str by remember { mutableStateOf("250") }

    val steroids = listOf("Hydrocortisone" to 20.0, "Prednisone" to 5.0, "Methylpred" to 4.0, "Dexamethasone" to 0.75)
    var fromSteroidIdx by remember { mutableIntStateOf(1) }
    var toSteroidIdx by remember { mutableIntStateOf(3) }
    var steroidDoseStr by remember { mutableStateOf("20") }

    val age = ageStr.toDoubleOrNull() ?: 60.0
    val weightKg = weightKgStr.toDoubleOrNull() ?: 70.0
    val heightCm = heightCmStr.toDoubleOrNull() ?: 170.0
    val scr = (scrStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.2)
    val ibw = ((if (isFemale) 45.5 else 50.0) + 2.3 * max(0.0, (heightCm / 2.54) - 60.0))
    val adjBw = ibw + 0.4 * max(0.0, weightKg - ibw)
    val dosingWt = when {
        weightKg < ibw -> weightKg
        weightKg > ibw * 1.2 -> adjBw
        else -> ibw
    }
    val crcl = ((140.0 - age) * dosingWt) / (72.0 * scr) * if (isFemale) 0.85 else 1.0
    val kappa = if (isFemale) 0.7 else 0.9
    val alpha = if (isFemale) -0.241 else -0.302
    val scrRatio = scr / kappa
    val egfr2021 = 142.0 * min(scrRatio, 1.0).pow(alpha) * max(scrRatio, 1.0).pow(-1.200) * 0.9938.pow(age) * if (isFemale) 1.012 else 1.0

    val pedSingleMg = ((pedWeightStr.toDoubleOrNull() ?: 15.0) * (pedMgKgStr.toDoubleOrNull() ?: 45.0)) / (pedDosesDayStr.toDoubleOrNull() ?: 3.0).coerceAtLeast(1.0)
    val pedSingleMl = (pedSingleMg * 5.0) / (pedStrengthMgPer5Str.toDoubleOrNull() ?: 250.0).coerceAtLeast(1.0)
    val steroidEquiv = (steroidDoseStr.toDoubleOrNull() ?: 20.0) * (steroids[toSteroidIdx].second / steroids[fromSteroidIdx].second)

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { EducationalDisclaimerBanner(isArabic = isArabic) }
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(bi(isArabic, "حاسبة الكلى والوزن (CrCl + CKD-EPI 2021 + IBW)", "Renal & Weight Suite (CrCl + CKD-EPI 2021 + IBW)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isFemale, onClick = { isFemale = false }, label = { Text(bi(isArabic, "ذكر", "Male")) })
                        FilterChip(selected = isFemale, onClick = { isFemale = true }, label = { Text(bi(isArabic, "أنثى", "Female")) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = ageStr, onValueChange = { ageStr = it }, label = { Text(bi(isArabic, "العمر", "Age")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = weightKgStr, onValueChange = { weightKgStr = it }, label = { Text(bi(isArabic, "الوزن (kg)", "Wt (kg)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = heightCmStr, onValueChange = { heightCmStr = it }, label = { Text(bi(isArabic, "الطول (cm)", "Ht (cm)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = scrStr, onValueChange = { scrStr = it }, label = { Text("SCr (mg/dL)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("CrCl (CG): ${String.format(Locale.US, "%.1f", crcl)} mL/min", style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                            Text("eGFR (CKD-EPI 2021): ${String.format(Locale.US, "%.1f", egfr2021)} mL/min/1.73m²", style = MaterialTheme.typography.bodyMedium, fontFamily = JetBrainsMonoFontFamily)
                            Text("IBW: ${String.format(Locale.US, "%.1f", ibw)} kg · AdjBW: ${String.format(Locale.US, "%.1f", adjBw)} kg", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                        }
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(bi(isArabic, "حاسبة جرعات الأطفال (mg/kg/day → mL)", "Pediatric Dose Calculator"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pedWeightStr, onValueChange = { pedWeightStr = it }, label = { Text(bi(isArabic, "الوزن kg", "Wt kg")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = pedMgKgStr, onValueChange = { pedMgKgStr = it }, label = { Text("mg/kg/day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pedDosesDayStr, onValueChange = { pedDosesDayStr = it }, label = { Text(bi(isArabic, "جرعات/يوم", "Doses/d")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = pedStrengthMgPer5Str, onValueChange = { pedStrengthMgPer5Str = it }, label = { Text("mg / 5mL") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Text("${bi(isArabic, "الجرعة الواحدة:", "Single Dose:")} ${String.format(Locale.US, "%.1f", pedSingleMg)} mg = ${String.format(Locale.US, "%.2f", pedSingleMl)} mL", style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = EmeraldGreen)
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(bi(isArabic, "محوّل مكافئات الكورتيكوستيرويدات", "Corticosteroid Equivalence Converter"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = steroidDoseStr, onValueChange = { steroidDoseStr = it }, label = { Text("${steroids[fromSteroidIdx].first} (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        steroids.forEachIndexed { i, (name, _) -> FilterChip(selected = fromSteroidIdx == i, onClick = { fromSteroidIdx = i }, label = { Text(name) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        steroids.forEachIndexed { i, (name, _) -> FilterChip(selected = toSteroidIdx == i, onClick = { toSteroidIdx = i }, label = { Text("→ $name") }) }
                    }
                    Text("≈ ${String.format(Locale.US, "%.2f", steroidEquiv)} mg ${steroids[toSteroidIdx].first}", style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun ExpiryFefoTab(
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

    LazyColumn(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(bi(isArabic, "إضافة تشغيلة دوائية (FEFO أوفلاين)", "Add Medication Batch (Offline FEFO)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = drugName, onValueChange = { drugName = it }, label = { Text(bi(isArabic, "اسم الدواء والتركيز", "Drug Name & Strength")) }, modifier = Modifier.fillMaxWidth().testTag("fefo_drug_name_input"), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = batchNo, onValueChange = { batchNo = it }, label = { Text(bi(isArabic, "رقم التشغيلة", "Batch #")) }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text(bi(isArabic, "الكمية", "Qty")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f), singleLine = true)
                        OutlinedTextField(value = daysUntilExpiryStr, onValueChange = { daysUntilExpiryStr = it }, label = { Text(bi(isArabic, "أيام", "Days")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f), singleLine = true)
                    }
                    Button(
                        onClick = {
                            if (drugName.isNotBlank()) {
                                val days = (daysUntilExpiryStr.toLongOrNull() ?: 60L).coerceIn(1L, 1800L)
                                onAdd(drugName, batchNo, qtyStr.toIntOrNull() ?: 1, now + days * 86_400_000L, "")
                                drugName = ""; batchNo = ""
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
        items(stock, key = { it.id }) { item ->
            val daysLeft = ((item.expiryEpochMs - now) / 86_400_000.0).roundToInt()
            val (badgeBg, badgeFg, statusLabel) = when {
                daysLeft <= 30 -> Triple(CrimsonErrorContainer, CrimsonError, bi(isArabic, "حرج ≤30 يوم", "Critical ≤30d"))
                daysLeft <= 60 -> Triple(WarningAmberContainer, WarningAmber, bi(isArabic, "قريب ≤60 يوم", "Soon ≤60d"))
                daysLeft <= 90 -> Triple(WarningAmberContainer, WarningAmber, bi(isArabic, "تنبيه ≤90 يوم", "Watch ≤90d"))
                else -> Triple(EmeraldGreenContainer, EmeraldGreen, bi(isArabic, "آمن", "Safe"))
            }
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.5f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.drugName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${bi(isArabic, "تشغيلة:", "Batch:")} ${item.batchNumber} · ${bi(isArabic, "الكمية:", "Qty:")} ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                        Text("${bi(isArabic, "ينتهي:", "Exp:")} ${dateFmt.format(Date(item.expiryEpochMs))} ($daysLeft d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = badgeFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = bi(isArabic, "حذف", "Delete"), tint = CrimsonError)
                    }
                }
            }
        }
    }
}
