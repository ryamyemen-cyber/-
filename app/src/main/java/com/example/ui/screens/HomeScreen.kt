package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.CustomDoorEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.UserPrefsState
import com.example.domain.AcademicSubject
import com.example.domain.CalcTopic
import com.example.domain.ExamTracks
import com.example.domain.QuestionItem
import com.example.domain.ScientificAuditReport
import com.example.domain.UserRole
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MedicalNavy
import com.example.ui.theme.MedicalNavyLight
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    prefs: UserPrefsState,
    userDisplayName: String,
    isOnline: Boolean,
    isSyncing: Boolean,
    questions: List<QuestionItem>,
    customDoors: List<CustomDoorEntity>,
    fsrsCards: List<FsrsCardEntity>,
    calcAccuracies: List<CalcAccuracyEntity>,
    auditReport: ScientificAuditReport?,
    onSelectRole: (UserRole) -> Unit,
    onSelectTrack: (String) -> Unit,
    onSyncNow: () -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onOpenSubjectInQBank: (AcademicSubject, String?) -> Unit,
    onOpenAtlasTab: (Int) -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenUniversalSearch: () -> Unit,
    onCreateCustomDoor: (titleAr: String, titleEn: String, descAr: String, subject: AcademicSubject) -> Unit,
    onDeleteCustomDoor: (doorId: String) -> Unit
) {
    val isArabic = prefs.isArabic
    val activeTrack = ExamTracks.byCode(prefs.selectedTrack)
    val now = System.currentTimeMillis()
    val totalAttempts = fsrsCards.sumOf { it.totalAttempts }
    val totalCorrect = fsrsCards.sumOf { it.correctAttempts }
    val accuracyPct = if (totalAttempts > 0) (totalCorrect * 100) / totalAttempts else 0
    val dueToday = fsrsCards.count { (it.dueEpochMs in 1L..now) || it.isMistake }
    val calcAttempts = calcAccuracies.sumOf { it.attempts }
    val calcCorrect = calcAccuracies.sumOf { it.correctCount }
    val calcPct = if (calcAttempts > 0) (calcCorrect * 100) / calcAttempts else 0

    val countsBySubject = remember(questions) { questions.groupingBy { it.subject }.eachCount() }
    var showAddDoorDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Offline Universal Search Lens Trigger
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onOpenUniversalSearch() }
                        .testTag("home_universal_search_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = bi(
                                isArabic,
                                "عدسة الأدهم الشاملة (أوفلاين): ابحث في الأسئلة، المراجع، الأدوية، العقاقير والوصفات...",
                                "Al-Adham Offline Search Lens: MCQs, drug families, plants, Rx, labs..."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Hero Readiness Card with Custom Banner Art
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(MedicalNavy, MedicalNavyLight, PrimaryBlue)))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_adham_hero_banner_1798217711354),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.22f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bi(isArabic, "الأدهم فارما · د. ${userDisplayName.ifBlank { "صيدلي" }}", "Al-Adham Pharma · Dr. ${userDisplayName.ifBlank { "Pharmacist" }}"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = bi(isArabic, activeTrack.nameAr, activeTrack.nameEn),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (prefs.isProActive) EmeraldGreen else Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (prefs.isProActive) "PRO · ${prefs.proPlan}" else bi(isArabic, "مجاني", "FREE"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HeroKpiTile(bi(isArabic, "دقة البنك", "QBank"), "$accuracyPct%", Modifier.weight(1f))
                                HeroKpiTile(bi(isArabic, "مستحق اليوم", "Due FSRS"), "$dueToday", Modifier.weight(1f))
                                HeroKpiTile(bi(isArabic, "الحسابات", "Calc Lab"), "$calcPct%", Modifier.weight(1f))
                                HeroKpiTile(bi(isArabic, "سلسلة", "Streak"), "${prefs.streakDays}d", Modifier.weight(1f), Icons.Default.LocalFireDepartment)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onNavigateToTab(1) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_start_qbank_button")
                                ) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "بنك الأسئلة (${questions.size})", "QBank (${questions.size})"))
                                }
                                OutlinedButton(
                                    onClick = onOpenAiTutor,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_open_ai_tutor_button"),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(bi(isArabic, "المساعد الذكي", "Hybrid Tutor"), color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Extensible 16 Academic Pharmacy Doors + User Custom Doors
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isArabic, "أبواب الصيدلة الأكاديمية (${AcademicSubject.entries.size + customDoors.size} باباً)", "Pharmacy Academic Doors (${AcademicSubject.entries.size + customDoors.size})"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { showAddDoorDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("add_custom_door_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(bi(isArabic, "إضافة باب", "Add Door"))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 2
                ) {
                    AcademicSubject.entries.forEach { subj ->
                        val qCount = countsBySubject[subj] ?: 0
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 78.dp)
                                .clickable { onOpenSubjectInQBank(subj, null) }
                                .testTag("door_${subj.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = bi(isArabic, subj.labelAr, subj.labelEn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bi(isArabic, "$qCount سؤالاً", "$qCount MCQs"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (qCount >= 15) EmeraldGreen else WarningAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                if (customDoors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(bi(isArabic, "أبوابك المضافة:", "Your Custom Doors:"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    customDoors.forEach { door ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clickable { onOpenSubjectInQBank(AcademicSubject.fromId(door.subjectId), door.doorId) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bi(isArabic, door.titleAr, door.titleEn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(bi(isArabic, door.descriptionAr, door.descriptionEn), style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onDeleteCustomDoor(door.doorId) }) {
                                    Icon(Icons.Default.Delete, contentDescription = bi(isArabic, "حذف الباب", "Delete door"))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Scientific Audit & Reference Gap Center Card
            if (auditReport != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenAtlasTab(7) }.testTag("home_audit_gap_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = WarningAmberContainer.copy(alpha = 0.6f)),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.FactCheck, contentDescription = null, tint = WarningAmber)
                                Text(
                                    text = bi(isArabic, "وكيل التدقيق العلمي ونواقص المراجع", "Scientific Audit & Reference Gap Center"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            auditReport.findingsAr.take(3).forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = bi(
                                    isArabic,
                                    "نواقص مطلوبة للتزويد: ${auditReport.gapsAndMissingReferences.size} مرجع/باب (اضغط للاستعراض)",
                                    "Missing reference/subject gaps: ${auditReport.gapsAndMissingReferences.size} (Tap to inspect)"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 5. Role & Exam Track Selectors
            item {
                Text(bi(isArabic, "المسار المهني والاختبار (13 اختباراً):", "Role & Licensure Track (13 Presets):"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(UserRole.entries, key = { it.code }) { role ->
                        FilterChip(
                            selected = prefs.role == role,
                            onClick = { onSelectRole(role) },
                            label = { Text(bi(isArabic, role.labelAr, role.labelEn)) },
                            modifier = Modifier.testTag("role_chip_${role.code.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExamTracks.all, key = { it.code }) { track ->
                        FilterChip(
                            selected = track.code == prefs.selectedTrack,
                            onClick = { onSelectTrack(track.code) },
                            label = { Text(bi(isArabic, track.nameAr, track.nameEn)) },
                            modifier = Modifier.testTag("track_chip_${track.code.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = ClinicalTeal, modifier = Modifier.size(18.dp))
                            Text(bi(isArabic, activeTrack.authorityAr, activeTrack.authorityEn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(bi(isArabic, activeTrack.blueprintSummaryAr, activeTrack.blueprintSummaryEn), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // 6. Quick Modules Launcher
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickModuleCard(
                        title = bi(isArabic, "مختبر الحسابات", "Calc Lab"),
                        subtitle = bi(isArabic, "${CalcTopic.entries.size} موضوعاً أوفلاين", "${CalcTopic.entries.size} Offline Topics"),
                        icon = Icons.Default.Calculate,
                        accent = PrimaryBlue,
                        onClick = { onNavigateToTab(2) },
                        modifier = Modifier.weight(1f).testTag("home_jump_calc")
                    )
                    QuickModuleCard(
                        title = bi(isArabic, "مراجعة FSRS-6", "FSRS-6 Review"),
                        subtitle = bi(isArabic, "$dueToday بطاقة مستحقة", "$dueToday Due Cards"),
                        icon = Icons.Default.Replay,
                        accent = EmeraldGreen,
                        onClick = { onNavigateToTab(3) },
                        modifier = Modifier.weight(1f).testTag("home_jump_fsrs")
                    )
                    QuickModuleCard(
                        title = bi(isArabic, "الأطلس والعيادة", "Atlases & Labs"),
                        subtitle = bi(isArabic, "عائلات، وصفات، فحوصات", "SAR, Rx, Labs, FEFO"),
                        icon = Icons.Default.MedicalServices,
                        accent = ClinicalTeal,
                        onClick = { onNavigateToTab(4) },
                        modifier = Modifier.weight(1f).testTag("home_jump_tools")
                    )
                }
            }

            // 7. Offline Sync Status
            item {
                val syncLabel = if (prefs.lastSyncEpochMs > 0L) {
                    SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(Date(prefs.lastSyncEpochMs))
                } else bi(isArabic, "لم تتم المزامنة بعد", "Not synced yet")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bi(isArabic, "الحزمة المحلية أوفلاين (${questions.size} سؤالاً)", "Offline Pack Ready (${questions.size} MCQs)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(bi(isArabic, "آخر مزامنة: $syncLabel", "Last sync: $syncLabel"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onSyncNow,
                            enabled = !isSyncing && isOnline,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_sync_now_button")
                        ) {
                            if (isSyncing) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            else Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(bi(isArabic, "مزامنة", "Sync"))
                        }
                    }
                }
            }

            item { EducationalDisclaimerBanner(isArabic = isArabic) }
        }
    }

    if (showAddDoorDialog) {
        AddCustomDoorDialog(
            isArabic = isArabic,
            onDismiss = { showAddDoorDialog = false },
            onSave = { tAr, tEn, desc, subj ->
                onCreateCustomDoor(tAr, tEn, desc, subj)
                showAddDoorDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomDoorDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (titleAr: String, titleEn: String, descAr: String, subject: AcademicSubject) -> Unit
) {
    var titleAr by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var descAr by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(AcademicSubject.CLINICAL_PHARMACY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(isArabic, "إضافة باب علمي جديد", "Add Custom Pharmacy Door")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text(bi(isArabic, "اسم الباب بالعربي", "Door Title (AR)")) }, singleLine = true)
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Door Title (EN)") }, singleLine = true)
                OutlinedTextField(value = descAr, onValueChange = { descAr = it }, label = { Text(bi(isArabic, "وصف مختصر", "Description")) }, maxLines = 2)
                Text(bi(isArabic, "التصنيف المرجعي المرتبط:", "Linked Academic Subject:"), style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AcademicSubject.entries) { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(bi(isArabic, s.shortAr, s.labelEn)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(titleAr, titleEn, descAr, subject) },
                enabled = titleAr.isNotBlank() || titleEn.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_door_button")
            ) { Text(bi(isArabic, "حفظ الباب", "Save Door")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(bi(isArabic, "إلغاء", "Cancel")) } }
    )
}

@Composable
private fun HeroKpiTile(label: String, value: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.16f)) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (icon != null) Icon(icon, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
        }
    }
}

@Composable
private fun QuickModuleCard(title: String, subtitle: String, icon: ImageVector, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.heightIn(min = 96.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
