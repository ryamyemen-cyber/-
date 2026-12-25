package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomDoorEntity
import com.example.domain.AcademicSubject
import com.example.domain.QuestionDetailCard
import com.example.ui.components.bi
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer

@Composable
fun QuestionDetailCardsSection(
    isArabic: Boolean,
    cards: List<QuestionDetailCard>
) {
    if (cards.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Text(
            text = bi(isArabic, "بطاقات المقارنة السريرية:", "Clinical Comparison Cards:"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        cards.forEach { card ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (card.isCorrect) EmeraldGreenContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = BorderStroke(1.dp, if (card.isCorrect) EmeraldGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = (if (card.isCorrect) "✓ " else "• ") + card.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (card.isCorrect) EmeraldGreen else MaterialTheme.colorScheme.onSurface
                    )
                    if (card.field1.isNotBlank()) {
                        Text("${card.field1Label.ifBlank { "Info" }}: ${card.field1}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (card.field2.isNotBlank()) {
                        Text("${card.field2Label.ifBlank { "Detail" }}: ${card.field2}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (card.field3.isNotBlank()) {
                        Text("${card.field3Label.ifBlank { "Note" }}: ${card.field3}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    }
                }
            }
        }
    }
}

@Composable
fun AddUserQuestionDialog(
    isArabic: Boolean,
    initialSubject: AcademicSubject,
    customDoors: List<CustomDoorEntity>,
    onDismiss: () -> Unit,
    onCreate: (
        subject: AcademicSubject,
        customDoorId: String,
        stem: String,
        options: List<String>,
        correctIndex: Int,
        rationale: String,
        citation: String,
        hintAr: String
    ) -> Unit
) {
    var subject by remember { mutableStateOf(initialSubject) }
    var customDoorId by remember { mutableStateOf("") }
    var stem by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var rationale by remember { mutableStateOf("") }
    var citation by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(isArabic, "إضافة سؤال جديد إلى البنك", "Add Custom Study Question")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(bi(isArabic, "الباب الأكاديمي:", "Academic Door:"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AcademicSubject.entries) { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(bi(isArabic, s.shortAr, s.labelEn)) })
                    }
                }
                if (customDoors.isNotEmpty()) {
                    Text(bi(isArabic, "ربط بباب مخصص (اختياري):", "Custom Door (Optional):"), style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = customDoorId.isBlank(), onClick = { customDoorId = "" }, label = { Text("-") }) }
                        items(customDoors, key = { it.doorId }) { door ->
                            FilterChip(selected = customDoorId == door.doorId, onClick = { customDoorId = door.doorId }, label = { Text(bi(isArabic, door.titleAr, door.titleEn)) })
                        }
                    }
                }
                OutlinedTextField(value = stem, onValueChange = { stem = it }, label = { Text(bi(isArabic, "نص السؤال *", "Question Stem *")) }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("add_q_stem"))
                listOf("A" to Pair(optA, { s: String -> optA = s }), "B" to Pair(optB, { s: String -> optB = s }), "C" to Pair(optC, { s: String -> optC = s }), "D" to Pair(optD, { s: String -> optD = s })).forEachIndexed { idx, (letter, pair) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = correctIdx == idx, onClick = { correctIdx = idx })
                        OutlinedTextField(value = pair.first, onValueChange = pair.second, label = { Text("${bi(isArabic, "الخيار", "Option")} $letter") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(value = rationale, onValueChange = { rationale = it }, label = { Text(bi(isArabic, "الشرح العلمي", "Explanation")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = citation, onValueChange = { citation = it }, label = { Text(bi(isArabic, "المرجع", "Citation")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hint, onValueChange = { hint = it }, label = { Text(bi(isArabic, "تلميح (اختياري)", "Hint (optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(optA, optB, optC, optD).filter { it.isNotBlank() }
                    val safeIdx = correctIdx.coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                    onCreate(subject, customDoorId, stem, opts, safeIdx, rationale, citation, hint)
                },
                enabled = stem.trim().length >= 5 && optA.isNotBlank() && optB.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_question_button")
            ) { Text(bi(isArabic, "إضافة السؤال", "Save Question")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(isArabic, "إلغاء", "Cancel")) } }
    )
}
